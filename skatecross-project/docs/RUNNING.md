# Menjalankan aplikasi

## Web dan API

Prasyarat: Java 8, Maven, Node.js 24, PostgreSQL. Docker opsional bila PostgreSQL dijalankan melalui Compose.

1. Seluruh konfigurasi berada di satu file: `skatecross-project/.env`. Dari folder `skatecross-project`, jalankan setup berikut untuk membuat atau melengkapi konfigurasi:

   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts/Initialize-Local.ps1 -AdminEmail admin@skatecross.local
   ```

   Password acak dan kunci JWT tersimpan di `.env`. Jangan unggah file ini ke Git.

   Script hanya mengisi nilai yang kosong atau belum ada. Nilai database dan kredensial yang sudah terisi dipertahankan. File `.env` yang sama dipakai Docker Compose, backend, frontend Vite, dan script build Tauri. Hanya variabel berawalan `VITE_` yang dapat masuk ke frontend; password database dan kunci backend tidak disertakan ke bundle.

2. Jalankan PostgreSQL development:

   ```powershell
   docker compose up -d postgres
   ```

   Alternatif: gunakan PostgreSQL yang sudah tersedia, lalu sesuaikan `DATABASE_URL`, `DATABASE_USER`, dan `DATABASE_PASSWORD`. Aplikasi tidak membuat database, tetapi menjalankan migrasi Flyway di dalam database yang sudah tersedia. V1–V11 dipertahankan; V12 menambahkan kepemilikan PIC dan diskon. Tidak ada baseline atau penghapusan data otomatis.

3. Jalankan backend dari folder `backend`:

   ```powershell
   mvn spring-boot:run
   ```

   API: `http://localhost:8081`. Dokumentasi endpoint: `http://localhost:8081/swagger-ui.html`.

4. Jalankan frontend dari folder `frontend` pada terminal lain:

   ```powershell
   npm ci
   npm run dev
   ```

   Buka `http://localhost:5173`. Login menggunakan akun administrator di `.env`. Bootstrap membuat akun hanya jika email tersebut belum ada dan tidak mereset akun lama.

5. Buat akun Panitia/Owner dari menu **Pengguna dan akses**. Buat event, tentukan PIC/PJ kategori, susun dan ajukan acara. Hak menyetujui memerlukan permission `can_approve` serta penugasan umum `OWNER`/`EVENT_CHAIR`; SUPER_ADMIN mengelola seluruh event. Penugasan khusus kategori tidak otomatis membuka seluruh event.

   Administrator dapat menetapkan akun Owner melalui bagian **Penugasan panitia dan Owner** pada detail event. Setelah ditugaskan, Owner dapat melihat event tersebut dan memberi keputusan atas susunan acara yang diajukan.

6. Terbitkan event agar terlihat di katalog. Peserta dapat mendaftar akun, memilih kategori atlet, memasukkan kode diskon, dan melihat tagihan. Nilai diskon dikonfigurasi pengelola; tidak ada kode atau tarif diskon bawaan.

## Midtrans sandbox

