# Furina Alarm — Fontaine Opera Edition (Native Android)

Aplikasi alarm native Android berbasis **Kotlin + Jetpack Compose + Material 3** dengan estetika **Furina (Fontaine / Hydro Archon - Genshin Impact)** dan fitur lengkap.

## Fitur Utama
1. **Dual Arkhe Theme (Ousia & Pneuma)**:
   - **Ousia Mode (Gelap)**: Palet Midnight Fontaine Navy, Velvet Indigo, dan aksen Opera Gold.
   - **Pneuma Mode (Terang)**: Palet Porcelain Pearl, Luminous Aqua, dan Royal Hydro Blue.
2. **Jam Analog & Digital Ornamen Fontaine**:
   - Dial jam kustom dengan gelombang riak Hydro animasi, penanda emas Opera Epiclese, dan hitung mundur otomatis menuju alarm berikutnya.
3. **Misi Anti-Ketiduran ("Ujian Opera Epiclese")**:
   - **Standar**: Tombol hentikan langsung.
   - **Sidang Matematika**: Selesaikan soal aritmatika sebelum alarm berhenti.
   - **Guncangan Hydro**: Guncangkan ponsel untuk mengisi pengukur Hydro hingga 100%.
   - **Ujian Salon Solitaire**: Hafalkan dan ulangi urutan simbol Crabaletta, Chevalmarin, Usher, dan Mahkota Hydro.
4. **Kustomisasi Alarm Lengkap**:
   - Preset kutipan ikonik Furina untuk setiap alarm.
   - Volume naik bertahap (*Crescendo Fade-In* 0–60 detik) agar bangun lebih nyaman.
   - Pemilihan nada dering sistem atau file audio lokal (`.mp3` / `.ogg` / `.wav`).
   - Pola getaran khusus (Gelombang Lembut, Mars Opera, Detak Jantung, Mati).
   - Durasi *Snooze* fleksibel (5–30 menit) beserta batas maksimal snooze.
5. **Salon Solitaire Focus Timer & Stopwatch**:
   - Timer fokus bertema Fontaine (*Tea Time Macaron*, *Opera Rehearsal*, *Courtroom Trial*, atau kustom) dengan cincin progres Hydro.
   - Stopwatch presisi milidetik dengan pencatatan *Lap* dan penanda putaran tercepat/terlambat.
6. **Statistik Kebiasaan Bangun**:
   - Mencatat *streak* bangun tepat waktu, tingkat keberhasilan, dan rata-rata *snooze*.

## Cara Build APK
### 1. Menggunakan Termux (Langsung di Android)
```bash
# Pastikan openjdk-17, gradle, aapt2, dan Android SDK sudah terpasang
gradle assembleDebug -Pandroid.aapt2FromMavenOverride=$PREFIX/bin/aapt2
```
Hasil APK berada di: `app/build/outputs/apk/debug/app-debug.apk`

### 2. Menggunakan GitHub Actions
Push folder proyek ini ke repositori GitHub. Workflow `.github/workflows/build-apk.yml` akan otomatis mengompilasi APK dan menyediakannya di tab **Actions -> Artifacts**.
