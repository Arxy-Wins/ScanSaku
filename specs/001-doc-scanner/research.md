# Research: Keputusan Teknis

## 1. Kamera, deteksi tepi, dan pelurusan
- **Decision** (diubah 2026-12-10): Kamera dan layar atur sudut dibuat sendiri dengan CameraX
  (kamera) dan OpenCV (deteksi tepi dan pelurusan). Deteksi dijalankan setelah foto diambil, bukan
  di pratinjau kamera.
- **Rationale**: Pemilik proyek ingin desain sendiri. Tanpa Google Play Services, sehingga bisa
  open source penuh. Deteksi sekali per foto lebih sederhana daripada deteksi langsung.
- **Cara deteksi** (diubah 2026-12-11, latar ramai membuat cara lama gagal):
  1. Pisahkan objek di tengah dari latar dengan GrabCut (gambar 400 px), buang bagian menempel
     seperti lengan dengan operasi opening beberapa ukuran. Sebelumnya, bagian yang warnanya tidak
     seperti kertas (tangan, celah gelap) dibuang dari hasil pemisahan. Tiap hasilnya dibaca dua cara (titik
     terluar, dan garis lurus per sisi supaya tonjolan diabaikan), pilih yang paling menutupi objek dan
     garisnya menempel ke tepi asli, lalu geser tiap sisi ke tepi terdekat kalau tidak menjauh dari
     bentuk objek. Terakhir, kalau
     warna kertas masih berlanjut di luar suatu sisi (kotak berhenti di garis cetak, misal garis kop
     surat), sisi itu didorong keluar sampai warnanya berubah.
  2. Kalau tidak meyakinkan (misal kertas memenuhi foto): cara lama, yaitu Canny → kontur →
     segiempat cembung terbesar (minimal 20% luas gambar).
  3. Tidak ketemu → sudut bawaan 5% dari tepi.
- **Diuji** di laptop (OpenCV 5.1.0 Python) pada 4 foto asli (ruang ramai, kop surat bergaris,
  cahaya redup): sudut meleset paling jauh 0,8% dari tinggi foto, kecuali foto redup 2,5%.
- **Alternatives**: ML Kit Document Scanner (keputusan sebelumnya; cepat dan akurat, tetapi
  tampilannya tidak bisa diubah).
- **Konsekuensi**: Pengerjaan lebih lama, deteksi harus disetel sendiri, app meminta izin kamera.
- **Ukuran APK**: OpenCV besar. APK pribadi dibangun hanya untuk `arm64-v8a`.
- **Versi library** (dicek 2026-12-11): CameraX 1.7.0, OpenCV (`org.opencv:opencv`) 5.1.0, dipilih
  pemilik proyek supaya tidak perlu pindah versi besar belakangan. API OpenCV 5 berbeda sebagian dari
  4, jadi contoh lama perlu dicek saat T016.

## 2. Impor
- **Galeri**: Photo Picker bawaan Android; foto masuk ke alur atur sudut yang sama dengan kamera.
- **File gambar**: `OpenMultipleDocuments` (`image/jpeg`, `image/png`); masuk utuh (sudut = seluruh
  gambar), orientasi EXIF diterapkan. Sudutnya bisa diatur belakangan.
- **PDF**: `android.graphics.pdf.PdfRenderer`, tiap halaman dirender ke JPEG (latar putih, sekitar
  200 dpi), satu per satu. Teks menjadi gambar; PDF berpassword tidak didukung.
- Tidak ada yang butuh izin penyimpanan.

## 3. Penyimpanan
- **Decision**: Folder per dokumen berisi `doc.json` dan foto asli. Hasil edit tidak disimpan
  sebagai gambar baru, melainkan sebagai data yang diterapkan saat ditampilkan dan diekspor.
  Thumbnail disimpan sebagai cache yang boleh dihapus.
- **Rationale**: Semua edit bisa diubah lagi, foto asli tidak pernah ditimpa, mudah dites di JVM.
- **Alternatives**: Room (menambah KSP dan migrasi tanpa manfaat nyata di skala ini).

## 4. Urutan penerapan edit
- Foto asli disimpan **sudah tegak dan tanpa EXIF** (diputar sekali saat diambil atau diimpor, sisi
  panjang maks 4000 px). Sudut dan coretan selalu mengacu ke gambar tegak ini.
- **Decision**: foto asli → coretan penghapus → luruskan sesuai sudut → filter → tanda tangan → balik (cermin) → putar.
- Warna penghapus dihitung saat render, tidak disimpan: gambar dibagi kotak kecil, warna kertas
  tiap kotak diambil dari piksel terang di luar coretan (tinta terbuang), kotak yang tertutup penuh
  mengikuti tetangganya, lalu dihaluskan antar kotak. Kotlin biasa supaya bisa dites di laptop. Isian hanya boleh bergantung pada piksel **di luar** coretan,
  supaya isi yang ditutup tidak bocor. Alternatif ditolak: putih polos (bekasnya kelihatan di kertas
  krem atau berbayang), pilih warna manual (menambah langkah).
- Coretan penghapus disimpan dalam koordinat **foto asli** (0..1), supaya tetap menutup bagian yang
  sama setelah sudut diubah.
