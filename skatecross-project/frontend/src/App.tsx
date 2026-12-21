import { useCallback, useEffect, useState } from 'react';
import { api, saveToken, token } from '@/shared/api/httpClient';
import { useToast } from '@/shared/ui/ToastProvider';
import { AuthPage } from '@/features/workspace/AuthPage';
import { AdminPage } from '@/features/workspace/AdminPage';
import { AssignmentForm } from '@/features/workspace/AssignmentForm';
import { EventForm } from '@/features/workspace/EventForm';
import { RegistrationForm } from '@/features/workspace/RegistrationForm';
import { Registrations } from '@/features/workspace/Registrations';
import { CheckInPage, DiscountPage, RundownPage } from '@/features/workspace/Operations';
import type { Competition, Registration, Workspace } from '@/features/workspace/types';
import { Badge, day, Empty, money, Panel } from '@/features/workspace/ui';

type Page =
  | 'overview'
  | 'events'
  | 'new-event'
  | 'register'
  | 'registrations'
  | 'rundown'
  | 'discounts'
  | 'checkin'
  | 'login'
  | 'admin';
const titles: Record<Page, string> = {
  overview: 'Ringkasan',
  events: 'Event kompetisi',
  'new-event': 'Buat event',
  register: 'Daftarkan atlet',
  registrations: 'Pendaftaran',
  rundown: 'Susunan acara',
  discounts: 'Diskon',
  checkin: 'Check-in',
  login: 'Masuk',
  admin: 'Pengguna dan akses',
};

