# Skate Cross — Manajemen Event

Aplikasi web React dan desktop Tauri dengan Spring Boot REST API dan PostgreSQL. Implementasi dikembangkan dari use case KKP dan kode proyek yang sudah ada.

| Bagian | Teknologi |
|---|---|
| Antarmuka web / desktop | React 19, TypeScript, Vite |
| Desktop Windows | Tauri 2, Rust, WebView2, installer NSIS |
| Backend | Java 8, Spring Boot 2.7.18, Maven |
| Data | PostgreSQL, JPA/JdbcTemplate, migrasi Flyway |
| Login dan otorisasi | Spring Security, BCrypt, JWT, `roles` + `role_access`, penugasan event |
| Pembayaran | Midtrans Snap dan notifikasi yang diverifikasi backend |

```mermaid
flowchart LR
    W[React di browser] -->|HTTPS / JSON| A[Spring Boot modular monolith]
    T[React dalam Tauri Windows] -->|HTTPS / JSON| A
    A --> D[(PostgreSQL)]
    A --> M[Midtrans]
    M -->|Notifikasi + verifikasi status| A
```

Alur wajib yang sudah diimplementasikan mencakup event/kategori, susunan acara dan persetujuan, pendaftaran atlet, diskon, tagihan, pembayaran Midtrans, QR, dan check-in hari event. Ada halaman administrasi pengguna dan hak akses. Enam fitur kompetisi tambahan masih memerlukan implementasi aplikasi; tabel SQL-nya sudah tersedia.

**[Panduan menjalankan web, API, Midtrans, tes, dan build installer Tauri](docs/RUNNING.md)**

Struktur utama:

- `backend/src/main/java/.../modules`: fitur backend dalam satu aplikasi.
- `backend/src/main/resources/db/migration`: migrasi berurutan; skema tidak diubah melalui Hibernate.
- `frontend/src/features/workspace`: antarmuka event, pendaftaran, operasional, dan administrasi.
- `frontend/src-tauri`: aplikasi desktop dan izin native.
- `docs/ARCHITECTURE.md`: batas modul dan aturan akses.

Backend default menggunakan port `8081`; frontend development menggunakan `5173`. Desktop menggunakan URL API yang ditentukan pada build. Kunci Midtrans dan kredensial database tidak dimasukkan ke aplikasi React/Tauri.

Konfigurasi cukup di **`.env` pada folder ini**. Docker Compose, backend, frontend, dan build Tauri membacanya; jalankan `powershell -ExecutionPolicy Bypass -File scripts/Initialize-Local.ps1` untuk melengkapi nilai yang belum diisi.
