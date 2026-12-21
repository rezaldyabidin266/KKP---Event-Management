import { test, expect } from '@playwright/test';

test.beforeEach(async ({ page }) => {
  await page.route((url) => url.pathname.startsWith('/api/'), async (route) => {
    if (new URL(route.request().url()).pathname === '/api/auth/login') {
      await route.fulfill({ status: 401, json: { message: 'Email atau password salah' } });
    } else {
      await route.fulfill({ json: [] });
    }
  });
  await page.clock.install();
  await page.goto('/');
  await page.getByRole('button', { name: 'Masuk / Daftar', exact: true }).click();
  await page.getByLabel('Email', { exact: true }).fill('toast@example.test');
  await page.getByLabel('Password', { exact: true }).fill('Wrong-password-123!');
});

test('login error floats above the page, repeats and dismisses automatically', async ({ page }) => {
  const form = page.locator('.auth-card');
  const before = await form.boundingBox();
  await page.getByRole('button', { name: 'Masuk', exact: true }).click();
  const toast = page.getByRole('alert');
  await expect(toast).toContainText('Email atau password salah');
  await expect(page.locator('.toast-region')).toHaveCSS('position', 'fixed');
  expect((await form.boundingBox())?.y).toBe(before?.y);
  await page.getByRole('button', { name: 'Masuk', exact: true }).click();
  await expect(toast).toHaveCount(1);
  await page.clock.fastForward(7000);
  await expect(toast).toHaveCount(0);
  await page.getByRole('button', { name: 'Masuk', exact: true }).click();
  await expect(toast).toBeVisible();
  await toast.getByRole('button', { name: 'Tutup notifikasi' }).click();
  await expect(toast).toHaveCount(0);
});

test('mobile toast fits the screen and stays open while hovered or focused', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.getByRole('button', { name: 'Masuk', exact: true }).click();
  const toast = page.getByRole('alert');
  await expect(toast).toBeVisible();
  await toast.hover();
  await page.clock.fastForward(7000);
  await expect(toast).toBeVisible();
  await toast.getByRole('button', { name: 'Tutup notifikasi' }).focus();
  await page.mouse.move(0, 0);
  await page.clock.fastForward(7000);
  await expect(toast).toBeVisible();
  const bounds = await toast.boundingBox();
  expect(bounds!.x).toBeGreaterThanOrEqual(0);
  expect(bounds!.x + bounds!.width).toBeLessThanOrEqual(390);
  await page.keyboard.press('Enter');
  await expect(toast).toHaveCount(0);
});
