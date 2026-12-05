# Phase 2 — UI/UX Design System

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

## Tujuan

Phase 2 membangun antarmuka DOLO yang siap dipakai sebagai fondasi produk: empat layar utama, navigasi bawah, tema terang/gelap, komponen bersama, empty state yang jujur, aksesibilitas dasar, dan dokumentasi desain.

Phase 2 bukan fase fitur downloader. Tidak ada URL detector, media extractor, download manager, queue, riwayat nyata, file manager, Room, DataStore, backend, akun, analitik, atau integrasi platform pada tahap ini.

## Arah desain

DOLO adalah alat lokal yang tenang dan langsung. Antarmuka harus terasa rapi, hangat, dan dapat dipercaya, bukan seperti template AI atau dashboard generik.

- Identitas utama tetap teal DOLO `#00696B`.
- Aksen dipakai terbatas pada tindakan dan state penting.
- Tidak ada gradient dekoratif, glassmorphism, glow, bayangan berlebihan, emoji, atau ilustrasi tanpa kaitan.
- Tipografi memakai font sistem agar konsisten dengan Android dan tidak menambah dependency.
- Ruang kosong dipakai untuk memisahkan tugas, bukan untuk mengisi layar.
- Data yang belum ada tidak dipalsukan. Angka, riwayat, dan file contoh tidak ditampilkan.

## Token desain

### Warna

Peran warna mengikuti Material 3 dan tersedia untuk mode terang serta gelap:

| Peran | Terang | Gelap |
| --- | --- | --- |
| Primary | `#00696B` | `#4CDADC` |
| Primary container | `#A9EFEF` | `#004F50` |
| Background | `#F6F9F8` | `#0E1514` |
| Surface container low | `#FFFFFF` | `#141C1B` |
| On surface | `#171D1D` | `#DDE4E3` |
| On surface variant | `#3F4949` | `#BEC9C8` |
| Outline | `#6F7979` | `#889392` |
| Outline variant | `#C3CFCE` | `#3F4949` |

Warna teks utama dan sekunder diverifikasi agar memenuhi kontras WCAG AA pada background dan surface yang dipakai. Batas kontrol interaktif memakai `outline` agar tetap terlihat, bukan garis tipis dengan kontras rendah.

### Tipografi

Skala tipografi didefinisikan di `ui/theme/Type.kt`:

- Display 36/42, bold.
- Headline 32/38, 28/34, 24/30.
- Title 20/26, 16/22, 14/20.
- Body 16/24, 14/20, 12/18.
- Label 14/20, 12/16, 11/14.

Font sistem dipakai untuk seluruh peran. Tidak ada font dekoratif atau monospace sebagai gaya.

### Bentuk dan jarak

- Radius: 6 dp, 10 dp, 14 dp, 20 dp, dan 28 dp.
- Chip filter memakai bentuk kapsul karena fungsinya sebagai pilihan tunggal.
- Jarak mengikuti skala 4, 8, 12, 16, 20, 24, dan 32 dp.
- Lebar konten dibatasi 680 dp dan dipusatkan pada layar lebar.

## Komponen bersama

Komponen berada di `ui/components/DoloComponents.kt`:

- `DoloTopBar` — identitas DOLO dan tagline.
- `DoloBottomBar` — empat destinasi dengan indikator state aktif.
- `DoloScreen` — container scroll, lebar maksimum, safe area, dan IME padding.
- `DoloSectionHeader` — judul bagian dengan heading semantics.
- `DoloCard` — permukaan konten dengan border tipis.
- `DoloIconTile` — wadah ikon untuk baris informasi dan tindakan.
- `DoloStatusTag` — label status non-interaktif, misalnya "Segera".
- `DoloInfoRow` — informasi dengan ikon, judul, dan deskripsi.
- `DoloActionRow` — baris yang dapat ditekan untuk membuka dialog.
- `DoloFilterRow` dan `DoloFilterChip` — filter horizontal dengan semantics pilihan.
- `DoloEmptyState` — empty state dengan penyebab, penjelasan, dan satu tindakan.

Ikon adalah vector drawable kustom di `res/drawable`; tidak ada dependency ikon tambahan.

## Layar

### Beranda

Tujuan: memberi satu titik masuk yang jelas untuk tautan dan menjelaskan status produk tanpa berpura-pura fitur sudah aktif.

- Judul dan deskripsi singkat.
- Input tautan dengan label, placeholder, ikon tautan, dan tombol tempel dari papan klip.
- Tombol "Analisis tautan" selalu nonaktif pada versi ini, dengan penjelasan di bawahnya.
- Tombol "Bersihkan tautan" muncul jika input berisi teks.
- Catatan privasi lokal.
- Tiga baris fitur yang sedang disiapkan dengan label "Segera": format, penyimpanan, dan riwayat.
- Versi aplikasi di bagian bawah.

