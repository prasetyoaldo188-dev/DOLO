# DOLO Phase 6 - Scraper Engine

## Tujuan

Phase 6 menambahkan pengambilan metadata publik dari halaman yang sudah dikenali oleh Phase 5. Pengguna dapat mengambil judul, deskripsi, nama situs, penulis, URL kanonik, dan URL gambar pratinjau. Permintaan berjalan langsung dari perangkat, hanya setelah pengguna menekan tombol metadata.

Phase ini tidak mengekstrak URL media, tidak mengunduh file, dan tidak menyimpan metadata. Pemrosesan media dan unduhan tetap menjadi pekerjaan fase berikutnya.

## Ruang lingkup

Yang tersedia:

- Tombol ambil metadata setelah tautan valid.
- Permintaan HTTPS GET ke host platform yang didukung.
- Resolusi shortlink secara manual dengan batas redirect.
- Parser Open Graph, Twitter Card, HTML dasar, JSON-LD, dan elemen platform.
- Status loading, hasil, hasil parsial, error, retry, dan cancel.
- Tampilan metadata tanpa menyimpan HTML mentah atau URL lengkap.

Yang tidak tersedia:

- Ekstraksi URL media atau file.
- Unduhan, antrean, penyimpanan file, atau izin penyimpanan baru.
- Eksekusi JavaScript, cookie, login, atau akses akun.
- Backend, proxy, scraping cloud, analitik, atau telemetri.
- Penyimpanan metadata ke Room atau DataStore.
- Pengambilan gambar pratinjau. Hanya URL-nya yang ditampilkan.

## Alur pemrosesan

```text
hasil deteksi Phase 5
  -> validasi status dan platform
  -> validasi URL awal
  -> permintaan HTTPS dengan redirect manual
  -> validasi tujuan redirect
  -> batas ukuran dan tipe konten
  -> parsing metadata
  -> adapter platform
  -> ScraperResult
  -> HomeViewModel
  -> kartu hasil Beranda
```

## Model domain

- `ScraperStatus`: status permintaan dan hasil.
- `ScraperMetadata`: judul, deskripsi, nama situs, penulis, URL kanonik, dan URL gambar pratinjau.
- `ScraperResult`: status, URL permintaan, URL akhir, platform, jenis konten, status shortlink, metadata, status HTTP, dan waktu ambil.
- `ScraperRepository`: kontrak `suspend fun scrape(url: String): ScraperResult`.

Status yang digunakan:

- `IDLE`, `FETCHING`, `SUCCESS`, `PARTIAL_SUCCESS`, `CANCELLED`.
- `UNSUPPORTED_PLATFORM`, `UNSUPPORTED_DOMAIN`, `UNSUPPORTED_CONTENT_TYPE`, `INVALID_URL`, `UNSAFE_URL`, `DNS_REJECTED`, `REDIRECT_REJECTED`, `HTTP_ERROR`, `NETWORK_ERROR`, `TIMEOUT`, `RESPONSE_TOO_LARGE`, `ACCESS_RESTRICTED`, `PARSE_ERROR`.

`SUCCESS` hanya diberikan jika judul dan deskripsi tersedia. Metadata parsial dan halaman tanpa metadata menjadi `PARTIAL_SUCCESS`. Data yang tidak ditemukan tetap `null` dan tidak diisi dengan teks karangan.

## Keamanan jaringan

- Hanya `https` dan port 443.
- Hanya metode GET.
- URL dengan kredensial ditolak.
- Host harus termasuk katalog Phase 5.
- DNS resolver memeriksa semua alamat hasil resolusi dan menolak alamat loopback, privat, link-local, multicast, reserved, IPv4-mapped yang tidak aman, serta rentang khusus.
- Redirect tidak diikuti otomatis. Maksimal lima redirect, dan tujuan harus tetap berada di platform yang sama.
- Tidak ada cookie, header otorisasi, token, atau browser spoofing.
- Proxy dinonaktifkan untuk client scraper.
- Hanya `text/html` dan `application/xhtml+xml` yang diterima.
- Body dibaca bertahap dan dihentikan jika melewati 2 MiB.
- Timeout dan pembatalan coroutine diteruskan ke OkHttp.

## Parsing metadata

Urutan prioritas:

1. Open Graph.
2. Twitter Card.
3. Judul HTML dan meta description.
4. JSON-LD.
5. Elemen khusus platform.

Adapter tersedia untuk TikTok, Instagram, Facebook, YouTube, Pinterest, X, dan Reddit. Parser generik digunakan jika platform tidak tersedia.

Batas teks:

- Judul maksimal 500 karakter.
- Deskripsi maksimal 5.000 karakter.
- Nama situs maksimal 200 karakter.
- Penulis maksimal 300 karakter.
- Jumlah script JSON-LD dan ukurannya dibatasi.

Teks dibersihkan dari karakter kontrol dan spasi berlebih. Script dan iframe tidak dieksekusi.

URL kanonik hanya diterima jika host termasuk katalog. URL gambar pratinjau hanya diterima jika HTTPS, port 443, tanpa kredensial, dan host publik yang aman. URL `javascript:`, `data:`, host lokal, IP literal, dan host privat ditolak.

## Integrasi UI

- Tombol metadata hanya muncul setelah status deteksi `RECOGNIZED`, `VALID`, atau `SHORT_LINK_RECOGNIZED`.
- Saat berjalan, UI menampilkan progress indeterminate dan tombol Batal.
- Hasil sukses menampilkan platform, jenis konten, host, status shortlink, dan metadata yang tersedia.
- Hasil parsial menjelaskan bahwa metadata tidak lengkap.
- Error menjelaskan penyebab umum dan menyediakan Retry bila sesuai.
- Mengubah URL, memeriksa ulang, atau memilih kandidat lain menghapus hasil sebelumnya.

UI tidak menampilkan tombol unduhan palsu atau progres palsu.

## Privasi

- Metadata hanya berada di memori selama layar digunakan.
- HTML mentah tidak disimpan.
- URL lengkap dan isi halaman tidak dicatat ke log.
- Tidak ada analitik, telemetri, cloud, atau akun.
- Tidak ada request saat halaman Beranda dibuka. Request hanya terjadi setelah aksi pengguna.

## Testing

Unit test mencakup:

- klasifikasi IP publik dan privat;
- SafeDns untuk host katalog, host asing, alamat privat, dan resolusi kosong;
- redirect relatif, redirect lintas platform, batas redirect, tipe konten, dan status HTTP;
- pembacaan body bertahap dan batas ukuran pada transport OkHttp;
- parser Open Graph, Twitter Card, JSON-LD, teks bersih, dan metadata tidak aman;
- adapter untuk tujuh platform;
- pemetaan status repository, shortlink, kegagalan DNS, timeout, dan parse;
- state ViewModel untuk loading, cancel, retry, dan reset.

Fixture HTML disimpan di `app/src/test/resources/scraper/`. Test tidak menghubungi situs sosial secara langsung. CI mengompilasi instrumented test, tetapi tidak menjalankannya tanpa emulator.

## Batasan

- Halaman yang memerlukan login, JavaScript, atau perlindungan anti-bot dapat menghasilkan metadata kosong, `ACCESS_RESTRICTED`, atau `HTTP_ERROR`.
- Struktur HTML platform dapat berubah, sehingga adapter platform bersifat best effort.
- Metadata tidak disimpan dan hilang saat URL berubah atau aplikasi ditutup.
- URL gambar pratinjau hanya ditampilkan sebagai host, bukan diunduh atau dirender.
- Phase 6 tidak menjanjikan keberhasilan untuk semua tautan atau semua konten.
