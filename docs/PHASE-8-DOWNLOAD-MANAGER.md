# Phase 8 — Download Manager

## Status

Implemented. Phase 8 menambahkan pengelolaan unduhan lokal yang persisten untuk kandidat media Phase 7. Implementasi mencakup validasi ulang jaringan, transfer HTTPS dengan resume, retry terbatas, penyimpanan MediaStore/SAF, notifikasi, Room migration, dan UI Unduhan/File Saya yang memakai data nyata.

Verifikasi otomatis dilakukan melalui GitHub Actions: unit test, kompilasi instrumented test, lint, dan build debug APK. Pengujian pada perangkat/emulator tidak dijalankan dari lingkungan pengembangan ini karena Android SDK tidak tersedia secara lokal.

## Ruang lingkup

Yang didukung:

- Unduhan langsung untuk `VIDEO`, `AUDIO`, dan `IMAGE` yang eligible.
- Antrean persisten dengan maksimal dua unduhan aktif bersamaan, progres byte, jeda, lanjutkan, coba lagi, batalkan, hapus, dan buka file.
- Notifikasi progres dan aksi unduhan.
- Riwayat file selesai di layar File Saya.
- Ekspor file melalui Storage Access Framework.
- Migrasi Room non-destruktif dari versi 1 ke versi 2.

Yang sengaja tidak didukung:

- HLS/DASH sebagai manifest untuk digabung atau diremaster.
- DRM, paywall, CAPTCHA, anti-bot, atau token forging.
- Ekstraksi cookie/sesi, login otomatis, atau proxy.
- Backend, akun, cloud, telemetry, atau upload file.
- Unduhan dari URL lokal, IP literal, host privat, atau port non-443.

## Arsitektur

### Domain

- `DownloadStatus` — `QUEUED`, `RUNNING`, `PAUSED`, `COMPLETED`, `FAILED`, `CANCELLED`.
- `DownloadError` — error yang dapat ditampilkan dan dipetakan ke kebijakan retry.
- `DownloadTask` — state unduhan yang dipakai UI dan engine.
- `DownloadRequest` — permintaan unduhan tervalidasi dari kandidat media.
- `DownloadEligibility` — aturan eligibility dan pembentukan request.
- `DownloadTaskRepository` — kontrak persistence/queue.

### Data

- `DownloadEngine` — orkestrasi validasi, transfer, resume, retry, validasi konten, signature, dan finalisasi.
- `DownloadHttpTransport` / `OkHttpDownloadTransport` — GET HTTPS dengan dukungan `Range`.
- `DownloadRedirectResolver` — pengalihan manual maksimal lima hop.
- `DownloadUrlValidator` / `DownloadDns` — validasi URL dan semua hasil DNS.
- `DownloadContentValidator` / `MediaSignatureValidator` — validasi tipe dan isi file.
- `DownloadRetryPolicy` — retry terbatas dan backoff.
- `DownloadStorage` / `AndroidDownloadStorage` — MediaStore dan penyimpanan aplikasi.
- `DownloadCoordinator` — antrean aktif, kontrol pause/resume/retry/cancel/delete, recovery.
- `DownloadScheduler` — JobScheduler user-initiated (Android 14+) atau foreground service `dataSync` (Android 8-13).
- `DownloadNotifier` / `DownloadNotificationManager` — notifikasi progres dan aksi.
- `KeystoreUrlCipher` — enkripsi URL sumber dengan Android Keystore.

### UI

- `DoloMediaCandidatesSection` menampilkan tombol Unduh hanya untuk kandidat eligible.
- `DoloApp` meminta izin notifikasi, memulai unduhan, membuka layar Unduhan, dan membuka file.
- `DownloadsScreen` menampilkan antrean, progres, status, error, dan aksi.
- `FilesScreen` menampilkan file selesai, ekspor, buka, dan hapus.

## Alur unduhan

1. Pengguna menekan Unduh pada kandidat media.
2. `DownloadEligibility` menolak manifest, DRM, preview video, tipe tidak dikenal, dan URL tidak aman.
3. `DownloadRequest` dibuat dan URL sumber dienkripsi sebelum disimpan ke Room.
4. Scheduler menjadwalkan pekerjaan:
   - Android 14+ — `JobScheduler` dengan `setUserInitiated(true)`, network constraint, dan estimasi byte.
   - Android 8-13 — foreground service `dataSync`.
5. Engine membaca task, memvalidasi URL awal, dan melakukan DNS lookup melalui resolver yang sama dengan koneksi OkHttp.
6. Setiap redirect divalidasi ulang; maksimal lima hop; tidak ada downgrade ke HTTP atau alamat lokal.
7. Engine mengirim GET dengan `Range` jika ada file sementara.
8. Respons divalidasi: status, `Content-Type`, `Content-Encoding`, `Content-Length`, `Content-Range`, ETag/Last-Modified.
9. Byte ditulis ke file sementara/pending; progres disimpan berkala dan notifikasi diperbarui.
10. Setelah selesai, ukuran dan signature file divalidasi.
11. File difinalisasi ke MediaStore atau penyimpanan aplikasi.
12. Riwayat lokal dibuat, URL sumber dihapus dari task, dan notifikasi selesai ditampilkan.

## Keamanan

### URL dan DNS

- Hanya HTTPS.
- Port harus 443.
- Tidak boleh ada username/password di URL.
- Menolak localhost, `.localhost`, `.local`, IP literal, host tanpa dot, kontrol karakter, dan URL terlalu panjang.
- DNS resolver memeriksa semua alamat IPv4/IPv6; alamat privat, loopback, link-local, multicast, unspecified, reserved, dan IPv4-mapped IPv6 ditolak.
- Resolver yang sudah divalidasi dipakai oleh OkHttp untuk mencegah DNS rebinding.

