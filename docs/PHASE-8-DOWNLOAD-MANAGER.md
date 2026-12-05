# Phase 8 — Download Manager

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

## Status

Implemented. Phase 8 menambahkan pengelolaan unduhan lokal yang persisten untuk kandidat media Phase 7. Implementasi mencakup validasi ulang jaringan, transfer HTTPS dengan resume, retry terbatas, penyimpanan MediaStore/SAF, notifikasi, Room migration, dan UI Unduhan/File Saya yang memakai data nyata.

Verifikasi otomatis dilakukan melalui GitHub Actions: unit test, lint, build debug APK, dan instrumented test pada emulator Android. Lingkungan pengembangan lokal tidak memiliki Android SDK, sehingga verifikasi perangkat dilakukan sepenuhnya di CI.

## Ruang lingkup

Yang didukung:

- Unduhan langsung untuk `VIDEO`, `AUDIO`, dan `IMAGE` yang eligible.
- Antrean persisten dengan maksimal dua unduhan aktif bersamaan, progres byte, jeda, lanjutkan, coba lagi, batalkan, hapus, dan buka file.
- Notifikasi progres dan aksi unduhan.
- Riwayat file selesai di layar File Saya.
- Ekspor file melalui Storage Access Framework.
- Migrasi Room non-destruktif dari versi 1 ke versi 4 melalui `MIGRATION_1_2`, `MIGRATION_2_3`, dan `MIGRATION_3_4`.
- Pencegahan duplikat atomik berdasarkan URL ternormalisasi, format, dan jenis media.
- Deteksi kapasitas penyimpanan sebelum dan selama transfer.
- Status `NEEDS_USER_ACTION` untuk tautan kedaluwarsa atau akses yang dibatasi server.

Yang sengaja tidak didukung:

- HLS/DASH sebagai manifest untuk digabung atau diremaster.
- DRM, paywall, CAPTCHA, anti-bot, atau token forging.
- Ekstraksi cookie/sesi, login otomatis, atau proxy.
- Backend, akun, cloud, telemetry, atau upload file.
- Unduhan dari URL lokal, IP literal, host privat, atau port non-443.

## Arsitektur

### Domain

- `DownloadStatus` — `QUEUED`, `VALIDATING`, `WAITING_FOR_NETWORK`, `DOWNLOADING`, `PAUSED`, `RETRY_WAIT`, `COMPLETED`, `FAILED`, `CANCELLED`, `NEEDS_USER_ACTION`, `INSUFFICIENT_STORAGE`.
- `DownloadStateMachine` — satu-satunya aturan transisi status yang sah; transisi ilegal ditolak sebelum ditulis ke Room.
- `DownloadError` — error yang dapat ditampilkan dan dipetakan ke kebijakan retry.
- `DownloadTask` — state unduhan yang dipakai UI dan engine.
- `DownloadRequest` — permintaan unduhan tervalidasi dari kandidat media.
- `DownloadEligibility` — aturan eligibility dan pembentukan request.
- `DownloadTaskRepository` — kontrak persistence/queue, termasuk `createIfAbsent` untuk deduplikasi atomik.

### Data

- `DownloadEngine` — orkestrasi validasi, transfer, resume, retry, validasi konten, signature, dan finalisasi.
- `DownloadHttpTransport` / `OkHttpDownloadTransport` — GET HTTPS dengan dukungan `Range`.
- `DownloadRedirectResolver` — pengalihan manual maksimal lima hop.
- `DownloadUrlValidator` / `DownloadDns` — validasi URL dan semua hasil DNS.
- `DownloadContentValidator` / `MediaSignatureValidator` — validasi tipe dan isi file.
- `DownloadRetryPolicy` — retry terbatas dan backoff.
- `DownloadStorage` / `AndroidDownloadStorage` — MediaStore dan penyimpanan aplikasi.
- `DownloadCoordinator` — antrean aktif, kontrol pause/resume/retry/cancel/delete, recovery, dan penggunaan ulang task yang sudah ada.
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
3. `DownloadRequest` dibuat, deduplication key dihitung dari URL tanpa fragment, format, dan jenis media, lalu URL sumber dienkripsi sebelum disimpan ke Room.
4. Jika task dengan key yang sama masih aktif, dijeda, atau dapat dicoba lagi, task tersebut dipakai ulang; insert baru hanya terjadi setelah task lama selesai atau dibatalkan.
5. Scheduler menjadwalkan pekerjaan:
   - Android 14+ — `JobScheduler` dengan `setUserInitiated(true)`, network constraint, dan estimasi byte.
   - Android 8-13 — foreground service `dataSync`.
