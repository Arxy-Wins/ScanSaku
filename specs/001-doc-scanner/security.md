# Keamanan dan Privasi: ScanSaku

Yang disimpan app ini sensitif: foto KTP, surat, tanda tangan. Dokumen ini menjadi daftar periksa
saat koding. Yang bertanda **1.5** masih rencana, belum terbukti.

## 1. Apa yang dilindungi

| Data | Letak |
|---|---|
| Foto asli (termasuk bagian yang sudah dihapus atau dipotong) | **1.5**: `Documents/ScanSaku/documents/` (terbuka untuk app berizin); draf di `files/draft/` (privat) |
| Tanda tangan (PNG) | `Documents/ScanSaku/documents/` (1.5) |
| Nama dokumen dan folder | `doc.json`, `folders.json` di `Documents/ScanSaku/` (1.5) |
| Thumbnail | `cache/thumbs/` |
| Teks hasil OCR, termasuk NIK (1.5) | penyimpanan privat app (`files/ocr/`), sengaja tidak di `Documents/ScanSaku/` |
| File hasil tab Alat (1.5) | `Documents/ScanSaku/items/` |
| Hasil ekspor | folder Download atau app tujuan; **di luar kendali app** setelah keluar |

## 2. Ancaman yang ditangani

| Ancaman | Penanganan | Sumber | Cara cek |
|---|---|---|---|
| Dokumen terkirim ke internet | Tidak ada izin `INTERNET`, dibuang juga kalau terbawa library (`tools:node="remove"`) | FR-016, research 11, T005 | T058: periksa manifest gabungan |
| Dokumen ikut cadangan cloud atau pindah HP | `allowBackup="false"` dan aturan ekstraksi data yang mengecualikan semua | FR-017, T005 | Periksa manifest gabungan |
| App lain membaca dokumen | **1.5: tidak dicegah.** Folder `Documents/ScanSaku` terbuka untuk app dengan izin akses semua file dan app File. Diterima pemilik (konstitusi I, 1.3.0). Yang tetap dijaga: bagikan lewat `cache/share/`, teks OCR di folder privat | research 19, FR-078 | Periksa daftar izin: `CAMERA` dan akses penyimpanan, tanpa `INTERNET` |
| **1.5**: File di folder dokumen diubah atau ditanam app lain | `doc.json` dan `folders.json` diperiksa sebelum dipakai (aturan 15); berkas tak dikenal diabaikan | FR-078 | Tes JVM berkas rusak dan berisi path aneh |
| Isi yang dihapus masih terlihat di file yang dikirim | Ekspor dibuat dari halaman hasil render, bukan foto asli; isian penghapus hanya memakai piksel di luar coretan | FR-025, research 4, T036 | `EraserFillTest`, quickstart 17b |
| **1.5**: Isi yang dihapus bocor lewat teks OCR (salin, cari, PDF, Word) | Teks dibaca dari hasil render sesudah penghapus; edit apa pun membatalkan teks lama | FR-069, research 15 | Tes sidik edit, quickstart 28 |
| **1.5**: ML Kit mengirim data ke Google | Artefak bundled; izin `INTERNET` tetap dibuang dari manifest gabungan | FR-070, research 14 | Periksa manifest gabungan, quickstart 32 |

## 3. Aturan saat koding

Disetujui 2026-12-11 dan sudah masuk `tasks.md`: aturan 1–2 (T024), 3 (T005, T056, T058), 4 (T032–T034),
5 (T013, T023, T041, T043), 6 (T009), 7 (semua tugas, dicek di T058), 8 (T027, T028). Aturan 9–13
(1.5): 9 (T080, T089), 10 (T090, T091), 11 (T073), 12 (T075), 13 (T077).

1. **Berbagi file**: `FileProvider` hanya membuka satu folder sementara untuk ekspor
   (misal `cache/share/`), tidak pernah `files/documents/` atau `files/draft/`. Izin baca sementara
   (`FLAG_GRANT_READ_URI_PERMISSION`), `exported="false"`.
