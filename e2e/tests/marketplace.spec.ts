import { expect, Page, test } from '@playwright/test';
import { expectAccessible, signIn, unique } from './support';

const card = (page: Page, title: string) => page.getByRole('listitem').filter({ hasText: title });

test('a visitor browses and searches without an account', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { level: 1 })).toContainText('Skilled help');
  await expect(card(page, 'A logo with three directions')).toContainText('$90');
  await expectAccessible(page);

  await page.getByLabel('Search').fill('spring boot');
  await expect(page.getByRole('status')).toHaveText('1 service');
  await expect(page).toHaveURL(/q=spring/);

  await page.getByRole('link', { name: 'A REST API with Spring Boot and tests' }).click();
  await expect(page.getByRole('button', { name: 'Sign in to order' })).toBeVisible();
  await expectAccessible(page);
});

test('an order goes from listing to review, and a declined card changes nothing', async ({ browser }) => {
  const title = unique('Proofread a page');
  // Karim is on the Pro plan, so publishing never runs into the free limit.
  const seller = await signIn(browser, 'karim');
  await seller.getByRole('link', { name: 'Selling' }).click();
  await expect(seller.getByRole('heading', { name: 'You are Pro' })).toBeVisible();
  await expectAccessible(seller);

  await seller.getByRole('link', { name: 'New listing' }).click();
  await seller.getByLabel('Title').fill(title);
  await seller.getByLabel('Category').click();
  await seller.getByRole('option', { name: 'Writing' }).click();
  await seller.getByLabel('Description').fill('One page, checked and returned with notes.');
  await seller.getByLabel('Price in US dollars').fill('25.50');
  await seller.getByRole('button', { name: 'Publish listing' }).click();
  await expect(seller.getByRole('heading', { name: title })).toBeVisible();
  await expect(seller.getByText('This is your listing.')).toBeVisible();

  const buyer = await signIn(browser, 'lina');
  await buyer.getByLabel('Search').fill(title);
  await buyer.getByRole('link', { name: title }).click();
  await buyer.getByLabel('What do you need?').fill('Please check our about page.');
  await buyer.getByRole('button', { name: 'Continue to payment' }).click();
  await expect(buyer.getByText('Pay to send the order to the seller.')).toBeVisible();

  await buyer.getByLabel('Card that is declined').check();
  await buyer.getByRole('button', { name: 'Pay $25.50' }).click();
  await expect(buyer.getByRole('alert')).toHaveText('Your card was declined.');
  await buyer.getByLabel('Visa that works').check();
  await buyer.getByRole('button', { name: 'Pay $25.50' }).click();
  await expect(buyer.getByText('Waiting for Karim Haddad to accept.')).toBeVisible();
  await expectAccessible(buyer);
  const orderUrl = buyer.url();

  await buyer.getByLabel('Message to Karim Haddad').fill('Can you check it by Friday?');
  await buyer.getByRole('button', { name: 'Send message' }).click();
  await expect(buyer.getByText('Can you check it by Friday?')).toBeVisible();

  await seller.goto(orderUrl);
  await expect(seller.getByText('Can you check it by Friday?')).toBeVisible();
  await seller.getByLabel('Message to Lina Moreau').fill('Yes, Thursday evening.');
  await seller.getByRole('button', { name: 'Send message' }).click();
  // The buyer's page picks the reply up without being reloaded.
  await expect(buyer.getByText('Yes, Thursday evening.')).toBeVisible({ timeout: 20_000 });
  await expectAccessible(seller);

  await seller.getByRole('button', { name: 'Accept order' }).click();
  await seller.getByRole('button', { name: 'Deliver work' }).click();
  await seller.getByLabel('What you are delivering, with any links').fill('Notes attached.');
  await seller.getByRole('button', { name: 'Deliver work' }).click();
  await expect(seller.getByText('Waiting for Lina Moreau.')).toBeVisible();

  await buyer.reload();
  await buyer.getByRole('button', { name: 'Accept delivery' }).click();
  await buyer.getByRole('button', { name: 'Yes, it is done' }).click();
  await expect(buyer.getByText('This order is finished.')).toBeVisible();
  await buyer.getByLabel('How did it go?').fill('Careful and quick.');
  await buyer.getByRole('button', { name: 'Publish review' }).click();
  await expect(buyer.getByText('Careful and quick.')).toBeVisible();

  const stranger = await signIn(browser, 'sami');
  await stranger.goto(orderUrl);
  await expect(stranger.getByRole('alert')).toContainText('Order was not found.');
});

test('a member files a complaint and an admin answers it', async ({ browser }) => {
  const subject = unique('Question about delivery');
  const buyer = await signIn(browser, 'lina');
  await buyer.getByRole('link', { name: 'Orders' }).click();
  await buyer.getByRole('link', { name: 'A logo with three directions' }).first().click();
  await buyer.getByRole('button', { name: 'File a complaint' }).click();
  await buyer.getByLabel('Subject').fill(subject);
  await buyer.getByLabel('What happened?').fill('When will it start?');
  await buyer.getByRole('button', { name: 'Send complaint' }).click();
  await expect(buyer.getByText('Sent. Follow it under')).toBeVisible();

  const admin = await signIn(browser, 'admin');
  await admin.getByRole('link', { name: 'Complaints' }).click();
  const item = card(admin, subject);
  await item.getByRole('button', { name: 'Answer' }).click();
  await item.getByLabel('Answer').fill('The seller has been reminded.');
  await item.getByRole('button', { name: 'Resolve' }).click();
  await expect(item).toContainText('Resolved');
  await expectAccessible(admin);

  await buyer.getByRole('link', { name: 'Complaints', exact: true }).first().click();
  await expect(card(buyer, subject)).toContainText('The seller has been reminded.');
});

test('the gateway exposes no internal endpoint and protects private ones', async ({ request }) => {
  expect((await request.get('/api/orders')).status()).toBe(401);
  expect((await request.get('/api/complaints')).status()).toBe(401);
  expect((await request.post('/api/internal/orders/1/paid', { data: {} })).status()).toBe(404);
  expect((await request.post('/api/payments/internal/refunds', { data: {} })).status()).toBe(404);
  expect((await request.post('/api/listings', { data: {} })).status()).toBe(401);
});