export default function App() {
  const [workspace, setWorkspace] = useState<Workspace | null>(null);
  const [events, setEvents] = useState<Competition[]>([]);
  const [registrations, setRegistrations] = useState<Registration[]>([]);
  const [eventId, setEventId] = useState<number | null>(null);
  const [page, setPage] = useState<Page>('overview');
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const notify = useToast();
  const staff =
    !!workspace &&
    (workspace.user.roleCode === 'SUPER_ADMIN' ||
      workspace.permissions.some((p) => p.page_key === 'EVENT_MANAGEMENT' && p.can_view));
  const competition = events.find((e) => e.id === eventId);
  const reload = useCallback(async () => {
    let next: Workspace | null = null;
    if (token()) next = await api<Workspace>('/api/v1/workspace');
    setWorkspace(next);
    const list = await api<Competition[]>(
      next &&
        (next.user.roleCode === 'SUPER_ADMIN' ||
          next.permissions.some((p) => p.page_key === 'EVENT_MANAGEMENT' && p.can_view))
        ? '/api/v1/events'
        : '/api/catalog/events',
    );
    setEvents(list);
    setEventId((previous) =>
      list.some((e) => e.id === previous) ? previous : (list[0]?.id ?? null),
    );
    setRegistrations(next ? await api<Registration[]>('/api/v1/registrations') : []);
  }, []);
  const run = async (task: () => Promise<void>, success?: string) => {
    if (busy) return;
    setBusy(true);
    try {
      await task();
      if (success) notify(success, 'success');
    } catch (e) {
      notify(e instanceof Error ? e.message : 'Permintaan belum berhasil. Silakan coba lagi.');
    } finally {
      setBusy(false);
    }
  };
  useEffect(() => {
    void reload()
      .catch((e) =>
        notify(e instanceof Error ? e.message : 'Gagal memuat data. Silakan coba lagi.'),
      )
      .finally(() => setLoading(false));
    const expire = () => {
      setWorkspace(null);
      setRegistrations([]);
      setPage('login');
      notify('Sesi berakhir. Silakan masuk kembali.');
    };
    window.addEventListener('session-expired', expire);
    return () => window.removeEventListener('session-expired', expire);
  }, [reload, notify]);
  const go = (next: Page) => {
    setPage(next);
  };
  const nav: { id: Page; icon: string; label: string }[] = [
    { id: 'overview', icon: '◫', label: 'Ringkasan' },
    { id: 'events', icon: '▦', label: 'Event kompetisi' },
    ...(workspace ? [{ id: 'registrations' as Page, icon: '▤', label: 'Pendaftaran saya' }] : []),
    ...(staff
      ? [
          { id: 'rundown' as Page, icon: '≡', label: 'Susunan acara' },
          { id: 'discounts' as Page, icon: '◇', label: 'Diskon' },
          { id: 'checkin' as Page, icon: '⌗', label: 'Check-in' },
        ]
      : []),
  ];
  if (workspace?.user.roleCode === 'SUPER_ADMIN')
    nav.push({ id: 'admin', icon: '⚙', label: 'Pengguna dan akses' });
  return (
    <div className={page === 'login' ? 'login-shell' : 'workspace-shell'}>
      {page !== 'login' && (
        <aside className="sidebar">
          <a
            className="brand"
            href="#"
            onClick={(e) => {
              e.preventDefault();
              go('overview');
            }}
          >
            <span className="brand-mark">
              S<span>↗</span>
            </span>
            <span>
              SKATE<span>CROSS</span>
            </span>
          </a>
          <span className="sidebar-label">RUANG KOMPETISI</span>
          <nav aria-label="Menu utama">
            {nav.map((item) => (
              <button
                key={item.id}
                className={page === item.id ? 'active' : ''}
                onClick={() => go(item.id)}
              >
                <span aria-hidden="true">{item.icon}</span>
                {item.label}
                {page === item.id && <i />}
              </button>
            ))}
          </nav>
          <div className="sidebar-bottom">
            <div className="connection-dot" />
            Manajemen event
            <br />
            <small>Pendaftaran · Kompetisi · Check-in</small>
          </div>
        </aside>
      )}
      <div className="workspace-body">
        {page !== 'login' && (
          <header className="topbar">
            <div className="breadcrumb">
              Workspace <span>/</span> <strong>{titles[page]}</strong>
            </div>
            <div className="account">
              {workspace ? (
                <>
                  <span className="avatar">{workspace.user.fullName.slice(0, 1)}</span>
                  <div>
                    <strong>{workspace.user.fullName}</strong>
                    <small>
                      {workspace.user.roleCode === 'SUPER_ADMIN'
                        ? 'Administrator'
                        : staff
                          ? 'Pengelola event'
                          : 'Peserta / PIC'}
                    </small>
                  </div>
                  <button
                    className="text-button"
                    onClick={() => {
                      saveToken(null);
                      setWorkspace(null);
                      go('overview');
                      void reload();
                    }}
                  >
                    Keluar
                  </button>
                </>
              ) : (
                <button className="secondary compact" onClick={() => go('login')}>
                  Masuk / Daftar
                </button>
              )}
            </div>
          </header>
        )}
        <main className={page === 'login' ? '' : 'workspace-main'}>
          {page === 'login' ? (
            <AuthPage
              run={run}
              busy={busy}
              back={() => go('events')}
              signedIn={async () => {
                await reload();
                go('overview');
              }}
            />
          ) : (
            <>
              <div className="page-heading">
                <div>
                  <p className="eyebrow">MANAJEMEN EVENT SKATE CROSS</p>
                  <h1>
                    {page === 'overview'
                      ? workspace
                        ? `Halo, ${workspace.user.fullName.split(' ')[0]}.`
                        : 'Siap untuk kompetisi berikutnya?'
                      : titles[page]}
                  </h1>
                  <p className="muted">
                    {page === 'overview'
                      ? 'Pantau event dan siapkan langkah berikutnya dari satu tempat.'
                      : 'Kelola kebutuhan kompetisi dengan informasi yang tersusun.'}
                  </p>
                </div>
                {staff && (page === 'overview' || page === 'events') && (
                  <button onClick={() => go('new-event')}>+ Buat event</button>
                )}
              </div>
              {loading ? (
                <div role="status" className="panel loading">
                  Memuat ruang kompetisi…
                </div>
              ) : (
                <>
                  {page === 'overview' && (
                    <>
                      <section className="stats-grid">
                        <div className="stat-card">
                          <span>Event tersedia</span>
                          <strong>{events.length}</strong>
                          <small>Dalam ruang kompetisi Anda</small>
                        </div>
                        <div className="stat-card">
                          <span>Pendaftaran saya</span>
                          <strong>{registrations.length}</strong>
                          <small>Seluruh event yang diikuti</small>
                        </div>
                        <div className="stat-card">
                          <span>Pendaftaran lunas</span>
                          <strong>
                            {registrations.filter((r) => r.invoiceStatus === 'PAID').length}
                          </strong>
                          <small>Tiket QR sudah dapat dibuka</small>
                        </div>
                        <div className="stat-card accent">
                          <span>Check-in tercatat</span>
                          <strong>{registrations.filter((r) => r.checkedIn).length}</strong>
                          <small>Kehadiran pada hari event</small>
                        </div>
                      </section>
                      <div className="section-heading">
                        <h2>Event kompetisi</h2>
                        <button className="text-button" onClick={() => go('events')}>
                          Lihat semua →
                        </button>
                      </div>
                    </>
                  )}
                  {(page === 'overview' || page === 'events') && (
                    <div className="event-grid">
                      {!events.length ? (
                        <div className="panel">
                          <Empty title="Belum ada event tersedia">
                            {staff
                              ? 'Buat event pertama beserta kategori lombanya.'
                              : 'Event akan tampil setelah diterbitkan oleh panitia.'}
                          </Empty>
                        </div>
                      ) : (
                        events.slice(0, page === 'overview' ? 3 : undefined).map((e, index) => (
                          <article className="event-card" key={e.id}>
                            <div className={`event-art art-${index % 3}`}>
                              <span>SKATE CROSS</span>
                              <b>
                                {new Date(e.eventDate + 'T12:00:00').getDate()}
                                <small>
                                  {new Date(e.eventDate + 'T12:00:00')
                                    .toLocaleDateString('id-ID', { month: 'short' })
                                    .toUpperCase()}
                                </small>
                              </b>
                              <i aria-hidden="true" />
                            </div>
                            <div className="event-card-body">
                              <Badge value={e.status} />
                              <h3>{e.name}</h3>
                              <p>
                                {day(e.eventDate)} · {e.categories.length} kategori
                              </p>
                              <div className="event-card-bottom">
                                <span>
                                  {e.categories.length
                                    ? `Mulai ${money(Math.min(...e.categories.map((c) => c.fee)))}`
                                    : 'Kategori belum tersedia'}
                                </span>
                                <button
                                  className="text-button"
                                  onClick={() => {
                                    setEventId(e.id);
                                    go('register');
                                  }}
                                >
                                  Lihat detail →
                                </button>
                              </div>
                            </div>
                          </article>
                        ))
                      )}
                    </div>
                  )}
                  {page === 'new-event' && workspace && (
                    <EventForm
                      staff={workspace.staff}
                      userId={workspace.user.id}
                      run={run}
                      busy={busy}
                      created={async (e) => {
                        await reload();
                        setEventId(e.id);
                        setPage('register');
                      }}
                    />
                  )}
                  {['register', 'rundown', 'discounts', 'checkin'].includes(page) && (
                    <div className="event-selector">
                      <label htmlFor="selected-event">Event aktif</label>
                      <select
                        id="selected-event"
                        value={eventId ?? ''}
                        onChange={(e) => setEventId(Number(e.target.value))}
                      >
                        {!events.length && <option value="">Belum ada event</option>}
                        {events.map((e) => (
                          <option key={e.id} value={e.id}>
                            {e.name} · {day(e.eventDate)}
                          </option>
                        ))}
                      </select>
                      {competition && <Badge value={competition.status} />}
                    </div>
                  )}
                  {page === 'register' && competition && (
                    <>
                      <Panel title={competition.name} action={<Badge value={competition.status} />}>
                        <p className="muted">
                          {day(competition.eventDate)} · Pendaftaran sampai{' '}
                          {new Date(competition.registrationCloseAt).toLocaleString('id-ID')}
                        </p>
                        <div className="table-scroll">
                          <table>
                            <thead>
                              <tr>
                                <th>Kategori</th>
                                <th>Usia</th>
                                <th>Biaya</th>
                                <th>Kuota</th>
                              </tr>
                            </thead>
                            <tbody>
                              {competition.categories.map((c) => (
                                <tr key={c.id}>
                                  <td>{c.name}</td>
                                  <td>
                                    {c.minAge}–{c.maxAge} tahun
                                  </td>
                                  <td>{money(c.fee)}</td>
                                  <td>{c.quota} atlet</td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                        {staff && competition.status === 'DRAFT' && (
                          <div className="form-actions">
                            <button
                              disabled={busy}
                              onClick={() =>
                                void run(async () => {
                                  await api(`/api/v1/events/${competition.id}/status`, 'PATCH', {
                                    status: 'PUBLISHED',
                                  });
                                  await reload();
                                }, 'Event diterbitkan.')
                              }
                            >
                              Terbitkan event
                            </button>
                          </div>
                        )}
                      </Panel>
                      {workspace && ['SUPER_ADMIN', 'OWNER'].includes(workspace.user.roleCode) && (
                        <AssignmentForm
                          eventId={competition.id}
                          staff={workspace.staff}
                          busy={busy}
                          run={run}
                        />
                      )}
                      {competition.status === 'PUBLISHED' &&
                        (workspace ? (
                          <RegistrationForm
                            existingEntries={registrations.flatMap((r) => r.entries)}
                            key={competition.id}
                            competition={competition}
                            user={workspace.user}
                            run={run}
                            busy={busy}
                            created={async () => {
                              await reload();
                              setPage('registrations');
                            }}
                          />
                        ) : (
                          <div className="notice">
                            <p>Masuk atau buat akun peserta untuk mendaftarkan atlet.</p>
                            <button onClick={() => go('login')}>Masuk / Daftar peserta</button>
                          </div>
                        ))}
                    </>
                  )}
                  {page === 'admin' && workspace?.user.roleCode === 'SUPER_ADMIN' && (
                    <AdminPage run={run} busy={busy} changed={reload} />
                  )}
                  {page === 'registrations' && (
                    <Registrations rows={registrations} run={run} busy={busy} reload={reload} />
                  )}
                  {page === 'rundown' && competition && workspace && (
                    <RundownPage
                      key={competition.id}
                      competition={competition}
                      staff={workspace.staff}
                      run={run}
                      busy={busy}
                      approve={
                        workspace.user.roleCode === 'SUPER_ADMIN' ||
                        workspace.permissions.some(
                          (p) => p.page_key === 'EVENT_MANAGEMENT' && p.can_approve,
                        )
                      }
                    />
                  )}
                  {page === 'discounts' && competition && (
                    <DiscountPage
                      key={competition.id}
                      competition={competition}
                      run={run}
                      busy={busy}
                    />
                  )}
                  {page === 'checkin' && competition && (
                    <CheckInPage
                      key={competition.id}
                      competition={competition}
                      run={run}
                      busy={busy}
                      completed={reload}
                    />
                  )}
                  {['register', 'rundown', 'discounts', 'checkin'].includes(page) &&
                    !competition && (
                      <Panel title="Pilih event">
                        <Empty title="Event belum tersedia">
                          {staff
                            ? 'Buat event terlebih dahulu.'
                            : 'Tunggu panitia menerbitkan event.'}
                        </Empty>
                      </Panel>
                    )}
                </>
              )}
            </>
          )}
        </main>
      </div>
    </div>
  );
}
