# Phase 8 - Uji Perangkat Download Manager

> Catatan historis: dokumen ini mendokumentasikan kondisi sebelum rebranding Phase 9. Nama DOLO, applicationId lama, dan path lama dipertahankan sebagai arsip. Identitas aktif ada di docs/PHASE-9-MEDIARO.md.

Dokumen ini adalah prosedur verifikasi manual untuk perilaku yang tidak dapat dibuktikan penuh oleh emulator CI. Hasil di bawah ini harus diisi setelah pengujian pada perangkat fisik. Jangan menandai PASS tanpa bukti tangkapan layar, log, atau catatan langkah yang benar-benar dijalankan.

## Perangkat target

- Perangkat: Redmi 13
- Android: 16
- APK: `dolo-debug-apk` dari GitHub Actions
- Tanggal uji: belum dijalankan
- Penguji: belum diisi

## Persiapan

1. Unduh artifact `dolo-debug-apk` dari run CI terakhir.
2. Verifikasi identitas APK:
   ```bash
   aapt dump badging app-debug.apk | grep "package: name='id.prasetyoaldo.dolo'"
   ```
3. Instal APK:
   ```bash
   adb install -r app-debug.apk
   ```
4. Buka aplikasi, setujui atau tolak izin notifikasi sesuai skenario.
5. Siapkan satu tautan media publik berukuran kecil, satu tautan video yang dapat dijeda, dan satu tautan yang sudah kedaluwarsa jika tersedia.

## Skenario wajib

### 1. Unduhan normal

- Tempel tautan media, pilih Unduh, lalu buka layar Unduhan.
- Verifikasi progres bergerak, notifikasi tampil, dan status menjadi selesai.
- Buka file dari File Saya.
- Ekspor file melalui pemilih SAF, lalu hapus file dari aplikasi.
- Hasil: belum dijalankan.

### 2. Izin notifikasi ditolak

- Cabut izin notifikasi, lalu mulai unduhan.
- Verifikasi unduhan tetap berjalan dan selesai tanpa notifikasi.
- Hasil: belum dijalankan.

### 3. Pause, resume, retry, cancel

- Mulai unduhan, tekan Jeda, lalu Lanjutkan.
- Putuskan jaringan saat unduhan berjalan, verifikasi status retry atau gagal yang sesuai.
- Tekan Coba Lagi setelah jaringan pulih.
- Batalkan satu unduhan dan verifikasi file sementara dibersihkan.
- Hasil: belum dijalankan.

### 4. Process death

- Mulai unduhan yang cukup besar.
- Jalankan:
  ```bash
  adb shell am force-stop id.prasetyoaldo.dolo
  ```
- Buka aplikasi lagi.
- Verifikasi task aktif kembali ke antrean dan melanjutkan dari byte terakhir, bukan membuat task duplikat.
- Hasil: belum dijalankan.

### 5. Reboot

- Mulai unduhan, lalu reboot perangkat sebelum selesai.
- Buka aplikasi setelah reboot.
- Verifikasi task dipulihkan saat aplikasi dibuka, tidak ada duplikat, dan file sementara tetap dapat dilanjutkan.
- Catat bahwa Android tidak menjamin job berjalan kembali sebelum aplikasi dibuka.
- Hasil: belum dijalankan.

### 6. Dua unduhan bersamaan

- Mulai tiga unduhan.
- Verifikasi maksimal dua berjalan aktif dan yang ketiga menunggu.
- Jeda salah satu unduhan aktif, verifikasi antrean berikutnya berjalan.
- Hasil: belum dijalankan.

### 7. Kapasitas penyimpanan

- Isi penyimpanan hingga tersisa kurang dari ukuran file ditambah margin aman.
- Mulai unduhan dan verifikasi status `INSUFFICIENT_STORAGE`.
- Pastikan tidak ada file pending atau file sementara yang tertinggal.
- Hasil: belum dijalankan.

### 8. Tautan kedaluwarsa atau akses ditolak

- Gunakan tautan bertanda tangan yang sudah kedaluwarsa atau URL yang mengembalikan 401/403.
- Verifikasi status `NEEDS_USER_ACTION` dan tidak ada retry otomatis tanpa batas.
- Hasil: belum dijalankan.

### 9. JobScheduler Android 14+

- Setelah memulai unduhan, periksa job:
  ```bash
  adb shell dumpsys jobscheduler | grep -i dolo
  ```
- Verifikasi job user-initiated dibuat dan dibatalkan saat unduhan dibatalkan.
- Hasil: belum dijalankan.

### 10. Foreground service legacy

- Uji pada emulator atau perangkat Android 8 sampai 13 jika tersedia.
- Verifikasi notifikasi foreground `dataSync` tampil dan service berhenti setelah task selesai.
- Hasil: belum dijalankan.

### 11. Notifikasi dan aksi

- Verifikasi notifikasi progres menampilkan aksi Jeda dan Batal saat berjalan.
- Verifikasi notifikasi PAUSED menampilkan Lanjutkan dan Batal.
- Verifikasi notifikasi FAILED menampilkan Coba Lagi dan Batal.
- Verifikasi notifikasi selesai hilang atau dapat dibuka ke layar Unduhan.
- Hasil: belum dijalankan.

### 12. Migrasi data

- Instal versi lama yang memakai Room v1 atau v2 jika tersedia.
- Buat data riwayat atau task, lalu tingkatkan ke build ini.
- Verifikasi riwayat tetap ada, status `RUNNING` lama menjadi `DOWNLOADING`, dan aplikasi tidak crash.
- Hasil: belum dijalankan.

## Bukti yang harus dilampirkan

- Tangkapan layar layar Unduhan untuk setiap status.
- Logcat yang difilter:
  ```bash
  adb logcat -d | grep -E "DOLO|id.prasetyoaldo.dolo|Download"
  ```
- Keluaran `dumpsys jobscheduler` dan `dumpsys notification`.
- Catatan waktu dan ukuran file sebelum serta sesudah resume.

## Status

Belum ada hasil perangkat fisik. Emulator CI hanya membuktikan unit test, instrumented test, build, lint, dan migrasi database. Perilaku OEM, MediaStore, pembatasan baterai, dan pemulihan setelah reboot tetap menunggu pengujian manual.
