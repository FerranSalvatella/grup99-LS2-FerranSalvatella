import { expect, type Page } from '@playwright/test';

// PG-48: helpers shared by the E2E tests.

// A small test video (3 seconds, VP9 in an .mp4 file, 13 KB). VP9 because the Chromium of Playwright
// cannot play H.264. The CI also uses it as the video file of the 2 sample videos (see the e2e job).
export const SAMPLE_VIDEO_PATH = 'e2e/fixtures/sample.mp4';

export interface TestUser {
  email: string;
  password: string;
  username: string;
}

// A new user for each test: the database is not emptied between tests (or between runs),
// so the email must be different every time. The username is the part of the email before the "@".
export function createTestUser(): TestUser {
  const uniqueName = 'e2e' + Date.now() + Math.floor(Math.random() * 1000);
  return {
    email: uniqueName + '@example.com',
    password: 'secret123',
    username: uniqueName,
  };
}

// Creates the account of the user with the register page. After it, the user is logged in
// (the register page logs in and goes to the home page).
export async function registerAndLogIn(page: Page, user: TestUser) {
  await page.goto('/register');
  await page.getByLabel('Email').fill(user.email);
  await page.getByLabel('Password').fill(user.password);
  await page.getByRole('button', { name: 'Create account' }).click();

  await expect(page.getByRole('button', { name: 'Log out' })).toBeVisible();
}
