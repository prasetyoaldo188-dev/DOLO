# DOLO — Social Downloader

DOLO adalah aplikasi Android native untuk menyimpan media sosial ke perangkat. Aplikasi ini dirancang **local-first** dan **hybrid online-offline**: data pengguna dan file unduhan tetap di perangkat, tanpa akun, tanpa backend privat, dan tanpa database cloud.

Phase 1 membangun fondasi project yang bersih, aman, dan siap dikembangkan. Phase 2 membangun sistem antarmuka dan pengalaman pengguna untuk empat layar utama. Fitur pengunduhan belum diimplementasikan pada tahap ini.

## Status pengembangan

- Phase 1 — Foundation: selesai dan terverifikasi CI (unit test, lint, dan debug APK).
- Phase 2 — UI/UX design system: implemented. Material 3, empat layar, navigasi bawah, tema terang/gelap, empty state, dan dokumentasi desain tersedia.
- Fitur analisis tautan, ekstraksi media, unduhan, riwayat, dan pengelolaan file: belum aktif.

Antarmuka Phase 2 tidak menampilkan data palsu. Tombol analisis tautan sengaja dinonaktifkan dan dijelaskan sampai fitur pemrosesan benar-benar tersedia.

## Prinsip arsitektur

- Data pengguna disimpan secara lokal di perangkat.
- File unduhan disimpan di perangkat.
- Tidak ada private backend, VPS, Firebase, Supabase, atau database cloud.
- Tidak ada sistem akun pengguna.
- Internet hanya digunakan oleh fitur yang memang membutuhkannya.
- Permission mengikuti prinsip least privilege.
- Pengelolaan file pada fase berikutnya memprioritaskan MediaStore dan Storage Access Framework.

## Teknologi

| Komponen | Versi |
| --- | --- |
| Bahasa | Kotlin 2.4.21 (built-in Kotlin AGP) |
| Android Gradle Plugin | 9.5.3 |
| Gradle | 9.6.0 |
| UI | Jetpack Compose + Material 3 |
| Compose BOM | 2026.12.00 |
| compileSdk | 37.1 |
| targetSdk | 37 |
| minSdk | 26 (Android 8.0) |
| Java toolchain | JDK 17 |
| Unit test | JUnit 4.13.2 |
| Instrumented test | AndroidX Test + Compose UI Test |
| CI | GitHub Actions |

Versi dependency dikunci melalui `gradle/libs.versions.toml`.

## Identitas aplikasi

- Nama: **DOLO**
- Nama lengkap: **DOLO — Social Downloader**
- Application ID: `id.prasetyoaldo.dolo`
- Namespace: `id.prasetyoaldo.dolo`
- versionName: `0.1.0`
- versionCode: `1`

Application ID bersifat permanen dan tidak boleh diubah setelah aplikasi didistribusikan.

## Navigasi dan layar

Navigasi utama menggunakan bottom navigation dengan empat destinasi yang semuanya tersedia:

1. **Beranda** — input tautan, tombol tempel, penjelasan status fitur, catatan privasi, dan ringkasan fitur yang sedang disiapkan.
2. **Unduhan** — filter Semua/Aktif/Selesai/Gagal dan empty state yang berubah sesuai filter.
3. **File Saya** — filter Semua/Video/Audio/Gambar dan empty state sesuai jenis file.
4. **Pengaturan** — pemilih tema Sistem/Terang/Gelap, dialog kebijakan privasi, izin aplikasi, bantuan, dan informasi versi.

Perilaku navigasi:

- Destinasi aktif ditandai dengan indikator, warna, dan label.
- State layar disimpan selama perpindahan tab menggunakan `rememberSaveableStateHolder`.
- Tombol kembali dari tab selain Beranda mengembalikan pengguna ke Beranda.
- Pilihan tema berlaku langsung dan disimpan selama sesi aplikasi. Belum ada DataStore atau penyimpanan persisten.

## Design system

