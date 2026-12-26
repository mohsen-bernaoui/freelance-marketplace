import express from 'express';
import { jwtVerify } from 'jose';
import { Refusal } from './checkout.js';
import { Payment } from './model.js';

const AUDIENCE = 'marketplace-api';
const METHOD = /^pm_[A-Za-z0-9_]{1,80}$/;
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const view = (payment) => ({
  id: payment.id,
  orderId: payment.orderId ?? null,
  plan: payment.plan ?? null,
  description: payment.description,
  amountCents: payment.amountCents,
  status: payment.status,
  createdAt: payment.createdAt,
});

/** Checks the body field by field: only known shapes reach the database. */
function purchase(body = {}) {
  const { orderId, plan, requestId, paymentMethod: method } = body;
  if (typeof method !== 'string' || !METHOD.test(method)) {
    throw new Refusal(400, 'Choose a payment method.');
  }
  if (Number.isSafeInteger(orderId) && orderId > 0 && plan === undefined) {
    return { orderId, method };
  }
  if (typeof plan === 'string' && orderId === undefined && typeof requestId === 'string' && UUID.test(requestId)) {
    return { plan, requestId, method };
  }
  throw new Refusal(400, 'Say which order or plan you are paying for.');
}

export function createApp({ checkout, keys, issuer }) {
  const app = express();
  app.disable('x-powered-by');
  app.use(express.json({ limit: '10kb' }));

  app.get('/health', (request, response) => response.json({ status: 'UP' }));

  const signedIn = async (request, response, next) => {
    const token = /^Bearer (.+)$/.exec(request.headers.authorization ?? '')?.[1];
    try {
      const { payload } = await jwtVerify(token ?? '', keys, { issuer, audience: AUDIENCE });
      request.user = { id: payload.sub, roles: payload.realm_access?.roles ?? [], token };
    } catch {
      throw new Refusal(401, 'Sign in again.');
    }
    next();
  };

  app.post('/payments/checkout', signedIn, async (request, response) => {
    response.json(view(await checkout.checkout(request.user, purchase(request.body))));
  });

  app.get('/payments/mine', signedIn, async (request, response) => {
    const mine = await Payment.find({ userId: request.user.id }).sort({ createdAt: -1 });
    response.json(mine.map(view));
  });

  // No gateway route leads here; the role check is what protects it.
  app.post('/internal/refunds', signedIn, async (request, response) => {
    if (!request.user.roles.includes('service')) {
      throw new Refusal(403, 'Not allowed.');
    }
    const { orderId } = request.body ?? {};
    if (!Number.isSafeInteger(orderId)) {
      throw new Refusal(400, 'Say which order to refund.');
    }
    await checkout.refundOrder(orderId);
    response.status(204).end();
  });

  // Same problem shape as the Java services, so the web app reads one format.
  app.use((error, request, response, next) => {
    const status = error instanceof Refusal ? error.status : error.type === 'entity.parse.failed' ? 400 : 500;
    if (status === 500) {
      console.error(error);
    }
    const detail = status === 500 ? 'The payment could not be processed. Try again.' : error.message;
    response.status(status).type('application/problem+json').json({ status, detail });
  });

  return app;
}
