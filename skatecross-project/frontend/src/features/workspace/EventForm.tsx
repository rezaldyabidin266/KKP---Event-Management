import { useState } from 'react';
import { api } from '@/shared/api/httpClient';
import type { Competition, Staff } from './types';
import { Field, iso, Panel, type RunAction } from './ui';

export function EventForm({
  staff,
  userId,
  run,
  busy,
  created,
}: {
  staff: Staff[];
  userId: number;
  run: RunAction;
  busy: boolean;
  created: (event: Competition) => Promise<void>;
}) {
  const [rows, setRows] = useState([1]);
  return (
    <Panel title="Buat event">
      <form
        onSubmit={(event) => {
          event.preventDefault();
          const f = new FormData(event.currentTarget);
          void run(async () => {
            const result = await api<Competition>('/api/v1/events', 'POST', {
              name: f.get('name'),
              eventDate: f.get('eventDate'),
              picUserId: Number(f.get('picUserId')),
              registrationOpenAt: iso(f.get('open')),
              registrationCloseAt: iso(f.get('close')),
              categories: rows.map((id) => ({
                name: f.get(`name-${id}`),
                gender: f.get(`gender-${id}`),
                minAge: Number(f.get(`min-${id}`)),
                maxAge: Number(f.get(`max-${id}`)),
                fee: Number(f.get(`fee-${id}`)),
                quota: Number(f.get(`quota-${id}`)),
                cupSize: Number(f.get(`cup-${id}`)),
                preRaceWindowMinutes: Number(f.get(`pre-${id}`)),
                pjUserId: Number(f.get(`staff-${id}`)),
              })),
            });
            await created(result);
          }, 'Event berhasil dibuat. Periksa detailnya sebelum diterbitkan.');
        }}
      >
        <div className="form-grid">
          <Field label="Nama event">
            <input name="name" required maxLength={200} placeholder="Nama kompetisi" />
          </Field>
          <Field label="Tanggal pelaksanaan">
            <input name="eventDate" type="date" required />
          </Field>
          <Field label="Pendaftaran mulai">
            <input name="open" type="datetime-local" required />
          </Field>
          <Field label="Pendaftaran berakhir">
            <input name="close" type="datetime-local" required />
          </Field>
          <Field label="Penanggung jawab event">
            <select name="picUserId" defaultValue={userId}>
              {staff.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.full_name}
                </option>
              ))}
            </select>
          </Field>
        </div>
        <div className="section-label">Kategori lomba</div>
        {rows.map((id, i) => (
          <fieldset key={id}>
            <legend>Kategori {i + 1}</legend>
            <div className="form-grid three">
              <Field label="Nama kategori">
                <input name={`name-${id}`} required maxLength={160} />
              </Field>
              <Field label="Jenis kelamin">
                <select name={`gender-${id}`}>
                  <option>Putra</option>
                  <option>Putri</option>
                </select>
              </Field>
              <Field label="PJ kategori">
                <select name={`staff-${id}`} defaultValue={userId}>
                  {staff.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.full_name}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label="Usia minimal">
                <input type="number" name={`min-${id}`} required min={0} />
              </Field>
              <Field label="Usia maksimal">
                <input type="number" name={`max-${id}`} required min={0} />
              </Field>
              <Field label="Biaya pendaftaran (Rp)">
                <input type="number" name={`fee-${id}`} required min={0} step="0.01" />
              </Field>
              <Field label="Kuota">
                <input type="number" name={`quota-${id}`} required min={1} />
              </Field>
              <Field label="Ukuran Cup">
                <select name={`cup-${id}`}>
                  {[4, 8, 16, 32].map((n) => (
                    <option key={n}>{n}</option>
                  ))}
                </select>
              </Field>
              <Field label="Waktu pra-race (menit)">
                <input type="number" name={`pre-${id}`} required min={1} />
              </Field>
            </div>
            {rows.length > 1 && (
              <button
                type="button"
                className="text-button danger"
                onClick={() => setRows(rows.filter((n) => n !== id))}
              >
                Hapus kategori
              </button>
            )}
          </fieldset>
        ))}
        <div className="form-actions">
          <button
            type="button"
            className="secondary"
            onClick={() => setRows([...rows, Math.max(...rows) + 1])}
          >
            + Tambah kategori
          </button>
          <button disabled={busy || staff.length === 0}>Simpan event</button>
        </div>
      </form>
    </Panel>
  );
}
