import { execFileSync } from 'node:child_process';
import { prepareRustPath } from './tauri-env.mjs';
prepareRustPath();
execFileSync(process.execPath, ['node_modules/@tauri-apps/cli/tauri.js', 'dev'], {
  stdio: 'inherit',
  env: process.env,
});
