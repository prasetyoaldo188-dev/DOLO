# Pengerasan Pasca-Phase 8

Dokumen ini mencatat audit dan perbaikan setelah Phase 8 pada branch `maintenance/full-repository-hardening`. Identitas aplikasi tidak berubah: nama **DOLO**, applicationId/namespace `id.prasetyoaldo.dolo`, versionName `0.1.0`, dan versionCode `1`.

## Batas dan status verifikasi

Audit dan perubahan kode dilakukan dari Termux pada perangkat Android. Lingkungan ini tidak memiliki Android SDK, `ANDROID_HOME`, `sdkmanager`, maupun `adb`, sehingga `./gradlew :app:compileDebugKotlin`, unit test, lint, dan instrumented test tidak dapat dijalankan secara lokal. Karena itu:

- Hasil build lokal: **NOT VERIFIED**.
- Hasil unit test lokal: **NOT VERIFIED**.
- Hasil lint lokal: **NOT VERIFIED**.
- Hasil instrumented test lokal: **NOT VERIFIED**.
- Hasil CI GitHub Actions: lihat run terbaru pada branch ini; status hanya dianggap lulus jika log CI tersedia.
- `git diff --check`: bersih.
- XML `strings.xml` dan `AndroidManifest.xml`: berhasil diparse.
- YAML workflow dan Dependabot: berhasil diparse dengan PyYAML.

Tidak ada hasil test atau status CI yang diklaim lulus tanpa bukti. Laporan ini hanya mencatat perubahan kode dan alasan perubahan.

## Temuan dan perbaikan

### P0-1 — Pemeriksaan kapasitas diabaikan

**Temuan.** `DownloadEngine.ensureCapacity` menangkap `IOException` dari `storage.availableBytes()` lalu kembali tanpa error. Unduhan tetap berjalan ketika kapasitas tidak dapat diperiksa. Pemeriksaan juga tidak dilakukan ketika `Content-Length` tidak diketahui, dan tidak ada batas ukuran transfer.

**Perbaikan.**

- Kegagalan membaca kapasitas sekarang menghasilkan `DownloadFailure(STORAGE_ERROR)`; unduhan tidak dilanjutkan.
- Kapasitas diperiksa untuk respons dengan panjang diketahui maupun tidak diketahui.
- Pemeriksaan kapasitas berkala memakai byte aktual yang sudah diunduh, bukan hanya metadata awal.
- Ditambahkan batas ukuran unduhan tunggal 4 GiB dan error baru `DownloadError.FILE_TOO_LARGE`.
- `AndroidDownloadStorage.availableBytes()` sekarang mengukur volume penyimpanan bersama pada Android 10+ dan melempar `IOException` jika statistik penyimpanan gagal, bukan mengembalikan `0` atau memakai volume yang salah diam-diam.

**File.** `DownloadEngine.kt`, `AndroidDownloadStorage.kt`, `DownloadError.kt`.

### P0-2 — Penyimpanan riwayat diabaikan

**Temuan.** Setelah unduhan selesai, `saveHistory` dipanggil di dalam `runCatching` sehingga kegagalan basis data tidak terlihat. File bisa selesai tetapi tidak muncul di riwayat, tanpa status gagal atau mekanisme pemulihan.

**Perbaikan.**

- Riwayat disimpan sebelum transisi `COMPLETED`, sebagai bagian dari jalur sukses.
- Jika riwayat gagal disimpan, unduhan ditandai gagal, file hasil dihapus lewat jalur kegagalan yang sudah ada, dan task dapat dicoba lagi.
- Tujuan akhir diperbarui sebelum riwayat disimpan agar pembersihan file juga benar pada jalur legacy FileProvider.
- `markFailed` membersihkan entri riwayat parsial untuk task yang gagal.

**File.** `DownloadEngine.kt`.

### P0-3 — Status ekstraksi media tidak jujur

**Temuan.** `MediaExtractionEngine` mengubah exception dari ekstraktor platform menjadi `emptyList()`, sehingga `PARSE_ERROR` dan `NO_MEDIA_FOUND` tidak dapat dibedakan. `FacebookMediaExtractor` dan `PinterestMediaExtractor` mengembalikan daftar kosong tetapi didaftarkan seolah-olah mendukung ekstraksi platform.

**Perbaikan.**

- Exception ekstraktor platform dicatat dan menghasilkan `PARSE_ERROR` jika tidak ada kandidat lain.
- Facebook dan Pinterest dihapus dari registry ekstraktor platform. Keduanya tetap dikenali sebagai platform, tetapi media diambil lewat jalur generik Open Graph/HTML.
- File stub `FacebookMediaExtractor.kt` dan `PinterestMediaExtractor.kt` dihapus.
- Test registry diperbarui: hanya TikTok, Instagram, YouTube, X, dan Reddit yang memiliki ekstraktor khusus; Facebook dan Pinterest harus `null`.

**File.** `MediaExtractionEngine.kt`, `PlatformMediaExtractorRegistry.kt`, `PlatformMediaExtractorsTest.kt`.

### P0-4 — Integritas finalisasi penyimpanan

**Temuan.** Finalisasi MediaStore tidak memverifikasi ukuran setelah `IS_PENDING` dilepas. Finalisasi legacy dapat meninggalkan file akhir parsial jika penyalinan gagal, dan ukuran hasil tidak diverifikasi.

**Perbaikan.**

- MediaStore: ukuran file diverifikasi setelah finalisasi; file dihapus dan finalisasi gagal jika ukuran tidak cocok.
- Legacy: file akhir dihapus jika penyalinan gagal; ukuran file akhir harus positif dan sama dengan ukuran sementara sebelum `StoredDownload` dikembalikan.

**File.** `AndroidDownloadStorage.kt`.

