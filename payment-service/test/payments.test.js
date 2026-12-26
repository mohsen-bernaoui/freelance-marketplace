import assert from 'node:assert/strict';
import { after, before, beforeEach, describe, it } from 'node:test';
import { createLocalJWKSet, exportJWK, generateKeyPair, SignJWT } from 'jose';
import { MongoMemoryServer } from 'mongodb-memory-server';
import mongoose from 'mongoose';
import supertest from 'supertest';
import { createApp } from '../src/app.js';
import { checkoutService } from '../src/checkout.js';
import { UpstreamError } from '../src/clients.js';
import { Payment } from '../src/model.js';
import { standInProvider } from '../src/providers.js';

const ISSUER = 'http://issuer';
let database;
let api;
let checkout;
let privateKey;
let charges;
let refunds;
let paid;
let orders;

const token = (sub, { roles = [], audience = 'marketplace-api' } = {}) =>
  new SignJWT({ realm_access: { roles } })
    .setProtectedHeader({ alg: 'RS256', kid: 'test' })
    .setSubject(sub).setIssuer(ISSUER).setAudience(audience).setExpirationTime('5m')
    .sign(privateKey);

before(async () => {
  database = await MongoMemoryServer.create();
  await mongoose.connect(database.getUri());
  await Payment.init();
  const pair = await generateKeyPair('RS256');
  privateKey = pair.privateKey;
  const keys = createLocalJWKSet({ keys: [{ ...await exportJWK(pair.publicKey), kid: 'test', alg: 'RS256' }] });

  const standIn = standInProvider();
  const provider = {
    name: 'test',
    charge: async (request) => {
      const id = await standIn.charge(request);
      charges.push(request);
      return id;
    },
    refund: async (id) => refunds.push(id),
  };
  checkout = checkoutService({
    provider,
    orders: {
      get: async (id) => {
        if (!orders.has(id)) throw new UpstreamError(404, 'missing');
        return orders.get(id);
      },
      markPaid: async (orderId, paymentId) => paid.handler(orderId, paymentId),
    },
    subscriptions: {
      plans: async () => [{ plan: 'MONTHLY', months: 1, priceCents: 1200 }],
      activate: async (userId, plan, paymentId) => paid.handler(plan, paymentId, userId),
    },
  });
  api = supertest(createApp({ checkout, keys, issuer: ISSUER }));
});

after(async () => {
  await mongoose.disconnect();
  await database.stop();
});

beforeEach(async () => {
  await Payment.deleteMany({});
  charges = [];
  refunds = [];
  paid = { calls: [], handler: async (...args) => paid.calls.push(args) };
  orders = new Map([[1, { id: 1, buyerId: 'ann', status: 'AWAITING_PAYMENT', priceCents: 4500, listingTitle: 'Logo' }]]);
});

const pay = async (user, body) => api.post('/payments/checkout')
  .set('authorization', `Bearer ${await token(user)}`)
  .send({ paymentMethod: 'pm_card_visa', ...body });

describe('checkout', () => {
  it('charges the price on the order, not one from the request', async () => {
    const response = await pay('ann', { orderId: 1, amountCents: 1 });

    assert.equal(response.status, 200);
    assert.equal(response.body.amountCents, 4500);
    assert.equal(charges[0].amountCents, 4500);
    assert.equal(paid.calls.length, 1);
  });

  it('never charges an order twice, even when asked at the same time', async () => {
    const results = await Promise.all([pay('ann', { orderId: 1 }), pay('ann', { orderId: 1 })]);
    await pay('ann', { orderId: 1 });

    assert.ok(results.some((response) => response.status === 200));
    assert.equal(charges.length, 1);
    assert.equal(await Payment.countDocuments(), 1);
  });

  it('lets a declined buyer try another card', async () => {
    const declined = await pay('ann', { orderId: 1, paymentMethod: 'pm_card_chargeDeclined' });
    assert.equal(declined.status, 402);
    assert.equal(paid.calls.length, 0);

    assert.equal((await pay('ann', { orderId: 1 })).status, 200);
    assert.equal(charges[0].idempotencyKey, 'order:1:2');
  });

  it('refuses someone else’s order and unknown orders', async () => {
    assert.equal((await pay('eve', { orderId: 1 })).status, 403);
    assert.equal((await pay('ann', { orderId: 99 })).status, 404);
    assert.equal(charges.length, 0);
  });

  it('returns the money when the order was cancelled meanwhile', async () => {
    paid.handler = async () => { throw new UpstreamError(409, 'cancelled'); };

    const response = await pay('ann', { orderId: 1 });

    assert.equal(response.status, 409);
    assert.equal(refunds.length, 1);
    assert.equal((await Payment.findOne()).status, 'refunded');
  });

  it('keeps trying when the order service is down, without charging again', async () => {
    paid.handler = async () => { throw new Error('unreachable'); };
    assert.equal((await pay('ann', { orderId: 1 })).status, 503);

    paid.handler = async () => {};
    await checkout.applyPending();

    assert.equal((await Payment.findOne()).applied, true);
    assert.equal(charges.length, 1);
  });

  it('sells a plan once per request id', async () => {
    const requestId = '0b6f1f2e-9d1c-4a43-9f55-6a6f0a9c2b11';
    await pay('ann', { plan: 'MONTHLY', requestId });
    await pay('ann', { plan: 'MONTHLY', requestId });

    assert.equal(charges.length, 1);
    assert.equal(charges[0].amountCents, 1200);
    assert.equal((await pay('ann', { plan: 'FOREVER', requestId: 'a'.repeat(36) })).status, 400);
  });

  it('rejects query operators and other shapes', async () => {
    assert.equal((await pay('ann', { orderId: { $ne: null } })).status, 400);
    assert.equal((await pay('ann', { orderId: 1, paymentMethod: { $gt: '' } })).status, 400);
  });
});

describe('access', () => {
  it('needs a token meant for this application', async () => {
    assert.equal((await api.get('/payments/mine')).status, 401);
    const wrong = await token('ann', { audience: 'account' });
    assert.equal((await api.get('/payments/mine').set('authorization', `Bearer ${wrong}`)).status, 401);
  });

  it('refunds only for another service', async () => {
    await pay('ann', { orderId: 1 });
    const user = await token('ann');
    const service = await token('order-service', { roles: ['service'] });
    const refundAs = (bearer) => api.post('/internal/refunds')
      .set('authorization', `Bearer ${bearer}`).send({ orderId: 1 });

    assert.equal((await refundAs(user)).status, 403);
    assert.equal((await refundAs(service)).status, 204);
    assert.equal((await refundAs(service)).status, 204);
    assert.equal(refunds.length, 1);
  });
});
