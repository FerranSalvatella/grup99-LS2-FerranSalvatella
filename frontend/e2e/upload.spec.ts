import { expect, test } from '@playwright/test';
import { createTestUser, registerAndLogIn, SAMPLE_VIDEO_PATH } from './helpers';

test('a logged-in user uploads a video and sees its page', async ({ page }) => {
  const user = createTestUser();
  const title = 'E2E video ' + user.username;
  await registerAndLogIn(page, user);

  await page.getByRole('link', { name: 'Upload', exact: true }).click();
  await page.getByLabel('Video file', { exact: true }).setInputFiles(SAMPLE_VIDEO_PATH);
  await page.getByLabel('Title', { exact: true }).fill(title);
  await page.getByLabel('Description', { exact: true }).fill('A short piano practice session.');
  await page.getByRole('button', { name: 'Upload', exact: true }).click();

  await expect(page).toHaveURL(/\/videos\/\d+$/);
  await expect(page.getByRole('heading', { name: title, exact: true })).toBeVisible();
});
