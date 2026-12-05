# DOLO Phase 5 — URL Detection Engine

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

## Tujuan

Phase 5 menambahkan pemeriksaan tautan lokal pada Beranda. Pengguna dapat mengetik atau menempel tautan, atau membagikan teks dari aplikasi lain. DOLO mengenali platform, host, jenis konten, dan tautan pendek tanpa membuka tautan atau menghubungi server.

Phase ini tidak mengunduh media, mengekstrak URL media, menyelesaikan shortlink, atau memakai backend. Pemrosesan media tetap menjadi pekerjaan fase berikutnya.

## Ruang lingkup

Yang tersedia:

- Input tautan manual.
- Tombol tempel dari papan klip.
- Penerimaan `ACTION_SEND` dengan `text/plain`.
- Ekstraksi kandidat tautan dari teks bebas.
- Validasi dan normalisasi URL HTTPS.
- Pengenalan platform dan jenis konten.
- Pengenalan host tautan pendek tanpa resolusi.
- Tampilan hasil, termasuk pilihan saat ada beberapa tautan.

Yang tidak tersedia:

- HTTP request, DNS lookup, ping, atau redirect resolution.
- Scraper, metadata extraction, atau media URL extraction.
- Unduhan, penyimpanan file, antrean, atau pengelolaan file.
- Pembacaan clipboard otomatis.
- Analitik, telemetri, atau penyimpanan URL.

## Alur pemrosesan

```text
input teks
  -> ekstraksi kandidat
  -> validasi skema dan format
  -> normalisasi URL
  -> pemeriksaan keamanan host
  -> pencocokan katalog platform
  -> klasifikasi jenis konten
  -> UrlDetectionResult
```

Ekstraksi kandidat memakai pola teks, tetapi hasil ekstraksi selalu divalidasi oleh parser. Pola teks tidak menentukan platform dan tidak menjadi sumber kebenaran untuk host.

## Model domain

- `UrlPlatform`: TikTok, Instagram, Facebook, YouTube, Pinterest, X, Reddit.
- `UrlContentKind`: `VIDEO`, `SHORT_VIDEO`, `POST`, `PROFILE`, `PIN`, `SUBREDDIT_POST`, `SHORT_LINK`, `UNKNOWN`.
- `UrlDetectionStatus`: `EMPTY`, `INPUT_TOO_LONG`, `NO_URL_FOUND`, `MULTIPLE_URLS`, `VALID`, `RECOGNIZED`, `SHORT_LINK_RECOGNIZED`, `UNSUPPORTED_DOMAIN`, `UNSUPPORTED_SCHEME`, `INVALID_FORMAT`, `UNSAFE_URL`.
- `DetectedUrl`: URL ternormalisasi, host, platform, jenis konten, dan penanda tautan pendek.
- `UrlDetectionResult`: status, hasil tunggal, dan daftar pilihan saat input memuat beberapa tautan.

Status `VALID` berarti URL valid dan platform didukung, tetapi path-nya belum dapat diklasifikasikan. `RECOGNIZED` berarti platform dan jenis konten dikenali. `SHORT_LINK_RECOGNIZED` berarti host tautan pendek dikenali; tujuan akhirnya tidak diperiksa.

## Katalog platform

Pencocokan host memakai exact match terhadap hostname yang sudah dinormalisasi, bukan substring atau wildcard.

| Platform | Host utama | Host tautan pendek |
| --- | --- | --- |
| TikTok | `tiktok.com`, `www.tiktok.com`, `m.tiktok.com`, `vm.tiktok.com`, `vt.tiktok.com` | `vm.tiktok.com`, `vt.tiktok.com` |
| Instagram | `instagram.com`, `www.instagram.com`, `m.instagram.com` | — |
| Facebook | `facebook.com`, `www.facebook.com`, `m.facebook.com`, `fb.watch`, `fb.me` | `fb.watch`, `fb.me` |
| YouTube | `youtube.com`, `www.youtube.com`, `m.youtube.com`, `music.youtube.com`, `youtu.be` | `youtu.be` |
| Pinterest | `pinterest.com`, `www.pinterest.com`, `pin.it` | `pin.it` |
| X | `x.com`, `www.x.com`, `twitter.com`, `www.twitter.com`, `t.co` | `t.co` |
| Reddit | `reddit.com`, `www.reddit.com`, `old.reddit.com`, `new.reddit.com`, `redd.it` | `redd.it` |

