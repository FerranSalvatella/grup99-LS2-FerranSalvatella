import { expect, test } from '@playwright/test';
import { createTestUser, registerAndLogIn } from './helpers';

test('a new user registers, logs out and logs in again', async ({ page }) => {
  const user = createTestUser();
  await registerAndLogIn(page, user);

  await page.getByRole('button', { name: 'Log out', exact: true }).click();
  await page.getByRole('link', { name: 'Log in', exact: true }).click();
  await page.getByLabel('Email', { exact: true }).fill(user.email);
  await page.getByLabel('Password', { exact: true }).fill(user.password);
  await page.getByRole('button', { name: 'Log in', exact: true }).click();

  await expect(page.getByRole('button', { name: 'Log out', exact: true })).toBeVisible();
  await expect(page.getByRole('link', { name: user.username, exact: true })).toBeVisible();
});
