<p align="center">
  <img src="docs/logo.svg" alt="Logo ScanSaku" width="120" />
</p>

<h1 align="center">ScanSaku</h1>

<p align="center">
  Pemindai dokumen untuk Android. Gratis, tanpa iklan, tanpa akun, dan jalan tanpa internet.
</p>

<p align="center">
  <a href="https://github.com/Arxy-Wins/ScanSaku/releases/latest"><img src="https://img.shields.io/github/v/release/Arxy-Wins/ScanSaku?style=flat-square&label=rilis" alt="Rilis terbaru" /></a>
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84?style=flat-square" alt="Android 10 ke atas" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square" alt="Kotlin dan Jetpack Compose" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/lisensi-PolyForm%20Noncommercial-blue?style=flat-square" alt="Lisensi PolyForm Noncommercial" /></a>
</p>

<p align="center">
  <a href="https://github.com/Arxy-Wins/ScanSaku/releases/latest/download/ScanSaku.apk"><img src="https://img.shields.io/badge/Unduh%20APK-2563EB?style=for-the-badge&logo=android&logoColor=white" alt="Unduh APK" /></a>
</p>

---

## Daftar isi

1. [Apa itu ScanSaku?](#apa-itu-scansaku)
2. [Unduh dan pasang](#unduh-dan-pasang)
3. [Fitur](#fitur)
4. [Cara pakai](#cara-pakai)
5. [Privasi](#privasi)
6. [Membangun dari kode](#membangun-dari-kode)
7. [Dukung ScanSaku](#dukung-scansaku)
8. [Lisensi dan kontak](#lisensi-dan-kontak)

## Apa itu ScanSaku?

ScanSaku mengubah foto kertas atau kartu jadi dokumen yang rapi. Tepinya dicari otomatis, bisa kamu geser
kalau kurang pas, lalu hasilnya dikirim sebagai PDF, Word, JPG, atau PNG.

Semuanya dikerjakan di HP-mu. App ini bahkan tidak punya izin internet, jadi fotomu tidak bisa dikirim ke
mana-mana tanpa kamu yang membagikannya.

## Unduh dan pasang

1. [**Unduh ScanSaku.apk**](https://github.com/Arxy-Wins/ScanSaku/releases/latest/download/ScanSaku.apk). Versi lain ada di halaman
   [Releases](https://github.com/Arxy-Wins/ScanSaku/releases).
2. Buka file itu di HP. Kalau diminta, izinkan pemasangan dari sumber tersebut.

Butuh Android 10 atau lebih baru, HP 64-bit (arm64).

## Fitur

**Memindai**
- Tepi kertas dan kartu (KTP, ATM, kartu mahasiswa) dideteksi otomatis, sudutnya bisa digeser
- Tiga mode: **Satu foto**, **Banyak foto**, dan **Depan belakang** (dua sisi kartu jadi satu halaman A4)
- Impor foto dari galeri atau file PDF

**Mengedit**
- Filter: Asli, Cerah, Abu-abu, Hitam-Putih
- Putar dan balik
- Tanda tangan dengan jari, boleh lebih dari satu per halaman
- Penghapus untuk menutup coretan atau noda

**Membagikan**
- PDF, Word, JPG, atau PNG, dengan pilihan ukuran file
- Watermark, misalnya "Hanya untuk verifikasi", supaya salinan KTP-mu tidak dipakai sembarangan
- Gabung beberapa dokumen jadi satu

**Membaca teks (OCR)**
- Teks di halaman dibaca di HP, jadi dokumen bisa dicari dan teks di PDF bisa diblok
- Halaman yang miring otomatis ditegakkan menurut arah tulisannya

**Tab Alat (ubah file)**
- Ubah antara PDF, Word, Excel, PowerPoint, gambar, CSV, dan Markdown, satu atau banyak file sekaligus
- Gabung PDF, Pisah PDF, Kecilkan file, dan tanda tangan gambar di PDF
- **Tanda tangan digital**: tanda tangani PDF dengan sertifikat milikmu sendiri (.p12 atau .pfx), dan **Periksa tanda tangan**
  untuk melihat apakah PDF berubah sejak ditandatangani. Tanpa internet, jadi pencabutan sertifikat tidak dicek dan tidak ada cap
  waktu dari server

**Merapikan**
- Folder dan pencarian
- Mode terang dan gelap
- Bahasa Indonesia dan Inggris

## Cara pakai

1. Tekan **Scan**, lalu foto kertasnya. Hasil terbaik: alas yang warnanya kontras dan cahaya cukup.
2. Periksa kotak birunya. Geser titiknya kalau meleset.
3. Edit kalau perlu, lalu tekan **Selesai**.
4. Tekan **Bagikan**, pilih formatnya, kirim atau simpan ke Download.

## Privasi

- Tanpa izin internet. Izin yang diminta: kamera, dan akses ke berkas supaya dokumen bisa disimpan di folder
  **Documents/ScanSaku** (Android akan menunjukkan layar pengaturan untuk ini).
- Tanpa akun, tanpa server, tanpa pelacak, tanpa iklan.
- Dokumen ada di folder Documents/ScanSaku, jadi tidak ikut hilang kalau app dihapus. Dokumen dari versi lama dipindahkan
  otomatis dan baru dihapus dari tempat lama setelah salinannya terbukti sama.
- Pembaca teks (OCR) memakai ML Kit dari Google. Pustaka ini tertutup dan membawa kode statistik Google, tetapi kode itu tidak
  bisa mengirim apa pun karena app tidak punya izin internet.
- Kunci pribadi sertifikat untuk tanda tangan digital disimpan di Android Keystore dan tidak bisa dikeluarkan lagi.

## Membangun dari kode

Perlu JDK 17 dan Android SDK (platform 37).

```bash
git clone https://github.com/Arxy-Wins/ScanSaku.git
cd ScanSaku
./gradlew testDebugUnitTest   # jalankan tes
./gradlew assembleDebug       # hasil: app/build/outputs/apk/debug/
```

Untuk APK rilis, siapkan kunci tanda tanganmu sendiri lalu isi `keystore.properties` di folder utama
(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). File itu jangan di-commit.

Spesifikasi dan rencananya ada di [`specs/001-doc-scanner/`](specs/001-doc-scanner/).

## Dukung ScanSaku

ScanSaku gratis, dan semua fiturnya bisa dipakai tanpa bayar apa pun.

Kalau app ini ternyata membantumu dan kebetulan lagi ada rezeki lebih, boleh banget traktir saya lewat
Trakteer. Berapa saja, seikhlasnya. Tidak juga tidak apa-apa kok, sudah dipakai saja saya senang. 😄

<p align="center">
  <a href="https://trakteer.id/zqib81jggendbvumrcyu/tip?open=true"><img src="https://img.shields.io/badge/Traktir%20saya-di%20Trakteer-be1e2d?style=for-the-badge" alt="Traktir saya di Trakteer" /></a>
</p>

Cara lain yang sama berharganya: kasih bintang ⭐, ceritakan ke teman, atau laporkan bug yang kamu temukan.

## Lisensi dan kontak

[PolyForm Noncommercial 1.0.0](LICENSE). Singkatnya:

- ✅ Boleh dipakai, disalin, diubah, diperbaiki, dan dibagikan gratis
- ❌ Tidak boleh dijual atau dipasangi iklan

Kalau kamu membagikan versi modifikasimu, tolong pakai nama dan logo lain, supaya tidak dikira ScanSaku
resmi.

Menemukan bug atau punya saran? Buat [issue](https://github.com/Arxy-Wins/ScanSaku/issues) atau kirim email
ke **scansaku.official@gmail.com**.

Copyright © 2026 ScanSaku
