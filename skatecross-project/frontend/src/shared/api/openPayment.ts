export async function openPayment(url: string) {
  const parsed = new URL(url);
  if (
    parsed.protocol !== 'https:' ||
    !['app.sandbox.midtrans.com', 'app.midtrans.com'].includes(parsed.hostname)
  )
    throw new Error('Alamat pembayaran tidak valid');
  if ('__TAURI_INTERNALS__' in window) {
    const { openUrl } = await import('@tauri-apps/plugin-opener');
    await openUrl(url);
  } else window.open(url, '_blank', 'noopener,noreferrer');
}
