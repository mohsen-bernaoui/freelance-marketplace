import { randomUUID } from 'node:crypto';

/** The card was refused. The message is safe to show to the buyer. */
export class Declined extends Error {}

/**
 * Takes no money. It accepts Stripe's test payment method for a working card and refuses the others,
 * so the same screen works with or without a Stripe key.
 */
export const standInProvider = () => ({
  name: 'stand-in',
  async charge({ method }) {
    if (method !== 'pm_card_visa') {
      throw new Declined('Your card was declined.');
    }
    return `standin_${randomUUID()}`;
  },
  async refund() {},
});

export const stripeProvider = (stripe) => ({
  name: 'stripe',
  async charge({ amountCents, method, description, idempotencyKey }) {
    let intent;
    try {
      intent = await stripe.paymentIntents.create({
        amount: amountCents,
        currency: 'usd',
        description,
        payment_method: method,
        confirm: true,
        automatic_payment_methods: { enabled: true, allow_redirects: 'never' },
      }, { idempotencyKey });
    } catch (error) {
      if (error.type === 'StripeCardError') {
        throw new Declined(error.message);
      }
      throw error;
    }
    if (intent.status !== 'succeeded') {
      throw new Declined('This card needs an extra confirmation step, which the demo does not support.');
    }
    return intent.id;
  },
  async refund(providerId, idempotencyKey) {
    await stripe.refunds.create({ payment_intent: providerId }, { idempotencyKey });
  },
});
