import { useEffect, useState } from 'react';
import { api } from '@/shared/api/httpClient';
import { useToast } from '@/shared/ui/ToastProvider';
import { Field, Panel, type RunAction } from './ui';

interface Role {
  id: number;
  code: string;
  name: string;
  active: boolean;
}
interface Account {
  id: number;
  fullName: string;
  email: string;
  roleName: string;
  active: boolean;
}
type Permissions = {
  canView: boolean;
  canCreate: boolean;
  canEdit: boolean;
  canApprove: boolean;
  canDelete: boolean;
};
const emptyPermissions: Permissions = {
  canView: false,
  canCreate: false,
  canEdit: false,
  canApprove: false,
  canDelete: false,
};
export function AdminPage({
  run,
  busy,
  changed,
}: {
  run: RunAction;
  busy: boolean;
  changed: () => Promise<void>;
}) {
  const [roles, setRoles] = useState<Role[]>([]);
  const [users, setUsers] = useState<Account[]>([]);
  const [roleId, setRoleId] = useState('');
  const [pageKey, setPageKey] = useState('EVENT_MANAGEMENT');
  const [permissions, setPermissions] = useState<Permissions>(emptyPermissions);
  const [permissionsLoading, setPermissionsLoading] = useState(false);
  const [permissionError, setPermissionError] = useState('');
  const notify = useToast();
  const load = async () => {
    const [r, u] = await Promise.all([api<Role[]>('/api/roles'), api<Account[]>('/api/users')]);
    setRoles(r);
    setRoleId(
      (previous) =>
        previous || String(r.find((role) => role.active && role.code !== 'SUPER_ADMIN')?.id ?? ''),
    );
    setUsers(u);
  };
  useEffect(() => {
    void run(load);
  }, []); // Page mounts only after an administrator selects it.
  useEffect(() => {
    if (!roleId) return;
    const controller = new AbortController();
    setPermissionsLoading(true);
    setPermissionError('');
    api<(Permissions & { pageKey: string })[]>(
      `/api/roles/${roleId}/access`,
      'GET',
      undefined,
      controller.signal,
    )
      .then((rows) => {
        if (!controller.signal.aborted)
          setPermissions(rows.find((row) => row.pageKey === pageKey) ?? emptyPermissions);
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          const message = error instanceof Error ? error.message : 'Gagal memuat hak akses.';
          setPermissionError(message);
          notify(message);
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setPermissionsLoading(false);
      });
    return () => controller.abort();
  }, [roleId, pageKey, notify]);
  return (
    <>
      <Panel title="Akun pengguna">
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Nama</th>
                <th>Email</th>
                <th>Role</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td>{u.fullName}</td>
                  <td>{u.email}</td>
                  <td>{u.roleName}</td>
                  <td>{u.active ? 'Aktif' : 'Nonaktif'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Panel>
      <Panel title="Tambah akun panitia / Owner">
        <form
          onSubmit={(event) => {
            event.preventDefault();
            const form = event.currentTarget;
            const f = new FormData(form);
            void run(async () => {
              await api('/api/users', 'POST', {
                fullName: f.get('name'),
                email: f.get('email'),
                password: f.get('password'),
                roleId: Number(f.get('role')),
              });
              form.reset();
              await load();
              await changed();
            }, 'Akun berhasil dibuat.');
          }}
        >
          <div className="form-grid">
            <Field label="Nama lengkap">
              <input name="name" required maxLength={160} />
            </Field>
            <Field label="Email">
              <input name="email" required type="email" maxLength={254} />
            </Field>
            <Field label="Password awal">
              <input
                name="password"
                required
                type="password"
                minLength={12}
                maxLength={72}
                autoComplete="new-password"
              />
            </Field>
            <Field label="Role">
              <select name="role" required>
                {roles
                  .filter((r) => r.active && r.code !== 'SUPER_ADMIN')
                  .map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.name}
                    </option>
                  ))}
              </select>
            </Field>
          </div>
          <div className="form-actions">
            <button disabled={busy}>Simpan akun</button>
          </div>
        </form>
      </Panel>
      <Panel title="Hak akses role">
        <form
          onSubmit={(event) => {
            event.preventDefault();
            void run(async () => {
              await api(`/api/roles/${roleId}/access/${pageKey}`, 'PUT', permissions);
              await changed();
            }, 'Hak akses diperbarui.');
          }}
        >
          <div className="form-grid">
            <Field label="Role">
              <select
                name="role"
                required
                value={roleId}
                onChange={(event) => setRoleId(event.target.value)}
              >
                {roles
                  .filter((r) => r.active && r.code !== 'SUPER_ADMIN')
                  .map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.name}
                    </option>
                  ))}
              </select>
            </Field>
            <Field label="Fitur">
              <select
                name="page"
                value={pageKey}
                onChange={(event) => setPageKey(event.target.value)}
              >
                <option value="EVENT_MANAGEMENT">Event dan susunan acara</option>
                <option value="REGISTRATION_MANAGEMENT">Pendaftaran dan check-in</option>
              </select>
            </Field>
          </div>
          <fieldset>
            <legend>Hak akses yang diberikan</legend>
            {[
              ['canView', 'Lihat'],
              ['canCreate', 'Tambah'],
              ['canEdit', 'Ubah'],
              ['canApprove', 'Setujui'],
            ].map(([key, label]) => (
              <label className="permission-option" key={key}>
                <input
                  type="checkbox"
                  name={key}
                  disabled={permissionsLoading}
                  checked={permissions[key as keyof Permissions]}
                  onChange={(event) =>
                    setPermissions({ ...permissions, [key]: event.target.checked })
                  }
                />{' '}
                {label}
              </label>
            ))}
          </fieldset>
          <p className="muted">
            Akses event tetap mengikuti penugasan. Hak menyetujui juga memerlukan penugasan Owner
            atau Ketua Event.
          </p>
          <div className="form-actions">
            <button disabled={busy || permissionsLoading || !!permissionError}>
              Simpan hak akses
            </button>
          </div>
        </form>
      </Panel>
    </>
  );
}
