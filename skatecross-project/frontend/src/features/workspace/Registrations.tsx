import { useState } from 'react';
import { api } from '@/shared/api/httpClient';
import { openPayment } from '@/shared/api/openPayment';
import type { Registration } from './types';
import { Badge, day, Empty, money, Panel, type RunAction } from './ui';

export function Registrations({
  rows,
  run,
  busy,
  reload,
}: {
  rows: Registration[];
  run: RunAction;
  busy: boolean;
  reload: () => Promise<void>;
}) {
  const [selected, setSelected] = useState<number | null>(null);
  const [qr, setQr] = useState<{ id: number; svg: string; token: string } | null>(null);
  const [checkout, setCheckout] = useState<{ id: number; url: string } | null>(null);
  const detail = rows.find((r) => r.id === selected);
  return (
    <>
      <Panel title="Daftar pendaftaran">
        <div className="table-scroll">
          {!rows.length ? (
            <Empty title="Belum ada pendaftaran">
              Pilih event dan daftarkan atlet untuk memulai.
            </Empty>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Pendaftaran</th>
                  <th>Atlet</th>
                  <th>Total tagihan</th>
                  <th>Status</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.id}>
                    <td>
                      <strong>{r.eventName}</strong>
                      <small>
                        {r.picName} · {day(r.eventDate)}
                      </small>
                    </td>
                    <td>{new Set(r.entries.map((e) => e.athleteId)).size} atlet</td>
                    <td>{money(r.totalAmount)}</td>
                    <td>
                      <Badge value={r.invoiceStatus} />
                      {r.checkedIn && <small className="success">Sudah check-in</small>}
                    </td>
                    <td>
                      <button className="secondary compact" onClick={() => setSelected(r.id)}>
                        Lihat detail
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </Panel>
      {detail && (
        <Panel
          title="Rincian pendaftaran"
          action={
            <button className="text-button" onClick={() => setSelected(null)}>
              Tutup
            </button>
          }
        >
          <div className="detail-heading">
            <div>
              <h3>{detail.eventName}</h3>
              <p className="registration-code">{detail.registrationCode}</p>
            </div>
            <Badge value={detail.status} />
          </div>
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>Atlet</th>
                  <th>Kategori</th>
                  <th>Biaya</th>
                </tr>
              </thead>
              <tbody>
                {detail.entries.map((e) => (
                  <tr key={`${e.athleteId}-${e.categoryId}`}>
                    <td>{e.fullName}</td>
                    <td>{e.categoryName}</td>
                    <td>{money(e.fee)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <dl className="totals">
            <div>
              <dt>Subtotal</dt>
              <dd>{money(detail.subtotalAmount)}</dd>
            </div>
            <div>
              <dt>Diskon</dt>
              <dd>− {money(detail.discountAmount)}</dd>
            </div>
            <div className="grand-total">
              <dt>Total</dt>
              <dd>{money(detail.totalAmount)}</dd>
            </div>
          </dl>
          <div className="form-actions">
            {detail.invoiceStatus === 'UNPAID' && (
              <>
                <button
                  disabled={busy}
                  onClick={() =>
                    void run(async () => {
                      const out = await api<{ paymentUrl: string }>(
                        `/api/v1/registrations/${detail.id}/checkout`,
                        'POST',
                      );
                      setCheckout({ id: detail.id, url: out.paymentUrl });
                    })
                  }
                >
                  Bayar via Midtrans
                </button>
                <button
                  disabled={busy}
                  className="secondary"
                  onClick={() =>
                    void run(async () => {
                      await api(`/api/v1/registrations/${detail.id}/payment-status`, 'POST');
                      await reload();
                    }, 'Status pembayaran diperbarui.')
                  }
                >
                  Periksa pembayaran
                </button>
              </>
            )}
            {detail.invoiceStatus === 'PAID' && (
              <button
                disabled={busy}
                onClick={() =>
                  void run(async () => {
                    const out = await api<{ svg: string; token: string }>(
                      `/api/v1/registrations/${detail.id}/ticket`,
                    );
                    setQr({ id: detail.id, ...out });
                  })
                }
              >
                Tampilkan tiket QR
              </button>
            )}
          </div>
          {checkout?.id === detail.id && (
            <div className="notice">
              <p>
                Halaman pembayaran sudah siap. Setelah membayar, kembali dan periksa status
                pembayaran.
              </p>
              <button onClick={() => void run(() => openPayment(checkout.url))}>
                Buka pembayaran Midtrans ↗
              </button>
            </div>
          )}
          {qr?.id === detail.id && (
            <div className="ticket">
              <img
                src={`data:image/svg+xml;charset=utf-8,${encodeURIComponent(qr.svg)}`}
                alt="QR check-in event"
                width={240}
                height={240}
              />
              <div>
                <h3>Tiket check-in</h3>
                <p>Tunjukkan QR ini kepada panitia pada {day(detail.eventDate)}.</p>
                <button
                  className="secondary"
                  onClick={() =>
                    void run(() => navigator.clipboard.writeText(qr.token), 'Kode QR disalin.')
                  }
                >
                  Salin kode QR
                </button>
                <details>
                  <summary>Lihat kode QR</summary>
                  <code className="qr-token">{qr.token}</code>
                </details>
              </div>
            </div>
          )}
        </Panel>
      )}
    </>
  );
}
