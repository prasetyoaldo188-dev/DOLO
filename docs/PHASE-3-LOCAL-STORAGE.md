# Phase 3 — Local Storage System

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

Phase 3 menambahkan penyimpanan lokal untuk metadata unduhan dan preferensi tema. Phase ini tidak menambahkan fitur pengunduhan, ekstraksi media, pemindaian file, akun, backend, cloud, analytics, atau permission baru.

## Tujuan

- Menyimpan metadata media di Room Database tanpa menyimpan file media atau kredensial.
- Menyimpan pilihan tema di Preferences DataStore agar bertahan setelah aplikasi ditutup.
- Memisahkan UI, domain, dan data melalui repository dan manual dependency injection.
- Menyediakan test Room dan DataStore yang benar-benar dijalankan di CI.

## Non-tujuan

- Belum ada integrasi data riwayat ke layar Unduhan atau File Saya.
- Belum ada downloader, resolver tautan, atau ekstraktor media.
- Belum ada enkripsi database. `allowBackup` tetap `false`, tetapi ini bukan pengganti enkripsi.
- Belum ada migrasi versi database karena versi awal masih 1.

## Arsitektur

```text
UI Compose
  ├── SettingsScreen / DoloApp
  └── mengamati SettingsRepository
Domain
  ├── DownloadedMedia
  ├── MediaType
  ├── ThemeMode
  ├── DownloadHistoryRepository
  └── SettingsRepository
Data
  ├── Room: DownloadHistoryEntity, DownloadHistoryDao, DoloDatabase
  ├── DataStore: ThemePreferencesDataSource
  └── implementasi repository
DI
  └── AppContainer dimiliki DoloApplication
```

Aturan dependensi:

- UI bergantung pada domain, bukan DAO atau DataStore.
- Domain tidak bergantung pada Android atau Room.
- Implementasi data memetakan entity ke model domain.
- `AppContainer` membuat satu instance database dan satu instance DataStore untuk proses aplikasi.

## Room Database

- Nama database: `dolo_local.db`
- Versi: `1`
- Schema export: aktif
- Lokasi schema: `app/schemas/`
- Tidak memakai `fallbackToDestructiveMigration()`.

Tabel `download_history`:

| Kolom | Tipe | Aturan |
| --- | --- | --- |
| `id` | TEXT | Primary key, UUID, tidak kosong |
| `displayName` | TEXT | Tidak kosong |
| `sourceHost` | TEXT nullable | Host saja, tanpa skema atau path |
| `mediaType` | TEXT | `video`, `audio`, `image`, atau `other` |
| `mimeType` | TEXT nullable | Tidak boleh string kosong |
| `contentUri` | TEXT | URI MediaStore/SAF, tidak kosong |
| `sizeBytes` | INTEGER nullable | Tidak negatif |
| `createdAtEpochMillis` | INTEGER | Tidak negatif, diindeks untuk urutan |

Operasi DAO:

- `observeAll()` mengembalikan `Flow` terurut dari yang terbaru.
- `getById(id)` mengambil satu baris.
- `insert(entity)` memakai `OnConflictStrategy.ABORT` agar primary key duplikat tidak ditimpa diam-diam.
- `update(entity)` mengubah baris yang sudah ada.
- `deleteById(id)` menghapus satu baris.
- `clear()` menghapus seluruh riwayat.

Repository memvalidasi ID dan model domain sebelum operasi. UI tidak boleh mengakses DAO secara langsung.

## Preferences DataStore

- Nama file: `dolo_settings.preferences_pb`
- Key: `theme_mode`
- Nilai: `system`, `light`, atau `dark`
- Default: `system`
- Nilai tidak dikenal dibaca sebagai `system`.
- `IOException` saat membaca menghasilkan preferensi kosong, sehingga tema kembali ke `system`.
- `CancellationException` tidak ditelan.
- Penulisan dilakukan dari coroutine; tidak ada `runBlocking`, `GlobalScope`, atau disk I/O di Main Thread.

`ThemePreferencesDataSource` menerima instance `DataStore<Preferences>` agar bisa diuji dengan file sementara atau implementasi palsu.

## Dependency injection

`DoloApplication` membuat `AppContainer` saat proses aplikasi dimulai. Container menyediakan:

- `DownloadHistoryRepository`
- `SettingsRepository`

Tidak ada Hilt atau framework DI lain. `MainActivity` meneruskan `SettingsRepository` ke `DoloApp`. Pilihan tema langsung diterapkan melalui state Compose dan disimpan secara asynchronous.

## Keamanan dan privasi

- Metadata disimpan lokal di perangkat.
- File media tidak disalin ke database.
- Tidak ada raw filesystem path, URL lengkap dengan query/token, cookie, password, authorization header, atau access token.
- `sourceHost` hanya menyimpan host.
- `android:allowBackup="false"` dipertahankan.
- Permission aplikasi tidak berubah: hanya `INTERNET` dan `ACCESS_NETWORK_STATE`.
- Database belum terenkripsi; jangan mengklaim sebaliknya.

## Strategi file media

Phase 3 hanya menyimpan `contentUri`. File media nantinya disimpan melalui MediaStore atau Storage Access Framework. Aplikasi tidak boleh mengandalkan path filesystem mentah dan tidak menambahkan izin penyimpanan luas tanpa kebutuhan yang jelas.

## Testing

Unit test berjalan di JVM dengan Robolectric pada SDK 35 agar tetap kompatibel dengan JDK 17. Cakupan:

- Validasi model domain dan pemetaan nilai enum.
- Room: insert, baca, Flow observasi, update, delete, clear, duplicate key, dan data yang bertahan setelah database ditutup lalu dibuka kembali.
- DataStore: default, penyimpanan setiap mode, nilai tidak valid, persistensi setelah DataStore dibuat ulang, kegagalan baca, propagasi kegagalan tulis, dan `CancellationException`.
- Instrumented test memeriksa tema terpilih tetap aktif setelah activity dibuat ulang. Test ini memerlukan emulator/perangkat dan tidak dijalankan oleh workflow CI saat ini.

Perintah lokal:

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

Test UI di perangkat/emulator:

```bash
./gradlew connectedDebugAndroidTest
```

## Migration policy

Versi database berikutnya wajib menaikkan `version`, menambahkan `Migration`, menulis migration test, dan memperbarui schema yang di-commit. Dilarang menghapus database pengguna atau memakai fallback destruktif.

## Batasan saat ini

- Data riwayat belum ditampilkan di UI.
- Belum ada operasi file media.
- Belum ada migrasi karena baru versi 1.
- Test instrumented belum menjadi bagian CI.
