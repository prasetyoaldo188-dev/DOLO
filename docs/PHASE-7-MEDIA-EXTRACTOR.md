# Phase 7: Media Extractor

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

Phase 7 menambahkan ekstraksi referensi media publik dari halaman HTML yang sudah diambil oleh Phase 6. Tidak ada request jaringan tambahan, tidak ada unduhan, dan tidak ada perubahan pada penyimpanan lokal.

## Cakupan

- Mendeteksi kandidat `VIDEO`, `AUDIO`, dan `IMAGE`.
- Membaca Open Graph, Twitter Card, elemen HTML media, JSON-LD, dan data JSON publik yang tertanam di halaman.
- Menyediakan adapter platform untuk TikTok, Instagram, Facebook, YouTube, Pinterest, X, dan Reddit.
- Menampilkan kandidat di Beranda tanpa tombol unduhan, progres, antrean, atau penyimpanan file.
- Menjaga hasil hanya di memori selama sesi pemeriksaan.

## Alur data

1. `ScraperRepositoryImpl` mengambil halaman satu kali melalui `PageFetcher`.
2. HTML diubah menjadi satu `Document` Jsoup.
3. Metadata Phase 6 dan media extractor membaca `Document` yang sama.
4. `MediaExtractionEngine` memvalidasi URL, mendeteksi format, memeriksa DRM, dan menghapus duplikat.
5. `ScraperResult.mediaExtraction` membawa hasil ke UI.

Kegagalan ekstraksi media tidak membatalkan metadata Phase 6.

## Sumber ekstraksi

- Open Graph: `og:video`, `og:audio`, `og:image`, termasuk tipe, ukuran, dan durasi.
- Twitter Card: `twitter:player:stream`, `twitter:image`.
- HTML: `video`, `source`, `audio`, dan gambar konten dengan ukuran yang wajar.
- JSON-LD: `VideoObject`, `AudioObject`, `ImageObject`, dan `MediaObject`.
- Data publik platform: struktur publik yang sudah dikenal untuk YouTube, TikTok, Instagram, X, dan Reddit.
- Facebook dan Pinterest menggunakan jalur metadata generik; tidak ada klaim dukungan struktur privat.

Struktur yang tidak bisa diverifikasi tidak ditebak. URL yang hanya tersedia sebagai cipher atau signature tidak didekode. Bentuk data publik platform dapat berubah; adapter diuji dengan fixture lokal dan tidak menjamin dukungan live.

## Keamanan URL media

Semua kandidat melewati `MediaUrlValidator` sebelum ditampilkan:

- Hanya HTTPS.
- Hanya port 443.
- Tanpa kredensial.
- Menolak `javascript:`, `data:`, `file:`, `content:`, dan `blob:`.
- Menolak localhost, `.local`, IP literal, alamat privat/reserved, dan host tanpa domain.
- Menolak URL terlalu panjang, karakter kontrol, dan URL yang tidak valid.
- Query dan signature dipertahankan tanpa diubah.
- Tidak ada DNS lookup, koneksi, redirect, atau unduhan media.

CDN dan host media lain tidak dianggap tepercaya. Status kandidat adalah `SYNTAX_VALID_UNVERIFIED_HOST` sampai Phase 8 melakukan validasi jaringan.

## DRM dan manifest

- DRM dideteksi dari indikator publik seperti Widevine, FairPlay, PlayReady, PSSH, `ContentProtection`, dan license URL.
- Kandidat yang terdeteksi DRM ditandai `DRM_PROTECTED`.
- DOLO tidak meminta license, membuka kunci, mendekripsi, atau melewati perlindungan.
- HLS dan DASH hanya diidentifikasi sebagai manifest.
- Manifest dan segmen tidak diambil pada Phase 7.

## Deduplikasi dan batas

- Kunci deduplikasi: URL persis, jenis media, format, dan status manifest.
- Query dipertahankan sehingga URL bertanda tangan tidak digabung secara salah.
- Kandidat yang lebih lengkap dipertahankan saat terjadi duplikasi.
- Maksimal 50 kandidat final per halaman.
- Metadata dibatasi panjangnya dan karakter kontrol dibersihkan.

## Status hasil

`SUCCESS`, `PARTIAL_SUCCESS`, `NO_MEDIA_FOUND`, `UNSUPPORTED_PLATFORM`, `UNSUPPORTED_MEDIA`, `INVALID_MEDIA_URL`, `UNSAFE_MEDIA_URL`, `DRM_PROTECTED`, `ACCESS_RESTRICTED`, `SOURCE_METADATA_UNAVAILABLE`, `PARSE_ERROR`, dan `CANCELLED`.

## Batas Phase 7

Phase 7 tidak menyediakan:

- Tombol atau aksi unduhan.
- Progres, antrean, pause, resume, retry unduhan, atau layanan latar belakang.
- Notifikasi atau penyimpanan MediaStore/SAF.
- Validasi jaringan terhadap URL media.
- Pengambilan manifest, segmen, atau license DRM.
- Backend, cloud, akun, telemetri, atau analitik.

## Pengujian

Unit test mencakup:

- Validator URL media dan penolakan skema/host tidak aman.
- Deteksi format dan konflik sinyal.
- Parser Open Graph, HTML, JSON-LD, dan data tertanam.
- Deteksi DRM.
- Deduplikasi dan batas kandidat.
- Adapter platform dengan fixture lokal.
- Integrasi satu kali fetch di `ScraperRepositoryImpl`.
- Regresi Phase 1 sampai Phase 6.2.

Tidak ada test yang memakai media sosial live.
