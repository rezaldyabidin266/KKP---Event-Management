import { test, expect } from '@playwright/test';

test('catalog, participant signup, session restore and mobile navigation', async ({ page }) => {
  const errors: string[] = [];
  page.on('pageerror', (e) => errors.push(e.message));
  await page.goto('/');
  await expect(
    page.getByRole('heading', { name: 'Siap untuk kompetisi berikutnya?' }),
  ).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Integration Event' }).first()).toBeVisible();
  await page.getByRole('button', { name: 'Masuk / Daftar', exact: true }).click();
  await page.getByRole('button', { name: 'Daftar peserta', exact: true }).click();
  await page.getByLabel('Nama lengkap', { exact: true }).fill('Peserta Browser');
  await page.getByLabel('Email', { exact: true }).fill(`browser-${Date.now()}@integration.test`);
  await page.getByLabel(/^Password/).fill('Browser-test-123!');
  await page.getByRole('button', { name: 'Buat akun', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Halo, Peserta.' })).toBeVisible();
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Halo, Peserta.' })).toBeVisible();
  await page.getByRole('button', { name: 'Pendaftaran saya', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Belum ada pendaftaran' })).toBeVisible();
  await page.setViewportSize({ width: 390, height: 844 });
  await page.getByRole('button', { name: 'Event kompetisi', exact: true }).click();
  await expect(page.locator('.event-card').first()).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(
    true,
  );
  await page.screenshot({ path: 'test-results/mobile-catalog.png', fullPage: true });
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.getByRole('button', { name: 'Ringkasan', exact: true }).click();
  await page.screenshot({ path: 'test-results/workspace.png', fullPage: true });
  expect(errors).toEqual([]);
});

test('administrator can open event management and configured categories', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('button', { name: 'Masuk / Daftar', exact: true }).click();
  await page.getByLabel('Email', { exact: true }).fill('admin@integration.test');
  await page.getByLabel('Password', { exact: true }).fill('Integration-admin-123!');
  await page.getByRole('button', { name: 'Masuk', exact: true }).click();
  await expect(page.getByRole('button', { name: '+ Buat event', exact: true })).toBeVisible();
  await page.getByRole('button', { name: '+ Buat event', exact: true }).click();
  await expect(page.getByLabel('Nama event', { exact: true })).toBeVisible();
  await expect(page.getByRole('group', { name: 'Kategori 1', exact: true })).toBeVisible();
  await page.screenshot({ path: 'test-results/create-event.png', fullPage: true });
  await page.getByRole('button', { name: 'Susunan acara', exact: true }).click();
  await page.getByRole('button', { name: 'Buka susunan acara', exact: true }).click();
  await expect(page.getByText('Disetujui', { exact: true }).first()).toBeVisible();
});

test('event creation, configured discount, athlete registration, QR and event-day check-in', async ({
  page,
}) => {
  test.setTimeout(90000);
  const suffix = Date.now().toString();
  const eventName = `Kompetisi Browser ${suffix}`;
  const today = new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Jakarta' });
  const previous = new Date(Date.parse(`${today}T12:00:00Z`) - 86400000).toISOString().slice(0, 10);
  const next = new Date(Date.parse(`${today}T12:00:00Z`) + 86400000).toISOString().slice(0, 10);
  const login = async (email: string, password: string) => {
    await page.getByRole('button', { name: 'Masuk / Daftar', exact: true }).click();
    await page.getByLabel('Email', { exact: true }).fill(email);
    await page.getByLabel(/^Password/).fill(password);
    await page.getByRole('button', { name: 'Masuk', exact: true }).click();
    await expect(page.locator('.account .avatar')).toBeVisible();
  };
  await page.goto('/');
  await login('admin@integration.test', 'Integration-admin-123!');
  await page.getByRole('button', { name: '+ Buat event', exact: true }).click();
  await page.getByLabel('Nama event', { exact: true }).fill(eventName);
  await page.getByLabel('Tanggal pelaksanaan', { exact: true }).fill(today);
  await page.getByLabel('Pendaftaran mulai', { exact: true }).fill(`${previous}T00:00`);
  await page.getByLabel('Pendaftaran berakhir', { exact: true }).fill(`${next}T23:59`);
  await page.getByLabel('Nama kategori', { exact: true }).fill('Putra Terbuka');
  await page.getByLabel('Usia minimal', { exact: true }).fill('0');
  await page.getByLabel('Usia maksimal', { exact: true }).fill('99');
  await page.getByLabel('Biaya pendaftaran (Rp)', { exact: true }).fill('125000');
  await page.getByLabel('Kuota', { exact: true }).fill('5');
  await page.getByLabel('Waktu pra-race (menit)', { exact: true }).fill('15');
  const response = page.waitForResponse(
    (r) => r.url().endsWith('/api/v1/events') && r.request().method() === 'POST',
  );
  await page.getByRole('button', { name: 'Simpan event', exact: true }).click();
  const created = (await (await response).json()) as { id: number };
  await expect(page.getByRole('button', { name: 'Terbitkan event', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Terbitkan event', exact: true }).click();
  await expect(page.getByText('Event diterbitkan.', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Diskon', exact: true }).click();
  await page.getByLabel('Kode diskon', { exact: true }).fill(`FREE-${suffix}`);
  await page.getByLabel('Nama diskon', { exact: true }).fill('Sponsor pengujian');
  await page.getByLabel('Jenis potongan', { exact: true }).selectOption('PERCENT');
  await page.getByLabel('Nilai potongan', { exact: true }).fill('100');
  await page.getByLabel('Berlaku mulai', { exact: true }).fill(`${previous}T00:00`);
  await page.getByLabel('Berlaku hingga', { exact: true }).fill(`${next}T23:59`);
  await page.getByRole('button', { name: 'Simpan diskon', exact: true }).click();
  await expect(page.getByText('Diskon berhasil disimpan.', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Keluar', exact: true }).click();
  await page.getByRole('button', { name: 'Masuk / Daftar', exact: true }).click();
  await page.getByRole('button', { name: 'Daftar peserta', exact: true }).click();
  await page.getByLabel('Nama lengkap', { exact: true }).fill('PIC Browser Alur');
  await page.getByLabel('Email', { exact: true }).fill(`flow-${suffix}@integration.test`);
  await page.getByLabel(/^Password/).fill('Browser-flow-123!');
  await page.getByRole('button', { name: 'Buat akun', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Halo, PIC.' })).toBeVisible();
  await page.getByRole('button', { name: 'Event kompetisi', exact: true }).click();
  await page
    .locator('.event-card')
    .filter({ has: page.getByRole('heading', { name: eventName, exact: true }) })
    .getByRole('button', { name: 'Lihat detail →' })
    .click();
  await page.getByLabel('Nomor telepon', { exact: true }).fill('08123456789');
  await page.getByLabel('Nama lengkap atlet', { exact: true }).fill('Atlet Browser');
  await page.getByLabel('Tanggal lahir', { exact: true }).fill('2015-01-01');
  await page.locator('.category-options input[type=checkbox]').first().check();
  await page.getByLabel('Kode diskon (opsional)', { exact: true }).fill(`FREE-${suffix}`);
  await page.getByRole('button', { name: 'Daftarkan atlet', exact: true }).click();
  await expect(
    page.getByText('Pendaftaran berhasil. Rincian tagihan sudah tersedia.'),
  ).toBeVisible();
  await page.getByRole('button', { name: 'Lihat detail', exact: true }).click();
  await expect(page.getByText('Lunas', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Tampilkan tiket QR', exact: true }).click();
  await expect(page.getByRole('img', { name: 'QR check-in event' })).toBeVisible();
  await page.getByText('Lihat kode QR', { exact: true }).click();
  const qr = await page.locator('.qr-token').textContent();
  expect(qr).toMatch(/^SC1\./);
  await page.screenshot({ path: 'test-results/ticket.png', fullPage: true });
  await page.getByRole('button', { name: 'Keluar', exact: true }).click();
  await login('admin@integration.test', 'Integration-admin-123!');
  await page.getByRole('button', { name: 'Check-in', exact: true }).click();
  await page.getByLabel('Event aktif', { exact: true }).selectOption(String(created.id));
  await page.getByLabel('Hasil scan QR', { exact: true }).fill(qr!);
  await page.getByRole('button', { name: 'Verifikasi dan check-in', exact: true }).click();
  await expect(page.getByText('Check-in berhasil dicatat.', { exact: true })).toBeVisible();
});
