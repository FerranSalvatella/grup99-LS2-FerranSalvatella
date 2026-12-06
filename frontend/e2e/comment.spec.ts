import { expect, test } from '@playwright/test';
import { createTestUser, registerAndLogIn } from './helpers';

test('a logged-in user writes a comment on a video', async ({ page }) => {
  const user = createTestUser();
  const comment = 'E2E comment from ' + user.username;
  await registerAndLogIn(page, user);

  await page.getByText('Relaxing piano music', { exact: true }).click();
  await page.getByLabel('Write a comment', { exact: true }).fill(comment);
  await page.getByRole('button', { name: 'Comment', exact: true }).click();

  await expect(page.getByText(comment, { exact: true })).toBeVisible();
});