2. **File sementara**: isi folder berbagi, dan sisa foto mentah dari kamera atau impor (kalau app
   mati di tengah proses), dihapus saat app dibuka berikutnya.
3. **Komponen**: hanya dua alias ikon (`.IconLight`, `.IconDark`) yang `exported="true"`. Komponen
   lain `exported="false"`. Perlu dipastikan saat build bahwa alias tetap jalan dengan
   `MainActivity` yang tidak diekspor.
4. **File impor tidak dipercaya**: batasi ukuran piksel saat memuat gambar dan jumlah serta ukuran
   halaman PDF, supaya file aneh tidak membuat app kehabisan memori. File rusak menampilkan pesan,
   tidak membuat app mati. Batas: gambar maks 100 megapiksel; PDF maks 100 halaman, sisi panjang
   tiap halaman maks 4000 px.
5. **Metadata**: file hasil ekspor tidak membawa EXIF (lokasi, tipe HP) dari foto asli.
6. **Nama file**: karakter terlarang diganti (sudah di `contracts/export-files.md`); nama dokumen
   tidak pernah dipakai sebagai path di penyimpanan privat (pakai UUID, sudah di `data-model.md`).
7. **Log**: tidak mencatat isi, nama dokumen, atau path file.
8. **Hapus**: menghapus dokumen atau halaman juga menghapus foto asli, tanda tangan, dan
   thumbnail-nya.

Tambahan untuk 1.5:

9. **File Office tidak dipercaya**: .docx, .xlsx, dan .pptx dibatasi jumlah isi ZIP (maks 2000) dan ukuran
   setelah dibuka (maks 200 MB); nama isi ZIP tidak dipakai sebagai path; XML yang memuat `DOCTYPE`
   ditolak. File .md dan .csv maks 10 MB. PDF untuk alat PDF maks 100 MB dan 500 halaman. File .doc dan .ppt lama dibaca hanya untuk diubah ke .docx/.pptx (FR-077): batas ukuran sama dengan
    file Office lain, hasil antaranya hanya di `cache/` dan dihapus setelah selesai, dan gagal baca
    berarti pesan tanpa hasil.
10. **Markdown**: gambar atau tautan ke internet tidak diambil; HTML di dalamnya diperlakukan sebagai
    teks. Gambar dari path file lokal tidak dibaca.
11. **Teks OCR dan data KTP**: hanya di penyimpanan privat, ikut terhapus bersama halaman, tidak
    pernah dicatat di log. Data KTP tidak disimpan terpisah.
12. **Clipboard**: data KTP yang disalin ditandai sensitif (Android 13 ke atas tidak menampilkan
    pratinjaunya).
13. **File hasil**: dibagikan lewat salinan di `cache/share/` (aturan 1); path penyimpanan memakai
    UUID (aturan 6).
14. **File dari penyimpanan yang disalin apa adanya** (Word, Excel, PowerPoint, CSV, Markdown): isinya
    tidak dibuka oleh app; maks 100 MB, dicek sambil menyalin; hanya ekstensi yang terdaftar; nama asal
    dipakai sebagai nama tampilan saja, bukan path.
15. **Folder dokumen bersama (1.5)**: app hanya membaca dan menulis di dalam `Documents/ScanSaku/`; jalur
    dipakai dari UUID, bukan nama; `doc.json`, `folders.json`, dan `item.json` dibatasi ukuran dan
    diperiksa (jalur berisi `..` atau di luar folder ditolak); berkas atau folder yang tak dikenal
    diabaikan dan tidak pernah dihapus app. Pemindahan dari penyimpanan privat (FR-080) menghapus salinan
    lama hanya setelah salinan baru diperiksa utuh.
