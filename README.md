# Merchant Speaker Universal

Aplikasi Soundbox / Speaker Notifikasi Android native (Kotlin + Jetpack Compose) untuk membacakan notifikasi pembayaran masuk dari **berbagai aplikasi merchant & QRIS** secara *real-time* menggunakan suara Bahasa Indonesia (*Text-to-Speech*) + efek suara koin emas.

Dirancang agar stabil berjalan seharian penuh di **Android 13+ / MIUI 14** tanpa mati diam-diam saat aplikasi tidak dibuka.

## Merchant yang Didukung
Anda dapat memilih merchant mana saja yang ingin diaktifkan dari tab **Merchant**, atau menambahkan aplikasi kasir/e-wallet secara manual:

| Merchant | Package Name |
| --- | --- |
| GoPay Merchant | `com.gojek.gopaymerchant` |
| GrabMerchant | `com.grab.merchant` |
| DANA / DANA Bisnis | `id.dana` |
| Shopee / Mitra Shopee | `com.shopee.partner.id`, `com.shopee.mitra.id`, `com.shopee.id` |
| OVO / OVO Merchant | `id.ovo.merchant`, `ovo.id` |
| BCA Merchant | `com.bca.merchant` |
| BRI Merchant | `id.co.bri.merchant` |
| Livin' Merchant | `id.bmri.livinmerchant` |
| BNI Merchant | `id.co.bni.merchant` |
| **Custom App** | Tambah manual nama & package name aplikasi apa saja |

## Fitur Utama

### 1. Keandalan Anti-Mati 4 Lapis & Anti-Terlewat
- **Persistent Foreground Service (`START_STICKY`)**: Menjaga proses tetap aktif dengan *heartbeat* tiap 60 detik dan memicu `requestRebind()` otomatis jika listener terputus.
- **Catch-Up Otomatis Saat Reconnect**: Saat listener tersambung kembali setelah jeda pemutusan singkat, `CatchUpPolicy` memindai notifikasi aktif dari merchant yang dipilih (maksimal 15 menit terakhir sejak *heartbeat* terakhir) dan membacakannya tanpa duplikasi.
- **Auto-Restart `onTaskRemoved()`**: Jika aplikasi terhapus dari *Recent Apps*, service menjadwalkan `AlarmManager` 1,5 detik untuk menyalakan ulang layanan secara otomatis.
- **WorkManager Watchdog (15 Menit) & BootReceiver**: Lapisan cadangan untuk memulihkan layanan setelah restart HP, update aplikasi, atau pembatasan latar belakang.

### 2. Self-Healing Audio & Efek Koin Emas
- **Antrean Suara Sekuensial (`Channel.UNLIMITED`)**: Pembayaran yang masuk berdekatan dibacakan berurutan tanpa saling memotong.
- **Auto-Recovery TTS**: Dilengkapi *mutex* inisialisasi, `PARTIAL_WAKE_LOCK` saat layar mati, `AudioFocus`, dan *watchdog* 15 detik yang otomatis me-reset dan membangun ulang `TextToSpeech` bila terjadi error atau *hang*.
- **Nada Pembuka**: *Efek Koin Emas* (`res/raw/coin_chime.mp3` via `MediaPlayer`), *Nada Bell Ringkas* (`AudioTrack`), atau *Tanpa Nada*.
- **Kontrol Audio Lengkap**: Pilihan karakter suara Wanita/Pria, volume minimal (*auto-boost* saat mode senyap), kecepatan bicara, nada (*pitch*), dan opsi ulangi 2x saat sekitar ramai.

### 3. Parser Universal Anti *False Positive*
- Mendukung format nominal `Rp` dan `IDR`.
- Memblokir notifikasi jebakan seperti pencairan/tarik dana, settlement, refund, transaksi gagal/batal, promo/cashback/voucher, tagihan, transfer keluar, serta `FLAG_GROUP_SUMMARY`.
- Deduplikasi persisten (`DeduplicationStore`) berbasis `notificationKey + whenTime` dan jendela pembaruan cepat 3 detik.

### 4. Antarmuka 4 Tab
- **Beranda**: Status izin & koneksi speaker, daftar merchant aktif, ringkasan pemasukan harian, tombol *Tes Suara Sekarang*, *Simulasi Masuk*, *Rekoneksi*, dan riwayat transaksi dari SQLite dengan label warna tiap merchant.
- **Merchant**: Toggle aktif/nonaktif tiap merchant, deteksi aplikasi terpasang (*Aktifkan Terpasang*), dan *Tambah Manual*.
- **Kustomisasi**: Editor format kalimat TTS dengan variabel dinamis (`{merchant}`, `{nominal}`, `{pengirim}`, `{waktu}`, `{aplikasi}`, `{pesan}`), pratinjau langsung, dan filter kata kunci.
- **Pengaturan**: Karakter suara, pilihan *chime*, slider volume/kecepatan/pitch, paksa suara saat senyap, ulangi 2x, serta *Checklist Anti-Mati MIUI 14* dan *Log Diagnostik*.

## Cara Build

### Prasyarat
- JDK 17
- Android SDK (API 35)
- `local.properties` berisi `sdk.dir=<path-ke-Android-Sdk>`

### Build Debug & Unit Test
```bash
./gradlew testDebugUnitTest assembleDebug
```

### Build Signed Release APK
1. Salin `keystore.properties.example` menjadi `keystore.properties` lalu isi kredensial keystore Anda.
2. Jalankan:
```bash
./gradlew assembleRelease
```
Output APK berada di `app/build/outputs/apk/release/app-release.apk`.

## Panduan Pengaturan di HP Xiaomi / MIUI 14
1. Aktifkan **Akses Notifikasi** untuk *Merchant Speaker Universal Reader*.
2. Aktifkan **Izin Notifikasi** (Android 13+).
3. Atur baterai ke **Tidak ada pembatasan (*No restrictions*)**.
4. Aktifkan **Mulai Otomatis (*Autostart*)** di pengaturan MIUI dan **kunci (gembok)** aplikasi di *Recent Apps*.
5. Di pengaturan notifikasi aplikasi merchant (GoPay Merchant, GrabMerchant, DANA, dll.), pastikan **Tampilkan notifikasi** tetap **Aktif** (suara notifikasi bawaan boleh disenyapkan agar tidak bentrok dengan suara speaker).

## Lisensi

Proyek ini dilisensikan di bawah [MIT License](LICENSE).
