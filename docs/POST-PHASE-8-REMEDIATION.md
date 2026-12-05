# Pengerasan Pasca-Phase 8

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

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

**Temuan.** `DownloadEngine.ensureCapacity` menangkap `IOException` dari `storage.availableBytes()` lalu kembali tanpa error. Unduhan tetap berjalan ketika kapasitas tidak dapat diperiksa. Pemeriksaan juga tidak dilakukan ketika `Content-Length` tidak diketahui, dan perhitungan byte berpotensi overflow.

**Perbaikan.**

- Kegagalan membaca kapasitas sekarang menghasilkan `DownloadFailure(STORAGE_ERROR)`; unduhan tidak dilanjutkan.
- Kapasitas diperiksa untuk respons dengan panjang diketahui maupun tidak diketahui.
- Pemeriksaan kapasitas berkala memakai byte aktual yang sudah diunduh, bukan hanya metadata awal.
- Penambahan byte unduhan, ambang pemeriksaan berkala, dan `requiredBytes + safety margin` memakai pemeriksaan overflow. Nilai yang mendekati `Long.MAX_VALUE` ditolak sebagai `INSUFFICIENT_STORAGE`, bukan lolos karena overflow.
- Batas 4 GiB dihapus karena tidak memiliki dasar produk. Pengamanan bergantung pada kapasitas perangkat, margin 64 MB, pemeriksaan berkala, dan pemetaan `ENOSPC` ke `INSUFFICIENT_STORAGE`.
- `AndroidDownloadStorage.availableBytes()` sekarang mengukur volume penyimpanan bersama pada Android 10+ dan melempar `IOException` jika statistik penyimpanan gagal, bukan mengembalikan `0` atau memakai volume yang salah diam-diam.

**File.** `DownloadEngine.kt`, `AndroidDownloadStorage.kt`, `DownloadError.kt`.

### P0-2 — Penyimpanan riwayat diabaikan

**Temuan.** Setelah unduhan selesai, `saveHistory` dipanggil di dalam `runCatching` sehingga kegagalan basis data tidak terlihat. File bisa selesai tetapi tidak muncul di riwayat, tanpa status gagal atau mekanisme pemulihan.

**Perbaikan.**

- Riwayat disimpan sebelum transisi `COMPLETED`, sebagai bagian dari jalur sukses.
- Insert yang melempar exception dan update yang mengembalikan `false` atau melempar exception sekarang dianggap gagal. `CancellationException` tetap diteruskan.
- Jika insert gagal karena baris sudah ada, engine mencoba update agar pemanggilan ulang tetap idempotent dan tidak membuat entri duplikat.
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

**Temuan.** Finalisasi MediaStore melepas `IS_PENDING` sebelum memverifikasi ukuran, dan menganggap ukuran `null` atau `0` sebagai cocok. Finalisasi legacy dapat meninggalkan file akhir parsial jika penyalinan gagal, dan ukuran hasil tidak diverifikasi.

**Perbaikan.**

- MediaStore: ukuran dibaca selagi item masih pending, dengan prioritas file descriptor (`statSize`), lalu `OpenableColumns.SIZE`, lalu hitung byte stream tanpa memuat seluruh file ke memori. Jika descriptor dan metadata sama-sama tersedia tetapi berbeda, finalisasi gagal.
- Ukuran yang `null`, `0`, negatif, tidak konsisten, atau tidak dapat dibaca tidak dianggap cocok. File tidak dipublikasikan; item MediaStore dihapus dan error dikembalikan.
- `IS_PENDING` baru diubah ke `0` setelah ukuran terbukti sama dengan `sizeBytes`. Jika update publikasi gagal, item dihapus.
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

