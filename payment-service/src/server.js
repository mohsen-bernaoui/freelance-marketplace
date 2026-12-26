import { createRemoteJWKSet } from 'jose';
import mongoose from 'mongoose';
import Stripe from 'stripe';
import { createApp } from './app.js';
import { checkoutService } from './checkout.js';
import { orderClient, serviceToken, subscriptionClient } from './clients.js';
import { standInProvider, stripeProvider } from './providers.js';

const env = (name, fallback) => process.env[name] || fallback;
const realm = 'http://localhost:8181/realms/marketplace';

const asService = serviceToken({
  tokenUrl: env('TOKEN_URI', `${realm}/protocol/openid-connect/token`),
  clientId: 'payment-service',
  clientSecret: env('SERVICE_CLIENT_SECRET', 'local-demo-payment-service'),
});
const provider = process.env.STRIPE_SECRET_KEY
  ? stripeProvider(new Stripe(process.env.STRIPE_SECRET_KEY))
  : standInProvider();
const checkout = checkoutService({
  provider,
  orders: orderClient(env('ORDER_URL', 'http://localhost:8083'), asService),
  subscriptions: subscriptionClient(env('SUBSCRIPTION_URL', 'http://localhost:8084'), asService),
});

await mongoose.connect(env('MONGO_URL', 'mongodb://localhost:27018/payments'));
const app = createApp({
  checkout,
  issuer: env('ISSUER_URI', realm),
  keys: createRemoteJWKSet(new URL(env('JWK_SET_URI', `${realm}/protocol/openid-connect/certs`))),
});
const server = app.listen(env('PORT', 3000), () => console.log(`Payments ready, using the ${provider.name} provider`));
const retry = setInterval(() => checkout.applyPending().catch(console.error), 30_000);

process.on('SIGTERM', () => {
  clearInterval(retry);
  server.close(() => mongoose.disconnect());
});
