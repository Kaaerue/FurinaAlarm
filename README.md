# Furina Alarm

Aplikasi alarm native Android (Kotlin, Jetpack Compose, Material 3) dengan tampilan terinspirasi Furina dan Fontaine di Genshin Impact: kertas krem, biru Hydro, aksen emas, tipografi serif, dan bingkai panel bergaris tipis.

## Fitur
- **Beranda**: jam analog angka Romawi, hitung mundur ke alarm berikutnya, ringkasan hari ini (alarm aktif, bunyi hari ini, timer), grafik tujuh hari terakhir, streak, dan kata Furina hari ini.
- **Alarm**: ulangi per hari, label, kata-kata Furina, nada sendiri, volume naik bertahap, pola getar, tunda (snooze).
- **Misi bangun**: hitung cepat, guncang ponsel, atau ingat urutan sebelum alarm bisa dimatikan.
- **Timer** dan **Stopwatch** dengan lap.
- **Tema** siang (terang) dan malam (gelap).

## Cara Build APK
### 1. Menggunakan Termux (Langsung di Android)
```bash
# Pastikan openjdk-17, gradle, aapt2, dan Android SDK sudah terpasang
gradle assembleDebug -Pandroid.aapt2FromMavenOverride=$PREFIX/bin/aapt2
```
Hasil APK berada di: `app/build/outputs/apk/debug/app-debug.apk`

### 2. Menggunakan GitHub Actions
Push folder proyek ini ke repositori GitHub. Workflow `.github/workflows/build-apk.yml` otomatis mengompilasi APK dan mengunggahnya langsung sebagai `app-debug.apk` (tanpa zip) di bagian Artifacts pada run di tab **Actions**.
