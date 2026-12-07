# Furina Alarm

Aplikasi alarm native Android (Kotlin, Jetpack Compose, Material 3) dengan tampilan terinspirasi Furina dan Fontaine di Genshin Impact: kertas krem, biru Hydro, aksen emas, tipografi serif, dan bingkai panel bergaris tipis.

## Fitur
- **Beranda**: jam analog angka Romawi, hitung mundur ke alarm berikutnya, ringkasan hari ini (alarm aktif, bunyi hari ini, timer), grafik tujuh hari terakhir, streak, dan kata Furina hari ini.
- **Alarm**: ulangi per hari, label, kata-kata Furina, nada sendiri, volume naik bertahap, pola getar, tunda (snooze).
- **Misi bangun**: hitung cepat, guncang ponsel, atau ingat urutan sebelum alarm bisa dimatikan.
- **Timer** tetap berjalan saat aplikasi ditutup (notifikasi hitung mundur) dan **Stopwatch** dengan lap.
- **Widget** layar utama: alarm berikutnya dengan hitung mundur.
- **Pengingat tidur**: notifikasi sebelum waktu tidur, dihitung dari alarm terdekat dan target jam tidur.
- **Navigasi melayang** berbentuk kapsul.
- **Mode Pomodoro** di Timer: fokus 25 menit dan istirahat bergantian otomatis.
- **Alarm per tanggal** untuk acara sekali jalan.
- **Nada bawaan bertema Fontaine** (tetesan, lonceng opera, harpa) dan **riwayat sesi fokus** mingguan di Beranda.
- **Impor jadwal kuliah (.ics)**: alarm otomatis sebelum kelas pertama tiap hari.
- **Lewati sekali**: lewati kemunculan alarm berikutnya tanpa menghapusnya.
- **Backup dan pemulihan** alarm dan setelan ke berkas JSON.
- **Bahasa**: Indonesia (diselipi bahasa Jepang) atau English.
- **Tema** siang (terang) dan malam (gelap).

## Cara Build APK
### 1. Menggunakan Termux (Langsung di Android)
```bash
# Pastikan openjdk-17, gradle, aapt2, dan Android SDK sudah terpasang
gradle assembleDebug -Pandroid.aapt2FromMavenOverride=$PREFIX/bin/aapt2
```
Hasil APK berada di: `app/build/outputs/apk/debug/app-debug.apk`

### 2. Menggunakan GitHub Actions (rilis otomatis)
Setiap push ke `main` membangun APK **release** yang ditandatangani, lalu menerbitkannya sebagai GitHub Release (`v1.5.N`, N = nomor run). Aplikasi memeriksa rilis terbaru lewat **Setelan > Pembaruan** dan bisa memasangnya langsung.

Agar semua build memakai kunci yang sama (supaya bisa saling menimpa), tambahkan empat secret di **Settings > Secrets and variables > Actions**:

| Secret | Isi |
|---|---|
| `KEYSTORE_BASE64` | file keystore (`.jks`) dalam format base64 |
| `KEYSTORE_PASSWORD` | password keystore |
| `KEY_ALIAS` | alias kunci |
| `KEY_PASSWORD` | password kunci |

Simpan keystore di tempat aman. Jangan masukkan ke repo. Kalau hilang, aplikasi tidak bisa lagi diperbarui dan harus di-uninstall lalu dipasang ulang.