- Tanda tangan disimpan dalam koordinat **halaman setelah diluruskan, sebelum diputar** (0..1),
  supaya ikut berputar dan terbalik bersama halaman.

## 5. Filter
- **Decision**: Buatan sendiri pada `IntArray`. Cerah (naikkan terang dan kontras), Abu-abu
  (hilangkan saturasi), Hitam-Putih (ambang adaptif per area).
- **Rationale**: Ambang adaptif tetap terbaca saat ada bayangan, dan bisa dites di JVM.

## 6. PDF
- **Decision** (diubah 2026-12-11): Tulis sendiri PDF minimal yang menyisipkan JPEG apa adanya
  (`DCTDecode`), halaman mengikuti bentuk gambar dengan sisi panjang 842 pt.
- **Rationale**: Besar file mengikuti kualitas JPEG yang dipilih (FR-027), dan bisa dites di JVM.
- **Alternatives**: `android.graphics.pdf.PdfDocument` (tidak memberi kendali atas kompresi gambar,
  tidak bisa dites di JVM); iText/PDFBox (besar).

## 7. Ukuran file ekspor
| Pilihan | Resolusi di A4 | Kualitas JPEG |
|---|---|---|
| Kecil | 100 dpi (827 x 1169 px) | 60 |
| Sedang | 150 dpi (1240 x 1754 px) | 75 |
| Asli (bawaan) | 200 dpi (1654 x 2339 px) | 90 |

Berlaku untuk semua format. PNG hanya mengikuti resolusi. Gambar tidak pernah diperbesar.
Angka ini titik awal; sesuaikan kalau SC-005 tidak tercapai.

## 8. KTP
- **Deteksi tepi kartu**: kandidat dari Canny di tiga saluran Lab, diterima kalau rasionya 1,586 ±13%,
  keempat sisinya punya tepi, dan tidak menempel tepi foto (`detect/CardDetector.kt`).
- **Decision**: Satu halaman bertipe `KTP` dengan dua sisi, masing-masing punya foto asli, sudut,
  dan coretan sendiri. Saat dirender, kedua sisi ditempatkan di A4 pada ukuran ID-1
  (85,6 x 53,98 mm = 242,6 x 153,0 pt), di tengah, depan di atas.
- **Rationale**: Sudut tiap sisi tetap bisa diatur ulang, dan hasil cetak seukuran kartu asli.

## 9. DOCX
- **Decision**: Tulis sendiri arsip ZIP berisi XML minimal.
- **Alternatives**: Apache POI (sangat besar dan merepotkan di Android).

## 10. Simpan ke Download dan bagikan
- **Decision**: `MediaStore.Downloads` untuk simpan; `FileProvider` untuk bagikan. Daftar app diambil
  dengan `PackageManager.queryIntentActivities` (`ACTION_SEND`, atau `ACTION_SEND_MULTIPLE` untuk banyak
  file) sesuai MIME; "Lainnya" memakai share sheet. Manifest butuh blok `<queries>` untuk kedua intent
  itu (Android 11 ke atas).
- **Rationale**: Mulai Android 10 tidak butuh izin penyimpanan.

## 11. Privasi
- **Decision**: Tidak meminta izin `INTERNET` (hapus juga bila terbawa library, dengan
  `tools:node="remove"`). `allowBackup="false"` dan aturan ekstraksi data yang mengecualikan semua file.
- **Rationale**: Memenuhi FR-016 dan FR-017, dijamin oleh Android.

## 12. Pengaturan tampilan
- **Decision**: Simpan pilihan di `SharedPreferences`; tema Compose terang/gelap dengan warna tetap
  (bukan warna dinamis dari wallpaper), sesuai desain biru-putih.

## 12b. Dua bahasa
- **Decision**: teks di `res/values/strings.xml` (Indonesia, bawaan) dan `res/values-en/strings.xml`.
  Ganti bahasa di dalam app dengan `AppCompatDelegate.setApplicationLocales`, jadi `MainActivity`
  turunan `AppCompatActivity` dan butuh library `androidx.appcompat`.
- **Rationale**: pemilih bahasa per app bawaan Android baru ada di Android 13, sedangkan minSdk 29.

## 12c. Ikon app mengikuti mode gelap
- **Decision**: dua `activity-alias` dengan intent `LAUNCHER`, `.IconLight` (aktif sejak pasang) dan
  `.IconDark`; `MainActivity` sendiri tanpa intent `LAUNCHER`. Saat app masuk latar belakang
  (`onStop`), kalau tampilan aktif tidak cocok dengan alias yang menyala: nyalakan yang baru dulu,
  baru matikan yang lama (`setComponentEnabledSetting` dengan `DONT_KILL_APP`).
- **Rationale**: launcher tidak bisa diandalkan memakai resource `-night` untuk ikon.
- **Risiko**: di sebagian launcher pintasan di layar utama pindah atau hilang; harus dicoba di HP asli.

## 13. Versi SDK
- **Decision** (diubah 2026-12-11): compileSdk 37.2, `platforms/android-37.2`.
- **Rationale**: Compose UI 1.13.1 (dari BOM 2026.12.00) mensyaratkan minimal 37.1; terbukti saat
  build pertama.
