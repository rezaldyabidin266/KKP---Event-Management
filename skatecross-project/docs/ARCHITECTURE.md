# Arsitektur aplikasi

## Susunan aplikasi

React/TypeScript digunakan oleh web dan Tauri Windows. Kedua klien mengakses satu Spring Boot REST API melalui HTTPS. PostgreSQL dan integrasi Midtrans berada di belakang API. Tauri hanya membundel frontend dan izin native yang dibutuhkan untuk membuka pembayaran di browser.

Backend berupa **modular monolith**, satu deployable JAR dengan package berdasarkan fitur. Tidak ada kebutuhan message broker atau pemisahan microservice untuk alur KKP ini.

## Modul

| Modul | Tanggung jawab |
|---|---|
| `auth`, `user`, `role` | Akun, JWT, BCrypt, role dan permission |
| `event`, `category`, `assignment` | Event/kategori dan penugasan petugas |
| `rundown` | Draf agenda, pemeriksaan benturan, pengajuan dan persetujuan |
| `registration` | PIC, atlet, kategori yang diikuti, validasi usia/jenis kelamin/kuota |
| `discount`, `billing` | Diskon yang dikonfigurasi, snapshot tarif dan rincian tagihan |
| `payment` | Checkout Midtrans, verifikasi notifikasi dan pencatatan status |
| `ticket`, `checkin` | QR bertanda tangan dan kehadiran hari event |

Controller menerima/menvalidasi request dan mendelegasikan pekerjaan ke service. Entity JPA tidak dikirim langsung sebagai respons API. Modul lama menggunakan repository JPA; alur transaksi baru menggunakan SQL terparameterisasi melalui JdbcTemplate untuk penguncian eksplisit. Service koordinasi memanggil service fitur lain, misalnya Registration → Billing → Ticket.

## Integritas transaksi

- Nomor pendaftaran dan kuota dilindungi kunci baris event/kategori. Tarif dibaca dari database, tidak dipercaya dari request klien.
- Seluruh perubahan PIC, pendaftaran, atlet, keikutsertaan dan tagihan berada dalam satu transaksi. Validasi gagal membatalkan seluruh perubahan.
- Checkout terlebih dahulu menyimpan referensi percobaan pembayaran secara transaksional. Pemanggilan jaringan Midtrans dilakukan di luar transaksi database; retry memakai percobaan aktif yang sama.
- Notifikasi harus lulus pemeriksaan signature dan pemeriksaan ulang status Midtrans. Nominal dicocokkan dengan percobaan pembayaran tersimpan.
- Konfirmasi pembayaran, tagihan lunas, pendaftaran terkonfirmasi dan penerbitan QR disimpan bersama. Notifikasi berulang tidak menggandakan efek. Signature tidak digunakan sebagai token login.
- Tiket memuat HMAC dengan namespace check-in; database menyimpan hash token. Token JWT tidak dapat digunakan sebagai QR. Pergantian kunci JWT juga mengubah token QR pada implementasi awal ini, sehingga kunci tersebut harus dikelola sebagai kunci persisten.
- Check-in memeriksa tanggal event dalam zona Asia/Jakarta, pembayaran lunas, kepemilikan event dan token/validasi manual. Unique constraint memastikan satu kehadiran per pendaftaran.

## Akses

`roles` + `role_access` + `users.role_id` tetap digunakan; tidak ada tabel `pages`. Permission fitur dan penugasan event diperiksa di backend. SUPER_ADMIN memiliki akses administrasi global. Penugasan kategori tidak otomatis memberikan kewenangan seluruh event. Peserta hanya membuka pendaftaran yang terhubung ke `participant_pics.user_id` miliknya. Pelaku pengajuan/persetujuan diambil dari JWT, bukan dari ID yang dikirim klien.

Frontend menyimpan token selama sesi tab. Tombol dan menu membantu navigasi; keputusan akses selalu ditentukan backend. Kunci JWT, Midtrans dan PostgreSQL hanya ada dalam konfigurasi backend. Build desktop menggunakan CSP untuk origin API yang dipilih serta izin opener terbatas pada domain checkout Midtrans.

## Data dan cakupan

Flyway memelihara migrasi berurutan. V1–V11 tidak diubah; V12 menambahkan relasi akun PIC, konfigurasi diskon, serta subtotal/potongan pada invoice. Hibernate tidak membuat/mengubah tabel otomatis.

Ini implementasi alur wajib KKP. Skema eliminasi, verifikasi hasil, Cup, izin kategori, pra-race dan laporan yang sudah tersedia belum berarti fitur tersebut sudah bisa dipakai melalui aplikasi. Status implementasi dan cara menjalankan ada di [RUNNING.md](RUNNING.md).

Java 8 dan Spring Boot 2.7.18 dipertahankan agar cocok dengan kode proyek yang sudah ada. Dukungan OSS Spring Boot 2.x sudah berakhir; pembaruan stack perlu direncanakan sebelum deployment produksi. Acuan: [pengumuman Spring Boot 2.7.18](https://spring.io/blog/2023/11/23/spring-boot-2-7-18-available-now/).
