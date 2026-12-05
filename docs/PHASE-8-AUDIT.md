# Phase 8 — Audit Download Manager

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

## Ringkasan

- Kode yang diaudit: `16f70b8d81f0d20464d57928f8ebfc4d65d0ee18` (`test: handle absent notification actions`).
- CI: run [47298750660](https://github.com/prasetyoaldo188-dev/DOLO/actions/runs/47298750660), status `success`.
- Hasil audit: **38 PASS, 3 PARTIAL, 0 FAIL**.
- Tidak ada perubahan identitas: `applicationId` dan `namespace` tetap `id.prasetyoaldo.dolo`, repo tetap `DOLO`, folder tetap `~/apk-dolo`.
- Phase 1–7 tidak dihapus, di-rename, atau di-rebranding.

## Bukti verifikasi

### GitHub Actions

Job `Build and test` berhasil untuk:

1. `testDebugUnitTest`.
2. `assembleDebugAndroidTest`.
3. Ekspor dan upload schema Room.
4. `lintDebug`.
5. `assembleDebug`.
6. Verifikasi identitas APK (`id.prasetyoaldo.dolo`, versionCode 1, versionName 0.1.0).
7. Upload artifact APK.

Job `Instrumented tests (emulator)` berhasil pada emulator Android API 34, target `google_apis`, arsitektur `x86_64`.

Hasil XML instrumented test:

| Suite | Jumlah | Gagal |
|---|---:|---:|
| `DoloMediaCandidatesSectionTest` | 1 | 0 |
| `MainActivityTest` | 3 | 0 |
| `KeystoreUrlCipherTest` | 2 | 0 |
| `DownloadNotificationInstrumentedTest` | 3 | 0 |
| `DownloadSchedulerInstrumentedTest` | 1 | 0 |
| `DoloMigrationTest` | 2 | 0 |
| **Total** | **12** | **0** |

### Fingerprint APK dan database

- APK debug: `15.705.053` byte.
- SHA-256 APK: `c877f587e76248316258e36fe890a7f19d7f3d73b09543f5c1a013f8a3befbd1`.
- Room schema v3 identity hash: `76ed929ae8e7927bb75ca6a342d54b89` (tidak berubah).
- Schema v1, v2, dan v3 tersedia di `app/schemas/id.prasetyoaldo.dolo.data.local.database.DoloDatabase/`.

## Audit 41 butir

| No | Butir | Status | Bukti |
|---:|---|---|---|
| 1 | `applicationId` dan `namespace` tetap `id.prasetyoaldo.dolo` | PASS | `app/build.gradle.kts`; langkah CI `Verify APK identity`. |
| 2 | Nama repo tetap `DOLO` dan folder kerja tetap `~/apk-dolo` | PASS | Remote `prasetyoaldo188-dev/DOLO`, branch `main`, folder lokal. |
| 3 | Phase 1–7 tidak dihapus atau dirusak | PASS | Riwayat commit dan struktur modul Phase 1–7 tetap ada. |
| 4 | Tidak ada rebranding, rename package, atau ganti identitas | PASS | Manifest, namespace, applicationId, dan judul repo tidak berubah. |
| 5 | Dokumentasi Phase 8 dan prosedur device test tersedia | PASS | `docs/PHASE-8-DOWNLOAD-MANAGER.md`, `docs/PHASE-8-DEVICE-TEST.md`. |
| 6 | Status unduhan dan state machine konsisten | PASS | `DownloadStatus.kt`; `DownloadStateMachineTest`, `DownloadTaskTest`. |
| 7 | Deduplikasi atomik berdasarkan URL, format, dan media | PASS | `DownloadTaskRepositoryImpl`, unique `dedupKey`; `DownloadDeduplicationKeyTest`, `DownloadTaskRepositoryTest`. |
| 8 | Antrean persisten dengan maksimal dua unduhan aktif | PASS | `Semaphore(2)` di `DownloadCoordinator`; `boundsConcurrentExecutionsAndQueuesTheRest`. |
| 9 | Pause, resume, retry, cancel, dan delete berfungsi | PASS | `DownloadCoordinator`; `DownloadCoordinatorTest`, `DownloadStateMachineTest`. |
| 10 | Cancel pada status `FAILED` membersihkan sumber dan artefak | PASS | `DownloadStatus.canCancel`, `DownloadCoordinator.cancel`; `cancelFailedTaskClearsSourceAndCancelsScheduling`. |
| 11 | Task aktif yang terputus dipulihkan menjadi antrean | PASS | `recoverInterrupted`; `recoveryReschedulesValidTaskAndFailsMissingSource`. |
| 12 | Hanya HTTPS port 443 tanpa kredensial di URL | PASS | `DownloadUrlValidator`; `DownloadUrlValidatorTest`. |
| 13 | URL lokal, IP literal, host tanpa dot, dan karakter kontrol ditolak | PASS | `DownloadUrlValidatorTest`, `DownloadEligibilityTest`. |
| 14 | Semua hasil DNS diperiksa; alamat privat/loopback/reserved ditolak | PASS | `IpSafety`, `SafeDns`; `IpSafetyTest`, `SafeDnsTest`. |
| 15 | NAT64 `64:ff9b::/96` hanya menerima IPv4 publik yang valid | PASS | `IpSafetyTest`, `SafeDnsTest`, `SafeHttpFetcherTest`; tidak ada regresi. |
| 16 | Resolver tervalidasi dipakai ulang untuk mencegah DNS rebinding | PASS | `SafeDns`, `SafeHttpFetcher`; test transport dan fetcher. |
| 17 | Redirect manual maksimal lima hop dan divalidasi ulang | PASS | `DownloadRedirectResolver`; test redirect dan `DownloadEngineTest`. |
| 18 | Tidak ada cookie, proxy, atau sesi; encoding identitas dipaksa | PASS | Konfigurasi OkHttp dan interceptor; test HTTP terkait. |
| 19 | URL sumber dienkripsi AES-GCM dengan Keystore lalu dihapus | PASS | `KeystoreUrlCipher`; `KeystoreUrlCipherTest`; pembersihan URL di coordinator. |
| 20 | Content-Type dan Content-Encoding non-media ditolak | PASS | `DownloadContentValidator`, `MediaSignatureValidator`; test validator. |
| 21 | Status HTTP dan tautan kedaluwarsa dipetakan ke kebijakan yang benar | PASS | `DownloadEngineTest`; status `NEEDS_USER_ACTION` untuk akses yang perlu tindakan pengguna. |
| 22 | Resume memakai ukuran file aktual dan mengirim `Range` | PASS | `DownloadEngine`; test resume 206 dengan partial file dan ETag. |
| 23 | Respons 206 wajib cocok dengan `Content-Range` dan panjang aktual | PASS | Validasi panjang `Content-Range` di `DownloadEngine`; test mismatch panjang. |
| 24 | Respons 200 saat offset, 416, dan perubahan ETag/metadata memicu restart | PASS | `DownloadEngineTest` untuk restart dan validasi metadata. |
| 25 | Retry maksimal tiga, backoff, `Retry-After`, dan tanpa retry untuk 401/403 | PASS | `DownloadRetryPolicy`; `DownloadRetryPolicyTest`, `DownloadEngineTest`. |
| 26 | Signature file divalidasi sebelum finalisasi | PASS | `MediaSignatureValidator`; `MediaSignatureValidatorTest`. |
| 27 | Kapasitas diperiksa sebelum dan selama transfer | PASS | `AndroidDownloadStorage`, `DownloadEngine`; test storage failure dan kapasitas. |
| 28 | MediaStore memakai file pending lalu final pada Android 10+ | PASS | `AndroidDownloadStorage`; prosedur device test tersedia. |
| 29 | Android 8–9 memakai penyimpanan aplikasi, FileProvider, dan SAF | PASS | `AndroidDownloadStorage`, manifest FileProvider; prosedur device test tersedia. |
| 30 | Nama file disanitasi, ekstensi aman, dan benturan nama ditangani | PASS | `DownloadFileNameSanitizer`; `DownloadFileNameSanitizerTest`. |
| 31 | Kegagalan permanen membersihkan artefak dan mereset progres | PASS | `DownloadEngine`, `DownloadCoordinator`; test storage failure dan cleanup. |
| 32 | Finalisasi membuat riwayat dan menghapus URL sumber dari task | PASS | `DownloadEngine`, repository history; test finalisasi dan `clearSourceUrl`. |
| 33 | Kanal notifikasi, progres byte, dan indeterminate berfungsi | PASS | `DownloadNotificationManager`; `createsChannelAndPostsAndCancelsProgressNotification`. |
| 34 | Aksi notifikasi sesuai status, termasuk retry dan cancel pada `FAILED` | PASS | `DownloadNotificationManager`; `exposesActionsForTheCurrentStatus`. |
| 35 | Penolakan izin `POST_NOTIFICATIONS` tidak menghentikan unduhan | PASS | Pemeriksaan izin di notifier; prosedur device test untuk penolakan izin. |
| 36 | JobScheduler user-initiated Android 14+ dan FGS `dataSync` Android 8–13 | PASS | `AndroidDownloadScheduler`, `DownloadJobService`, `DownloadForegroundService`; manifest. |
| 37 | Notifikasi, action receiver, dan scheduler berjalan di emulator | PASS | `DownloadNotificationInstrumentedTest` (3 test), `DownloadSchedulerInstrumentedTest` (1 test). |
| 38 | UI Unduhan/File Saya terhubung ke data dan aksi nyata | PASS | `DownloadsScreen`, `FilesScreen`; `MainActivityTest`, `DoloMediaCandidatesSectionTest`. |
| 39 | Perilaku FGS/OEM/MediaStore pada perangkat fisik | PARTIAL | Emulator API 34 lulus; Redmi 13 Android 16 tidak tersedia, prosedur ada di `docs/PHASE-8-DEVICE-TEST.md`. |
| 40 | Recovery setelah process death dan reboot perangkat | PARTIAL | Unit test recovery lulus; skenario process death/reboot belum dijalankan di perangkat fisik. |
| 41 | Cakupan test agregat dan matriks perangkat | PARTIAL | Unit dan instrumented test lulus; belum ada laporan coverage agregat atau matriks API/perangkat tambahan. |

## Temuan yang diperbaiki

- Validasi panjang `Content-Range` untuk respons 206 agar byte yang diterima benar-benar sesuai dengan rentang yang diminta.
- Dukungan cancel untuk status `FAILED`, `NEEDS_USER_ACTION`, dan `INSUFFICIENT_STORAGE`, sehingga aksi Batal pada notifikasi tidak menjadi no-op.
- Pin `kotlinx-serialization-bom` 1.8.1 agar `MigrationTestHelper` Room 2.8.5 tidak gagal `AbstractMethodError` akibat versi 1.7.3 dari dependensi Lifecycle.
- Test notifikasi menunggu pembaruan asinkron `activeNotifications` dan menangani notifikasi tanpa aksi.
- Migration v1→v3 dan v2→v3 berjalan nyata di emulator dengan `MigrationTestHelper`.

## Batasan

- Verifikasi runtime hanya pada emulator API 34; belum ada bukti untuk API 26, 28, 30, 33, atau 35.
- Perangkat fisik Redmi 13 Android 16 tidak tersedia. Hasil device test tidak diklaim.
- Status PARTIAL bukan FAIL; implementasi dan pengujian otomatis tersedia, tetapi bukti perangkat fisik atau coverage agregat belum lengkap.

## Perintah reproduksi

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebugAndroidTest
./gradlew lintDebug
./gradlew assembleDebug
./gradlew connectedDebugAndroidTest
gh run view 47298750660
```

Prosedur manual ada di `docs/PHASE-8-DEVICE-TEST.md`.
