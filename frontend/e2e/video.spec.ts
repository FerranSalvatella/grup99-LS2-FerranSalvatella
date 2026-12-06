import { expect, test } from '@playwright/test';

// PG-48: open a video from the home page and play it
test('a video opens from the home page and plays', async ({ page }) => {
  await page.goto('/');
  await page.getByText('Relaxing piano music').click();

  await expect(page.getByRole('heading', { name: 'Relaxing piano music' })).toBeVisible();
  const player = page.getByLabel('Relaxing piano music', { exact: true }).and(page.locator('video'));
  await expect(player).toBeVisible();

  // Muted: the browser always lets a muted video play without a click of the user
  await player.evaluate((video: HTMLVideoElement) => {
    video.muted = true;
    return video.play();
  });

  // The video is playing when its time goes forward
  await expect.poll(() => player.evaluate((video: HTMLVideoElement) => video.currentTime)).toBeGreaterThan(0);
});
