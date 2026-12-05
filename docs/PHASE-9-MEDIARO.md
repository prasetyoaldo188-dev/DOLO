# Phase 9: MediaRo Rebranding, Architecture, dan Release Preparation

## Status

Implemented pada branch `feature/phase-9-mediaro`. Dokumen ini mencatat perubahan identitas, keputusan arsitektur, batas komponen, alur ekstraksi dan unduhan, keamanan, pengujian yang tersedia, serta keterbatasan yang belum terselesaikan.

Verifikasi build, unit test, lint, dan CodeQL dijalankan melalui GitHub Actions. Lingkungan Termux yang dipakai untuk menulis perubahan tidak memiliki Android SDK, sehingga build lokal tidak dapat dijalankan. Hasil CI hanya dianggap lulus jika log run tersedia.

## Identitas aktif

| Field | Nilai |
| --- | --- |
| Nama aplikasi | MediaRo |
| Nama lengkap | MediaRo: Social Downloader |
| Application ID | `id.my.mediaro` |
| Namespace | `id.my.mediaro` |
| Repository | `https://github.com/prasetyoaldo188-dev/MediaRo` |
| Folder kerja | `~/MediaRo` |
| versionName | `0.2.0` |
| versionCode | `2` |

Identitas lama yang dimigrasikan pada Phase 9: nama `DOLO`, applicationId/namespace `id.prasetyoaldo.dolo`, folder `~/apk-dolo`, dan remote `DOLO.git`.

## Ruang lingkup perubahan

Perubahan Phase 9 bersifat rebranding dan konsolidasi arsitektur. Perilaku fitur Phase 1 sampai Phase 8 tidak diubah.

Yang berubah:

- Seluruh paket Kotlin dipindahkan dari `id.prasetyoaldo.dolo` ke `id.my.mediaro`.
- Kelas berprefiks `Dolo` diganti menjadi `MediaRo`, termasuk application class, UI root, design system, destination, HTTP client, dan database.
- `applicationId` dan `namespace` menjadi `id.my.mediaro`.
- Nama resource, tema, warna window, dan drawable mark diselaraskan.
- Folder unduhan menjadi `Download/MediaRo/`.
- Nama provider FileProvider, kanal notifikasi, group notifikasi, kunci Android Keystore, nama database, dan extra intent diselaraskan.
- Schema Room dipindahkan ke direktori canonical class yang baru tanpa mengubah isi schema.
- Workflow CI memverifikasi `id.my.mediaro`, versionCode `2`, dan versionName `0.2.0`.
- README diperbarui dan dokumen Phase 9 serta ADR ditambahkan.

Yang tidak berubah:

- Batas keamanan URL, DNS, redirect, konten, dan penyimpanan.
- Kontrak provider dan aturan satu website satu file scraper.
- State machine unduhan dan perilaku pause, resume, retry, cancel, delete, recovery.
- Local-first: tanpa akun, backend privat, telemetry, atau cloud.

## Dampak applicationId baru

Mengganti applicationId membuat MediaRo menjadi aplikasi baru di Android. MediaRo tidak melakukan upgrade in-place terhadap instalasi DOLO. Data Room, riwayat, dan file unduhan milik instalasi lama tidak otomatis dibaca MediaRo. File lama tetap berada di perangkat dan dapat dibuka melalui File Manager. Ini adalah konsekuensi yang diterima dari rebranding, bukan bug.

Keystone path dan nama database baru juga memastikan tidak ada pencampuran state antara aplikasi lama dan baru.

## Arsitektur

MediaRo memakai satu bahasa produksi, Kotlin, dengan pemisahan lapisan berikut:

- `ui`: Jetpack Compose, Material 3, navigasi, state layar, dan komponen desain.
- `domain`: model unduhan, media, status, error, state machine, dan kontrak repository.
- `data`: implementasi Room, DataStore, OkHttp, jsoup, scraper per platform, ekstraksi media, penyimpanan, notifikasi, scheduler, dan kriptografi.
- `di`: perakitan dependency pada `AppContainer`.

Alur utama:

