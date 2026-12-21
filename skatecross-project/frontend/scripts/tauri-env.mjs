import { existsSync } from 'node:fs';
import { homedir } from 'node:os';
import { delimiter, join } from 'node:path';
import { execFileSync } from 'node:child_process';

export function prepareRustPath() {
  const cargoBin = join(process.env.CARGO_HOME || join(homedir(), '.cargo'), 'bin');
  if (existsSync(join(cargoBin, process.platform === 'win32' ? 'cargo.exe' : 'cargo'))) {
    process.env.PATH = `${cargoBin}${delimiter}${process.env.PATH || ''}`;
  }
  if (process.platform === 'win32' && !process.env.VSCMD_VER) {
    const vswhere = join(
      process.env['ProgramFiles(x86)'] || 'C:/Program Files (x86)',
      'Microsoft Visual Studio',
      'Installer',
      'vswhere.exe',
    );
    if (!existsSync(vswhere)) return;
    const installation =
      process.env.SKATECROSS_VS_PATH ||
      execFileSync(
        vswhere,
        [
          '-latest',
          '-products',
          '*',
          '-requires',
          'Microsoft.VisualStudio.Component.VC.Tools.x86.x64',
          '-property',
          'installationPath',
        ],
        { encoding: 'utf8', windowsHide: true },
      ).trim();
    const devCmd = join(installation, 'Common7', 'Tools', 'VsDevCmd.bat');
    if (!installation || !existsSync(devCmd)) return;
    const environment = execFileSync(
      'cmd.exe',
      ['/d', '/s', '/c', `""${devCmd}" -no_logo -arch=x64 -host_arch=x64 >nul && set"`],
      { encoding: 'utf8', windowsHide: true, windowsVerbatimArguments: true },
    );
    for (const line of environment.split(/\r?\n/)) {
      const separator = line.indexOf('=');
      if (separator > 0) process.env[line.slice(0, separator)] = line.slice(separator + 1);
    }
  }
}
