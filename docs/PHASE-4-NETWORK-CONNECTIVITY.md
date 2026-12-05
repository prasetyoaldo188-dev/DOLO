# Phase 4 — Network & Connectivity System

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

Phase 4 menambahkan pemantauan konektivitas dan fondasi HTTP yang aman. Phase ini tidak menambahkan resolver tautan, scraper, downloader, queue, background download, pengelolaan file, akun, backend, cloud, analytics, atau permission baru.

## Tujuan

- Menampilkan status konektivitas yang jujur di Beranda.
- Membedakan offline, jaringan lokal, internet belum terverifikasi, captive portal, dan online.
- Menyediakan satu sumber status jaringan melalui `NetworkConnectivityRepository`.
- Menyediakan satu OkHttp client aplikasi yang hanya mengizinkan HTTPS.
- Menyediakan pemetaan error jaringan yang tidak membocorkan detail internal ke UI.
- Memperkuat validasi `contentUri` tanpa mengubah schema Room.

## Non-tujuan

- Belum ada pengecekan internet dengan ping ke Google, Cloudflare, atau endpoint privat.
- Belum ada downloader, request media, atau penyimpanan file.
- Belum ada retry otomatis untuk operasi yang tidak idempotent.
- Belum ada autentikasi, cookie persisten, proxy, VPN, atau bypass.
- Belum ada telemetri jaringan.

## Arsitektur

```text
UI Compose
  └── DoloApp mengamati NetworkConnectivityRepository.status
        └── HomeScreen menampilkan DoloConnectivityStatus
Domain
  ├── NetworkStatus / NetworkState / NetworkTransport
  ├── NetworkError
  └── NetworkConnectivityRepository
Data
  ├── AndroidNetworkMonitor (ConnectivityManager + callbackFlow)
  ├── NetworkStatusMapper
  ├── NetworkConnectivityRepositoryImpl
  ├── DoloHttpClient + HttpsOnlyInterceptor
  └── NetworkErrorMapper
DI
  └── AppContainer menyediakan satu monitor, satu repository, dan satu OkHttp client
```

Aturan dependensi:

- Domain tidak bergantung pada Android atau OkHttp.
- UI hanya melihat `NetworkStatus`, bukan `NetworkCapabilities`.
- `AppContainer` memakai application context dan application scope.
- Hanya ada satu `AndroidNetworkMonitor` dan satu `OkHttpClient` per proses aplikasi.

## Status konektivitas

`NetworkStatus` berisi:

- `state`: `UNKNOWN`, `OFFLINE`, `LOCAL_ONLY`, `INTERNET_UNVERIFIED`, `CAPTIVE_PORTAL`, atau `ONLINE`.
- `transports`: kumpulan `WIFI`, `CELLULAR`, `ETHERNET`, `VPN`, `BLUETOOTH`, `OTHER`, atau `UNKNOWN`.
- `isMetered`: `true`, `false`, atau `null` jika belum diketahui.

Urutan pemetaan:

| Kondisi | Status |
| --- | --- |
| Tidak ada jaringan default | `OFFLINE` |
| `NET_CAPABILITY_CAPTIVE_PORTAL` | `CAPTIVE_PORTAL` |
| Tidak ada `NET_CAPABILITY_INTERNET` | `LOCAL_ONLY` |
| Ada internet, belum `NET_CAPABILITY_VALIDATED` | `INTERNET_UNVERIFIED` |
| Ada internet dan sudah validated | `ONLINE` |

Catatan:

- `VALIDATED` berarti sistem menganggap jaringan mampu mencapai internet, bukan jaminan setiap situs dapat diakses.
- `NET_CAPABILITY_NOT_METERED` menentukan `isMetered`; transport tidak dipakai untuk menyimpulkan status berbayar.
- Status tidak direduksi menjadi boolean online/offline.
- Offline tidak mengunci Beranda, Pengaturan, tema, Room, DataStore, atau navigasi.

## Callback lifecycle

`AndroidNetworkMonitor` memakai `callbackFlow` dan `registerDefaultNetworkCallback()`.

- `onAvailable()` dan `onCapabilitiesChanged()` memperbarui status.
- `onLost()` memeriksa jaringan default yang masih aktif sebelum menyatakan offline.
- `awaitClose` memanggil `unregisterNetworkCallback()`.
- `SecurityException` saat registrasi menghasilkan `UNKNOWN` tanpa crash.
- Tidak ada polling dan tidak ada callback ganda.
- Repository memakai `stateIn` dengan `SharingStarted.WhileSubscribed(5_000)` agar pemantauan berhenti setelah tidak ada kolektor, dengan jeda singkat untuk menghindari registrasi ulang saat rekomposisi.

