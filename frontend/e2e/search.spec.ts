import { expect, test } from '@playwright/test';

// PG-48: search a video with the search bar of the menu
test('the search bar finds a video by a word of its title', async ({ page }) => {
  await page.goto('/');

  await page.getByLabel('Search videos').fill('piano');
  await page.getByRole('button', { name: 'Search' }).click();

  await expect(page.getByRole('heading', { name: 'Results for "piano"' })).toBeVisible();
  await expect(page.getByText('Relaxing piano music')).toBeVisible();
  await expect(page.getByText('Learning Java in 30 seconds')).not.toBeVisible();
});