6. Engine membaca task, memvalidasi URL awal, dan melakukan DNS lookup melalui resolver yang sama dengan koneksi OkHttp.
7. Setiap redirect divalidasi ulang; maksimal lima hop; tidak ada downgrade ke HTTP atau alamat lokal.
8. Engine memeriksa kapasitas penyimpanan jika ukuran total diketahui, lalu mengirim GET dengan `Range` jika ada file sementara.
9. Respons divalidasi: status, `Content-Type`, `Content-Encoding`, `Content-Length`, `Content-Range`, ETag/Last-Modified.
10. Byte ditulis ke file sementara/pending; progres disimpan berkala, kapasitas diperiksa ulang, dan notifikasi diperbarui.
11. Setelah selesai, ukuran dan signature file divalidasi.
12. File difinalisasi ke MediaStore atau penyimpanan aplikasi.
13. Riwayat lokal dibuat, URL sumber dihapus dari task, dan notifikasi selesai ditampilkan.

## Keamanan

### URL dan DNS

- Hanya HTTPS.
- Port harus 443.
- Tidak boleh ada username/password di URL.
- Menolak localhost, `.localhost`, `.local`, IP literal, host tanpa dot, kontrol karakter, dan URL terlalu panjang.
- DNS resolver memeriksa semua alamat IPv4/IPv6; alamat privat, loopback, link-local, multicast, unspecified, reserved, dan IPv4-mapped IPv6 ditolak.
- Alamat NAT64 `64:ff9b::/96` divalidasi dengan mengekstrak IPv4 di dalamnya; hanya IPv4 publik yang diterima.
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
- Respons `206` harus memiliki `Content-Range` yang cocok; panjang `Content-Range` juga harus sama dengan `Content-Length` aktual.
- Respons `200` saat offset > 0 memicu restart dari byte 0.
- `416` memicu penghapusan file sementara dan restart.
- Perubahan ETag, Last-Modified, atau total ukuran memicu restart.
- Retry maksimal tiga kali untuk error sementara.
- Saat menunggu retry, status menjadi `RETRY_WAIT`; partial file dipertahankan.
- Backoff eksponensial 1/2/4 detik, dibatasi 30 detik.
- `Retry-After` dihormati hingga 60 detik.
- 401/403 dan tautan kedaluwarsa/tidak ditemukan tidak diulang otomatis; status menjadi `NEEDS_USER_ACTION`.
- Ketidakcocokan signature, kegagalan penyimpanan permanen, dan ruang tidak cukup tidak diulang otomatis; artefak sementara dihapus.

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

### Kapasitas

- Ukuran total dari server dibandingkan dengan ruang tersedia sebelum menulis.
- Margin aman 64 MB disisihkan untuk metadata dan operasi filesystem.
- Kapasitas diperiksa ulang setiap 8 MB selama transfer.
- `ENOSPC`/`No space left on device` dipetakan ke `INSUFFICIENT_STORAGE`.
- Jika server tidak memberi ukuran total, DOLO tidak mengarang estimasi.

### Pembersihan kegagalan

- Kegagalan permanen menghapus file sementara atau MediaStore pending.
- Destination dan progres di-reset agar tidak ada URI yang menunjuk file terhapus.
- Pause, `RETRY_WAIT`, dan kegagalan sementara mempertahankan partial untuk resume.
- Cancel dan delete selalu membersihkan artefak serta URL sumber.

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

Database `dolo_local.db` naik dari versi 1 ke versi 2, versi 3, lalu versi 4.

- `MIGRATION_1_2` membuat `download_tasks` tanpa menghapus data lama.
- `MIGRATION_2_3` menambahkan kolom nullable `dedupKey`, indeks unik, dan menormalkan status lama `RUNNING` menjadi `DOWNLOADING`.
- `MIGRATION_3_4` membuat tabel outbox `download_cleanup` untuk niat pembersihan file/riwayat/task yang tahan process death.
- Task lama tetap dapat dipulihkan; `dedupKey` null tidak menghalangi migrasi.
- Schema Room v1, v2, v3, dan v4 diekspor ke `app/schemas` dan diunggah sebagai artifact CI.

## Error yang ditampilkan

- URL tidak valid/tidak aman.
- DNS ditolak.
- Redirect ditolak.
- Jaringan tidak tersedia.
- Timeout.
- HTTP/akses dibatasi.
- Content-Type/encoding ditolak.
- Signature tidak cocok.
- Penyimpanan gagal atau ruang tidak cukup.
- Tautan kedaluwarsa/tidak tersedia; pengguna perlu membuka sumber publik atau menempel tautan baru.
- Enkripsi gagal.
- Manifest tidak didukung.
- Unduhan terhenti.