1. Input URL dibaca dan dinormalisasi secara lokal.
2. Platform dan jenis konten dideteksi melalui katalog dan parser URL.
3. Setelah pengguna meminta metadata, halaman publik diambil melalui HTTPS dengan validasi DNS dan redirect.
4. Parser metadata dan extractor platform menghasilkan kandidat media.
5. Kandidat divalidasi, dideduplikasi, dan dipetakan ke model media.
6. Unduhan memvalidasi ulang URL, DNS, redirect, konten, dan signature sebelum menyimpan.
7. File difinalisasi ke MediaStore atau penyimpanan aplikasi, riwayat disimpan, lalu status menjadi selesai.

Keputusan bahasa dan alasan tidak memakai Rust atau runtime tambahan ada di [ADR 0001](adr/0001-kotlin-only-core.md). Keputusan tidak memakai layanan ekstraksi pihak ketiga ada di [ADR 0002](adr/0002-no-third-party-extractor.md).

## Provider architecture

Setiap website atau sumber memiliki file scraper sendiri di `data/scraper/adapter/`:

- `TikTokScraper.kt`
- `InstagramScraper.kt`
- `YouTubeScraper.kt`
- `XScraper.kt`
- `RedditScraper.kt`
- `FacebookScraper.kt`
- `PinterestScraper.kt`
- `GenericMetadataScraper.kt`

Aturan yang dipertahankan:

- Satu file hanya memuat logika website atau provider tersebut.
- Core engine tidak memuat logika website spesifik.
- File bersama hanya untuk kontrak, registry, transport, parser umum, URL safety, dan model.
- Platform yang tidak memiliki parser khusus tidak didaftarkan seolah-olah didukung. Facebook dan Pinterest memakai jalur generik Open Graph/HTML.

Extractor media platform mengikuti aturan yang sama:

- `TikTokMediaExtractor.kt`
- `InstagramMediaExtractor.kt`
- `YouTubeMediaExtractor.kt`
- `XMediaExtractor.kt`
- `RedditMediaExtractor.kt`

`PlatformMediaExtractorRegistry` hanya mengembalikan extractor untuk platform yang benar-benar memilikinya.

## Extraction contract

Kontrak hasil ekstraksi berada pada `MediaExtractionResult`, `MediaCandidate`, `MediaFormat`, dan `MediaType`. Informasi yang boleh tampil hanya yang benar-benar tersedia dari halaman atau metadata publik. Field yang tidak diketahui tidak diisi dengan data palsu.

Status dan error dibedakan, antara lain:

- metadata tidak tersedia
- media tidak ditemukan
- ekstraksi gagal
- format tidak didukung
- provider tidak tersedia
- kegagalan jaringan
- konten dibatasi atau perlu tindakan pengguna

Kandidat media tetap ditandai sebagai referensi yang belum diverifikasi jaringan sampai proses unduhan memvalidasi ulang semuanya.

## Download lifecycle

State yang dipakai: `QUEUED`, `VALIDATING`, `WAITING_FOR_NETWORK`, `DOWNLOADING`, `PAUSED`, `RETRY_WAIT`, `COMPLETED`, `FAILED`, `CANCELLED`, `NEEDS_USER_ACTION`, dan `INSUFFICIENT_STORAGE`.

Transisi divalidasi satu state machine terpusat. Perilaku utama:

- Antrean maksimal dua unduhan aktif.
- Admission job memeriksa status task di bawah `Mutex` per task.
- Resume memakai byte aktual dan `Range`; server yang tidak mendukung resume ditangani dengan restart aman.
- Retry terbatas dengan backoff, bukan loop tanpa batas.
- Cancel menghapus artefak, riwayat, tujuan, dan URL sumber.
- Delete dibedakan dari cancel dan memakai jalur pembersihan yang sama.
- Outbox `download_cleanup` menyimpan niat pembersihan agar tahan process death.
- Recovery memulihkan task aktif, memverifikasi artefak yang sudah final, dan tidak membuat unduhan duplikat.

## Android storage

Android 10 ke atas memakai `MediaStore.Downloads` dengan `RELATIVE_PATH` `Download/MediaRo/` dan `IS_PENDING` sebagai penanda commit. Android 8 sampai 9 memakai penyimpanan aplikasi `Download/MediaRo/` dan FileProvider. Ekspor memakai Storage Access Framework.

Finalisasi hanya mengubah status menjadi `COMPLETED` setelah ukuran file terverifikasi. Kegagalan ukuran, signature, kapasitas, atau penulisan menghasilkan status gagal dan membersihkan artefak sementara.