**Temuan.** Workflow memakai tag mayor yang dapat berubah, tidak ada CodeQL, dan tidak ada Dependabot. Job emulator pada runner GitHub-hosted Linux gagal setelah 25 detik. Log job mencatat `You're running a Linux VM where hardware acceleration is not available`, lalu `adb -s emulator-5554 emu kill` gagal dengan `error: could not connect to TCP port 5554: Connection refused`; runner hosted tersebut tidak mengekspos `/dev/kvm`.

**Perbaikan.**

- Semua action di `android-ci.yml` dikunci ke commit SHA dengan komentar versi.
- Checkout memakai `persist-credentials: false`.
- Ditambahkan workflow CodeQL untuk Kotlin/Java.
- Ditambahkan konfigurasi Dependabot untuk Gradle dan GitHub Actions.
- Job eksekusi emulator dihapus dari CI hosted setelah kegagalan 25 detik dengan log `You're running a Linux VM where hardware acceleration is not available` dan `adb ... emu kill` gagal `Connection refused`; kode instrumented test tetap dikompilasi melalui `assembleDebugAndroidTest`. Eksekusi `connectedDebugAndroidTest` dilakukan lokal pada perangkat/emulator dengan akselerasi perangkat keras.

**File.** `.github/workflows/android-ci.yml`, `.github/workflows/codeql.yml`, `.github/dependabot.yml`.

## Test yang ditambahkan atau diperbarui

Pada `DownloadEngineTest`:

- `capacityProbeFailureStopsDownload` — kegagalan pemeriksaan kapasitas menghentikan unduhan sebelum file dibuat.
- `checksCapacityWhenResponseLengthIsUnknown` — respons tanpa panjang dikenal tetap memeriksa kapasitas.
- `rechecksCapacityWhileTransferIsRunning` — kapasitas diperiksa ulang saat byte aktual melewati ambang.
- `stopsUnknownLengthTransferWhenCapacityDrops` — kapasitas yang menurun di tengah transfer panjang tidak diketahui menghentikan unduhan.
- `diskFullDuringStreamingMarksInsufficientStorageAndCleansPartial` — `ENOSPC` saat streaming dipetakan ke `INSUFFICIENT_STORAGE` dan file parsial dibersihkan.
- `rejectsContentLengthNearLongMaxWithoutOverflow` — panjang mendekati `Long.MAX_VALUE` tidak lolos karena overflow.
- `historyFailureFailsDownloadAndRemovesArtifact` — insert riwayat gagal menggagalkan unduhan dan membersihkan hasil.
- `historyUpdateFailureFailsDownloadAndRemovesArtifact` — update yang mengembalikan `false` dianggap gagal.
- `historyUpdateExceptionFailsDownloadAndRemovesArtifact` — exception saat update dianggap gagal.
- `historyUpdateSuccessCompletesDownload` — update riwayat yang sudah ada tetap menyelesaikan unduhan.
- `cancellationFromHistoryUpdateIsPropagated` — `CancellationException` tidak ditelan.
- `FakeStorage` sekarang dapat mensimulasikan urutan kapasitas dan kegagalan tulis.
- `FakeHistoryRepository` sekarang dapat mensimulasikan insert gagal, update `false`, update exception, dan data awal.

Pada `AndroidDownloadStorageTest`:

