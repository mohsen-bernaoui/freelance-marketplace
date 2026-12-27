// Fills an empty marketplace through its public APIs, signed in as the demo users.
const API = process.env.API_URL ?? 'http://gateway:8080/api';
const AUTH = process.env.AUTH_URL ?? 'http://keycloak:8080/realms/marketplace/protocol/openid-connect/token';

const pause = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const tokens = new Map();

async function token(user) {
  if (!tokens.has(user)) {
    const response = await fetch(AUTH, {
      method: 'POST',
      body: new URLSearchParams({ grant_type: 'password', client_id: 'demo-seed', username: user, password: 'demo' }),
    });
    if (!response.ok) throw new Error(`Could not sign in as ${user}: ${response.status}`);
    tokens.set(user, (await response.json()).access_token);
  }
  return tokens.get(user);
}

async function call(user, method, path, body) {
  for (let attempt = 1; ; attempt++) {
    const response = await fetch(API + path, {
      method,
      headers: {
        ...(user && { authorization: `Bearer ${await token(user)}` }),
        ...(body && { 'content-type': 'application/json' }),
      },
      body: body && JSON.stringify(body),
    }).catch((error) => ({ status: 503, text: async () => error.message }));
    // Services take a moment to find each other after starting.
    if ([502, 503, 504].includes(response.status) && attempt < 60) {
      await pause(2000);
      continue;
    }
    const text = await response.text();
    if (response.status >= 400) throw new Error(`${method} ${path} as ${user}: ${response.status} ${text}`);
    return text ? JSON.parse(text) : null;
  }
}

/** Waits until every route answers before changing anything, so a half-started stack is not half filled. */
async function ready() {
  await call(null, 'GET', '/categories');
  await call(null, 'GET', '/listings');
  await call('sami', 'GET', '/orders');
  await call('sami', 'GET', '/subscriptions/me');
  await call(null, 'GET', '/reviews?listingId=1');
  await call('sami', 'GET', '/complaints/mine');
  await call('sami', 'GET', '/payments/mine');
}

const card = 'pm_card_visa';
const act = (user, order, action, note) => call(user, 'POST', `/orders/${order.id}/${action}`, { note });

async function order(buyer, listing, brief) {
  return call(buyer, 'POST', '/orders', { listingId: listing.id, brief });
}

const pay = (buyer, placed) => call(buyer, 'POST', '/payments/checkout', { orderId: placed.id, paymentMethod: card });

/** Takes an order all the way to a review. */
async function finished(buyer, listing, brief, rating, comment) {
  const placed = await order(buyer, listing, brief);
  await pay(buyer, placed);
  await act(listing.seller, placed, 'accept');
  await act(listing.seller, placed, 'deliver', 'Done. Everything is in the shared folder.');
  await act(buyer, placed, 'complete');
  await call(buyer, 'POST', '/reviews', { orderId: placed.id, rating, comment });
}

await ready();
if ((await call(null, 'GET', '/categories')).length > 0) {
  console.log('Demo data is already there.');
  process.exit(0);
}

const categories = {};
for (const [name, description] of [
  ['Web development', 'Sites, apps and fixes'],
  ['Design', 'Brands, interfaces and print'],
  ['Writing', 'Copy, editing and translation'],
  ['Marketing', 'Search, social and email'],
  ['Data', 'Dashboards, cleanup and analysis'],
]) {
  categories[name] = (await call('admin', 'POST', '/categories', { name, description })).id;
}

await call('karim', 'POST', '/payments/checkout', {
  plan: 'ANNUAL', requestId: '5f0c3c1e-2b7a-4a3e-9d58-0c8f4a1f7b21', paymentMethod: card,
});

const listings = {};
for (const [key, seller, category, title, description, price, days] of [
  ['landing', 'karim', 'Web development', 'A responsive landing page in Angular',
    'One page, built to your design or mine, that loads fast and works on a phone.\nIncludes a contact form and deployment notes.', 180, 5],
  ['api', 'karim', 'Web development', 'A REST API with Spring Boot and tests',
    'Up to five resources, validation, authentication, and a test for every rule.', 320, 10],
  ['bugfix', 'karim', 'Web development', 'Find and fix one bug in your web app',
    'Send the steps to reproduce it. You get the fix, the cause explained and a test that keeps it fixed.', 60, 2],
  ['dashboard', 'karim', 'Data', 'A sales dashboard from your spreadsheet',
    'Clean data, four charts that answer real questions, and a short guide to update it.', 140, 4],
  ['logo', 'nadia', 'Design', 'A logo with three directions',
    'Three distinct directions, two rounds of changes, and files for web and print.', 90, 4],
  ['ui', 'nadia', 'Design', 'Interface design for one feature',
    'User flow, screens for every state and a clickable prototype.', 220, 7],
  ['copy', 'nadia', 'Writing', 'Homepage copy that says what you do',
    'A short call, one draft, one revision. Plain words, no filler.', 75, 3],
]) {
  const made = await call(seller, 'POST', '/listings', {
    categoryId: categories[category], title, description, priceCents: price * 100, deliveryDays: days,
  });
  listings[key] = { id: made.id, seller };
}

await finished('sami', listings.logo, 'A mark for a small coffee roastery. Warm, not rustic.', 5,
  'Three real options, not three versions of one. The second round nailed it.');
await finished('lina', listings.landing, 'A page for our spring workshop with a sign-up form.', 5,
  'Fast, tidy and it works well on phones.');
await finished('sami', listings.bugfix, 'The checkout button does nothing in Safari.', 4,
  'Fixed quickly and explained clearly.');
await finished('lina', listings.copy, 'Homepage for a language school.', 4,
  'Good direct copy. One section needed a second pass.');

const waiting = await order('sami', listings.api, 'An API for our loyalty program: members, points, rewards.');
await pay('sami', waiting);

const working = await order('sami', listings.ui, 'Design the flow for booking a table.');
await pay('sami', working);
await act('nadia', working, 'accept');
for (const [from, body] of [
  ['sami', 'Hi Nadia. Most of our guests book from their phones, so please start there.'],
  ['nadia', 'Will do. Do you take bookings for groups larger than eight?'],
  ['sami', 'Up to twelve. Above that they should call us.'],
  ['nadia', 'Got it. You will have the first screens tomorrow.'],
]) {
  await call(from, 'POST', `/orders/${working.id}/messages`, { body });
}

const delivered = await order('sami', listings.dashboard, 'Monthly sales by product and city.');
await pay('sami', delivered);
await act('karim', delivered, 'accept');
await act('karim', delivered, 'deliver', 'First version is ready. Open it and tell me what is missing.');

await order('lina', listings.logo, 'A logo for a yoga studio.');

await call('sami', 'POST', '/complaints', {
  orderId: working.id,
  subject: 'No update since acceptance',
  description: 'Could I get a first sketch this week?',
});
console.log('Demo data created.');