Host seperti `tiktok.com.evil.example` dan `notiktok.com` tidak dianggap TikTok.

## Validasi dan keamanan

- Hanya scheme `https` yang diterima. `http`, `ftp`, `file`, `content`, `intent`, `javascript`, `data`, `about`, dan scheme lain ditolak.
- HTTP tidak dinaikkan otomatis menjadi HTTPS.
- Port selain 443 ditolak.
- Userinfo atau kredensial di URL ditolak.
- Host kosong, `localhost`, host `.local`, host satu label, IP literal IPv4/IPv6, dan host dengan karakter kontrol ditolak.
- URL dengan whitespace, backslash, atau struktur yang tidak dapat diparse ditolak.
- Scheme dan host dinormalisasi menjadi huruf kecil. Path, query, dan fragment dipertahankan karena dapat mengidentifikasi konten atau membawa parameter yang relevan.
- Tidak ada koneksi jaringan atau resolusi nama saat pemeriksaan.

## Beberapa tautan dan tautan pendek

Jika input memuat lebih dari satu tautan yang dapat ditampilkan, status menjadi `MULTIPLE_URLS`. Pengguna memilih satu tautan dari daftar. DOLO tidak memilih tautan secara acak dan tidak menggabungkan hasil.

Host tautan pendek dikenali dari katalog. DOLO tidak mengikuti redirect dan tidak mengklaim mengetahui tujuan akhir. UI menampilkan catatan bahwa tujuan tautan pendek belum diperiksa.

## Android Sharesheet

Manifest mendeklarasikan `MainActivity` dengan `launchMode="singleTop"` dan intent filter:

```xml
<action android:name="android.intent.action.SEND" />
<category android:name="android.intent.category.DEFAULT" />
<data android:mimeType="text/plain" />
```

`SharedTextExtractor` hanya menerima `ACTION_SEND` dengan tipe `text/plain`. Teks diambil dari `Intent.EXTRA_TEXT`; jika kosong, ekstraktor memakai `ClipData`. Intent dibersihkan setelah diproses agar tidak diproses ulang. `ACTION_VIEW`, media, dan intent non-teks tidak diterima.

## Privasi

- URL hanya berada di memori selama aplikasi berjalan.
- URL tidak disimpan ke Room, DataStore, file, atau layanan lain.
- URL tidak dicatat ke log dan tidak dikirim ke server.
- Clipboard hanya dibaca ketika pengguna menekan tombol tempel.
- Status konektivitas tetap terpisah dari pemeriksaan tautan; pemeriksaan tidak membutuhkan internet.

## Testing

Unit test mencakup:

- exact host matching dan shortlink catalog;
- klasifikasi path platform;
- validasi scheme, host, port, kredensial, IP, dan URL lokal;
- normalisasi URL dan preservasi query;
- ekstraksi kandidat dari kalimat, tanda baca, dan beberapa tautan;
- status repository untuk input kosong, terlalu panjang, tidak ada URL, dan beberapa URL;
- ekstraksi payload `ACTION_SEND` dan pembersihan intent.

Test instrumented Beranda memeriksa tombol periksa, input tautan, dan tampilan hasil. CI mengompilasi instrumented test, tetapi tidak menjalankannya karena runner tidak menyediakan emulator.

## Batasan

- Klasifikasi jenis konten berbasis pola path yang umum, bukan pembacaan metadata.
- URL tanpa scheme, misalnya `www.tiktok.com/...`, dianggap format tidak valid. Pengguna perlu menyertakan `https://`.
- Tautan pendek hanya dikenali sebagai tautan pendek; tujuan akhir tidak diketahui.
- Pemrosesan media dan unduhan belum tersedia.
