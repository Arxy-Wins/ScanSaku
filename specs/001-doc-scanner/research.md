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
- Tidak ada yang butuh izin penyimpanan sampai 1.0; sejak 1.5 izin itu diminta untuk folder dokumen (nomor 19).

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

## 14. OCR (1.5)
- **Decision** (2026-12-12): ML Kit Text Recognition v2, artefak **bundled**
  `com.google.mlkit:text-recognition` (aksara Latin, sekitar 4 MB per arsitektur menurut dokumentasi
  Google). **Jangan** pakai `play-services-mlkit-text-recognition`: butuh Google Play Services dan
  mengunduh model.
- **Rationale**: lebih akurat untuk foto kamera; berjalan di HP tanpa internet.
- **Alternatives**: Tesseract (terbuka penuh, kurang akurat untuk foto miring atau buram).
- **Konsekuensi**: bagian ini kodenya tertutup. Menurut ketentuan ML Kit, foto dan teks tidak dikirim,
  tetapi library mengirim statistik pemakaian ke Google; di app ini tidak bisa terkirim karena izin
  `INTERNET` dibuang. Ketentuan itu juga meminta pengguna diberi tahu (README).
- **Belum terbukti**: OCR tetap jalan dengan `INTERNET` dibuang dan di HP tanpa Google Play Services;
  komponen dan izin apa yang dibawa library ke manifest. Dicek di tugas pertama OCR.

## 15. Teks halaman (1.5)
- Teks dibaca dari **hasil render halaman** (sesudah penghapus, sudut, filter, balik, putar), tidak
  pernah dari foto asli.
- Disimpan per halaman beserta posisi tiap kata dan sidik edit (sudut, coretan, filter, putaran,
  balik, tanda tangan). Sidik tidak cocok → teks dianggap tidak ada dan dibaca ulang.
- PDF bisa dicari: `PdfWriter` menambah lapisan teks tak terlihat (render mode 3) di posisi kata.

## 16. Putar otomatis, judul, data KTP (1.5)
- **Putar otomatis**: baca gambar kecil, pilih arah dari sudut baris atau jumlah teks terbaca di empat
  arah. Cara mana yang cukup akurat ditentukan saat dicoba. Ragu → tidak diputar.
- **Judul**: baris dengan huruf paling besar di sepertiga atas halaman pertama, dipotong 60 huruf.
  Ragu → nama tanggal dan jam.
- **Data KTP**: Kotlin biasa; NIK = 16 angka, Nama dan Alamat = teks setelah labelnya.

## 17. Alat PDF (1.5)
- **Decision**: PdfBox-Android (Apache 2.0) untuk Gabung, Pisah, Kecilkan, dan Tanda tangan, supaya
  teks asli tetap teks. Ini mengubah penolakan PDFBox di nomor 6, yang hanya soal membuat PDF scan.
- **Kecilkan**: kompres ulang gambar di dalam PDF; hasil tidak lebih kecil → tidak disimpan.
- PDF ke Gambar tetap memakai `PdfRenderer`.

## 19. Dokumen tetap ada setelah app dihapus (1.5)
- **Decision**: simpan dokumen di `Documents/ScanSaku/` dengan izin "Akses semua file" (Android 11 ke
  atas; `MANAGE_EXTERNAL_STORAGE`) dan, di Android 10, izin penyimpanan dengan
  `requestLegacyExternalStorage` (jalannya di HP target dicek di T100). Folder dibaca lagi otomatis
  setelah pasang ulang.
- **Rationale**: pilihan pemilik (B2). Aturan Play Store yang membatasi izin ini tidak berlaku karena app
  dipasang lewat APK. Tanpa cloud dan tanpa izin internet.
- **Alternatives**: SAF pilih folder (tanpa izin luas, tetapi harus dipilih ulang setelah pasang ulang);
  MediaStore (file tetap ada, tetapi app yang dipasang ulang tidak boleh membacanya); cadangan zip manual
  (harus diingat pengguna).
- **Konsekuensi**: app lain berizin sama bisa membaca dokumen; teks OCR dipisah ke penyimpanan privat;
  `doc.json` diperlakukan tidak dipercaya (`security.md` 15).

## 18. Konversi format (1.5)
- **DOCX, XLSX, dan PPTX**: baca dan tulis sendiri (ZIP + XML). Apache POI terlalu besar.
- **Markdown**: `commonmark-java` untuk membaca.
- **Word/Markdown ke PDF**: gambar teks ke halaman A4 dengan `android.graphics.pdf.PdfDocument`,
  sehingga teks tetap bisa dicari. Tata letak hanya untuk unsur di FR-055 dan FR-057.
