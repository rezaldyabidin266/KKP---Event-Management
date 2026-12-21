import { api } from '@/shared/api/httpClient';
import type { Staff } from './types';
import { Field, Panel, type RunAction } from './ui';

export function AssignmentForm({
  eventId,
  staff,
  busy,
  run,
}: {
  eventId: number;
  staff: Staff[];
  busy: boolean;
  run: RunAction;
}) {
  return (
    <Panel title="Penugasan panitia dan Owner">
      <p className="muted">
        Berikan penugasan event agar Owner dapat memeriksa susunan acara atau panitia dapat
        mengelola operasional.
      </p>
      <form
        onSubmit={(event) => {
          event.preventDefault();
          const f = new FormData(event.currentTarget);
          void run(async () => {
            await api(`/api/v1/events/${eventId}/assignments`, 'POST', {
              userId: Number(f.get('user')),
              roleCode: f.get('role'),
            });
          }, 'Penugasan event berhasil disimpan.');
        }}
      >
        <div className="form-grid">
          <Field label="Akun petugas">
            <select name="user" required>
              {staff.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.full_name}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Penugasan">
            <select name="role">
              <option value="OWNER">Owner</option>
              <option value="EVENT_CHAIR">Ketua Event</option>
              <option value="STAFF">Panitia</option>
            </select>
          </Field>
        </div>
        <div className="form-actions">
          <button disabled={busy}>Simpan penugasan</button>
        </div>
      </form>
    </Panel>
  );
}
