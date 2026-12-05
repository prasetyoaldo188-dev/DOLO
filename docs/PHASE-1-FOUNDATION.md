# Phase 1 — Foundation

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

## Tujuan

Phase 1 membangun fondasi aplikasi Android native DOLO yang stabil, aman, dan siap dikembangkan. Fokus phase ini adalah struktur project, konfigurasi build, identitas aplikasi, antarmuka awal, pengujian dasar, CI, dan dokumentasi.

Phase 1 tidak membangun fitur downloader. Tidak ada scraper, URL detector, media extractor, download manager, queue, riwayat, file manager, database Room, pengaturan lengkap, pusat informasi, update mandatory, pelaporan bug, pengumuman, integrasi media sosial, atau analitik pengguna pada tahap ini.

## Arsitektur awal

DOLO adalah aplikasi local-first dan hybrid online-offline:

- Data pengguna disimpan lokal di perangkat.
- File unduhan disimpan di perangkat.
- Tidak ada backend privat, VPS, Firebase, Supabase, atau database cloud untuk data pribadi.
- Tidak ada akun pengguna.
- Internet hanya dipakai oleh fitur yang membutuhkannya.

Phase 1 tidak menambahkan backend atau layanan cloud apa pun sehingga keputusan arsitektur tersebut tidak terkunci.

Struktur kode saat ini:

- `MainActivity.kt` sebagai entry point Compose.
- `ui/home/HomeScreen.kt` sebagai halaman awal.
- `ui/theme/` sebagai fondasi tema light dan dark.
- `core/` dan `navigation/` belum dibuat karena belum ada kode nyata yang membutuhkannya.

## Identitas aplikasi

| Item | Nilai |
| --- | --- |
| Nama | DOLO |
| Nama lengkap | DOLO — Social Downloader |
| Application ID | `id.prasetyoaldo.dolo` |
| Namespace | `id.prasetyoaldo.dolo` |
| versionName | `0.1.0` |
| versionCode | `1` |
| minSdk | 26 |
| targetSdk | 37 |
| compileSdk | 37.1 |

Application ID adalah identitas permanen. Jangan mengubahnya setelah aplikasi dipakai untuk distribusi.

## Struktur project

```text
DOLO/
├── .github/
│   └── workflows/
│       └── android-ci.yml
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/id/prasetyoaldo/dolo/
│       │   │   ├── MainActivity.kt
│       │   │   └── ui/
│       │   │       ├── home/HomeScreen.kt
│       │   │       └── theme/
│       │   │           ├── Color.kt
│       │   │           ├── Theme.kt
│       │   │           └── Type.kt
│       │   └── res/
│       │       ├── drawable/
│       │       ├── mipmap-anydpi-v26/
│       │       ├── values/
│       │       └── values-night/
│       ├── test/java/id/prasetyoaldo/dolo/AppIdentityTest.kt
│       └── androidTest/java/id/prasetyoaldo/dolo/MainActivityTest.kt
├── docs/PHASE-1-FOUNDATION.md
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── settings.gradle.kts
└── README.md
```

## Konfigurasi build

- Gradle Kotlin DSL digunakan di seluruh build script.
- Versi dependency dikunci di `gradle/libs.versions.toml`.
- Android Gradle Plugin 9.5.3 menggunakan built-in Kotlin, sehingga plugin `org.jetbrains.kotlin.android` tidak diterapkan.
- Compose Compiler disediakan oleh `org.jetbrains.kotlin.plugin.compose` versi 2.4.21.
- Gradle Wrapper menggunakan Gradle 9.6.0.
- JDK 17 digunakan untuk kompilasi.
- Build tidak bergantung pada konfigurasi rahasia lokal.

Perintah build:

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

Debug APK berada di `app/build/outputs/apk/debug/app-debug.apk`.

## Permission dan manifest

AndroidManifest hanya mendeklarasikan:

- `android.permission.INTERNET`
- `android.permission.ACCESS_NETWORK_STATE`

Keduanya disiapkan untuk fitur online pada fase berikutnya. Tidak ada permission penyimpanan luas. Aplikasi menetapkan `android:allowBackup="false"` agar data lokal tidak otomatis dicadangkan ke cloud.

## Pengujian

Unit test:

- `AppIdentityTest` memverifikasi Application ID, versionName, dan versionCode melalui `BuildConfig`.

Instrumented test:

- `MainActivityTest` membuka `MainActivity` dan memverifikasi elemen identitas serta status fondasi tampil.

Perintah:

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## CI

Workflow `android-ci.yml` berjalan pada push dan pull request ke `main`, serta dapat dijalankan manual. Workflow menyiapkan JDK 17, Gradle, dan Android SDK 37.1, lalu menjalankan unit test, lint, build debug APK, dan mengunggah APK sebagai artifact.

## Kriteria penyelesaian

- [x] Struktur project Android native dengan Kotlin dan Jetpack Compose.
- [x] Material 3 dan tema light/dark.
- [x] Identitas aplikasi sesuai ketentuan.
- [x] AndroidManifest minimal dan aman.
- [x] Gradle Wrapper tersedia.
- [x] Unit test dan instrumented test dasar.
- [x] Workflow GitHub Actions.
- [x] Dokumentasi project.
- [x] Build, lint, dan unit test terverifikasi di CI.
- [x] Debug APK berhasil dibuat dan diunggah sebagai artifact.

## Catatan verifikasi

Workflow CI berhasil pada commit `a14f8f5`:

- Unit test: berhasil.
- Lint: berhasil.
- Build debug APK: berhasil.
- Verifikasi identitas APK (`id.prasetyoaldo.dolo`, versionCode 1, versionName 0.1.0): berhasil.
- Artifact `dolo-debug-apk` berhasil diunggah.

Instrumented test sudah tersedia di `app/src/androidTest`, tetapi belum dijalankan di CI karena workflow tidak menyediakan emulator.

## Batasan lingkungan implementasi

Implementasi dilakukan pada lingkungan Termux tanpa Android SDK lokal. Verifikasi build, lint, unit test, dan pembuatan APK dilakukan melalui GitHub Actions yang menyediakan JDK 17 dan Android SDK 37.1.