- **CSV**: UTF-8, pemisah koma atau titik koma dideteksi saat dibaca.
- **.doc dan .ppt lama**: diubah otomatis ke .docx/.pptx dulu (FR-077). Pustaka belum dipilih; kandidat
  Apache POI modul scratchpad. Ukuran APK dan jalannya di Android dicek di T099 sebelum dikoding.
- **PowerPoint**: hanya .pptx untuk diproses (setelah perubahan otomatis di atas). PPT ke PDF menggambar kotak teks dan gambar tiap slide ke halaman dengan
  `PdfDocument` (ukuran halaman = ukuran slide); PPT ke Word mengambil teks dan gambar per slide;
  PDF ke PPT menyusun satu gambar halaman (`PdfRenderer`) per slide, ditulis satu per satu ke file hasil (maks 500 halaman), karena PDF ke slide yang bisa
  diedit tidak bisa dibuat andal tanpa server; Word ke PPT memecah slide di Judul 1.

## 20. Tanda tangan digital (1.5)

Rencana, bukan fakta yang sudah dibuktikan; T111 (uji coba) harus lulus sebelum yang lain dikerjakan.

- **Bentuk tanda tangan**: PDF dengan SubFilter `ETSI.CAdES.detached` (PAdES dasar, B-B), tanda tangan CMS atas hash SHA-256. Tidak ada cap waktu dan pengecekan pencabutan karena app tanpa izin internet.
- **Pustaka**: PdfBox-Android untuk menyiapkan kamus tanda tangan dan rentang byte; BouncyCastle (`bcprov` dan `bcpkix`) untuk membuat CMS dan membaca rantai. Android tidak membawa pustaka kriptografi yang lengkap, jadi BouncyCastle perlu dibundel; selisih ukuran APK setelah R8 diukur di T111.
- **Kunci**: sertifikat .p12 dibaca saat impor, kunci masuk Android Keystore. Yang didukung Keystore: RSA dan EC P-256, P-384, P-521; Ed25519 dan kurva brainpool tidak. Impor dengan `DIGEST_SHA256` dan padding `SIGNATURE_PADDING_RSA_PKCS1` untuk RSA, simpan seluruh rantai sertifikat, kunci butuh autentikasi per penggunaan. Penandatangan khusus (`ContentSigner`) membungkus `java.security.Signature` yang dibuka dari Keystore.
- **Autentikasi**: di Android 10 kunci layar bersama `CryptoObject` tidak bisa dipakai bersamaan; jalur itu diuji terpisah. Kunci menjadi tidak berlaku kalau kunci layar dihapus atau sidik jari berubah; app menjelaskan dan meminta impor ulang.
- **Urutan**: gambar tanda tangan ditempel dan diratakan dulu, tanda tangan kriptografi terakhir. Perubahan sesudahnya (Gabung, Pisah, Kecilkan, watermark, Kecil/Sedang) merusaknya. Satu penandatanganan menghasilkan satu tanda tangan; kotaknya ada pada gambar terakhir.
- **Memeriksa**: byte asli berkas dibaca lewat pemilih berkas sistem. "Dari penyimpanan" (FR-072) mengubah PDF jadi dokumen scan sehingga tanda tangannya hilang. Hasil integritas: tidak berubah, berubah, rusak, tidak ada tanda tangan. Penerbit dinilai di HP: rantai dari PDF divalidasi (PKIX, tanpa cek pencabutan dan tanpa mengunduh) terhadap `AndroidCAStore` ditambah akar yang ditambah pengguna (FR-094). Daftar bawaan Android dibuat untuk situs web, bukan khusus tanda tangan dokumen, dan akar penyelenggara Indonesia kemungkinan tidak ada di sana, karena itu pengguna bisa menambah. Cek pencabutan dan cap waktu tidak mungkin tanpa internet. Dibuktikan di T111 dan T115.
- **Yang dibuktikan T111**: hasil terbuka utuh di Adobe Reader (penerbit tidak dikenal untuk sertifikat uji), diperiksa balik di app, ukuran APK, jalan di Android 10 dan 11 ke atas, PdfBox-Android benar-benar bisa menyiapkan tanda tangan eksternal. Kalau gagal, berhenti dan tanya pemilik.