### P1 — Error aksi unduhan tidak terlihat

**Temuan.** `DownloadsViewModel` membungkus semua aksi koordinator dengan `runCatching` tanpa umpan balik.

**Perbaikan.** Kegagalan aksi sekarang disimpan pada `StateFlow` dan ditampilkan sebagai pesan singkat di layar Unduhan. `CancellationException` tetap diteruskan.

**File.** `DownloadsViewModel.kt`, `DownloadsScreen.kt`, `strings.xml`.

### P1 — Nama teknologi pada teks pengguna

**Temuan.** Dialog Tentang dan beberapa teks bantuan menyebut nama teknologi implementasi (Jetpack Compose, Material 3, MediaStore, Android Keystore, Storage Access Framework).

**Perbaikan.** Teks pengguna diganti dengan bahasa fungsional. Nama teknologi tetap ada di README dan dokumen teknis, bukan di UI.

**File.** `strings.xml`.

### P1 — Rantai pasok dan CI

**Temuan.** Workflow memakai tag mayor yang dapat berubah, tidak ada CodeQL, dan tidak ada Dependabot. Job emulator pada runner GitHub-hosted Linux gagal karena runner tidak menyediakan KVM.

**Perbaikan.**

- Semua action di `android-ci.yml` dikunci ke commit SHA dengan komentar versi.
- Checkout memakai `persist-credentials: false`.
- Ditambahkan workflow CodeQL untuk Kotlin/Java.
- Ditambahkan konfigurasi Dependabot untuk Gradle dan GitHub Actions.
- Job eksekusi emulator dihapus dari CI hosted; kode instrumented test tetap dikompilasi melalui `assembleDebugAndroidTest`. Eksekusi `connectedDebugAndroidTest` dilakukan lokal pada perangkat/emulator dengan akselerasi perangkat keras.

**File.** `.github/workflows/android-ci.yml`, `.github/workflows/codeql.yml`, `.github/dependabot.yml`.

## Test yang ditambahkan atau diperbarui

Pada `DownloadEngineTest`:

- `capacityProbeFailureStopsDownload` — kegagalan pemeriksaan kapasitas menghentikan unduhan sebelum file dibuat.
- `rejectsDownloadThatExceedsMaximumSize` — batas ukuran menghasilkan `FILE_TOO_LARGE`.
- `checksCapacityWhenResponseLengthIsUnknown` — respons tanpa panjang dikenal tetap memeriksa kapasitas.
- `historyFailureFailsDownloadAndRemovesArtifact` — kegagalan riwayat menggagalkan unduhan dan membersihkan hasil.
- `FakeStorage` sekarang dapat mensimulasikan kegagalan `availableBytes`.
- `FakeHistoryRepository` sekarang dapat mensimulasikan kegagalan insert.

Pada `PlatformMediaExtractorsTest`:

- Registry hanya mengembalikan ekstraktor untuk platform dengan parser khusus; Facebook dan Pinterest harus `null`.

Test lama yang relevan tetap dipertahankan, termasuk penyelesaian unduhan valid, resume `206`, penolakan rentang tidak cocok, kegagalan penyimpanan, ketidakcocokan tanda tangan, dan pemakaian jalur generik Facebook/Pinterest.

## Perilaku yang diharapkan setelah perbaikan

- Unduhan tidak pernah berjalan jika kapasitas tidak dapat diperiksa atau tidak mencukupi.
- Unduhan dengan panjang tidak diketahui tetap memiliki pemeriksaan ruang dan batas ukuran.
- Unduhan yang selesai selalu memiliki entri riwayat; jika riwayat gagal, status dan file konsisten sebagai gagal.
- Halaman Facebook/Pinterest tidak lagi mengklaim ekstraktor platform yang tidak ada.
- Error aksi unduhan terlihat oleh pengguna.
- CI memakai action immutable, menjalankan CodeQL, serta menerima pembaruan dependensi otomatis.

## Risiko dan batas yang belum ditangani

- Verifikasi build, unit test, lint, dan kompilasi instrumented test dijalankan di CI. Eksekusi `connectedDebugAndroidTest` harus dilakukan lokal pada perangkat/emulator dengan akselerasi perangkat keras karena runner GitHub-hosted Linux tidak menyediakan KVM.
- Dependency review belum diaktifkan karena repository belum memiliki snapshot dependency graph Gradle. Untuk mengaktifkannya, tambahkan workflow `gradle/actions/dependency-submission` pada push ke `main` dan pull request, lalu tambahkan job dependency review yang menunggu snapshot tersedia.
- Perubahan perilaku penyimpanan bergantung pada implementasi MediaStore perangkat; verifikasi perangkat Android 10+ dan Android 8-9 tetap diperlukan.
- Batas 4 GiB adalah kebijakan produk, bukan batas teknis platform. Nilai dapat disesuaikan di `DownloadEngine.MAX_DOWNLOAD_BYTES`.
- Rekonsiliasi otomatis riwayat untuk data lama tidak ditambahkan karena dapat menghidupkan kembali entri yang sengaja dihapus pengguna. Perbaikan difokuskan pada jalur sukses baru.
- Izin GitHub, branch protection, signed commits, dan GitHub Releases berada di luar kode dan tidak diklaim berubah.

## Cara memverifikasi

Di lingkungan dengan Android SDK:

```bash
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon lintDebug
./gradlew --no-daemon assembleDebug
./gradlew --no-daemon connectedDebugAndroidTest
```

`Android CI` dan `CodeQL` berjalan melalui GitHub Actions. Hasil sebenarnya hanya diambil dari run terbaru pada branch ini; jangan menandai lulus sebelum log CI tersedia. Eksekusi `connectedDebugAndroidTest` memerlukan perangkat atau emulator lokal dengan akselerasi perangkat keras.
