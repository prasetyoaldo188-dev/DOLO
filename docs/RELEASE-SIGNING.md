# Signed Release APK

Dokumen ini menjelaskan cara menyiapkan secrets, membuat signed release APK, memverifikasi hasilnya, dan menerbitkan release secara manual. Workflow tidak membuat GitHub Release otomatis.

Workflow: `.github/workflows/android-release.yml`

## Prinsip

- Workflow hanya berjalan manual melalui `workflow_dispatch` dan wajib dikonfirmasi dengan input `RELEASE`.
- Build, unit test, dan lint rutin tetap ditangani workflow `Android CI` dan `CodeQL` yang sudah ada.
- Keystore hanya ditulis ke `$RUNNER_TEMP` selama job berjalan, lalu dihapus pada langkah `always()`.
- Keystore tidak diunggah sebagai artifact dan tidak disimpan di repository.
- Password, key password, dan isi keystore tidak pernah dicetak ke log.
- Artifact yang diunggah hanya signed APK dan file SHA-256.
- Workflow tidak membuat release publik tanpa tindakan manual terpisah.

## Secrets yang diperlukan

Tambahkan empat repository secret berikut melalui **Settings → Secrets and variables → Actions → New repository secret**. Jangan mengirim nilai secret melalui chat atau commit.

| Secret | Isi |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Isi file keystore yang di-encode Base64, satu baris tanpa spasi tambahan |
| `ANDROID_KEYSTORE_PASSWORD` | Password keystore |
| `ANDROID_KEY_ALIAS` | Alias key di dalam keystore |
| `ANDROID_KEY_PASSWORD` | Password key untuk alias tersebut |

Untuk keystore bertipe PKCS12, password key biasanya sama dengan password keystore. Jika berbeda, isi sesuai keystore resmi.

## Jika sudah memiliki keystore resmi

Gunakan keystore yang sudah ada. Jangan membuat key baru untuk applicationId `id.my.mediaro` yang sudah dipakai. Key baru akan menghasilkan fingerprint berbeda dan mencegah pembaruan aplikasi yang sudah terpasang.

Periksa alias dan password tanpa menampilkan isi secret:

```bash
keytool -list -keystore /path/keystore-release.jks -alias <alias>
```

## Jika belum memiliki keystore

Buat satu kali, lalu backup. Perintah berikut hanya contoh; gunakan password kuat dari password manager dan isi identitas yang benar.

```bash
keytool -genkeypair -v \
  -keystore keystore-release.p12 \
  -storetype PKCS12 \
  -alias mediaro \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

Jangan menaruh file keystore atau password di repository. `.gitignore` sudah menolak `*.jks`, `*.keystore`, `*.p12`, `*.pem`, dan `keystore.properties`, tetapi tetap periksa sebelum commit.

Backup yang aman:

1. Simpan file keystore dan password di password manager.
2. Simpan minimal dua salinan terenkripsi di lokasi terpisah, misalnya penyimpanan offline dan cloud pribadi terenkripsi.
3. Catat alias, password keystore, dan password key.
4. Jangan membuat ulang keystore jika yang lama masih dapat dipulihkan.
5. Jika kehilangan keystore tanpa Play App Signing, aplikasi tidak dapat diperbarui dengan applicationId yang sama.

## Menyiapkan secret Base64

Linux:

```bash
base64 -w0 keystore-release.p12 > keystore-release.p12.b64
```

macOS:

```bash
base64 -i keystore-release.p12 | tr -d '\n' > keystore-release.p12.b64
```

Tambahkan melalui UI GitHub, atau dengan `gh` tanpa menempelkan secret ke chat:

```bash
gh secret set ANDROID_KEYSTORE_BASE64 --repo prasetyoaldo188-dev/MediaRo < keystore-release.p12.b64
gh secret set ANDROID_KEYSTORE_PASSWORD --repo prasetyoaldo188-dev/MediaRo
gh secret set ANDROID_KEY_ALIAS --repo prasetyoaldo188-dev/MediaRo
gh secret set ANDROID_KEY_PASSWORD --repo prasetyoaldo188-dev/MediaRo
```

Perintah tanpa `< file` akan meminta input secara interaktif. Setelah secret ditambahkan, hapus file `.b64` lokal jika tidak diperlukan.

## Menjalankan workflow

1. Buka **Actions → Android Signed Release → Run workflow**.
2. Pilih branch `main`.
3. Isi `confirm_release` dengan `RELEASE`.
4. Jalankan.

Atau melalui CLI:

```bash
gh workflow run android-release.yml \
  --repo prasetyoaldo188-dev/MediaRo \
  --ref main \
  -f confirm_release=RELEASE
```

Workflow akan:

1. Memeriksa konfirmasi input `RELEASE`.
2. Membangun release APK tanpa signing dari Gradle.
3. Memeriksa kelengkapan empat secret sebelum menyentuh material signing.
4. Menulis keystore sementara dari secret.
5. Memvalidasi keystore dan alias.
6. Menandatangani APK dengan `apksigner` memakai password dari environment, bukan argumen command line.
7. Memverifikasi signature dengan `apksigner verify`.
8. Memverifikasi applicationId `id.my.mediaro`, versionName, versionCode, label, launcher activity, dan memastikan APK bukan debuggable.
9. Menyimpan artifact `mediaro-release-signed` berisi `MediaRo-<versionName>-<versionCode>-release.apk` dan `.sha256`.
10. Menghapus keystore sementara.

## Memverifikasi artifact

Unduh artifact dari halaman run, lalu:

```bash
sha256sum -c MediaRo-0.2.0-2-release.apk.sha256

apksigner verify --verbose --print-certs MediaRo-0.2.0-2-release.apk

aapt dump badging MediaRo-0.2.0-2-release.apk \
  | grep "package: name='id.my.mediaro'"
```

Nilai versionName dan versionCode mengikuti `app/build.gradle.kts` pada commit yang dibangun. Untuk rilis saat ini keduanya adalah `0.2.0` dan `2`.

## Menerbitkan release

Workflow tidak menerbitkan release publik. Setelah artifact diverifikasi, buat release secara manual bila memang diinginkan:

```bash
gh release create v0.2.0 \
  --repo prasetyoaldo188-dev/MediaRo \
  --title "MediaRo 0.2.0" \
  --notes-file CHANGELOG.md \
  MediaRo-0.2.0-2-release.apk \
  MediaRo-0.2.0-2-release.apk.sha256
```

Sesuaikan tag, judul, dan catatan dengan perubahan yang benar. Naikkan `versionCode` sebelum membangun rilis berikutnya.

## Perilaku gagal

| Kondisi | Hasil |
| --- | --- |
| `confirm_release` bukan `RELEASE` | Gagal sebelum checkout |
| Satu atau lebih secret belum diatur | Build release tetap berjalan, lalu gagal sebelum signing dengan nama secret yang hilang; tidak ada artifact |
| Base64 keystore rusak atau kosong | Gagal saat decode |
| Password keystore salah | Gagal saat validasi `keytool` |
| Alias tidak ditemukan | Gagal saat validasi `keytool` |
| Password key salah | Gagal saat `apksigner sign` |
| Signature tidak valid | Gagal saat `apksigner verify` |
| Application ID, versi, label, atau launcher tidak cocok | Gagal saat verifikasi identitas |
| APK debuggable | Gagal saat verifikasi identitas |
| Upload artifact gagal | Job gagal; keystore tetap dihapus |

Jika secrets belum tersedia, workflow boleh ditambahkan ke repository, tetapi tidak ada signed release yang dihasilkan dan tidak ada klaim bahwa signed release berhasil.