### Redirect

- Redirect manual; maksimal lima.
- Setiap tujuan divalidasi ulang dengan aturan yang sama.
- Tidak meneruskan cookie, Authorization, atau kredensial.
- Tidak mengikuti redirect ke HTTP, IP literal, host lokal, atau port non-443.

### Transfer dan konten

- TLS dan hostname verification standar OkHttp.
- Tanpa proxy, cookie jar, atau sesi login.
- `Accept-Encoding: identity` untuk menghindari kompresi transparan.
- Content-Type non-media (HTML, JSON, XML, manifest) ditolak.
- Tanda tangan file diperiksa sebelum finalisasi.
- File kosong atau ukuran tidak cocok ditolak/diulang.

### Privasi

- URL sumber aktif dienkripsi AES-GCM 256-bit dengan kunci Android Keystore `dolo_download_url_key_v1`.
- URL tidak ditulis ke log, riwayat, atau nama file.
- URL dihapus dari task setelah selesai atau dibatalkan.
- Riwayat hanya menyimpan metadata file selesai (nama, tipe, MIME, host, ukuran, waktu).
- Tidak ada telemetri atau upload ke cloud.

## Resume dan retry

- Resume memakai ukuran file aktual sebagai sumber kebenaran, bukan hanya nilai database.
- `Range: bytes=<offset>-` dikirim untuk melanjutkan.
- Respons `206` harus memiliki `Content-Range` yang cocok.
- Respons `200` saat offset > 0 memicu restart dari byte 0.
- `416` memicu penghapusan file sementara dan restart.
- Perubahan ETag, Last-Modified, atau total ukuran memicu restart.
- Retry maksimal tiga kali untuk error sementara.
- Backoff eksponensial 1/2/4 detik, dibatasi 30 detik.
- `Retry-After` dihormati hingga 60 detik.
- 401/403/404 dan ketidakcocokan signature tidak diulang otomatis.

## Penyimpanan

### Android 10+

- `MediaStore.Downloads` dengan `RELATIVE_PATH = Download/DOLO/`.
- File dibuat dengan `IS_PENDING = 1`, lalu `IS_PENDING = 0` setelah selesai.
- Nama file disanitasi dan dibuat unik.

### Android 8-9

- `getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)/DOLO`.
- File sementara di `.partial`.
- File final dibagikan melalui FileProvider `applicationId.fileprovider`.
- Ekspor memakai Storage Access Framework.

### Nama file

- Path traversal, slash, kontrol karakter, dan karakter ilegal dibersihkan.
- Ekstensi mengikuti format terverifikasi, bukan URL mentah.
- Nama Windows reserved (`CON`, `PRN`, dan sejenisnya) dihindari.
- Benturan nama ditangani dengan suffix angka.

## Notifikasi

- Kanal `dolo_downloads`.
- Progres byte dan status.
- Indeterminate saat total belum diketahui.
- Aksi pause, resume, retry, dan cancel sesuai status.
- Tap membuka layar Unduhan.
- Update dibatasi agar tidak membanjiri sistem.
- Izin `POST_NOTIFICATIONS` diminta saat runtime pada Android 13+; penolakan tidak menghentikan unduhan.

## Room migration

Database `dolo_local.db` naik dari versi 1 ke versi 2.

- Tabel baru: `download_tasks`.
- Indeks: `status`, `createdAtEpochMillis`.
- Tabel `download_history` dan preferensi tidak diubah.
- `MIGRATION_1_2` membuat tabel dan indeks tanpa menghapus data lama.
- Schema Room diekspor ke `app/schemas` dan diunggah sebagai artifact CI.

## Error yang ditampilkan

- URL tidak valid/tidak aman.
- DNS ditolak.
- Redirect ditolak.
- Jaringan tidak tersedia.
- Timeout.
- HTTP/akses dibatasi.
- Content-Type/encoding ditolak.
- Signature tidak cocok.
- Penyimpanan gagal.
- Enkripsi gagal.
- Manifest tidak didukung.
- Unduhan terhenti.

## Batasan dan catatan

- Android 15/16 membatasi foreground service `dataSync`; karena itu Android 14+ memakai JobScheduler user-initiated.
- JobScheduler tetap tunduk pada kuota sistem; unduhan besar bisa dijeda oleh sistem.
- Proses yang dimatikan paksa dapat meninggalkan task `QUEUED`/`RUNNING`; task tersebut dipulihkan saat aplikasi dibuka kembali.
- File yang gagal dapat di-retry selama URL sumber masih tersedia.
- URL bertanda tangan yang kedaluwarsa akan gagal dan harus diambil ulang dari metadata.
- Tidak ada jaminan unduhan berhasil untuk semua platform; server dapat membatasi akses, mengubah URL, atau memakai DRM.
- Instrumented test hanya dikompilasi di CI, tidak dijalankan pada emulator.

## Verifikasi yang disarankan

1. Jalankan `./gradlew testDebugUnitTest`.
2. Jalankan `./gradlew lintDebug`.
3. Jalankan `./gradlew assembleDebug`.
4. Di perangkat Android 10+, unduh video kecil, jeda, lanjutkan, lalu buka dari File Saya.
5. Di perangkat Android 8/9, ulangi dan verifikasi FileProvider serta ekspor SAF.
6. Uji penolakan HTTP, IP literal, redirect ke HTTP, HTML, signature mismatch, dan URL kedaluwarsa.
7. Uji penolakan izin notifikasi dan pastikan unduhan tetap berjalan.
8. Uji process death saat unduhan berjalan, lalu buka aplikasi dan verifikasi recovery.