- `prepareMediaStoreWritesPendingMetadata` — nama, MIME type, relative path, dan `IS_PENDING=1` ditulis saat prepare.
- `finalizeMediaStoreSucceedsWhenDescriptorSizeMatches` — ukuran descriptor sama dengan ukuran yang diharapkan berhasil dan item dipublikasikan.
- `finalizeMediaStoreFailsWhenActualSizeIsSmaller` dan `...IsLarger` — ukuran tidak cocok gagal dan item dihapus.
- `finalizeMediaStoreUsesMetadataWhenDescriptorIsUnavailable` — metadata dipakai jika descriptor tidak tersedia.
- `finalizeMediaStoreFallsBackToStreamWhenMetadataIsUnavailable` — hitung byte stream dipakai jika descriptor dan metadata tidak tersedia.
- `finalizeMediaStoreFailsWhenOnlyMetadataIsZero` — metadata `0` tidak dianggap cocok.
- `finalizeMediaStoreFailsWhenMetadataDisagreesWithDescriptor` — ukuran yang tidak konsisten gagal.
- `finalizeMediaStoreFailsWhenSizeCannotBeVerified` — ukuran yang tidak dapat diverifikasi gagal.
- `finalizeMediaStoreFailsWhenSizeReadThrows` — kegagalan baca ukuran gagal dan membersihkan item.
- `finalizeMediaStoreDeletesItemWhenPublishFails` — kegagalan publikasi menghapus item.
- `finalizeMediaStoreDeletesItemWhenExpectedSizeIsInvalid` — ukuran yang diharapkan tidak valid menghapus item.
- `finalizedSizeReturnsNullWhileItemIsPending`, `finalizedSizeReturnsPublishedSize`, dan `finalizedSizeReturnsNullWhenPublicationStateIsUnknown` — `finalizedSize` hanya melaporkan artefak yang sudah dipublikasikan.

Jalur Android 8-9 memakai `FileProvider`, sehingga verifikasi prepare/finalize/delete tetap dilakukan pada perangkat atau emulator SDK 28; unit test Robolectric tidak dijadikan bukti untuk jalur ini.

Pada `DownloadEngineTest` (siklus hidup):

- `resumesFinalizedArtifactWithoutRedownloading` — artefak akhir valid menyelesaikan unduhan tanpa transport.
- `cancellationAfterFinalizeIsRecoveredOnNextRun` — pembatalan setelah finalisasi dipulihkan pada eksekusi berikutnya.
- `cancellationAfterHistoryInsertDoesNotDuplicateHistoryOnResume` — insert riwayat yang terulang tidak menggandakan entri.
- `corruptFinalizedArtifactIsRemovedAndRedownloaded` — artefak akhir rusak dihapus dan diunduh ulang.
- `unknownLengthPartialIsNotFinalizedPrematurely` — `.part` berpanjang tidak diketahui tidak difinalisasi.
- `cancellationBeforeFinalizeLeavesNoFinalArtifact` — pembatalan sebelum finalisasi tidak meninggalkan file akhir.

Pada `DownloadCoordinatorTest` (siklus hidup):

- `cancelDeletesHistoryAndClearsDestination` — cancel menghapus riwayat, tujuan, progres, dan URL sumber.
- `cancelCompletedTaskLeavesHistoryAndArtifact` — cancel pada task selesai tidak menghapus apa pun.
- `pauseAfterCompletionKeepsCompleted`, `pauseThenCancelEndsCancelled`, `concurrentPauseAndCancelEndsCancelled` — transisi pause/cancel konsisten.
- `resumeAfterPauseSchedulesOnlyOnce` — resume berulang hanya menjadwalkan sekali.
- `startJobIgnoresTasksThatAreNotQueued`, `startJobDuringPauseIsRejected`, `startJobDuringCancelIsRejected`, `startJobAfterDeleteIsRejected` — admission menolak status/job basi.
- `duplicateStartJobReturnsTheSameActiveJob`, `recoveryDoesNotDuplicateAnActiveJob` — tidak ada eksekusi ganda.
- `cancelStorageFailureKeepsReferencesAndPendingCleanup`, `cancelHistoryFailureKeepsReferencesAndPendingCleanup` — referensi tidak dikosongkan sebelum pembersihan terkonfirmasi.
- `cancelledCleanupIsReprocessedAfterProcessDeath`, `deleteCleanupIsReprocessedAfterProcessDeath`, `deleteFailureAfterHistoryRemovalKeepsTaskAndCleanup` — outbox dipulihkan setelah kegagalan/process death.
- `cancelledTaskWithoutOutboxIsRepairedOnRecovery`, `cleanupRecoveryIsIdempotent` — pembersihan lama dipulihkan dan aman diulang.

Pada `PlatformMediaExtractorsTest`:

