import { UpstreamError } from './clients.js';
import { Payment } from './model.js';
import { Declined } from './providers.js';

/** A refusal the buyer should read. */
export class Refusal extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

/** A charge older than this that never finished may be tried again. */
const STUCK_AFTER_MS = 2 * 60 * 1000;

export function checkoutService({ provider, orders, subscriptions }) {
  async function price(user, { orderId, plan }) {
    if (orderId) {
      let order;
      try {
        order = await orders.get(orderId, user.token);
      } catch (error) {
        if (error instanceof UpstreamError && error.status === 404) {
          throw new Refusal(404, 'Order was not found.');
        }
        throw error;
      }
      if (order.buyerId !== user.id) {
        throw new Refusal(403, 'Only the buyer can pay for an order.');
      }
      if (order.status !== 'AWAITING_PAYMENT') {
        throw new Refusal(409, 'This order is not waiting for payment.');
      }
      return { amountCents: order.priceCents, description: `Order ${order.id}: ${order.listingTitle}` };
    }
    const found = (await subscriptions.plans()).find((candidate) => candidate.plan === plan);
    if (!found) {
      throw new Refusal(400, 'That plan does not exist.');
    }
    return { amountCents: found.priceCents, description: `Pro plan, ${found.months} months` };
  }

  /** Reserves the key, so two requests for the same purchase cannot both charge. */
  async function claim(existing, fields) {
    const busy = new Refusal(409, 'This payment is already being processed.');
    if (!existing) {
      try {
        return await Payment.create({ ...fields, status: 'pending' });
      } catch (error) {
        throw error.code === 11000 ? busy : error;
      }
    }
    if (existing.status === 'pending' && Date.now() - existing.updatedAt.getTime() < STUCK_AFTER_MS) {
      throw busy;
    }
    // A declined card gets a fresh attempt number; a stuck charge is repeated with the same one,
    // so the provider returns the original charge instead of making another.
    const claimed = await Payment.findOneAndUpdate(
      { _id: existing._id, status: existing.status, updatedAt: existing.updatedAt },
      {
        $set: { ...fields, status: 'pending' },
        $inc: { attempt: existing.status === 'failed' ? 1 : 0 },
      },
      { returnDocument: 'after' },
    );
    if (!claimed) {
      throw busy;
    }
    return claimed;
  }

  async function refund(payment) {
    await provider.refund(payment.providerId, `refund:${payment.key}`);
    payment.status = 'refunded';
    await payment.save();
  }

  /** Tells the order or the plan about money already taken. Safe to repeat. */
  async function apply(payment) {
    try {
      if (payment.orderId) {
        await orders.markPaid(payment.orderId, payment.id);
      } else {
        await subscriptions.activate(payment.userId, payment.plan, payment.id);
      }
    } catch (error) {
      if (payment.orderId && error instanceof UpstreamError && error.status === 409) {
        await refund(payment);
        throw new Refusal(409, 'The order was cancelled while you were paying. Your money was returned.');
      }
      throw new Refusal(503, 'Payment received. We could not update your purchase yet and will keep trying.');
    }
    payment.applied = true;
    await payment.save();
  }

  return {
    async checkout(user, { orderId, plan, requestId, method }) {
      const key = orderId ? `order:${orderId}` : `plan:${user.id}:${requestId}`;
      const existing = await Payment.findOne({ key });
      if (existing && existing.userId !== user.id) {
        throw new Refusal(403, 'Only the buyer can pay for an order.');
      }
      if (existing?.status === 'refunded') {
        throw new Refusal(409, 'This payment was refunded.');
      }
      if (existing?.status === 'succeeded') {
        if (!existing.applied) {
          await apply(existing);
        }
        return existing;
      }

      const payment = await claim(existing, {
        key, userId: user.id, orderId, plan, provider: provider.name, ...await price(user, { orderId, plan }),
      });
      try {
        payment.providerId = await provider.charge({
          amountCents: payment.amountCents,
          description: payment.description,
          method,
          idempotencyKey: `${key}:${payment.attempt}`,
        });
      } catch (error) {
        if (error instanceof Declined) {
          payment.status = 'failed';
          await payment.save();
          throw new Refusal(402, error.message);
        }
        throw error;
      }
      payment.status = 'succeeded';
      await payment.save();
      await apply(payment);
      return payment;
    },

    async refundOrder(orderId) {
      const payment = await Payment.findOne({ key: `order:${orderId}` });
      if (payment?.status === 'pending') {
        throw new Refusal(409, 'The payment is still being processed.');
      }
      if (payment?.status === 'succeeded') {
        await refund(payment);
      }
    },

    /** Finishes purchases whose order or plan could not be reached when the money arrived. */
    async applyPending() {
      for (const payment of await Payment.find({ status: 'succeeded', applied: false })) {
        await apply(payment).catch((error) => console.warn(`Payment ${payment.id}: ${error.message}`));
      }
    },
  };
}
