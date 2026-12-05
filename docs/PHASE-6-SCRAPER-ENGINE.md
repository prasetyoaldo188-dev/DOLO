# DOLO Phase 6 - Scraper Engine

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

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
  -> periksa status HTTP
  -> periksa Content-Type sebelum body
  -> baca body dengan batas 2 MiB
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
- DNS resolver memeriksa semua alamat hasil resolusi dan menolak alamat loopback, privat, link-local, multicast, reserved, IPv4-mapped, serta rentang khusus.
- IPv6 hanya diterima dari ruang Global Unicast `2000::/3`, harus cocok dengan alokasi IANA yang diizinkan, dan tidak termasuk deny exception.
- Redirect tidak diikuti otomatis. Maksimal lima redirect, dan tujuan harus tetap berada di platform yang sama.
- Tidak ada cookie, header otorisasi, token, atau browser spoofing.
- Proxy dinonaktifkan untuk client scraper.
- Hanya `text/html` dan `application/xhtml+xml` yang diterima.
- Content-Type diperiksa sebelum body dibaca.
- Body dibaca bertahap dan dihentikan jika melewati 2 MiB.
- Timeout dan pembatalan coroutine diteruskan ke OkHttp.

## Phase 6.1 Security Hardening

Phase 6.1 memperketat dua area tanpa menambah fitur baru.

### IPv6 Global Unicast policy

- Alamat IPv6 hanya diterima jika berada di `2000::/3`, kecuali NAT64 well-known `64:ff9b::/96` yang divalidasi melalui IPv4 embedded.
- Pemeriksaan memakai operasi bit pada byte alamat, bukan pencocokan string.
- Alamat di luar `2000::/3` dan di luar NAT64 well-known langsung ditolak.
- Alamat yang berada di dalam `2000::/3` tetapi termasuk prefix khusus tetap ditolak.

Prefix khusus yang ditolak:

- `2001::/23`, termasuk Teredo, benchmarking, ORCHID, dan alokasi lain di dalamnya.
- `2001:db8::/32`.
- `2002::/16` untuk seluruh ruang 6to4.
- `3fff::/20`.
- `2620:4f:8000::/48`.
- Prefix non-global seperti `100::/64`, `5f00::/16`, `fc00::/7`, `fe80::/10`, `fec0::/10`, `ff00::/8`, `::/128`, dan `::1/128` tetap ditolak karena berada di luar `2000::/3`; NAT64 well-known ditangani terpisah melalui validasi IPv4 embedded.

Alamat global yang tetap diterima mencakup `2001:4860:4860::8888`, `2606:4700:4700::1111`, dan `2404:6800:4003::1`.

### IPv4-mapped IPv6 policy

- `::ffff:0:0/96` ditolak sebagai alamat IPv6 tujuan.
- Alamat IPv4-mapped global dan privat tidak diterima melalui jalur IPv6.
- Alamat IPv4 biasa tetap melalui validasi IPv4 yang sudah ada.
- Test menggunakan byte 16-byte eksplisit agar tidak bergantung pada normalisasi `InetAddress.getByName()`.

### NAT64 well-known prefix policy

- Jaringan IPv6-only dapat mengembalikan alamat NAT64 `64:ff9b::/96` untuk tujuan IPv4.
- DOLO mengekstrak empat byte IPv4 di akhir prefix tersebut, lalu menjalankan validasi IPv4 yang sama.
- NAT64 yang memetakan alamat publik diterima; NAT64 yang memetakan loopback, private, link-local, CGNAT, documentation, multicast, atau reserved tetap ditolak.
- Prefix NAT64 tidak membuka jalur SSRF karena keputusan akhir tetap berdasarkan kebijakan IPv4.
- Test mencakup NAT64 publik dan NAT64 yang memetakan alamat tidak aman.

### Referensi IANA

- IANA IPv6 Special-Purpose Address Registry, last updated 2025-10-09.
- IANA IPv6 Global Unicast Address Space, last updated 2025-10-10.
- RFC 4291 untuk struktur alamat IPv6.
- Registry tidak diambil saat runtime. Daftar prefix dikunci di kode dan diuji secara lokal.

### Early Content-Type enforcement

Urutan response pada transport:

1. Response diterima.
2. Status HTTP diperiksa.
3. Response non-2xx tidak dibaca body-nya.
4. Untuk response 2xx, Content-Type diperiksa sebelum body dibaca.
5. Content-Type yang tidak didukung menghasilkan `UNSUPPORTED_CONTENT_TYPE`.
6. Hanya response HTML yang body-nya dibaca.
7. Body dibaca bertahap dengan batas 2 MiB pada byte hasil dekompresi.
8. `SafeHttpFetcher` tetap melakukan validasi Content-Type sebagai lapisan kedua.

