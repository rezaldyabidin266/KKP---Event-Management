import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { prepareRustPath } from './tauri-env.mjs';
import { loadPublicProjectEnv } from './project-env.mjs';
loadPublicProjectEnv();
prepareRustPath();
const raw = process.env.VITE_API_BASE_URL;
if (!raw) throw new Error('Isi VITE_API_BASE_URL di .env utama dengan URL API server.');
const api = new URL(raw);
if (
  api.protocol !== 'https:' &&
  !(api.protocol === 'http:' && ['localhost', '127.0.0.1'].includes(api.hostname))
)
  throw new Error('API desktop harus HTTPS; HTTP hanya diperbolehkan untuk localhost.');
const config = JSON.parse(readFileSync('src-tauri/tauri.conf.json', 'utf8'));
const csp = config.app.security.csp.replace(
  "connect-src 'self'",
  `connect-src ${api.origin} 'self'`,
);
execFileSync(
  process.execPath,
  [
    'node_modules/@tauri-apps/cli/tauri.js',
    'build',
    '--config',
    JSON.stringify({ app: { security: { csp } } }),
  ],
  { stdio: 'inherit', env: process.env },
);
