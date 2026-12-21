$ErrorActionPreference = 'Stop'
$kkpProjectRoot = Split-Path -Parent $PSScriptRoot
$kkpInstaller = Join-Path $kkpProjectRoot 'frontend\src-tauri\target\release\bundle\nsis\Skate Cross_0.1.0_x64-setup.exe'
$kkpBackendJar = Join-Path $kkpProjectRoot 'backend\target\skatecross-api-0.0.1-SNAPSHOT.jar'
if (-not (Test-Path -LiteralPath $kkpInstaller)) { throw 'Installer belum tersedia. Jalankan desktop:build terlebih dahulu.' }
if (-not (Test-Path -LiteralPath $kkpBackendJar)) { throw 'Backend belum tersedia. Jalankan mvn package terlebih dahulu.' }
$kkpReleaseDir = Join-Path $kkpProjectRoot 'release'
New-Item -ItemType Directory -Path $kkpReleaseDir -Force | Out-Null
function Copy-ReleaseArtifact([string]$Source, [string]$Destination) {
    if ((Test-Path -LiteralPath $Destination) -and
        (Get-FileHash -LiteralPath $Source).Hash -eq (Get-FileHash -LiteralPath $Destination).Hash) { return }
    Copy-Item -LiteralPath $Source -Destination $Destination -Force
}
Copy-ReleaseArtifact $kkpInstaller (Join-Path $kkpReleaseDir 'SkateCross-Setup-0.1.0.exe')
Copy-ReleaseArtifact $kkpBackendJar (Join-Path $kkpReleaseDir 'skatecross-api.jar')
@'
@echo off
cd /d "%~dp0.."
java -jar "%~dp0skatecross-api.jar"
if errorlevel 1 pause
'@ | Set-Content -LiteralPath (Join-Path $kkpReleaseDir 'Start-Backend.cmd') -Encoding ASCII
@'
SKATE CROSS 0.1.0 - WEB DAN TAURI WINDOWS

Installer: SkateCross-Setup-0.1.0.exe
Backend: skatecross-api.jar (Java 8)

Paket desktop ini menggunakan API http://localhost:8081.
PostgreSQL dan backend harus aktif sebelum aplikasi desktop digunakan.

Persiapan dari folder skatecross-project (lokasi .env: skatecross-project/.env):
1. Konfigurasi aplikasi hanya ada di ../.env.
   Lengkapi otomatis: powershell -ExecutionPolicy Bypass -File scripts/Initialize-Local.ps1
2. Jalankan PostgreSQL sesuai DATABASE_URL, atau gunakan docker compose up -d postgres.
3. Jalankan release/Start-Backend.cmd.
4. Pasang installer desktop, lalu masuk menggunakan akun yang disiapkan di .env.
5. Isi kunci Midtrans sandbox di .env untuk menguji pembayaran.

Panduan lengkap: ../docs/RUNNING.md
Source React: ../frontend/src
Source Tauri: ../frontend/src-tauri
Source backend: ../backend/src

Ini versi awal alur wajib KKP. Fitur tambahan izin kategori, pra-race,
eliminasi, Cup, verifikasi hasil dan laporan belum memiliki alur aplikasi lengkap.
Kredensial merchant tidak disertakan dalam installer.
'@ | Set-Content -LiteralPath (Join-Path $kkpReleaseDir 'BACA-DULU.txt') -Encoding UTF8
$kkpArtifacts = @('SkateCross-Setup-0.1.0.exe','skatecross-api.jar')
$kkpHashLines = foreach ($kkpArtifact in $kkpArtifacts) { $kkpHash = Get-FileHash -LiteralPath (Join-Path $kkpReleaseDir $kkpArtifact) -Algorithm SHA256; "$($kkpHash.Hash)  $kkpArtifact" }
$kkpHashLines | Set-Content -LiteralPath (Join-Path $kkpReleaseDir 'SHA256SUMS.txt') -Encoding ASCII
Get-ChildItem -LiteralPath $kkpReleaseDir | Select-Object Name,Length