Content-Type yang didukung adalah `text/html` dan `application/xhtml+xml`, termasuk parameter charset. Content-Type kosong, malformed, JSON, teks biasa, binary, gambar, video, dan audio ditolak.

### Test tambahan

- IPv6 Global Unicast valid diterima.
- Alamat di luar `2000::/3` ditolak.
- Prefix khusus dan documentation ditolak.
- IPv4-mapped IPv6 ditolak dengan byte eksplisit.
- Input IPv6 dengan panjang byte salah tidak menyebabkan crash.
- Empat variasi Content-Type HTML yang didukung diterima.
- Content-Type non-HTML ditolak sebelum body dibaca.
- Content-Type kosong atau malformed ditolak.
- Response 401, 403, dan 429 tidak membaca body.
- Response 3xx tidak membaca body dan tetap membawa Location.
- Body lebih dari 2 MiB ditolak.
- Chunked body tanpa Content-Length dibatasi.
- Body gzip yang membesar setelah dekompresi dibatasi.
- Pembatalan coroutine membatalkan call OkHttp.

### Batasan Phase 6.1

- Daftar prefix khusus adalah snapshot registry dan perlu ditinjau jika IANA memperbarui registry.
- Kebijakan IPv6 sengaja konservatif dan dapat menolak alamat global yang berada di prefix khusus.
- Pemeriksaan Content-Type bergantung pada header server. Server yang salah memberi label HTML tetap tidak dapat diproses.
- Batas 2 MiB dihitung dari byte body yang diterima parser setelah dekompresi, bukan hanya Content-Length.

## Phase 6.2 — IPv6 Allocation & Reserved-Range Hardening

Phase 6.2 mengganti pemeriksaan IPv6 dari "di dalam `2000::/3` dan tidak ada di blacklist" menjadi allowlist eksplisit berdasarkan alokasi IANA. Prinsip kebijakannya adalah **default deny — explicitly allocated only**.

### Global Unicast space dan allocated prefixes

`2000::/3` adalah ruang Global Unicast, bukan jaminan bahwa seluruh alamat di dalamnya sudah dialokasikan. Registry IANA mencatat blok berstatus `ALLOCATED` dan `RESERVED`. Blok yang tidak tercantum dalam tabel alokasi dicadangkan untuk alokasi mendatang.

DOLO hanya menerima alamat yang berada di dalam salah satu prefix `ALLOCATED` yang diizinkan. Berada di `2000::/3` saja tidak cukup. Alamat pada celah alokasi dan seluruh blok `RESERVED` ditolak.

### Prinsip default deny

1. Panjang alamat harus tepat 16 byte.
2. Alamat harus berada di `2000::/3`.
3. Alamat harus cocok dengan prefix allowlist IANA.
4. Alamat harus lolos deny exception.
5. IPv4-mapped IPv6 selalu ditolak.
6. Alamat di luar `2000::/3` ditolak.
7. Alamat yang tidak cocok dengan allowlist ditolak, walaupun tidak ada di blacklist.

### Prefix allowlist final

Alokasi `2001`:

- `2001:200::/23`
- `2001:400::/23`
- `2001:600::/23`
- `2001:800::/22`
- `2001:c00::/23`
- `2001:e00::/23`
- `2001:1200::/23`
- `2001:1400::/22`
- `2001:1800::/23`
- `2001:1a00::/23`
- `2001:1c00::/22`
- `2001:2000::/19`
- `2001:4000::/23`
- `2001:4200::/23`
- `2001:4400::/23`
- `2001:4600::/23`
- `2001:4800::/23`
- `2001:4a00::/23`
- `2001:4c00::/23`
- `2001:5000::/20`
- `2001:8000::/19`
- `2001:a000::/20`
- `2001:b000::/20`

Alokasi lainnya:

- `2003::/18`
- `2400::/12`
- `2410::/12`
- `2600::/12`
- `2610::/23`
- `2620::/23`
- `2630::/12`
- `2800::/12`
- `2a00::/12`
- `2a10::/12`
- `2c00::/12`

`2001::/23` dan `2002::/16` tercatat sebagai `ALLOCATED` di registry, tetapi tetap ditolak oleh kebijakan DOLO karena termasuk special-purpose/transition space. Keduanya tidak dimasukkan ke allowlist.

### Deny exception

Deny exception berikut dipertahankan dan diperiksa sebelum allowlist:

- `2001::/23`, termasuk Teredo, benchmarking, ORCHID, dan alokasi khusus lain di dalamnya.
- `2001:db8::/32`.
- `2002::/16`.
- `3fff::/20`.
- `2620:4f:8000::/48`.
- `::ffff:0:0/96` untuk IPv4-mapped IPv6.

Pemeriksaan loopback, unspecified, unique-local, link-local, multicast, Teredo, alamat invalid, dan alamat di luar Global Unicast tetap berlaku. Beberapa prefix di atas sudah berada di luar allowlist, tetapi tetap dipertahankan sebagai pertahanan berlapis.

### Referensi IANA

- [IANA IPv6 Global Unicast Address Space](https://www.iana.org/assignments/ipv6-unicast-address-assignments), last updated 2025-10-10.
- [IANA IPv6 Special-Purpose Address Space](https://www.iana.org/assignments/iana-ipv6-special-registry), last updated 2025-10-09.
- [IANA IPv6 Address Space](https://www.iana.org/assignments/ipv6-address-space), last updated 2025-10-23.
- [RFC 4291](https://www.rfc-editor.org/rfc/rfc4291.html) dan [RFC 9812](https://www.rfc-editor.org/rfc/rfc9812.html) sebagai referensi struktur dan kebijakan alamat.

Registry tidak diambil saat runtime. DOLO tidak menghubungi IANA ketika melakukan scraping. Allowlist adalah snapshot statis yang harus ditinjau ketika registry berubah.

### CIDR matcher

- Pencocokan memakai byte dan operasi bit.
- Tidak menggunakan `String.startsWith()` atau perbandingan teks heksadesimal.
- Mendukung prefix non-byte-aligned seperti `/12`, `/18`, `/19`, `/20`, `/22`, dan `/23`.
- Panjang alamat diperiksa sebelum operasi bit.
- Struktur prefix bersifat immutable dan menyimpan salinan byte internal.
- Prefix allowlist dan deny exception diperiksa oleh `Ipv6AllocationPolicy`, lalu dipanggil dari `IpSafety.isPublicIpv6()`.

### Integrasi SafeDns

Alur produksi tetap:

```text
hostname
  -> katalog platform
  -> DNS lookup
  -> validasi seluruh alamat
  -> tolak jika ada satu alamat tidak aman
  -> koneksi hanya ke alamat yang lolos
```

`SafeDns.lookup()` memanggil `IpSafety.isPublic()` untuk setiap hasil resolusi. Jika satu alamat reserved, unallocated, atau tidak aman, seluruh resolusi ditolak. DNS rebinding protection tidak dilonggarkan.

### Pengujian

- Reserved range `2d00::/8` sampai `3fff:1000::1` ditolak.
- Unallocated gap seperti `2003:4000::1`, `2500::1`, `2700::1`, `2b00::1`, `2d00::1`, dan `3000::1` ditolak.
- Gap tambahan seperti `2001:1000::1`, `2001:c000::1`, `2001:6000::1`, `2420::1`, `2612::1`, `2620:200::1`, `2a20::1`, dan `2c10::1` ditolak.
- Setiap prefix allowlist diuji dengan alamat awal prefix.
- Batas awal dan akhir prefix `/23`, `/19`, `/18`, dan `/12` diuji.
- Alamat tepat di luar batas prefix diuji dan ditolak.
- Alamat pada special-purpose dan documentation tetap ditolak.
- IPv4-mapped IPv6 tetap ditolak.
- `SafeDns` diuji untuk alokasi IPv6 valid, reserved/unallocated IPv6, dan campuran alamat publik dengan alamat tidak aman.

### Risiko dan batasan

- Allowlist adalah snapshot registry. Perubahan alokasi IANA tidak otomatis terdeteksi.
- Kebijakan sengaja konservatif dan dapat menolak alamat yang secara teknis routable tetapi berada di prefix yang tidak diizinkan.
- Perubahan prefix harus dilakukan melalui review kode dan test, bukan melalui fetch runtime.
- `2001::/23` dan `2002::/16` tetap ditolak walaupun berstatus `ALLOCATED` karena termasuk ruang khusus/transisi.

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
- IPv6 Global Unicast, alokasi IANA, reserved range, unallocated gap, batas prefix, prefix khusus, dan IPv4-mapped;
- SafeDns untuk host katalog, host asing, alamat privat, resolusi kosong, alokasi IPv6 valid, serta reserved/unallocated IPv6;
- redirect relatif, redirect lintas platform, batas redirect, tipe konten, dan status HTTP;
- Content-Type sebelum body dibaca, batas body, chunked, gzip, dan cancellation;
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