## Batasan dan catatan

- Android 15/16 membatasi foreground service `dataSync`; karena itu Android 14+ memakai JobScheduler user-initiated.
- JobScheduler tetap tunduk pada kuota sistem; unduhan besar bisa dijeda oleh sistem.
- Job user-initiated tidak dipaksakan menjadi persisted karena aturan reboot Android. Setelah reboot, unduhan yang belum selesai dipulihkan saat aplikasi dibuka kembali, bukan dijamin berjalan di latar belakang tanpa membuka aplikasi.
- Proses yang dimatikan paksa dapat meninggalkan task aktif; task tersebut dikembalikan ke `QUEUED` saat aplikasi dibuka. Jika file akhir sudah selesai dipublikasikan tetapi status/riwayat belum tersimpan, eksekusi berikutnya memverifikasi ukuran dan signature lalu menyelesaikan tanpa mengunduh ulang; artefak akhir rusak dihapus dan diunduh ulang.
- Admission job memeriksa status task di bawah `Mutex` per task dan hanya menjalankan task yang masih `QUEUED`. Job duplikat mengembalikan `Job` aktif yang sama; job yang datang setelah pause, cancel, delete, atau recovery tidak dapat menjalankan transfer basi.
- Pause mempertahankan file sementara dan tujuan yang dapat dilanjutkan; cancel menghapus file, riwayat, tujuan, progres, dan URL sumber. Pada Android 8-9 file tujuan akhir dicadangkan saat prepare dan `.part` dihapus setelah salinan terverifikasi; pada Android 10+ `IS_PENDING` menjadi penanda commit.
- Niat pembersihan disimpan lebih dulu di tabel outbox `download_cleanup` (Room v4) sebelum penghapusan. `DownloadStorage.delete` mengembalikan `Boolean` dan diverifikasi melalui MediaStore/FileProvider; referensi tujuan/progres hanya dikosongkan setelah file, riwayat, dan task (untuk delete) terkonfirmasi. Outbox diproses ulang saat aplikasi dibuka, termasuk task `CANCELLED` yang masih memegang artefak.
- File yang gagal dapat di-retry selama URL sumber masih tersedia.
- URL bertanda tangan yang kedaluwarsa menjadi `NEEDS_USER_ACTION` dan harus diambil ulang dari metadata atau tautan publik baru.
- Tidak ada jaminan unduhan berhasil untuk semua platform; server dapat membatasi akses, mengubah URL, atau memakai DRM.
- Instrumented test dijalankan pada emulator CI; pengujian perangkat fisik tetap diperlukan untuk perilaku OEM, MediaStore, dan pembatasan baterai tertentu.
- Migration v1 ke v4, v2 ke v4, dan v3 ke v4 diuji dengan `MigrationTestHelper`; schema 1-4 diekspor ke aset instrumented test.
- `room-testing` 2.8.5 memerlukan `kotlinx-serialization-core` 1.8.1; BOM 1.8.1 di-pin agar Lifecycle yang membawa 1.7.3 tidak memicu `AbstractMethodError` saat helper memuat schema.
- Antrean maksimal dua unduhan, admission job, recovery, lifecycle pause/cancel/delete, dan pemrosesan ulang outbox diuji melalui `DownloadCoordinatorTest`.
- Notifikasi kanal, posting, pembatalan, dan aksi status diuji pada emulator Android.

## Verifikasi yang disarankan

1. Jalankan `./gradlew testDebugUnitTest`.
2. Jalankan `./gradlew lintDebug`.
3. Jalankan `./gradlew assembleDebug`.
4. Di perangkat Android 10+, unduh video kecil, jeda, lanjutkan, lalu buka dari File Saya.
5. Di perangkat Android 8/9, ulangi dan verifikasi FileProvider serta ekspor SAF.
6. Uji penolakan HTTP, IP literal, redirect ke HTTP, HTML, signature mismatch, dan URL kedaluwarsa.
7. Uji penolakan izin notifikasi dan pastikan unduhan tetap berjalan.
8. Uji process death saat unduhan berjalan, lalu buka aplikasi dan verifikasi recovery. Langkah lengkap ada di `docs/PHASE-8-DEVICE-TEST.md`.
9. Uji kapasitas penuh dan pastikan status menjadi `INSUFFICIENT_STORAGE` serta tidak ada file pending tertinggal.
10. Uji dua permintaan identik dan pastikan hanya satu task yang dibuat.
