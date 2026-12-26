import AxeBuilder from '@axe-core/playwright';
import { Browser, expect, Page } from '@playwright/test';

export type User = 'sami' | 'lina' | 'nadia' | 'karim' | 'admin';

/** Signs in through the real Keycloak page, in a browser context of its own. */
export async function signIn(browser: Browser, user: User): Promise<Page> {
  const page = await (await browser.newContext()).newPage();
  await page.goto('/');
  await page.getByRole('button', { name: 'Sign in', exact: true }).click();
  await page.getByLabel('Username or email').fill(user);
  await page.getByLabel('Password', { exact: true }).fill('demo');
  await page.getByRole('button', { name: 'Sign In' }).click();
  await expect(page.getByRole('button', { name: 'Sign out' })).toBeVisible();
  return page;
}

export async function expectAccessible(page: Page): Promise<void> {
  // Wait for the fade-ins to finish, or colours are measured halfway through them.
  await page.evaluate(() => Promise.all(document.getAnimations().map((a) => a.finished.catch(() => 0))));
  const { violations } = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'])
    .analyze();
  expect(violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target).join(' ')}`)).toEqual([]);
}

/** A title no earlier run has used. */
export const unique = (words: string) => `${words} ${Date.now().toString(36)}`;
