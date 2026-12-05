# ADR 0001: Kotlin-only core untuk ekstraksi dan unduhan

- Status: Accepted
- Tanggal: 2026-12-05
- Konteks: MediaRo Phase 9

## Masalah

Phase 9 meminta evaluasi arsitektur hybrid dan kemungkinan bahasa tambahan untuk extraction core, URL processing, metadata processing, dan network processing. Keputusan harus berbasis manfaat terukur, bukan jumlah bahasa.

## Keputusan

MediaRo tetap memakai Kotlin sebagai satu-satunya bahasa produksi. Tidak ada Rust, C/C++, JavaScript/TypeScript, Go, atau Python runtime di APK pada Phase 9.

Python tetap boleh dipakai sebagai tooling pengembangan di luar APK jika benar-benar dibutuhkan. Saat ini tidak ada tooling Python yang ditambahkan ke alur build.

## Alternatif yang dibandingkan

### Rust untuk extraction core

Keuntungan yang mungkin:

- Keamanan memori untuk parser yang menangani input tidak tepercaya.
- Potensi performa untuk parsing atau transformasi CPU-bound.
- Ekosistem parser dan protokol yang kuat.

Biaya yang nyata untuk proyek ini:

- Perlu NDK, Cargo, target ABI ARM64 dan x86_64, serta integrasi JNI atau UniFFI.
- APK bertambah karena library native per ABI.
- Build dan CI menjadi lebih kompleks, termasuk cache Cargo dan toolchain NDK.
- Debugging menjadi lebih sulit dan memerlukan strategi testing terpisah.
- Pemeliharaan dua bahasa dan kontrak serialisasi menambah beban jangka panjang.

Manfaat terukur saat ini tidak ada. Beban dominan aplikasi adalah network I/O, parsing HTML/JSON berukuran wajar, dan penulisan file. jsoup dan OkHttp di Kotlin sudah menangani beban tersebut. Tidak ada benchmark yang menunjukkan bottleneck CPU yang memerlukan Rust.

### C/C++

Sama seperti Rust dalam biaya toolchain dan ABI, dengan keamanan memori yang lebih rendah. Tidak ada kebutuhan khusus yang membenarkan pemakaiannya.

### Python runtime di APK

Menambah ukuran, startup, dan permukaan serangan. Tidak ada kebutuhan runtime Python karena seluruh logika dapat ditulis di Kotlin.

### JavaScript/TypeScript atau Go

Menambah runtime atau toolchain baru tanpa manfaat yang terukur. Tidak dipilih.

## Konsekuensi

- Arsitektur tetap sederhana dan dapat dipelihara oleh satu tim Android.
- Kontrak antar-komponen tetap berupa interface Kotlin dan model data, tanpa marshalling native.
- Tidak ada lifecycle native resource, thread native, atau kebocoran memori JNI yang perlu dikelola.
- CI tetap memakai Gradle dan Android SDK saja.
- Jika di masa depan muncul kebutuhan performa terukur, ADR baru harus menyertakan benchmark sebelum Rust dipertimbangkan.

## Strategi testing

- Unit test Kotlin untuk validator, parser, extractor, dan engine.
- Integration test dengan MockWebServer dan Robolectric.
- Instrumented test untuk komponen Android dan migrasi database.
- Benchmark hanya ditambahkan jika ada klaim performa yang perlu dibuktikan.

## Kriteria untuk meninjau ulang

Keputusan ini ditinjau ulang jika ada salah satu kondisi berikut:

1. Profiling perangkat nyata menunjukkan bottleneck CPU yang signifikan pada parsing atau ekstraksi.
2. Muncul kebutuhan kriptografi atau pemrosesan biner yang tidak aman dilakukan di Kotlin.
3. Ukuran dan kompleksitas data memerlukan streaming parser native yang terbukti lebih cepat secara terukur.
