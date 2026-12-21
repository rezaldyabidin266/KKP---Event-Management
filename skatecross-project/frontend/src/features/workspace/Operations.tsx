import { useEffect, useState } from 'react';
import { api } from '@/shared/api/httpClient';
import type { Competition, Discount, Rundown, Staff } from './types';
import { Badge, Empty, Field, iso, money, Panel, stamp, type RunAction } from './ui';

export function RundownPage({
  competition,
  staff,
  run,
  busy,
  approve,
}: {
  competition: Competition;
  staff: Staff[];
  run: RunAction;
  busy: boolean;
  approve: boolean;
}) {
  const [rundown, setRundown] = useState<Rundown | null>(null);
  useEffect(() => {
    setRundown(null);
  }, [competition.id]);
  const load = async () =>
    setRundown(await api<Rundown>(`/api/v1/events/${competition.id}/rundown`, 'POST'));
  const editable = rundown && ['DRAFT', 'REJECTED'].includes(rundown.status);
  return (
    <>
      <Panel title="Susunan acara" action={rundown && <Badge value={rundown.status} />}>
        {!rundown ? (
          <Empty title="Susun agenda pelaksanaan">
            <button disabled={busy} onClick={() => void run(load)}>
              Buka susunan acara
            </button>
          </Empty>
        ) : (
          <>
            <p className="muted">
              Revisi {rundown.revisionNumber} · {rundown.items.length} agenda
            </p>
            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>No.</th>
                    <th>Agenda</th>
                    <th>Waktu</th>
                    <th>Area</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {rundown.items.map((item) => (
                    <tr key={item.id}>
                      <td>{item.sequenceNo}</td>
                      <td>
                        <strong>{item.title}</strong>
                        <small>{item.phase}</small>
                      </td>
                      <td>
                        {stamp(item.startsAt)}
                        <small>s.d. {stamp(item.endsAt)}</small>
                      </td>
                      <td>{item.area}</td>
                      <td>
                        {editable && (
                          <button
                            disabled={busy}
                            className="text-button danger"
                            onClick={() =>
                              void run(async () => {
                                await api(
                                  `/api/v1/rundowns/${rundown.id}/items/${item.id}`,
                                  'DELETE',
                                );
                                await load();
                              }, 'Agenda dihapus.')
                            }
                          >
                            Hapus
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {!rundown.items.length && <p className="muted">Belum ada agenda.</p>}
            {editable && (
              <div className="form-actions">
                <button
                  disabled={busy || !rundown.items.length}
                  onClick={() =>
                    void run(async () => {
                      setRundown(
                        await api<Rundown>(`/api/v1/rundowns/${rundown.id}/submit`, 'POST', {}),
                      );
                    }, 'Susunan acara diajukan untuk persetujuan.')
                  }
                >
                  Ajukan persetujuan
                </button>
              </div>
            )}
            {approve && rundown.status === 'SUBMITTED' && (
              <form
                className="review-form"
                onSubmit={(event) => {
                  event.preventDefault();
                  const f = new FormData(event.currentTarget);
                  void run(
                    async () =>
                      setRundown(
                        await api<Rundown>(`/api/v1/rundowns/${rundown.id}/reviews`, 'POST', {
                          decision: f.get('decision'),
                          notes: f.get('notes'),
                        }),
                      ),
                    'Keputusan berhasil disimpan.',
                  );
                }}
              >
                <Field label="Keputusan">
                  <select name="decision">
                    <option value="APPROVED">Setujui</option>
                    <option value="REJECTED">Kembalikan untuk revisi</option>
                  </select>
                </Field>
                <Field label="Catatan pemeriksaan">
                  <textarea name="notes" rows={3} />
                </Field>
                <button disabled={busy}>Simpan keputusan</button>
              </form>
            )}
            {rundown.reviews.map((review) => (
              <div key={review.id} className="notice">
                <Badge value={review.decision} />
                <p>{review.notes || 'Tanpa catatan.'}</p>
              </div>
            ))}
          </>
        )}
      </Panel>
      {editable && (
        <Panel title="Tambah agenda">
          <form
            onSubmit={(event) => {
              event.preventDefault();
              const form = event.currentTarget;
              const f = new FormData(form);
              void run(async () => {
                await api(`/api/v1/rundowns/${rundown.id}/items`, 'POST', {
                  title: f.get('title'),
                  sequenceNo: Number(f.get('sequence')),
                  phase: f.get('phase'),
                  startsAt: iso(f.get('start')),
                  endsAt: iso(f.get('end')),
                  area: f.get('area'),
                  assignedStaffId: Number(f.get('staff')),
                  categoryId: f.get('category') ? Number(f.get('category')) : null,
                });
                form.reset();
                await load();
              }, 'Agenda ditambahkan.');
            }}
          >
            <div className="form-grid">
              <Field label="Judul agenda">
                <input name="title" required maxLength={180} />
              </Field>
              <Field label="Nomor urut">
                <input
                  name="sequence"
                  required
                  type="number"
                  min={1}
                  defaultValue={rundown.items.length + 1}
                />
              </Field>
              <Field label="Tahap">
                <select name="phase">
                  {['GENERAL', 'OPENING', 'ELIMINATION', 'CUP', 'CLOSING'].map((p) => (
                    <option key={p}>{p}</option>
                  ))}
                </select>
              </Field>
              <Field label="Kategori (opsional)">
                <select name="category">
                  <option value="">Agenda umum</option>
                  {competition.categories.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label="Waktu mulai">
                <input name="start" type="datetime-local" required />
              </Field>
              <Field label="Waktu selesai">
                <input name="end" type="datetime-local" required />
              </Field>
              <Field label="Area">
                <input name="area" required maxLength={160} />
              </Field>
              <Field label="Petugas">
                <select name="staff">
                  {staff.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.full_name}
                    </option>
                  ))}
                </select>
              </Field>
            </div>
            <div className="form-actions">
              <button disabled={busy}>Tambah agenda</button>
            </div>
          </form>
        </Panel>
      )}
    </>
  );
}

export function DiscountPage({
  competition,
  run,
  busy,
}: {
  competition: Competition;
  run: RunAction;
  busy: boolean;
}) {
  const [rows, setRows] = useState<Discount[]>([]);
  const load = async () =>
    setRows(await api<Discount[]>(`/api/v1/events/${competition.id}/discounts`));
  useEffect(() => {
    let active = true;
    setRows([]);
    api<Discount[]>(`/api/v1/events/${competition.id}/discounts`)
      .then((r) => {
        if (active) setRows(r);
      })
      .catch(() => undefined);
    return () => {
      active = false;
    };
  }, [competition.id]);
  return (
    <>
      <Panel title="Diskon event">
        {!rows.length ? (
          <Empty title="Belum ada diskon">
            Tambahkan diskon sesuai ketentuan event yang sudah disepakati.
          </Empty>
        ) : (
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>Kode</th>
                  <th>Nama</th>
                  <th>Potongan</th>
                  <th>Periode</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((d) => (
                  <tr key={d.id}>
                    <td>
                      <strong>{d.code}</strong>
                    </td>
                    <td>{d.name}</td>
                    <td>{d.discount_type === 'PERCENT' ? `${d.value}%` : money(d.value)}</td>
                    <td>
                      {stamp(d.starts_at)}
                      <small>s.d. {stamp(d.ends_at)}</small>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Panel>
      <Panel title="Tambah diskon">
        <form
          onSubmit={(event) => {
            event.preventDefault();
            const form = event.currentTarget;
            const f = new FormData(form);
            void run(async () => {
              await api(`/api/v1/events/${competition.id}/discounts`, 'POST', {
                code: f.get('code'),
                name: f.get('name'),
                discountType: f.get('type'),
                value: Number(f.get('value')),
                startsAt: iso(f.get('start')),
                endsAt: iso(f.get('end')),
              });
              form.reset();
              await load();
            }, 'Diskon berhasil disimpan.');
          }}
        >
          <div className="form-grid">
            <Field label="Kode diskon">
              <input name="code" required pattern="[A-Za-z0-9_-]{1,40}" maxLength={40} />
            </Field>
            <Field label="Nama diskon">
              <input name="name" required maxLength={160} />
            </Field>
            <Field label="Jenis potongan">
              <select name="type">
                <option value="FIXED">Nominal rupiah</option>
                <option value="PERCENT">Persentase</option>
              </select>
            </Field>
            <Field label="Nilai potongan">
              <input name="value" type="number" min="0.01" step="0.01" required />
            </Field>
            <Field label="Berlaku mulai">
              <input name="start" type="datetime-local" required />
            </Field>
            <Field label="Berlaku hingga">
              <input name="end" type="datetime-local" required />
            </Field>
          </div>
          <div className="form-actions">
            <button disabled={busy}>Simpan diskon</button>
          </div>
        </form>
      </Panel>
    </>
  );
}

export function CheckInPage({
  competition,
  run,
  busy,
  completed,
}: {
  competition: Competition;
  run: RunAction;
  busy: boolean;
  completed: () => Promise<void>;
}) {
  const [method, setMethod] = useState('QR');
  return (
    <Panel title="Check-in hari event">
      <p className="muted">
        QR dapat dibaca menggunakan scanner yang berfungsi sebagai keyboard. Check-in berlaku pada
        tanggal pelaksanaan dan hanya untuk pendaftaran lunas.
      </p>
      <form
        onSubmit={(event) => {
          event.preventDefault();
          const form = event.currentTarget;
          const f = new FormData(form);
          void run(async () => {
            await api(`/api/v1/events/${competition.id}/check-ins`, 'POST', {
              method,
              reference: f.get('reference'),
              notes: f.get('notes'),
            });
            form.reset();
            await completed();
          }, 'Check-in berhasil dicatat.');
        }}
      >
        <div className="form-grid">
          <Field label="Metode verifikasi">
            <select value={method} onChange={(e) => setMethod(e.target.value)}>
              <option value="QR">QR tiket</option>
              <option value="MANUAL">Kode pendaftaran</option>
            </select>
          </Field>
          <Field label={method === 'QR' ? 'Hasil scan QR' : 'Kode pendaftaran'}>
            <input
              key={method}
              name="reference"
              autoComplete="off"
              required
              placeholder={method === 'QR' ? 'Scan atau tempel kode QR' : 'REG-…'}
            />
          </Field>
        </div>
        {method === 'MANUAL' && (
          <Field label="Catatan verifikasi manual">
            <textarea name="notes" required rows={3} maxLength={1000} />
          </Field>
        )}
        <div className="form-actions">
          <button disabled={busy}>Verifikasi dan check-in</button>
        </div>
      </form>
    </Panel>
  );
}