- Isi `MIDTRANS_SERVER_KEY` dan `MIDTRANS_SIGNATURE_SECRET_KEY` di `.env`, lalu restart backend. Kunci ini hanya berada di backend.
- Atur notification URL pada dashboard Midtrans ke URL HTTPS publik backend dengan path `/api/v1/payments/midtrans/notification`.
- Checkout menggunakan Snap redirect. Web dan Tauri membuka halaman Midtrans di browser. Tombol **Periksa pembayaran** mengambil status dari backend, bukan mempercayai redirect browser.
- Backend memeriksa signature, mengambil ulang status dari API Midtrans, dan mencocokkan nominal. Status `capture` memerlukan `fraud_status=accept`; `settlement` dianggap lunas. Notifikasi berulang tidak menggandakan pembayaran atau tiket.
- Gunakan **Signature Secret Key** sesuai konfigurasi dashboard saat ini, bukan otomatis menganggapnya sama dengan Server Key. Acuan: [Midtrans Access Keys](https://docs.midtrans.com/docs/access-keys), [Snap integration](https://docs.midtrans.com/docs/snap-snap-integration-guide), [Get Status](https://docs.midtrans.com/docs/get-status-api-requests).
- Pembayaran sungguhan tidak diuji tanpa kredensial dan akun merchant. Alur notifikasi diuji menggunakan respons HTTP Midtrans terkontrol pada tes integrasi.

## Desktop Tauri Windows

Frontend yang sama dibundel oleh Tauri 2. Spring Boot dan PostgreSQL tetap dijalankan sebagai layanan API; installer desktop tidak membawa database, JVM, atau kredensial Midtrans.

Prasyarat build: Rust target MSVC, Visual Studio C++ Build Tools, Windows SDK, dan WebView2. Lihat [prasyarat resmi Tauri](https://v2.tauri.app/start/prerequisites/).

Dari folder `frontend`:

```powershell
npm run desktop:dev

# URL API dibaca dari VITE_API_BASE_URL pada .env utama.
npm run desktop:build
```

Web development memakai port `5173`, sedangkan desktop development memakai port `5174`, sehingga keduanya dapat dijalankan bersamaan. Setelah mengubah `APP_CORS_ALLOWED_ORIGINS` di `.env`, restart backend agar perubahan izin origin terbaca.

Installer NSIS berada di `frontend/src-tauri/target/release/bundle/nsis/`. File executable aplikasi berada di `frontend/src-tauri/target/release/`. Untuk build server online, ubah `VITE_API_BASE_URL` di `.env` utama, lalu build ulang. CSP mengikuti origin API tersebut; backend mengizinkan origin desktop melalui `APP_CORS_ALLOWED_ORIGINS` di file yang sama. Tauri hanya boleh membuka URL pembayaran Midtrans melalui plugin opener.

Paket lokal yang sudah diekspor berada di `release/`: installer `SkateCross-Setup-0.1.0.exe`, backend `skatecross-api.jar`, dan `Start-Backend.cmd`. Installer paket awal ditujukan ke `http://localhost:8081`. Jalankan backend dari folder proyek agar `.env` terbaca. Paket dapat dibuat ulang setelah build dengan `powershell -ExecutionPolicy Bypass -File scripts/Package-Release.ps1`.

Build Windows juga disiapkan sebagai workflow manual **Build desktop Windows** di `.github/workflows/desktop-windows.yml`. Masukkan URL API saat menjalankannya; installer dapat diunduh dari artifact workflow. Workflow tidak berjalan atau memublikasikan release otomatis.

## Verifikasi

```powershell
# Unit dan regresi backend. Tes integrasi dilewati jika variabel database uji tidak diisi.
cd backend
mvn test

# Tes integrasi hanya menerima database lokal khusus uji berikut, dengan user kkp_test.
$env:KKP_TEST_DATABASE_URL = 'jdbc:postgresql://127.0.0.1:55439/skatecross_test'
mvn test

# Build web / aset Tauri.
cd ../frontend
npm run build
npm run build:desktop-assets
```

Tes Playwright menggunakan backend pengujian di port `18081`, origin `http://127.0.0.1:15173`, dan data yang dibuat `CoreFlowTest`. Server tersebut harus menggunakan database uji yang sama, dengan akun administrator pengujian dari kelas tes. Jalankan `npx playwright install chromium`, kemudian `npm run test:e2e`. Tes menggunakan kredensial khusus pengujian, bukan akun pengguna.

## Batas implementasi

Alur wajib yang tersedia: event/kategori, susunan acara dan persetujuan, pendaftaran multi-atlet/multi-kategori, diskon, tagihan, checkout/status/notifikasi Midtrans, tiket QR, dan check-in pada tanggal event. Check-in mencatat kehadiran pendaftaran/PIC; scanner kamera belum disediakan, tetapi scanner keyboard dan tempel kode QR dapat digunakan.

Enam fitur tambahan pada dokumen KKP—izin kategori, pra-race, eliminasi, Cup, verifikasi hasil dua akun, serta laporan kompetisi—masih memiliki skema SQL, tetapi belum memiliki alur aplikasi lengkap. Belum ada fitur refund, rekonsiliasi transaksi setelah gangguan jaringan, atau penandatanganan installer Windows. Jangan menganggap fitur tersebut sudah selesai hanya karena tabelnya tersedia.
