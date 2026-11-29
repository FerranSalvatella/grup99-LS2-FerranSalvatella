import { expect, test } from '@playwright/test';

test('the home page shows the videos', async ({ page }) => {
  await page.goto('/');

  await expect(page.getByRole('heading', { name: 'Latest videos' })).toBeVisible();
  await expect(page.getByText('Relaxing piano music')).toBeVisible();
  await expect(page.getByText('Learning Java in 30 seconds')).toBeVisible();
});
