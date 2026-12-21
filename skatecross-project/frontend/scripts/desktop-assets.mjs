import { execFileSync } from 'node:child_process';
import { loadPublicProjectEnv } from './project-env.mjs';
loadPublicProjectEnv();
// Desktop has no Vite proxy. Keep local development usable while release builds
// must explicitly select their server in build-desktop.mjs.
process.env.VITE_API_BASE_URL ||= 'http://localhost:8081';
execFileSync(process.execPath, ['node_modules/typescript/bin/tsc', '-b'], {
  stdio: 'inherit',
  env: process.env,
});
execFileSync(process.execPath, ['node_modules/vite/bin/vite.js', 'build'], {
  stdio: 'inherit',
  env: process.env,
});