- Registry hanya mengembalikan ekstraktor untuk platform dengan parser khusus; Facebook dan Pinterest harus `null`.

Test lama yang relevan tetap dipertahankan, termasuk penyelesaian unduhan valid, resume `206`, penolakan rentang tidak cocok, kegagalan penyimpanan, ketidakcocokan tanda tangan, dan pemakaian jalur generik Facebook/Pinterest.

## Pengerasan siklus unduhan (pause, cancel, process death)

**Temuan.** Finalisasi file dan pembaruan status/riwayat tidak atomik. Pembatalan atau process death setelah file akhir dipublikasikan tetapi sebelum status `COMPLETED` dan riwayat tersimpan dapat meninggalkan file akhir tanpa riwayat, atau riwayat tanpa file. Cancel juga tidak selalu menghapus riwayat dan tidak mereset tujuan/progres. Pada Android 8-9, file akhir lama dan `partialPath` basi dapat tertinggal. `recoverInterrupted` dapat menjadwalkan ulang task yang job-nya masih aktif, dan pause/resume/cancel yang berjalan bersamaan dapat saling menimpa status.

**Perbaikan.**

- Penanda commit tanpa perubahan skema Room: MediaStore memakai `IS_PENDING` (pending = belum commit, published = commit), sedangkan Android 8-9 mencadangkan file tujuan akhir kosong saat `prepare` dan menyimpan URI FileProvider-nya di `destinationUri`, lalu `finalize` menyalin `.part` ke file akhir, memverifikasi ukuran, dan menghapus `.part` sebagai penanda commit.
- `DownloadStorage.finalizedSize` dan `MediaStoreGateway.isPending` memungkinkan engine memeriksa artefak akhir sebelum transfer. Jika ukuran dan signature cocok, unduhan diselesaikan tanpa jaringan; jika finalisasi sudah siap tetapi belum dipublikasikan, artefak difinalisasi; jika artefak akhir rusak, artefak dihapus dan diunduh ulang.
- Pemeriksaan recovery hanya menganggap artefak selesai jika `totalBytes` diketahui dan positif, sehingga `.part` berpanjang tidak diketahui tidak difinalisasi prematur.
- `DownloadCoordinator` menyerialkan pause/resume/retry/cancel/delete per task dengan `Mutex`. Cancel menghapus file, riwayat, tujuan, progres, dan URL sumber; pause mempertahankan artefak yang dapat dilanjutkan; `recoverInterrupted` melewati task yang job-nya masih aktif.
- `finishDownload` menyatukan penyimpanan tujuan, riwayat, dan status akhir; kegagalan di tengah jalur membersihkan artefak dan riwayat agar tidak ada data yatim.

**Batas.** Rekonsiliasi riwayat untuk data lama yang sudah terlanjur tidak konsisten tidak dijalankan otomatis. Perilaku MediaStore/FileProvider tetap perlu diverifikasi pada perangkat Android 10+ dan 8-9.

## Pengerasan admission job dan pembersihan persisten

**Temuan.** `startJob` hanya memeriksa job aktif di map, tanpa memeriksa status task di database. Job JobScheduler/foreground service yang terlambat dapat menjalankan task yang sudah `PAUSED`, `CANCELLED`, `COMPLETED`, atau sudah dihapus. Di sisi lain, `DownloadStorage.delete` tidak mengembalikan hasil, sehingga cancel/delete/`markFailed` dan jalur reset engine dapat mengosongkan `destinationUri`/`partialPath` meskipun penghapusan file gagal atau proses mati di tengah pembersihan. Hasilnya adalah artefak yatim dan referensi yang tidak lagi dapat dipulihkan.

**Perbaikan.**

