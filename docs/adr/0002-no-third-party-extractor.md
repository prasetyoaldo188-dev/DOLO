# ADR 0002: Tidak memakai layanan ekstraksi pihak ketiga

- Status: Accepted
- Tanggal: 2026-12-05
- Konteks: MediaRo Phase 9

## Masalah

Phase 9 meminta evaluasi layanan ekstraksi pihak ketiga sebagai sumber ekstraksi. Evaluasi harus membedakan scraper website langsung, API ekstraksi pihak ketiga, adapter provider, engine internal, dan download engine.

## Keputusan

MediaRo tidak mengintegrasikan layanan ekstraksi pihak ketiga pada Phase 9. Ekstraksi tetap dilakukan langsung dari halaman publik melalui HTTPS di perangkat, dengan parser dan extractor platform yang ada.

## Alasan

- Tidak ada kontrak API publik yang stabil dan resmi untuk semua platform target.
- Layanan seperti ini umumnya memerlukan API key. Menyimpan API key di APK tidak aman karena APK dapat dibongkar dan key dapat disalahgunakan.
- Tanpa backend milik sendiri, tidak ada tempat aman untuk menyimpan dan memutar key. Membuat backend menambah biaya, privasi, dan permukaan operasional yang tidak sesuai prinsip local-first.
- Banyak layanan tidak memiliki dokumentasi resmi, tidak menjamin ketersediaan, dan dapat berhenti sewaktu-waktu.
- Ketentuan layanan dan legalitas penggunaan tidak selalu jelas.
- Mengirim URL pengguna ke pihak ketiga menambah risiko privasi yang tidak diperlukan.

## Alternatif yang dibandingkan

### Scraper langsung di perangkat

- Kelebihan: local-first, tanpa key, tanpa biaya, privasi lebih baik, kontrol penuh atas validasi keamanan.
- Kekurangan: bergantung pada HTML publik dan dapat berubah ketika platform mengubah halaman.
- Keputusan: dipakai, dengan aturan satu website satu file.

### API ekstraksi pihak ketiga dengan key di APK

- Kelebihan: implementasi lebih cepat untuk sebagian platform.
- Kekurangan: key tidak aman, biaya dan kuota tidak pasti, privasi menurun, ketergantungan eksternal.
- Keputusan: ditolak.

### Backend proxy milik sendiri

- Kelebihan: key dapat disimpan di server dan bisa menormalkan respons.
- Kekurangan: menambah biaya hosting, autentikasi, pemeliharaan, dan privasi; bertentangan dengan prinsip tanpa backend privat.
- Keputusan: ditolak untuk Phase 9.

## Konsekuensi

- Tidak ada API key atau secret di source code dan APK.
- Tidak ada pengiriman URL pengguna ke layanan tambahan.
- Kegagalan provider ditampilkan jujur sebagai keterbatasan, bukan ditutupi dengan fallback palsu.
- Provider dapat dinonaktifkan atau diperbaiki tanpa mengubah engine.

## Kriteria untuk meninjau ulang

Keputusan ditinjau ulang jika:

1. Ada layanan dengan API resmi, stabil, dan ketentuan penggunaan yang jelas.
2. Ada model keamanan key yang tidak menaruh secret di APK.
3. Ada analisis biaya, privasi, dan ketergantungan yang disetujui pemilik produk.
