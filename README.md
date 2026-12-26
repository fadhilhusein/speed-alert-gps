# SpeedAlert GPS

Aplikasi Android **Live GPS Speedometer** (Kotlin + Jetpack Compose) dengan pengaturan batas kecepatan, alarm suara, getaran, dan layar berkedip merah saat kecepatan kendaraan mencapai atau melebihi batas.

## Fitur Utama
- **Live GPS Speedometer:** Pengukuran kecepatan real-time via Android `LocationManager` (`GPS_PROVIDER`) dengan filter jitter saat berhenti dan fallback kalkulasi koordinat Haversine.
- **Pengaturan Batas Kecepatan:** Slider (`10–180 km/h`), tombol `-5`/`+5`, preset cepat (`40`, `60`, `80`, `100`, `120` km/h), dan simpan otomatis via `SharedPreferences`.
- **Peringatan Overspeed:**
  - Background aplikasi berkedip merah terang + banner peringatan kontras tinggi.
  - Suara alarm dual-tone berulang (`AudioTrack` / `USAGE_ALARM`, fallback `ToneGenerator`) + getaran.
- **Statistik Perjalanan:** Kecepatan maks, rata-rata, jarak tempuh, jumlah pelanggaran batas, tombol reset, dan ganti satuan `km/h` ↔ `mph`.
- **Mode Simulasi (Tes Alarm):** Uji gauge, layar berkedip merah, dan bunyi alarm di dalam ruangan tanpa perlu berkendara.

## Cara Install APK di HP Android
1. Buka tab **Releases** di repository ini.
2. Download file **`SpeedAlert-GPS-debug.apk`**.
3. Buka file APK di HP Android, izinkan *Install from unknown sources* jika diminta, lalu install.
4. Saat pertama kali dibuka, berikan izin **Lokasi (GPS)** agar speedometer dapat membaca kecepatan kendaraan.

## Build & Test dari Source
```bash
./gradlew testDebugUnitTest assembleDebug
```
APK hasil build berada di `app/build/outputs/apk/debug/app-debug.apk`.