## Keamanan

Kontrol yang dipertahankan:

- Hanya HTTPS dan port 443 untuk unduhan.
- Penolakan kredensial di URL, IP literal, localhost, host lokal, dan alamat privat.
- Validasi semua hasil DNS dan penggunaan resolver tervalidasi untuk mencegah DNS rebinding.
- Redirect manual dengan validasi ulang setiap hop.
- Penolakan Content-Type non-media dan validasi signature file.
- Tanpa cookie, proxy, sesi login, atau ekstraksi kredensial.
- URL sumber aktif dienkripsi AES-GCM dengan Android Keystore dan dihapus setelah selesai atau dibatalkan.
- Tidak ada API key atau secret di source code maupun APK.
- Tidak ada akses ke alamat internal melalui URL pengguna.
- Tidak ada DRM bypass, CAPTCHA bypass, paywall bypass, atau pengambilan konten privat tanpa otorisasi.

Status keamanan jaringan: `usesCleartextTraffic=false` dan `network_security_config` menolak cleartext.

## Testing dan verifikasi

Test yang tersedia:

- Unit test untuk URL parsing, katalog platform, DNS safety, redirect, parser metadata, extractor media, deduplikasi, format, state machine, eligibility, retry, content range, engine unduhan, repository, dan storage.
- Integration test berbasis Robolectric dan MockWebServer untuk hubungan detector, scraper, extractor, download engine, dan storage.
- Instrumented test untuk keystore, notifikasi, scheduler, migrasi Room, dan bagian UI.

Perintah verifikasi di lingkungan dengan Android SDK:

```bash
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon assembleDebugAndroidTest
./gradlew --no-daemon lintDebug
./gradlew --no-daemon assembleDebug
./gradlew --no-daemon connectedDebugAndroidTest
```

Status lokal Phase 9:

- Build lokal: NOT VERIFIED, karena tidak ada Android SDK di lingkungan Termux.
- Unit test lokal: NOT VERIFIED.
- Lint lokal: NOT VERIFIED.
- Instrumented test lokal: NOT VERIFIED.
- Pemeriksaan statis yang benar-benar dijalankan: XML resource dapat diparse, YAML workflow dapat diparse, package Kotlin sesuai path, tidak ada referensi identitas lama di luar arsip dokumen, dan `git diff --check` bersih.

Hasil CI yang benar-benar tersedia pada branch `feature/phase-9-mediaro`:

- Android CI run `47491556278`: success. Mencakup unit test, kompilasi instrumented test, ekspor dan upload schema Room, lint, build debug APK, verifikasi identitas APK, dan upload artifact.
- CodeQL run `47491556314`: success untuk Kotlin dan Java.
- APK artifact `mediaro-debug-apk` diperiksa ulang dengan `aapt`: `package: name='id.my.mediaro' versionCode='2' versionName='0.2.0'`, `application-label:'MediaRo'`, launcher `id.my.mediaro.MainActivity`.
- SHA-256 APK debug: `215978713173b033d20891cb58268469d69a02bca3f03bfb1ad242d15eb64d61`.
- Ukuran APK debug: 15.721.858 byte.

Eksekusi emulator tidak dijalankan pada runner GitHub-hosted karena tidak ada `/dev/kvm`. Instrumented test dikompilasi di CI dan dijalankan manual pada perangkat atau emulator lokal. Tidak ada klaim bahwa instrumented test dieksekusi di CI.

## Keterbatasan yang belum terselesaikan

- Verifikasi perangkat fisik untuk MediaStore, FileProvider, OEM, dan batasan baterai belum dijalankan pada build MediaRo.
- Migrasi data dari instalasi DOLO tidak didukung karena applicationId berubah.
- Provider publik dapat berubah, membatasi akses, atau memakai URL bertanda tangan yang kedaluwarsa. Tidak ada jaminan semua platform selalu berhasil.
- HLS/DASH tetap hanya dikenali sebagai manifest dan tidak digabung atau diunduh langsung.
- Tidak ada backend, akun, cloud, telemetry, atau layanan ekstraksi pihak ketiga.
- CodeQL dan CI sudah diverifikasi pada branch ini. Rincian bukti ada di [PHASE-9-QA-REPORT.md](PHASE-9-QA-REPORT.md).
