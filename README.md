# SpeedAlert GPS (`VELOX GPS` & `Claude - Rambu`)

Aplikasi Android **Live GPS Speedometer** (Kotlin + Jetpack Compose) dengan pengaturan batas kecepatan, alarm sirene + TTS Bahasa Indonesia + getaran, layar berkedip merah saat melebihi batas, serta **Peta GPS Live Terintegrasi & Mode Split-Screen Google Maps** pada orientasi Landscape.

## Fitur Utama
- **2 Tema Desain Kokpit (1-Tap Switch di Pengaturan):**
  - **VELOX GPS (Default — Tactical Dark OLED):** Radial dial `240°`, indikator satelit GNSS, mode proyeksi kaca depan **HUD Mirror**, grafik profil kecepatan & ekspor log `.gpx`.
  - **Claude - Rambu:** Desain rambu jalan kontras tinggi dengan pengukur level warna (`Aman` Hijau, `Hampir Batas` Kuning, `Terlalu Cepat` Merah Berkedip).
- **Mode Landscape Collapsible + Peta GPS & Google Maps:**
  - **Collapse Menu & Panel Kiri:** Navigation rail samping kiri dapat diciutkan menjadi ikon ringkas (`46dp`), memadatkan speedometer di sisi kiri (`38%`) sehingga sisi kanan (`62%`) lapang.
  - **3 Mode Panel Kanan Landscape:**
    1. **`Peta Live`:** Peta jalan GPS langsung di dalam aplikasi (`OSMDroid` mode malam/siang, panah arah kendaraan real-time, garis jejak rute hijau/merah, auto-follow GPS).
    2. **`Slot GMaps`:** Area kosong khusus di sisi kanan untuk menaruh jendela *Picture-in-Picture (PiP)* Google Maps atau meluncurkan **Google Maps Split-Screen** berdampingan (`FLAG_ACTIVITY_LAUNCH_ADJACENT`).
    3. **`Kontrol` / `Info Teks`:** Tampilan penuh kartu preset batas kecepatan & telemetri perjalanan.
  - **Multi-Window Split-Screen Otomatis:** Mendukung Android Split-Screen (`resizeableActivity="true"`) dengan tata letak ringkas otomatis saat dibuka berdampingan dengan Google Maps.
- **Peringatan Overspeed Aktif:**
  - Latar belakang berkedip merah darurat, sirene kabin (`AudioTrack` / `USAGE_ALARM`), peringatan suara **TTS Bahasa Indonesia**, getaran haptik, dan tombol *Redam 30 Detik*.
- **Mode Simulasi GPS:** Uji speedometer, alarm merah berkedip, dan pergerakan kendaraan di peta secara langsung tanpa perlu berkendara.

## Cara Install APK di HP Android
1. Buka file [**`releases/SpeedAlert-GPS-debug.apk`**](releases/SpeedAlert-GPS-debug.apk) di repository ini lalu tekan **Download raw file** (atau unduh melalui halaman **Releases `v1.3.0`**).
2. Buka file APK di HP Android, izinkan *Install unknown apps* jika diminta, lalu install.
3. Berikan izin **Lokasi (GPS)** saat aplikasi dibuka pertama kali.

## Build & Test dari Source
```bash
./gradlew testDebugUnitTest assembleDebug
```
APK hasil build berada di `app/build/outputs/apk/debug/app-debug.apk`.