- Palet utama berasal dari identitas teal DOLO `#00696B`, dengan aksen teal terang pada mode gelap.
- Warna semantik Material 3 mencakup background, surface, surface container, outline, primary, secondary, dan error.
- Tipografi memakai font sistem dengan skala display, headline, title, body, dan label.
- Radius dibatasi pada 6, 10, 14, 20, dan 28 dp; chip filter menggunakan bentuk kapsul karena fungsi seleksinya.
- Komponen bersama: top bar, bottom bar, card, section header, icon tile, status tag, info row, action row, filter chip, empty state, dan dialog informasi.
- Ikon berupa vector drawable kustom; tidak memakai library ikon tambahan.
- Tidak ada gradient dekoratif, glassmorphism, glow, emoji, atau data contoh palsu.
- Kontras teks dan batas kontrol mengikuti WCAG AA; target sentuh utama minimal 48 dp.
- Layout memakai lebar maksimum 680 dp, scroll vertikal, safe inset, dan `imePadding` agar tetap nyaman di layar sempit maupun lebar.

Detail keputusan desain ada di [docs/PHASE-2-UI-UX-DESIGN-SYSTEM.md](docs/PHASE-2-UI-UX-DESIGN-SYSTEM.md).

## Struktur project

```text
DOLO/
├── .github/workflows/android-ci.yml
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/id/prasetyoaldo/dolo/
│       │   │   ├── MainActivity.kt
│       │   │   └── ui/
│       │   │       ├── DoloApp.kt
│       │   │       ├── components/DoloComponents.kt
│       │   │       ├── navigation/DoloDestination.kt
│       │   │       ├── screens/
│       │   │       │   ├── home/HomeScreen.kt
│       │   │       │   ├── downloads/DownloadsScreen.kt
│       │   │       │   ├── files/FilesScreen.kt
│       │   │       │   └── settings/SettingsScreen.kt
│       │   │       └── theme/
│       │   │           ├── Color.kt
│       │   │           ├── Shape.kt
│       │   │           ├── Theme.kt
│       │   │           ├── ThemeMode.kt
│       │   │           └── Type.kt
│       │   └── res/
│       │       ├── drawable/
│       │       ├── mipmap-anydpi-v26/
│       │       ├── values/
│       │       └── values-night/
│       ├── test/java/id/prasetyoaldo/dolo/
│       │   ├── AppIdentityTest.kt
│       │   └── ui/navigation/DoloDestinationTest.kt
│       └── androidTest/java/id/prasetyoaldo/dolo/MainActivityTest.kt
├── docs/
│   ├── PHASE-1-FOUNDATION.md
│   └── PHASE-2-UI-UX-DESIGN-SYSTEM.md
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

## Cara membuka project

1. Install Android Studio versi terbaru yang mendukung Android Gradle Plugin 9.5.
2. Buka folder root project DOLO.
3. Biarkan Gradle menyinkronkan dependency.
4. Pastikan SDK Platform 37.1 dan Build Tools 37.0.0 terpasang.
5. Jalankan konfigurasi `app` pada emulator atau perangkat dengan Android 8.0 ke atas.

## Cara menjalankan build

Prasyarat: JDK 17 dan Android SDK dengan platform 37.1 serta build tools 37.0.0.

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

Debug APK dihasilkan di:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Untuk menjalankan instrumented test diperlukan emulator atau perangkat fisik:

```bash
./gradlew connectedDebugAndroidTest
```

## CI

Workflow `.github/workflows/android-ci.yml` berjalan pada push dan pull request ke branch `main`. Workflow tersebut:

1. Checkout repository.
2. Menyiapkan JDK 17.
3. Menyiapkan Gradle.
4. Menyiapkan Android SDK 37.1.
5. Menjalankan unit test.
6. Menjalankan lint.
7. Membuat debug APK.
8. Memverifikasi identitas APK.
9. Mengunggah debug APK sebagai artifact.

Workflow menggunakan permission `contents: read` dan tidak membutuhkan secret. Status workflow dapat dilihat di halaman [Actions](https://github.com/prasetyoaldo188-dev/DOLO/actions).

## Dokumentasi

- [docs/PHASE-1-FOUNDATION.md](docs/PHASE-1-FOUNDATION.md)
- [docs/PHASE-2-UI-UX-DESIGN-SYSTEM.md](docs/PHASE-2-UI-UX-DESIGN-SYSTEM.md)