## HTTP client

`AppContainer` membuat satu instance `DoloHttpClient.create()`.

Konfigurasi awal:

| Pengaturan | Nilai |
| --- | --- |
| Connect timeout | 15 detik |
| Read timeout | 30 detik |
| Write timeout | 30 detik |
| Call timeout | 60 detik |
| Follow redirects | `true` |
| Follow SSL redirects | `false` |
| Retry on connection failure | `false` |

Aturan keamanan:

- `HttpsOnlyInterceptor` menolak request non-HTTPS sebelum keluar dari proses.
- `followSslRedirects(false)` mencegah redirect HTTPS ke HTTP diikuti.
- Network Security Config menetapkan `cleartextTrafficPermitted="false"` dan tidak memakai trust anchor kustom.
- Tidak ada trust-all, hostname verification tetap aktif, dan tidak ada logging header atau body sensitif.
- Timeout streaming dapat disesuaikan lewat `newBuilder()` saat fitur streaming benar-benar dibutuhkan.

## Error handling

`NetworkError` mencakup:

`NO_CONNECTION`, `DNS_FAILURE`, `CONNECTION_TIMEOUT`, `READ_TIMEOUT`, `SSL_FAILURE`, `CONNECTION_RESET`, `HTTP_ERROR`, dan `UNKNOWN`.

`NetworkErrorMapper` memetakan exception tanpa menampilkan stack trace atau pesan mentah ke UI. `CancellationException` selalu diteruskan. Status HTTP non-2xx dipetakan ke `HTTP_ERROR`; pemanggil tetap bertanggung jawab menutup response dan tidak melakukan retry storm.

## Content URI

`DownloadedMedia` sekarang memvalidasi `contentUri` dengan `java.net.URI`:

- String kosong ditolak.
- URI yang tidak dapat diparse ditolak.
- Skema wajib `content`.
- Authority wajib ada.

Validasi ini tidak mengubah schema Room, versi database, atau identity hash. File media tetap disimpan melalui MediaStore/SAF pada fase berikutnya, bukan sebagai path filesystem mentah.

## UI

Beranda menampilkan badge konektivitas ringkas setelah subjudul:

- Teks status selalu tersedia, sehingga warna bukan satu-satunya pembeda.
- Detail transport dan status berbayar ditampilkan bila diketahui.
- Tidak ada banner besar, animasi berlebihan, atau data palsu.
- Tombol analisis tetap dinonaktifkan karena fitur tersebut belum ada.

## Dependency injection

`AppContainer` menyediakan:

- `DownloadHistoryRepository`
- `SettingsRepository`
- `NetworkConnectivityRepository`
- `OkHttpClient`

Tidak ada Hilt, WorkManager, atau framework DI baru.

## Testing

Unit test berjalan di JVM dengan Robolectric pada SDK 35. Cakupan Phase 4:

- Pemetaan seluruh status, transport, dan metering dari `NetworkCapabilities`.
- Registrasi dan unregistrasi satu callback jaringan.
- Nilai awal repository dan pembaruan dari monitor.
- Pemetaan error DNS, timeout, SSL, connection reset, HTTP, unknown, dan propagasi cancellation.
- Penolakan request HTTP oleh `HttpsOnlyInterceptor`.
- Kebijakan timeout, redirect, retry, dan interceptor pada `DoloHttpClient`.
- Request HTTPS ke MockWebServer dengan sertifikat uji.
- Redirect HTTPS ke HTTP tidak diikuti.
- Validasi URI `content://` yang valid, rusak, tanpa skema, skema lain, atau tanpa authority.

Perintah lokal:

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

Workflow CI menjalankan unit test, lint, dan debug APK. Instrumented test tetap memerlukan emulator/perangkat dan belum menjadi bagian CI.

## Batasan saat ini

- Status konektivitas baru ditampilkan di Beranda.
- HTTP client belum dipakai oleh fitur unduhan.
- Belum ada pengujian pada perangkat fisik untuk perilaku captive portal.
- `VALIDATED` bergantung pada penilaian sistem operasi dan dapat berbeda antar perangkat.
- Room tetap versi 1 dengan identity hash yang sama.