16. **Cek pembaruan (1.5)**: hanya `ACTION_VIEW` ke satu alamat `https` tetap di dalam app (halaman rilis);
    tidak ada alamat dari input atau file; tidak ada izin `INTERNET`, tidak ada `REQUEST_INSTALL_PACKAGES`.
    Pemasangan APK baru dikerjakan pengguna lewat browser dan pemasang bawaan Android.
17. **Tanda tangan digital (1.5)**: berkas .p12 atau .pfx dibaca lewat pemilih berkas sistem dan tidak pernah
    disalin ke penyimpanan app; sandinya dipegang sebagai `CharArray`, dihapus setelah impor, tidak pernah disimpan,
    dicatat di log, atau ikut di pesan galat. Kunci pribadi hanya hidup di Android Keystore dan tidak bisa diekspor;
    tiap tanda tangan butuh konfirmasi kunci layar (layar sistem Android; kunci terbuka 30 detik sesudahnya, jadi satu
    konfirmasi per tanda tangan). Hanya SHA-256
    (tanpa SHA-1). Tidak ada izin yang ditambah untuk fitur ini (`USE_BIOMETRIC` tidak dipakai, lihat catatan-perubahan 2026-12-12); `INTERNET` tetap tidak ada. Memeriksa tanda tangan membaca
    byte berkas yang dipilih dengan batas ukuran dan jumlah objek, dan tidak menjalankan skrip atau tautan di dalam PDF.
    Penerbit tepercaya (.cer atau .crt) dibaca lewat pemilih berkas dengan batas ukuran dan disimpan di penyimpanan privat app; menambahkannya butuh konfirmasi yang menampilkan sidik jari; pemeriksaan rantai tidak mengunduh apa pun (tanpa AIA, CRL, atau OCSP). Nama pemilik dan penerbit sertifikat hanya tampil di layar dan tidak dicatat. Menghapus sertifikat menghapus
    kunci dari Keystore.

## 4. Build dan rilis

- APK yang dipakai sehari-hari adalah **release bertanda tangan sendiri** (T058), bukan debug. APK debug
  membolehkan data app dibaca lewat kabel USB kalau USB debugging menyala.
- File kunci tanda tangan (`*.jks`, `*.keystore`) dan passwordnya tidak masuk repo. Simpan cadangan:
  kalau hilang, update tidak bisa dipasang tanpa menghapus app (dan datanya).
- Checksum distribusi Gradle dicocokkan saat membuat wrapper (T003). Versi library dikunci di
  `gradle/libs.versions.toml`.

## 5. Tidak dilindungi (diketahui)

- Orang yang memegang HP dalam keadaan tidak terkunci bisa membuka app. Kunci app di luar cakupan.
- HP yang di-root atau terinfeksi malware.
- File yang sudah disimpan ke Download atau dikirim ke app lain.
- Tangkapan dan rekam layar: sengaja tidak diblokir, supaya pengguna bisa screenshot dokumennya.
- **1.5**: Dokumen tetap ada kalau app dihapus, tetapi tetap hilang kalau HP rusak atau folder dihapus; tidak ada cadangan lain.
- **1.5**: Siapa pun yang membuka app File di HP yang tidak terkunci bisa membaca folder `Documents/ScanSaku`.
- Isi ML Kit tidak bisa diperiksa karena kodenya tertutup. Penjaganya adalah tidak adanya izin internet.
- Teks yang sudah disalin ke clipboard bisa dibaca app yang sedang dibuka.
- **1.5**: Tanda tangan digital tidak punya cap waktu dan tidak dicek pencabutannya (app tanpa internet); penerbit hanya dinilai terhadap daftar di HP (bawaan Android dan yang ditambah pengguna), dan "dikenal" tidak berarti belum dicabut. Orang yang bisa membuka kunci layar HP dapat menandatangani dengan sertifikat pengguna.

## 6. Kontak

- Laporan bug dan masalah keamanan: `scansaku.official@gmail.com`.
