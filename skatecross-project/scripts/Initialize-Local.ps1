param([string]$AdminEmail = 'admin@skatecross.local', [switch]$CompleteMissing)
$ErrorActionPreference = 'Stop'
$kkpProjectRoot = Split-Path -Parent $PSScriptRoot
$kkpEnvPath = Join-Path $kkpProjectRoot '.env'
$kkpConfig = if (Test-Path -LiteralPath $kkpEnvPath) { [System.IO.File]::ReadAllText($kkpEnvPath) } else { "# Konfigurasi aplikasi Skate Cross`r`n" }
$kkpRandom = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $kkpKey = New-Object byte[] 64; $kkpRandom.GetBytes($kkpKey) } finally { $kkpRandom.Dispose() }
$kkpDefaults = [ordered]@{
    KKP_DB_NAME = 'skatecross'
    KKP_DB_USER = 'skatecross'
    KKP_DB_PASSWORD = 'skatecross_dev_only'
    KKP_DB_PORT = '55432'
    DATABASE_URL = 'jdbc:postgresql://localhost:55432/skatecross'
    DATABASE_USER = 'skatecross'
    DATABASE_PASSWORD = 'skatecross_dev_only'
    JWT_SECRET_BASE64 = [Convert]::ToBase64String($kkpKey)
    JWT_EXPIRATION_SECONDS = '3600'
    BOOTSTRAP_ADMIN_EMAIL = $AdminEmail
    BOOTSTRAP_ADMIN_PASSWORD = [Guid]::NewGuid().ToString('N')
    MIDTRANS_PRODUCTION = 'false'
    MIDTRANS_SERVER_KEY = ''
    MIDTRANS_SIGNATURE_SECRET_KEY = ''
    APP_CORS_ALLOWED_ORIGINS = 'http://localhost:5173,http://127.0.0.1:5173,http://localhost:5174,http://127.0.0.1:5174,tauri://localhost,http://tauri.localhost,https://tauri.localhost'
    VITE_API_BASE_URL = 'http://localhost:8081'
}
foreach ($kkpSetting in $kkpDefaults.GetEnumerator()) {
    $kkpPattern = '(?m)^[ \t]*' + [Regex]::Escape($kkpSetting.Key) + '[ \t]*=[ \t]*([^\r\n]*)'
    $kkpExisting = [Regex]::Match($kkpConfig, $kkpPattern)
    if ($kkpExisting.Success) {
        if ([String]::IsNullOrWhiteSpace($kkpExisting.Groups[1].Value)) {
            $kkpValue = $kkpSetting.Key + '=' + $kkpSetting.Value
            $kkpConfig = [Regex]::Replace($kkpConfig, $kkpPattern, [System.Text.RegularExpressions.MatchEvaluator]{ param($m) $kkpValue })
        }
    } else {
        $kkpConfig = $kkpConfig.TrimEnd() + "`r`n" + $kkpSetting.Key + '=' + $kkpSetting.Value + "`r`n"
    }
}
[System.IO.File]::WriteAllText($kkpEnvPath, $kkpConfig, (New-Object System.Text.UTF8Encoding $false))
Write-Output '.env siap. Email dan password administrator lokal tersimpan pada BOOTSTRAP_ADMIN_EMAIL dan BOOTSTRAP_ADMIN_PASSWORD. Nilai konfigurasi lain dipertahankan. Jalankan backend untuk membuat akun pertama.'
