import { execFileSync } from 'node:child_process';
import { existsSync } from 'node:fs';
import { resolve } from 'node:path';
const root = resolve('../..');
const changed = execFileSync('git', ['diff', '--name-only'], { cwd: root, encoding: 'utf8' });
const added = execFileSync('git', ['ls-files', '--others', '--exclude-standard'], {
  cwd: root,
  encoding: 'utf8',
});
const files = [...new Set(`${changed}\n${added}`.trim().split(/\r?\n/))].filter(
  (path) =>
    path.startsWith('skatecross-project/') &&
    /\.(java|tsx?|css|mjs|json)$/.test(path) &&
    existsSync(resolve(root, path)),
);
if (files.length)
  execFileSync(
    process.execPath,
    [
      resolve('node_modules/prettier/bin/prettier.cjs'),
      '--config',
      resolve('.prettierrc.json'),
      '--write',
      ...files.map((path) => resolve(root, path)),
    ],
    { stdio: 'inherit' },
  );