### Unduhan

Tujuan: menyiapkan tempat untuk antrean dan riwayat tanpa mengarang data.

- Filter Semua, Aktif, Selesai, dan Gagal.
- Empty state berubah sesuai filter.
- Filter non-Semua menawarkan tindakan "Tampilkan semua".
- Filter Semua menawarkan tindakan "Buka Beranda".
- Tidak ada kartu statistik atau unduhan contoh.

### File Saya

Tujuan: menyiapkan tempat untuk file lokal tanpa mengklaim file manager sudah ada.

- Filter Semua, Video, Audio, dan Gambar.
- Ikon dan empty state mengikuti filter.
- Penjelasan penyimpanan lokal dan rencana MediaStore/Storage Access Framework.
- Tindakan kembali ke Beranda atau menampilkan semua filter.

### Pengaturan

Tujuan: memberi kontrol nyata yang tersedia sekarang dan transparansi tentang fitur yang belum ada.

- Pemilih tema Sistem, Terang, dan Gelap. Perubahan berlaku langsung.
- Dialog kebijakan privasi menjelaskan arsitektur local-first dan batasan versi ini.
- Dialog izin aplikasi menjelaskan akses internet/status jaringan yang sudah ada dan tidak adanya izin penyimpanan luas.
- Dialog bantuan menjelaskan mengapa analisis tautan belum aktif.
- Dialog tentang aplikasi menampilkan versi dan teknologi utama.
- Versi aplikasi ditampilkan sebagai teks biasa, bukan data palsu.

## Navigasi dan state

- Navigasi memakai state `DoloDestination` tanpa menambah dependency Navigation Compose.
- `rememberSaveableStateHolder` menjaga state layar saat berpindah tab.
- `BackHandler` mengembalikan tab selain Beranda ke Beranda.
- Pilihan tema di-hoist ke `DoloApp` dan diterapkan melalui `DoloTheme`.
- Pilihan tema dan filter disimpan selama proses aplikasi; belum ada penyimpanan persisten.
- Input tautan, filter, dan dialog menggunakan `rememberSaveable`.

## Aksesibilitas

- Setiap layar memiliki heading semantics.
- Ikon dekoratif memakai `contentDescription = null`; tombol ikon tempel memiliki label aksesibel.
- Filter memakai `Modifier.selectable` dengan role `RadioButton`.
- Baris tindakan Pengaturan memakai role `Button`.
- Tombol nonaktif selalu disertai penjelasan tekstual.
- Target sentuh utama minimal 48 dp; chip filter minimal 44 dp.
- Empty state menyebutkan penyebab dan tindakan berikutnya.
- Dialog dapat ditutup lewat tombol Tutup atau tombol kembali Android.
- Warna tidak menjadi satu-satunya penanda status; label dan ikon mendampingi warna.
- Status bar dan navigation bar mengikuti tema terang/gelap melalui `WindowCompat`.
- Layout mendukung scroll, safe inset, IME padding, dan lebar maksimum.

## Batasan yang disengaja

- Tombol analisis tautan tidak melakukan apa pun karena fitur analisis belum ada.
- Tidak ada tautan contoh, file contoh, angka unduhan, atau aktivitas palsu.
- Tidak ada permission baru.
- Tidak ada dependency baru.
- Tema belum disimpan setelah aplikasi ditutup.
- Instrumented test belum dijalankan di CI karena workflow tidak menyediakan emulator.

## Pengujian

Unit test:

- `AppIdentityTest` memverifikasi identitas aplikasi.
- `DoloDestinationTest` memverifikasi empat destinasi utama dan urutan Beranda.

Instrumented test:

- `MainActivityTest` memverifikasi state Beranda yang jujur dan navigasi ke Pengaturan.

Perintah:

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
./gradlew connectedDebugAndroidTest
```

## Verifikasi

Implementasi dilakukan pada lingkungan Termux tanpa Android SDK lokal. Konfigurasi Gradle diverifikasi dengan `./gradlew help --no-daemon`. Build, lint, unit test, dan APK diverifikasi melalui GitHub Actions yang menyediakan JDK 17 dan Android SDK 37.1.

## Kriteria penyelesaian

- [x] Empat layar utama dengan bottom navigation.
- [x] Tema terang, gelap, dan mengikuti sistem.
- [x] Design token warna, tipografi, dan bentuk.
- [x] Komponen bersama dan ikon vector kustom.
- [x] Empty state yang jujur tanpa data palsu.
- [x] Pengaturan dengan tema dan dialog informasi.
- [x] Aksesibilitas dasar dan layout responsif.
- [x] Unit test navigasi dan instrumented test yang diperbarui.
- [x] Dokumentasi Phase 2.
