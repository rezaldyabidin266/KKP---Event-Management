import { useState } from 'react';
import { api, saveToken } from '@/shared/api/httpClient';
import { Field, type RunAction } from './ui';

export function AuthPage({
  run,
  busy,
  signedIn,
  back,
}: {
  run: RunAction;
  busy: boolean;
  signedIn: () => Promise<void>;
  back: () => void;
}) {
  const [signup, setSignup] = useState(false);
  return (
    <div className="auth-page">
      <div className="auth-story">
        <span className="eyebrow">SKATE CROSS · EVENT MANAGEMENT</span>
        <h1>
          Satu tempat.
          <br />
          Seluruh kompetisi.
        </h1>
        <p>
          Dari pendaftaran atlet sampai check-in hari pertandingan. Kelola event dengan lebih
          teratur.
        </p>
        <div className="track-art" aria-hidden="true">
          <i />
          <i />
          <i />
          <b>
            START
            <br />
            YOUR
            <br />
            RACE.
          </b>
        </div>
      </div>
      <section className="auth-card">
        <button className="text-button" onClick={back}>
          ← Kembali ke event
        </button>
        <h2>{signup ? 'Daftar sebagai peserta / PIC' : 'Selamat datang kembali'}</h2>
        <p className="muted">
          {signup
            ? 'Buat akun untuk mendaftarkan atlet ke kompetisi.'
            : 'Masuk untuk melanjutkan aktivitas event.'}
        </p>
        <form
          onSubmit={(event) => {
            event.preventDefault();
            const f = new FormData(event.currentTarget);
            void run(async () => {
              const email = f.get('email');
              const password = f.get('password');
              if (signup)
                await api('/api/auth/signup', 'POST', { fullName: f.get('name'), email, password });
              const out = await api<{ accessToken: string }>('/api/auth/login', 'POST', {
                email,
                password,
              });
              saveToken(out.accessToken);
              await signedIn();
            });
          }}
        >
          {signup && (
            <Field label="Nama lengkap">
              <input name="name" autoComplete="name" required maxLength={160} />
            </Field>
          )}
          <Field label="Email">
            <input name="email" type="email" autoComplete="email" required maxLength={254} />
          </Field>
          <Field label="Password" hint={signup ? 'Minimal 12 karakter.' : undefined}>
            <input
              name="password"
              type="password"
              autoComplete={signup ? 'new-password' : 'current-password'}
              minLength={signup ? 12 : undefined}
              maxLength={72}
              required
            />
          </Field>
          <button disabled={busy}>{busy ? 'Memproses…' : signup ? 'Buat akun' : 'Masuk'}</button>
        </form>
        <p className="auth-switch">
          {signup ? 'Sudah punya akun?' : 'Belum punya akun?'}{' '}
          <button className="text-button" onClick={() => setSignup(!signup)}>
            {signup ? 'Masuk' : 'Daftar peserta'}
          </button>
        </p>
      </section>
    </div>
  );
}
