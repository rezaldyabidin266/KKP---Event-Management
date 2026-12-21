import { existsSync, readFileSync } from 'node:fs';
import { parseEnv } from 'node:util';
import { fileURLToPath } from 'node:url';

export const projectRoot = fileURLToPath(new URL('../../', import.meta.url));
export const projectEnvPath = fileURLToPath(new URL('../../.env', import.meta.url));

// The shared .env also contains backend secrets. Only explicitly public VITE_
// settings are passed to frontend build processes.
export function loadPublicProjectEnv() {
  if (!existsSync(projectEnvPath)) return;
  const values = parseEnv(readFileSync(projectEnvPath, 'utf8'));
  for (const [key, value] of Object.entries(values)) {
    if (key.startsWith('VITE_') && process.env[key] === undefined) process.env[key] = value;
  }
}
