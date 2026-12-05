# Phase 9 QA Report

Tanggal: 2026-12-05

## Lingkup

Laporan ini mencatat bukti yang benar-benar dikumpulkan untuk Phase 9 MediaRo, yaitu rebranding identitas, pemindahan paket, penyesuaian konfigurasi build, dan verifikasi build serta APK. Laporan ini tidak mengklaim pengujian yang tidak dijalankan.

## Lingkungan

- Perangkat pengembangan: Termux pada Android, tanpa Android SDK dan tanpa emulator.
- Build, unit test, lint, dan instrumented test lokal: NOT VERIFIED.
- CI jarak jauh: GitHub Actions pada repository `prasetyoaldo188-dev/MediaRo`.
- Branch: `feature/phase-9-mediaro`.
- Commit yang diverifikasi: `9e669e84224da2c9f268448270ff59f97c6ef9d2`.
- Pull request: `#4`.

## Pemeriksaan statis

Semua pemeriksaan berikut dijalankan dan lulus di lingkungan lokal:

- Semua file XML di `app/src` dapat diparse.
- Semua file YAML di `.github` dapat diparse.
- Semua deklarasi `package` Kotlin cocok dengan path direktorinya, 211 file, 0 ketidakcocokan.
- Tidak ada referensi `id.prasetyoaldo.dolo`, `Dolo`, atau `dolo` yang tersisa di luar dokumen historis.
- Tidak ada resource `ic_dolo_mark`, `Theme.DOLO`, atau `dolo_window` yang tersisa.
- `git diff --check` bersih.
- Tidak ditemukan logging URL, hardcoded `http://`, atau string yang menyerupai API key atau secret di `app/src/main`.

## Bukti CI

Android CI:

- Run: `47491556278` di https://github.com/prasetyoaldo188-dev/MediaRo/actions/runs/47491556278
- Status: success.
- Langkah yang success: checkout, JDK 17, Gradle, Android SDK, unit test, kompilasi instrumented test, ekspor schema Room, upload schema Room, lint, build debug APK, verifikasi identitas APK, upload artifact.

CodeQL:

- Run: `47491556314` di https://github.com/prasetyoaldo188-dev/MediaRo/actions/runs/47491556314
- Status: success untuk Kotlin dan Java.

## Verifikasi artifact APK

Artifact `mediaro-debug-apk` diunduh dari run Android CI dan diperiksa ulang dengan `aapt`:

- Package: `id.my.mediaro`
- Version code: `2`
- Version name: `0.2.0`
- Application label: `MediaRo`
- Launcher activity: `id.my.mediaro.MainActivity`
- SHA-256: `215978713173b033d20891cb58268469d69a02bca3f03bfb1ad242d15eb64d61`
- Ukuran: 15.721.858 byte

## Cakupan provider

Provider yang memiliki implementasi khusus:

- TikTok
- Instagram
- YouTube
- X
- Reddit

Provider generik:

- Facebook
- Pinterest
- Fallback generik untuk tautan HTTPS yang tidak dikenali.

Tidak ada provider palsu, tidak ada hasil karangan, dan tidak ada layanan ekstraksi pihak ketiga.

## Keamanan

- Tidak ada API key atau secret yang ditanam di APK atau source.
- URL sumber dienkripsi dengan Android Keystore sebelum disimpan.
- Manifest tidak mengaktifkan `usesCleartextTraffic`.
- Provider hanya memakai HTTPS.
- Tidak ada logging URL.

## Tidak diverifikasi

- Pengujian live endpoint provider. Pengujian bergantung pada halaman publik yang dapat berubah dan tidak dijalankan di CI.
- Eksekusi instrumented test pada perangkat atau emulator.
- MediaStore, FileProvider, dan perilaku OEM pada perangkat fisik untuk build ini.
- Release APK bertanda tangan. CI hanya membangun debug APK. Build release bertanda tangan memerlukan keystore dan secret yang belum tersedia, sehingga tidak dibuat.
- Migrasi data dari instalasi DOLO lama. Application ID berubah, sehingga MediaRo adalah instalasi terpisah dan data lama tidak dibaca otomatis.

## Kesimpulan

Rebranding Phase 9 terverifikasi melalui CI untuk kompilasi, unit test, lint, schema Room, dan identitas APK. Kesiapan rilis publik masih bergantung pada pengujian perangkat fisik, pengujian live provider, dan build release bertanda tangan.