- `startJob` mendaftarkan `Job` lazy, lalu melakukan admission di bawah `Mutex` per task: hanya status `QUEUED` yang dijalankan, dan job hanya berjalan jika masih menjadi job aktif untuk task tersebut. Job lama yang kalah balapan tidak dapat mengubah task baru.
- `DownloadStorage.delete` mengembalikan `Boolean`; MediaStore diverifikasi dengan query keberadaan sebelum/sesudah delete, FileProvider diverifikasi dari keberadaan file, dan partial diverifikasi setelah delete. `DownloadFileExporter.delete` juga memverifikasi hasil delete.
- Tabel outbox `download_cleanup` (Room v4, migrasi 3-4) menyimpan niat pembersihan (`deleteHistory`, `deleteTask`, `clearSourceUrl`, referensi artefak) sebelum file disentuh. `DownloadCleanupManager` menghapus file, riwayat, lalu referensi/task hanya setelah setiap langkah terkonfirmasi; kegagalan menyisakan outbox dan referensi untuk dicoba lagi.
- `cancel`, `delete`, `markFailed`, dan jalur reset engine memakai manajer ini; `recoverInterrupted` memproses ulang outbox dan memindai task `CANCELLED` yang masih memegang artefak. Delete dan cancel yang gagal kini melaporkan kegagalan, bukan mengosongkan referensi secara diam-diam.
- `FilesScreen` menyerahkan delete ke coordinator sehingga file, riwayat, dan task dibersihkan melalui jalur yang sama.

**Batas.** Outbox menjamin niat pembersihan bertahan, bukan menjamin MediaStore/FileProvider selalu berhasil; kegagalan permanen akan dicoba lagi saat aplikasi berikutnya dibuka. Rekonsiliasi riwayat lama yang sudah tidak konsisten tetap tidak dijalankan otomatis.

## Perilaku yang diharapkan setelah perbaikan

- Unduhan tidak pernah berjalan jika kapasitas tidak dapat diperiksa atau tidak mencukupi.
- Unduhan dengan panjang tidak diketahui tetap memiliki pemeriksaan ruang berkala; tidak ada batas ukuran arbitrer.
- Unduhan yang selesai selalu memiliki entri riwayat; insert gagal, update `false`, dan update exception semuanya menghasilkan status gagal yang konsisten.
- File MediaStore hanya dipublikasikan setelah ukuran terbukti cocok; ukuran yang tidak dapat diverifikasi tidak lolos.
- Halaman Facebook/Pinterest tidak lagi mengklaim ekstraktor platform yang tidak ada.
- Error aksi unduhan terlihat oleh pengguna.
- CI memakai action immutable, menjalankan CodeQL, serta menerima pembaruan dependensi otomatis.

## Risiko dan batas yang belum ditangani

- Verifikasi build, unit test, lint, dan kompilasi instrumented test dijalankan di CI. Eksekusi `connectedDebugAndroidTest` harus dilakukan lokal pada perangkat atau emulator dengan akselerasi perangkat keras. Runner GitHub-hosted Linux yang dipakai sebelumnya tidak mengekspos `/dev/kvm`; log job berhenti dengan `You're running a Linux VM where hardware acceleration is not available` dan `adb ... emu kill` gagal `Connection refused` setelah 25 detik.
- Dependency review belum diaktifkan karena repository belum memiliki snapshot dependency graph Gradle. Untuk mengaktifkannya, tambahkan workflow `gradle/actions/dependency-submission` pada push ke `main` dan pull request, lalu tambahkan job dependency review yang menunggu snapshot tersedia.
- Perubahan perilaku penyimpanan bergantung pada implementasi MediaStore perangkat; verifikasi perangkat Android 10+ dan Android 8-9 tetap diperlukan, termasuk pembacaan file pending sebelum publikasi.
- Rekonsiliasi otomatis riwayat untuk data lama yang tidak konsisten tetap tidak ditambahkan karena dapat menghidupkan kembali entri yang sengaja dihapus pengguna. Yang dipulihkan hanya niat pembersihan yang tercatat dan task `CANCELLED` yang masih memegang artefak.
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
