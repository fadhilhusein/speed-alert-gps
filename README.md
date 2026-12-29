# SpeedAlert GPS (`VELOX GPS` & `Claude - Rambu`)

Aplikasi Android **Live GPS Speedometer** (Kotlin + Jetpack Compose) dengan pengaturan batas kecepatan, alarm sirene + TTS Bahasa Indonesia + getaran, layar berkedip merah saat melebihi batas, serta **Peta GPS Live Terintegrasi & Mode Split-Screen Google Maps** pada orientasi Landscape.

## Fitur Utama
- **2 Tema Desain Kokpit (1-Tap Switch di Pengaturan):**
  - **Claude - Rambu (Default):** Desain rambu jalan kontras tinggi dengan warna status: `Aman` hijau, `Hampir batas` kuning, `Terlalu cepat` merah berkedip.
  - **VELOX GPS (Tactical Dark OLED):** Radial dial `240°`, indikator satelit GNSS, dan mode proyeksi kaca depan **HUD Mirror**.
- **Mode Landscape Rambu + Peta GPS & Google Maps:**
  - **Rail navigasi:** `Kecepatan`, `Alarm`, dan `Perjalanan` tersedia di landscape. Rail dapat diciutkan.
  - **Panel mengemudi:** Kecepatan, status, dan penggaris batas selalu terlihat di sisi kiri.
  - **3 Mode Panel Kanan:**
    1. **`Peta`:** Peta jalan langsung di dalam aplikasi (`OSMDroid`, tema siang/malam, panah kendaraan, jejak rute, ikuti GPS) dengan ringkasan perjalanan dan tombol Google Maps.
    2. **`Slot GMaps`:** Area kosong untuk jendela Google Maps (*PiP*) atau **Split-Screen** (`FLAG_ACTIVITY_LAUNCH_ADJACENT`).
    3. **`Info`:** Tampilan penuh angka kecepatan, status, dan statistik perjalanan.
  - **Multi-Window:** Tata letak ringkas otomatis saat aplikasi berada di jendela Split-Screen yang sempit.
- **Peringatan Overspeed Aktif:**
  - Latar belakang berkedip merah darurat, sirene kabin (`AudioTrack` / `USAGE_ALARM`), peringatan suara **TTS Bahasa Indonesia**, getaran haptik, dan tombol *Redam 30 Detik*.
  - **Pola alarm:** `3x, lalu jeda` (bawaan, jeda 5 sampai 60 detik) atau `Terus-menerus`. Pola ini mengatur suara, getar, dan kedip layar.
- **Mode Simulasi GPS:** Uji speedometer, alarm merah berkedip, dan pergerakan kendaraan di peta secara langsung tanpa perlu berkendara.

## Cara Install APK di HP Android
1. Buka file [**`releases/SpeedAlert-GPS-debug.apk`**](releases/SpeedAlert-GPS-debug.apk) (`v1.4.3`) di repository ini lalu tekan **Download raw file** (atau buka melalui halaman **Releases `v1.4.3`**).
2. Buka file APK di HP Android, izinkan *Install unknown apps* jika diminta, lalu install.
3. Berikan izin **Lokasi (GPS)** saat aplikasi dibuka pertama kali.

## Build & Test dari Source
```bash
./gradlew testDebugUnitTest assembleDebug
```
APK hasil build berada di `app/build/outputs/apk/debug/app-debug.apk`.
