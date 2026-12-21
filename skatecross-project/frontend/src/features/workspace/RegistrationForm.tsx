import { useState } from 'react';
import { api } from '@/shared/api/httpClient';
import type { Competition, Registration, User, Entry } from './types';
import { Field, money, Panel, type RunAction } from './ui';

export function RegistrationForm({
  competition,
  user,
  run,
  busy,
  created,
  existingEntries,
}: {
  competition: Competition;
  user: User;
  run: RunAction;
  busy: boolean;
  created: (r: Registration) => Promise<void>;
  existingEntries: Entry[];
}) {
  const [athletes, setAthletes] = useState<
    { key: number; categories: number[]; existing?: Entry }[]
  >([{ key: 1, categories: [] }]);
  const known = [...new Map(existingEntries.map((entry) => [entry.athleteId, entry])).values()];
  const subtotal = athletes.reduce(
    (sum, a) =>
      sum +
      competition.categories
        .filter((c) => a.categories.includes(c.id))
        .reduce((n, c) => n + c.fee, 0),
    0,
  );
  return (
    <Panel title="Pendaftaran atlet">
      <form
        onSubmit={(event) => {
          event.preventDefault();
          const f = new FormData(event.currentTarget);
          void run(async () => {
            const result = await api<Registration>('/api/v1/registrations', 'POST', {
              eventId: competition.id,
              picName: f.get('picName'),
              email: f.get('email'),
              phone: f.get('phone'),
              clubName: f.get('clubName'),
              discountCode: f.get('discountCode'),
              athletes: athletes.map((a) => ({
                id: a.existing?.athleteId,
                fullName: f.get(`name-${a.key}`),
                birthDate: f.get(`birth-${a.key}`),
                gender: f.get(`gender-${a.key}`),
                categoryIds: a.categories,
              })),
            });
            await created(result);
          }, 'Pendaftaran berhasil. Rincian tagihan sudah tersedia.');
        }}
      >
        <div className="form-grid">
          <Field label="Nama peserta / PIC">
            <input name="picName" defaultValue={user.fullName} required maxLength={160} />
          </Field>
          <Field label="Nomor telepon">
            <input name="phone" required type="tel" maxLength={32} />
          </Field>
          <Field label="Email">
            <input name="email" type="email" defaultValue={user.email} />
          </Field>
          <Field label="Klub (opsional)">
            <input name="clubName" maxLength={160} />
          </Field>
        </div>
        {athletes.map((a, i) => (
          <fieldset key={a.key}>
            <legend>Atlet {i + 1}</legend>
            {!!known.length && (
              <Field label="Data atlet">
                <select
                  value={a.existing?.athleteId ?? ''}
                  onChange={(event) =>
                    setAthletes(
                      athletes.map((row) =>
                        row.key === a.key
                          ? {
                              ...row,
                              existing: known.find(
                                (entry) => entry.athleteId === Number(event.target.value),
                              ),
                            }
                          : row,
                      ),
                    )
                  }
                >
                  <option value="">Atlet baru</option>
                  {known.map((entry) => (
                    <option key={entry.athleteId} value={entry.athleteId}>
                      {entry.fullName} · {entry.birthDate}
                    </option>
                  ))}
                </select>
              </Field>
            )}
            <div className="form-grid three" key={a.existing?.athleteId ?? 'new'}>
              <Field label="Nama lengkap atlet">
                <input
                  name={`name-${a.key}`}
                  required
                  maxLength={160}
                  defaultValue={a.existing?.fullName}
                  readOnly={!!a.existing}
                />
              </Field>
              <Field label="Tanggal lahir">
                <input
                  name={`birth-${a.key}`}
                  type="date"
                  required
                  defaultValue={a.existing?.birthDate}
                  readOnly={!!a.existing}
                  max={new Date().toISOString().slice(0, 10)}
                />
              </Field>
              <Field label="Jenis kelamin">
                <select name={`gender-${a.key}`} defaultValue={a.existing?.gender}>
                  <option value="MALE">Putra</option>
                  <option value="FEMALE">Putri</option>
                </select>
              </Field>
            </div>
            <div className="field">
              <span>Pilih kategori</span>
              <div className="category-options">
                {competition.categories.map((c) => (
                  <label
                    key={c.id}
                    className={`category-option ${a.categories.includes(c.id) ? 'selected' : ''}`}
                  >
                    <input
                      type="checkbox"
                      checked={a.categories.includes(c.id)}
                      onChange={(event) =>
                        setAthletes(
                          athletes.map((row) =>
                            row.key === a.key
                              ? {
                                  ...row,
                                  categories: event.target.checked
                                    ? [...row.categories, c.id]
                                    : row.categories.filter((id) => id !== c.id),
                                }
                              : row,
                          ),
                        )
                      }
                    />
                    <span>
                      <strong>{c.name}</strong>
                      <small>
                        {c.minAge}–{c.maxAge} tahun ·{' '}
                        {c.gender === 'MALE'
                          ? 'Putra'
                          : c.gender === 'FEMALE'
                            ? 'Putri'
                            : 'Campuran'}
                      </small>
                    </span>
                    <b>{money(c.fee)}</b>
                  </label>
                ))}
              </div>
            </div>
            {athletes.length > 1 && (
              <button
                type="button"
                className="text-button danger"
                onClick={() => setAthletes(athletes.filter((row) => row.key !== a.key))}
              >
                Hapus atlet
              </button>
            )}
          </fieldset>
        ))}
        <button
          type="button"
          className="secondary"
          onClick={() =>
            setAthletes([
              ...athletes,
              { key: Math.max(...athletes.map((a) => a.key)) + 1, categories: [] },
            ])
          }
        >
          + Tambah atlet
        </button>
        <div className="registration-summary">
          <Field label="Kode diskon (opsional)">
            <input name="discountCode" maxLength={40} placeholder="Masukkan kode" />
          </Field>
          <div>
            <small>Subtotal sebelum diskon</small>
            <strong>{money(subtotal)}</strong>
          </div>
        </div>
        <p className="muted">
          Usia dihitung pada tanggal pelaksanaan event. Kesesuaian kategori, kuota, dan diskon
          diperiksa saat pendaftaran disimpan.
        </p>
        <div className="form-actions">
          <button disabled={busy || athletes.some((a) => !a.categories.length)}>
            Daftarkan atlet
          </button>
        </div>
      </form>
    </Panel>
  );
}
