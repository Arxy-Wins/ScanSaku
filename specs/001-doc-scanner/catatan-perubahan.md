# Catatan Perubahan Spec

Tulis rencana perubahan di sini **sebelum** mengubah `spec.md`.

## 2026-12-12: format lama .doc dan .ppt tidak dikonversi otomatis (keputusan pemilik)

Pemeriksaan T099: pustaka untuk membaca .doc dan .ppt lama (Apache POI) sangat besar dan memakai `java.awt` yang tidak ada di Android.
Word, PowerPoint, Google Slides, dan Canva menyimpan atau mengekspor .docx dan .pptx; format lama hanya dari arsip lama. Pemilik memilih
tidak mendukungnya di 1.5.

- **FR-077** diubah: file .doc, .ppt (dan .xls) yang dipilih untuk alat konversi dilewati dengan pesan "Format lama. Simpan dulu sebagai
  .docx, .pptx, atau .xlsx, lalu pilih lagi." Tidak ada konversi otomatis. Impor ke tab File (FR-072) tetap menyalin file apa adanya.
- **T099** ditutup tanpa pustaka; tidak ada tambahan ukuran APK.

## 2026-12-12: critique HEIC (24/40), semua tujuh temuan; alat konversi menerima banyak file (keputusan pemilik)

Pemilik menjawab critique: boleh pilih banyak file sekaligus, dengan daftar yang bisa ditambah dulu baru dikonversi. Berlaku juga
untuk dokumen, bukan hanya foto: "orang tidak perlu upload file satu-satu".

- **Banyak file di semua alat konversi** (FR-095 baru, FR-046 diubah): Ubah gambar, Kecilkan file, PDF ke Gambar, Word ke PDF,
  Word ke Markdown, Markdown ke PDF, Markdown ke Word, Excel ke CSV, CSV ke Excel, PPT ke PDF, PDF ke PPT, PPT ke Word, Word ke PPT.
  Alurnya: pilih file → daftar file (bisa "+ Tambah file" dan hapus per baris) → proses → hasil. Satu file masuk tetap seperti
  sekarang (kolom "Nama hasil"). Banyak file: tanpa "Nama hasil", tiap hasil memakai nama aslinya; nama yang sama diberi nomor.
  Maksimal 50 file sekali jalan. Satu file gagal tidak menghentikan yang lain; hasil menyebut berapa berhasil dan mana yang gagal.
- **Tetap satu file** (sengaja): Pisah PDF (memilih halaman), Tanda tangan gambar (menempatkan tanda tangan), Tanda tangan digital
  (kunci layar tiap tanda tangan), Periksa tanda tangan (hasil per file panjang). Foto ke PDF dan Gabung PDF memang sudah banyak
  file menjadi satu file.
- **Ubah gambar** (FR-084): "satu file per proses" dihapus; format campur boleh; file yang sudah berformat tujuan dilewati dan
  disebut.
- **Pencarian** (FR-045): Cari alat juga mencocokkan format file (jpg, png, heic, heif, pdf, word, docx, excel, csv, ppt,
  markdown), dan tile Ubah gambar memakai subjudul "JPG · PNG · HEIC" (temuan F1).
- **Penjelasan HEIC** (F3), **layar gagal baca HEIC** (F4), **alasan pilihan nonaktif tepat di bawah pilihan dan diumumkan ke
  pembaca layar** (F5), **catatan transparan mengikuti pilihan** (F6), **catatan ukuran hasil bisa lebih besar** (F7).
- Dokumen yang berubah: `spec.md` (FR-045, FR-046, FR-084, FR-095, cerita 11), `contracts/ui.md`, `quickstart.md`, `tasks.md`
  (T078, T107, T108, T110), canvas papan `FotoGambar`, `Konverter` (Word ke PDF), `Galat`.

## 2026-12-12: Ubah gambar mendukung HEIC (permintaan pemilik)

Permintaan pemilik: foto HP baru kebanyakan .heic, jadi perlu HEIC ke JPG, HEIC ke PNG, dan sebaliknya (JPG atau PNG ke HEIC).

- **FR-084** diperluas: Ubah gambar mengubah antara JPG, PNG, dan HEIC (.heic, .heif). Pilihan "Ubah ke" menampilkan dua format
  selain format file asal. Ukuran piksel tetap; arah foto diterapkan dulu (tidak ada foto miring); data kamera dan lokasi (EXIF)
  tidak ikut ke hasil (`security.md` aturan 5). File asal tidak berubah.
- **Transparansi**: HEIC (seperti JPG) tidak menyimpan bagian transparan, jadi PNG transparan ke JPG atau HEIC menjadi putih dan
  app memberi tahu (tulisan yang sama dengan FR-084 lama).
- **Bergantung HP**: membaca HEIC didukung Android 10 ke atas di sebagian besar HP; MEMBUAT HEIC butuh pengode HEVC di HP dan tidak
  semua HP punya. Kalau HP tidak bisa, pilihan HEIC tampil nonaktif dengan tulisan "HP ini belum bisa membuat HEIC." dan alat
  tidak pernah gagal diam-diam. Membaca HEIC yang gagal: pesan "HEIC ini tidak bisa dibaca di HP ini." Dugaan ini harus dibuktikan
  di HP (tugas baru T120); di WSL tidak bisa diuji.
- **Impor**: "Dari galeri" dan "Dari penyimpanan" juga menerima HEIC sebagai foto biasa (sama seperti JPG), supaya foto HEIC bisa
  di-scan. Dugaan: bisa dibaca dengan pemecah gambar Android; dibuktikan di T120.
- Dokumen yang berubah: `spec.md` (FR-084, FR-072, FR-045 tidak berubah), `contracts/ui.md` ("Ubah gambar"), `quickstart.md`
  (uji 43, 52), `tasks.md` (T107, T120 baru), canvas papan `FotoGambar` (layar 5 diubah, layar 7 dan 8 baru).

## 2026-12-12: pemilik menyetujui papan tanda tangan digital; `contracts/ui.md` ditulis

- Pemilik menyetujui papan `TtdDigital`, `TtdDigitalGalat`, `PeriksaTtd` dan tab Alat enam kelompok.
- `contracts/ui.md`: "lima kelompok" jadi enam (kelompok "Tanda tangan": Tanda tangan gambar, Tanda tangan digital, Periksa tanda tangan);
  baris Pengaturan "Tanda tangan digital"; bagian baru "Tanda tangan digital (1.5)" berisi layar impor, tanda tangani, galat,
  periksa, dan penerbit tepercaya. Teks diambil dari papan canvas.
- `tasks.md` T110: "lima kelompok" jadi "enam kelompok".
- Berikutnya: T111 (uji coba tanda tangan, gerbang) sebelum koding T112 dst. Jika T111 gagal, berhenti dan tanya pemilik.

## 2026-12-12: critique kedua papan tanda tangan digital (skor 35/40), semua enam temuan dikerjakan

- **Pengaturan punya baris "Tanda tangan digital"** ("Sertifikat dan penerbit tepercaya") untuk mengelola sertifikat dan penerbit
  tepercaya tanpa membuka alat. FR-038 dan FR-088 disesuaikan. Papan `Menu` dan `Gelap` (terang, gelap, Inggris) ikut berubah.
- **Pilih tampilan di halaman**: sebelum menandatangani pengguna memilih "Dengan gambar tanda tangan" atau "Tanpa gambar"
  (FR-089).
- **Sertifikat aktif kedaluwarsa**: kartu menampilkan "Kedaluwarsa" dan "Pilih PDF" nonaktif (FR-087).
- **Beberapa tanda tangan**: hasil periksa menampilkan tiap penandatangan sendiri-sendiri (FR-091).
- **Hasil periksa**: dua baris "tidak dicek" digabung jadi satu baris "Belum dicek"; petunjuk mencocokkan sidik jari di layar
  Tambah penerbit.
- Dokumen yang berubah: `spec.md` (FR-038, FR-087, FR-088, FR-089, FR-091), `tasks.md` (T113, T117).

## 2026-12-12: koreksi penilaian penerbit dan perbaikan hasil critique papan tanda tangan digital

- **Koreksi:** catatan sebelumnya menulis penerbit sertifikat "tidak bisa dipastikan tanpa internet". Itu terlalu luas. Rantai
  sertifikat di dalam PDF bisa diperiksa di HP terhadap daftar penerbit yang dikenal; yang memang butuh internet hanya cek
  pencabutan dan cap waktu. Keputusan pemilik: penerbit dinilai terhadap daftar bawaan Android ditambah "Penerbit tepercaya"
  yang diimpor pengguna (berkas .cer). ScanSaku tidak membawa daftar sendiri. Hasil: "Dikenal di HP ini" atau "Belum dikenal
  di HP ini"; "dikenal" tidak berarti sertifikat tidak dicabut. Daftar bawaan Android dibuat untuk situs web, bukan khusus
  tanda tangan dokumen; ini dicatat di `research.md` 20 dan dibuktikan di T111 dan T115.
- **Nama alat:** "Tanda tangan" diganti "Tanda tangan gambar" supaya tidak tertukar dengan "Tanda tangan digital" (FR-045).
- **Papan:** hasil periksa tidak lagi memakai perisai hijau; batas pemeriksaan jadi baris sejajar. Ditambah keadaan galat
  (kunci tidak berlaku, jenis kunci tidak didukung, sertifikat kedaluwarsa, tanpa kunci pribadi, hapus sertifikat), layar proses
  "Menandatangani…" dan "Memeriksa…", petunjuk asal sertifikat, tombol lihat sandi, dialog bahaya merah, layar "Penerbit
  tepercaya". Tepi kolom isian di seluruh canvas dinaikkan ke kontras 3:1.
- **Yang berubah di dokumen:** `spec.md` (FR-045, FR-091, FR-092, FR-094 baru, cerita 18), `security.md` (aturan 17, bagian 5),
  `research.md` 20, `data-model.md`, `quickstart.md` (uji 51), `tasks.md` (T115, T119).

## 2026-12-12: tanda tangan digital dengan sertifikat milik pengguna (fitur baru, permintaan pemilik)

Permintaan: PDF bisa ditandatangani secara kriptografi memakai sertifikat yang diimpor pengguna sendiri; ScanSaku
tidak menyediakan sertifikat, hanya tempatnya. Keputusan pemilik: sertifikat diimpor sekali dan kuncinya disimpan di
Android Keystore (tidak bisa diekspor, tiap tanda tangan minta kunci layar atau sidik jari); tampilan di halaman memakai
gambar tanda tangan plus tanda tangan kriptografi; hanya SHA-256 (SHA-1 sengaja tidak ditawarkan: banyak pembaca PDF
menandainya tidak valid); cakupan menandatangani dan memeriksa.

Batas yang ditulis terus terang di spec:
- App tidak punya izin internet, jadi tidak ada cap waktu dan tidak ada pengecekan pencabutan sertifikat. Hasilnya tanda
  tangan dasar (PAdES-B-B). Teks di app tidak menyebut "sah" atau nama penyelenggara sertifikat; keabsahan hukum
  bergantung pada sertifikatnya, bukan pada app.
- Sertifikat yang kuncinya disimpan di server penyelenggara (tanpa berkas .p12) tidak bisa dipakai.
- Menandatangani adalah langkah terakhir: Gabung, Pisah, Kecilkan, tanda tangan lagi, watermark, dan ukuran Kecil/Sedang
  merusak tanda tangan, jadi alat itu memberi peringatan dulu. Tanda tangan digital kedua pada PDF yang sama di luar
  cakupan 1.5.
- Memeriksa membaca byte asli berkas yang dipilih (bukan lewat "Tambah file", yang mengubah PDF jadi dokumen scan).

Entri titik masuk: kelompok "Alat file" dipecah supaya tetap paling banyak empat alat per kelompok: "Alat file" (Gabung
PDF, Pisah PDF, Kecilkan file) dan "Tanda tangan" (Tanda tangan, Tanda tangan digital, Periksa tanda tangan); FR-045 jadi
enam kelompok.

Yang berubah: `spec.md` (cerita 18; FR-085 sampai FR-093; FR-045, FR-054, FR-071; daftar di luar cakupan),
`security.md` (aturan 17, bagian 5), `plan.md`, `research.md` (20), `data-model.md`, `quickstart.md` (uji 46 sampai 50),
`tasks.md` (T111 sampai T118, T111 adalah uji coba yang harus lulus dulu). `contracts/ui.md` dan papan canvas
menyusul setelah desain disetujui pemilik.

## 2026-12-12: desain canvas disamakan dengan APK v1

**Diterapkan 2026-12-12 setelah persetujuan pemilik:** semua rencana di bagian ini (Tab Alat lima kelompok dan cari,
"Ubah gambar", "Kecilkan file", banyak tanda tangan di PDF, "Data kartu", teks layar baru) sudah ditulis ke `spec.md`
(FR-045, FR-053, FR-054, FR-084, cerita 11 dan 12), `contracts/ui.md`, `quickstart.md` (uji 35, 43 sampai 45), dan
`tasks.md` (T069 dicentang; T088 diubah; T107 sampai T110 baru). Frasa "spec belum diubah" di bawah adalah keadaan saat
catatan ditulis. Yang tetap terbuka: dukungan bidang kartu selain KTP.

Pemilik minta halaman 1.0 di canvas mengikuti APK v1 (sumber kebenaran: `app/src`, commit 86ad7d6), dan halaman 1.5
mengikuti app kecuali yang sengaja diubah. Hasil banding string app dengan papan:

- **1.5, tanda tangan PDF**: layar "Gambar" dan "Letakkan" di papan `TtdPdf` dibuat sendiri dan beda dari app
  (terang, tanpa tanda silang, tanpa "+ Tambah tanda tangan", tanpa "Tahan untuk lihat sebelumnya"). Diganti salinan
  layar app (selalu gelap). Akibatnya alur PDF memakai layar tempel yang sama dengan edit foto, jadi **FR-054 diperluas**:
  boleh lebih dari satu tanda tangan di satu halaman PDF (seperti FR-043). Teks FR-054 belum diubah; ubah setelah pemilik setuju.
- **1.5, isi folder**: layar "Isi folder" (papan `FileHasil`) kehilangan titik tiga folder dan tombol
  "+ Masukkan dokumen" yang ada di app. Dikembalikan, plus lembar "Titik tiga folder" (Ganti nama, Hapus folder).
- **1.0 dan 1.5, layar app yang belum tergambar**: dialog "Lanjutkan scan?", lembar "Sisi yang mana?", lembar titik tiga
  folder, dialog "Ganti nama" folder. Dibuat di papan baru `Tambahan` (terang dan gelap, di kedua halaman).
- **1.0**: alamat Kontak `emailkamu@contoh.com` diganti `scansaku.official@gmail.com` (alamat di app).
- Belum digambar: pesan galat (gagal ambil foto, impor, simpan, ekspor), dialog progres "Mengimpor halaman…" dan
  "Menggabungkan…", tombol Gabung nonaktif ("Pilih minimal 2 dokumen"), label "Terapkan ke semua halaman" di Filter
  dokumen tersimpan, dialog "tidak ada aplikasi email".
- Aturan memori "halaman 1.0 tidak disentuh" diganti: halaman 1.0 harus sama dengan APK v1.
- Hasil critique 1.5 (arsip `.impeccable/critique/`): header layar Edit diseragamkan di `Teks`, `DataKtp`, `Otomatis`,
  `Dokumen` (pil Kembali, "Halaman N dari M", selalu gelap, Selesai biru app). Papan baru `Galat` (kedua halaman,
  terang dan gelap): "Mengimpor halaman…", "Menggabungkan…", pesan galat dengan Tutup, "Tidak ada aplikasi email",
  Gabung nonaktif ("Pilih minimal 2 dokumen"), Edit gagal menyimpan, Filter dokumen tersimpan ("Pakai" dan "Terapkan ke
  semua halaman"). Papan `Alat` Filter: urutan tombol disamakan dengan app (terisi = hanya foto ini, garis tepi = semua).
  Spec tidak berubah.
- Layar izin penyimpanan (`Penyimpanan` 1 dan 2): izin "akses semua file" tetap wajib. Teks diperjelas dengan tiga
  langkah bernomor (Buka pengaturan, nyalakan izin, kembali) dan judul layar 2 menjadi "Dokumen belum bisa disimpan"
  beserta alasannya dan baris "Belum siap? Tutup ScanSaku dan beri izin nanti lewat Pengaturan HP." Hanya teks desain,
  spec tidak berubah.
- **Dua alat baru di tab Alat (rencana ubah FR-045 dan FR-046, spec belum diubah; permintaan pemilik 2026-12-12,
  cakupan "semua jenis"):**
  1. **"Ubah gambar"** (kelompok "Foto dan gambar"): JPG ke PNG dan PNG ke JPG. Alur FR-046 seperti alat lain; pilihan
     format tujuan; PNG ke JPG: JPG tidak bisa transparan, jadi bagian transparan jadi putih; catatan "JPG tidak bisa
     transparan… File PNG asalmu tidak berubah" hanya tampil kalau file memang punya bagian transparan (logo, stiker,
     tanda tangan PNG). Keputusan pemilik: transparansi PNG dipertahankan di mana pun bisa. "Kecilkan file" pada PNG
     menghasilkan PNG dan tidak meratakan bagian transparan; saran "Ubah ke JPG" hanya tampil untuk PNG tanpa bagian
     transparan.
  2. **"Kecilkan file"** menggantikan "Kecilkan PDF" dan menerima PDF, JPG, PNG, Word (.docx), dan PowerPoint (.pptx).
     Kelompok "Alat PDF" berganti nama "Alat file" (Gabung PDF, Pisah PDF, Kecilkan file, Tanda tangan). Hasil: layar
     "Sebelum / Sesudah" seperti Kecilkan PDF. Word dan PPT: hanya gambar di dalamnya yang dikecilkan, teks dan susunan
     tidak berubah; file tanpa gambar besar menampilkan "Sudah paling kecil". PNG yang hampir tidak mengecil menampilkan
     saran "Ubah ke JPG". File asal tidak pernah diubah (FR-046).
  Pilihan "Ukuran file" (Kecil/Sedang/Asli) di lembar Bagikan tetap ada; itu khusus hasil scan di app, sedangkan
  "Kecilkan file" untuk file apa pun. Perlu diubah setelah disetujui: FR-045, FR-046 (atau FR baru), `contracts/ui.md`,
  `quickstart.md`, `tasks.md`.
- **Nama fitur "Data KTP" diganti "Data kartu"** (permintaan pemilik 2026-12-12): nanti dipakai juga untuk ATM,
  KTM, dan kartu lain. Yang berubah: label tombol dan judul lembar di papan `DataKtp`, `spec.md` (cerita 10),
  `contracts/ui.md`, `quickstart.md` (uji 27). Yang belum berubah: pembaca data tetap khusus KTP (NIK 16 angka, Nama,
  Alamat; lihat `research.md` bagian 16). Dukungan bidang kartu lain (nomor kartu, masa berlaku, dan seterusnya)
  perlu keputusan spec terpisah sebelum dikoding.
- Critique kedua (skor 32/40), atas persetujuan pemilik: halaman 1.0 `Dokumen` (terang dan gelap) memakai layar edit
  gelap seperti app dan tidak lagi menggambar lembar Bagikan (sumbernya papan `Watermark`). Layar "Sudut: atur lagi"
  dihapus dari `Alat` di kedua halaman karena sama dengan papan `Sudut`. Spec tidak berubah.
- **Tab Alat (rencana ubah FR-045, spec belum diubah):** 12 alat dalam satu kelompok "Ubah format" terlalu panjang
  (lebih dari 4 pilihan per kelompok). Dipecah per jenis dan ditambah kolom "Cari alat": "Foto dan gambar" (Foto ke PDF,
  PDF ke Gambar), "Word dan teks" (Word ke PDF, Word ke Markdown, Markdown ke PDF, Markdown ke Word), "Tabel" (Excel ke
  CSV, CSV ke Excel), "Presentasi" (PPT ke PDF, PDF ke PPT, PPT ke Word, Word ke PPT), "Alat PDF" (Gabung, Pisah, Kecilkan,
  Tanda tangan). Kolom cari memfilter nama alat (kata "excel" menampilkan Excel ke CSV dan CSV ke Excel); tanpa hasil:
  'Tidak ada "x"', "Coba kata lain. Pencarian melihat nama alat.", tombol "Hapus pencarian". Kolom cari adalah fitur
  di luar spec; dimasukkan atas permintaan pemilik 2026-12-12. Perlu diubah setelah disetujui: FR-045 dan
  `contracts/ui.md` bagian "Tab Alat". Kelompok lama "Ubah format" dan "Alat PDF" diganti lima kelompok di atas.
- Lembar Bagikan disatukan di papan `Watermark` (1.0: 3 layar; 1.5: 5 layar, terang dan gelap): PDF (dengan
  catatan "teks PDF bisa dicari"), Word Gambar, Word Teks, tulis watermark, watermark aktif. Layar Bagikan di papan
  `CariIsi` dihapus. Lembar kini sama dengan app: ada baris info file ("Berkas Kos.pdf · 6 halaman") dan baris
  Watermark. Chip saran watermark jadi 48 px. Label toolbar Edit tetap 11 px karena app memakai `labelSmall` (11sp).
  Spec tidak berubah. Petunjuk "Tahan sebuah kata…" di `Teks` 1 dan kalimat penjelas Markdown adalah teks baru;
  `contracts/ui.md` diperbarui setelah desain disetujui.
- Papan redundan digabung (kedua halaman, spec tidak berubah): papan `Kembali` dihapus dan isinya masuk ke papan
  aslinya (`Kamera` periksa foto: tombol Kembali dan "+ Tambah foto lagi", status "Foto lagi, atau tekan Selesai";
  `Edit`: tombol Kembali dan judul "Halaman 2 dari 3"; `Watermark`: tanda silang). Papan "2b. Tekan lampu kilat" di
  `Kamera` dihapus karena sama dengan `Kilat` 1. Layar "Gambar" dan "Letakkan" di `TtdPdf` dihapus karena sama dengan
  layar tanda tangan di `Alat` dan `Ttd`.

## 2026-12-12: papan "Tentang" digabung ke Pengaturan

Papan "Pengaturan · Versi dan hak cipta" (Tentang) adalah layar Pengaturan versi 1.0 yang masih terpisah dan
tidak punya baris baru. Papan itu dihapus dari halaman 1.5. Gantinya:
- Hak cipta dan lisensi ("© 2026 ScanSaku", "Gratis. Dilarang dijual atau diberi iklan.", "Lisensi PolyForm
  Noncommercial 1.0.0") dipasang di bawah semua layar Pengaturan.
- Baris "Versi" terpisah dihapus. Nomor versi sudah tampil di baris "Cek pembaruan" ("Versi 1.5 · ..."), jadi
  FR-042 tetap terpenuhi (versi, hak cipta, lisensi). Hanya `contracts/ui.md` yang disesuaikan.
- Alamat email Kontak di canvas diseragamkan dengan spec: `scansaku.official@gmail.com` (sebelumnya ada tiga
  tulisan berbeda: contoh, scansaku@gmail.com, dan yang di spec).

## 2026-12-12: baris Pengaturan baru dipasang di semua layar Pengaturan

Baris "Penyimpanan dokumen" dan "Cek pembaruan" tadinya hanya ada di papan Beranda. Layar Pengaturan di papan
"Pengaturan" (versi Indonesia gelap dan versi Inggris, terang dan gelap) belum memuatnya. Sekarang semua layar
Pengaturan di canvas punya lima baris yang sama. Spec tidak berubah.

## 2026-12-12: pengingat cek pembaruan sebulan sekali di Beranda

Permintaan pemilik: sebulan sekali, di Beranda, muncul pengingat untuk cek pembaruan, tampil di tengah layar.
Dibuat sebagai kotak dialog di tengah layar (bukan notifikasi sistem), jadi tidak butuh izin tambahan.
Isinya: judul "Cek pembaruan", penjelasan singkat (bisa memuat fitur baru dan perbaikan keamanan), tombol
"Nanti" dan "Cek pembaruan" (membuka halaman rilis di browser, FR-082).

Yang berubah: spec (FR-083 baru), `contracts/ui.md`, `quickstart.md` (uji 42), tugas T106 (baru), dan satu
layar baru di papan Beranda di canvas.

Hal yang saya usulkan sendiri:
- Pengingat pertama muncul 30 hari setelah app dipasang, bukan saat pertama dibuka. Setelah itu tiap 30 hari
  dihitung dari terakhir muncul.
- "Nanti" dan "Cek pembaruan" sama-sama menutupnya; pengingat berikutnya 30 hari lagi. Menyentuh di luar
  kotak atau tombol kembali sama dengan "Nanti".
- Tanggal terakhir muncul disimpan di pengaturan privat app; tidak ada yang dikirim ke mana pun.
- Hanya muncul saat Beranda terbuka, tidak saat kamera atau layar proses.

## 2026-12-12: canvas dirapikan lagi (layar dobel dihapus)

Permintaan pemilik: banyak layar baru yang sebenarnya sudah ada. Yang diubah hanya canvas halaman 1.5 (spec
tidak berubah, halaman 1.0 tidak disentuh):
- Layar "Hasil" yang polos (hanya beda nama file) dihapus dari papan Foto ke PDF, Excel dan CSV, Markdown,
  Gabung dan Pisah, Tanda tangan, dan PowerPoint. Satu contoh ada di papan Tab Alat ("Hasil"). Hasil yang
  beda bentuk tetap ada (banyak gambar, satu CSV per sheet, sebelum dan sesudah Kecilkan).
- Layar "Pilih file" dan "Proses" yang hanya beda gambar dihapus; contohnya ada di papan Tab Alat, yang kini
  juga punya "Proses".
- Papan PPT ke PDF digabung ke papan "Alat PowerPoint dan file lama" (tinggal satu papan).
- Layar "Setelah dipasang ulang" di papan Penyimpanan dihapus (hanya Beranda dengan pesan; teksnya
  "8 dokumen ditemukan di Documents/ScanSaku" tetap ada di `contracts/ui.md` dan spec FR-078).
- Layar "Isi folder" lama di papan Folder dihapus; digantikan "Isi folder" di papan File hasil.
- Nomor layar di tiap papan dirapikan berurutan.
Yang tetap: layar "Siap diubah" per alat, karena tiap alat punya keterangan sendiri (FR-049, FR-050,
FR-055, FR-073 sampai FR-077); dan menu titik tiga dokumen dan file hasil, karena isinya memang beda.

## 2026-12-12: baris "Cek pembaruan" di Pengaturan

Disetujui pemilik. App tidak punya izin internet, jadi tidak bisa mengecek versi sendiri. Baris baru
"Cek pembaruan" di Pengaturan hanya membuka halaman rilis di browser HP
(`https://github.com/Arxy-Wins/ScanSaku/releases/latest`, alamat tetap di dalam app). Browser yang memakai
internet; app tetap tanpa izin `INTERNET`. Pengguna membandingkan nomor versi di halaman itu dengan versi
yang tertulis di baris tersebut, lalu mengunduh dan memasang APK sendiri.

Yang berubah: spec (FR-038, FR-082 baru), `security.md` (aturan 16), `contracts/ui.md`, `quickstart.md`
(uji 41), tugas T105 (baru), dan layar Pengaturan di canvas.

Hal yang saya usulkan sendiri:
- Nomor versi di judul rilis GitHub harus sama dengan versi di app (mis. "1.5") supaya perbandingannya mudah.
- Tidak ada dialog konfirmasi; cara kerjanya sama dengan baris "Kontak".
- Pemberitahuan otomatis bukan bagian app: pemilik memakai GitHub Watch (Releases).

## 2026-12-12: dokumen tetap ada setelah app dihapus (izin akses semua file)

Keputusan pemilik: pilihan B2. Dokumen disimpan di folder `Documents/ScanSaku` di penyimpanan HP, bukan
di penyimpanan privat app, supaya tetap ada saat app dihapus lalu dipasang lagi. Alasan pemilik:
app ini offline, tanpa cloud. Dokumen terbaca otomatis lagi setelah pasang ulang.

Ini mengubah hal yang sebelumnya dijamin, jadi yang berubah di dokumen:
- Konstitusi: Prinsip I dan Batasan (izin selain `CAMERA` sekarang ada). Versi 1.2.0 jadi 1.3.0 (MINOR).
  Pemilik sudah menyetujui lewat pilihan B2.
- Spec: FR-017 (folder dan cadangan), cerita pengguna 17 (baru), FR-078 sampai FR-081 (baru).
- `security.md`: tabel data, tabel ancaman, bagian "Tidak dilindungi", aturan 15 (baru).
- `data-model.md` (susunan file), `plan.md` (Storage, Constitution Check, Complexity Tracking),
  `research.md` nomor 19 (baru), `tasks.md` (T100 sampai T104), `quickstart.md` (uji 40),
  `contracts/ui.md` (layar izin, pindah dokumen lama, baris Pengaturan).

Hal yang saya usulkan sendiri (belum ditanyakan, mohon dikoreksi kalau kurang pas):
- Folder: `Documents/ScanSaku/` berisi `folders.json`, `documents/`, dan `items/` (susunan sama dengan
  sekarang). Draf dan cache tetap di penyimpanan privat.
- Teks OCR tidak ikut ke folder itu (bisa memuat NIK). Setelah pasang ulang, teks dibaca ulang di belakang
  layar (FR-061 sudah mencakup ini).
- Android 11 ke atas: izin "Akses semua file". Android 10: izin penyimpanan biasa dengan mode lama
  (`requestLegacyExternalStorage`); apakah mode itu masih jalan di HP target dicek di tugas pertama (T100).
- Tanpa izin, app tidak bisa menyimpan dokumen (layar penjelasan dengan tombol ke pengaturan, seperti izin
  kamera). Tidak ada penyimpanan cadangan di penyimpanan privat, supaya tidak ada dua tempat.
- Dokumen 1.0 di penyimpanan privat dipindah otomatis ke folder baru saat izin pertama kali diberikan;
  salinan privat dihapus hanya setelah salinan baru terbukti utuh (Prinsip III).
- Dokumen di folder itu tidak dipercaya (app lain berizin yang sama bisa mengubahnya): `doc.json`
  diperiksa sebelum dipakai, berkas tak dikenal diabaikan.
- Pengaturan: baris "Penyimpanan dokumen" berisi lokasi, jumlah dokumen, dan keterangan bahwa dokumen tetap
  ada kalau app dihapus; menghapusnya lewat app File.

## 2026-12-12: .doc dan .ppt lama diubah otomatis; PDF ke PPT maks 500 halaman

Keputusan pemilik atas usulan di entri bawah:
- Hanya `.pptx` dan `.docx` yang diproses alat. Kalau pengguna memilih `.doc` atau `.ppt` lama, app
  mengubahnya dulu ke `.docx` atau `.pptx` secara otomatis di HP, lalu melanjutkan alat yang dipilih.
  Tidak ada lagi pesan penolakan untuk `.ppt`. Berlaku di semua alat Word dan PowerPoint. Gagal diubah
  (rusak, berpassword) tetap ditolak dengan pesan (FR-060).
- PDF ke PPT maks 500 halaman, sama dengan alat PDF lain (menggantikan usulan 100). Alasan pemilik:
  besar PDF orang tidak bisa ditebak, dan penyimpanan di HP, tanpa cloud.
- Spec: FR-060, FR-074, FR-077 (baru), cerita 16 skenario 4, `security.md` aturan 9, `research.md`,
  `plan.md` (Complexity Tracking), `quickstart.md` 39, tugas T095 dan T099 (baru).

Catatan risiko untuk pemilik: membaca format biner `.doc` dan `.ppt` butuh pustaka tambahan (kandidat
Apache POI modul scratchpad) yang besar dan belum tentu mulus di Android. Pustakanya belum dipilih;
T099 mengeceknya dulu (ukuran APK, jalan di Android, hasil teks dan gambar). Kalau terlalu berat,
pemilik diberi tahu sebelum dikoding, dan FR-077 bisa dikembalikan ke pesan penolakan.
Hasil PDF ke PPT 500 halaman bisa besar: tiap halaman ditulis satu per satu ke file hasil supaya memori
HP tidak penuh.

## 2026-12-12: empat alat PowerPoint (alat jadi 16)

Disetujui pemilik: PPT ke PDF, PDF ke PPT, PPT ke Word, dan Word ke PPT. Spec: FR-045 (daftar alat),
FR-072 (keterangan), FR-073 sampai FR-076 (baru), cerita pengguna 16 (baru), `security.md` aturan 9,
`research.md` nomor 18, `plan.md`, `contracts/export-files.md`, `contracts/ui.md`, `quickstart.md` (uji 39),
dan tugas T095 sampai T098 (baru).

Batas yang saya usulkan (belum ditanyakan ke pemilik, mohon dikoreksi kalau kurang pas):
- Hanya `.pptx`. File `.ppt` lama tetap bisa disimpan lewat "Dari penyimpanan" (FR-072), tetapi tidak
  bisa diubah; muncul pesan "Simpan ulang sebagai .pptx" (FR-060).
- PPT ke PDF dan PPT ke Word: teks, gambar, dan urutan slide terbawa. Animasi, grafik, SmartArt, tema,
  dan catatan pembicara tidak ikut. Pengguna diberi tahu sebelum memulai.
- PDF ke PPT: satu halaman PDF jadi satu slide berisi gambar halaman. Teks di slide tidak bisa diedit.
  Maks 100 halaman (batas besar hasil; PDF untuk alat PDF lain tetap 500 halaman).
- Word ke PPT: judul bab (Judul 1) jadi judul slide, isi di bawahnya jadi poin, gambar ikut. Susunan
  slide ditebak app; pengguna diberi tahu sebelum memulai.
- Tidak ada pustaka baru: .pptx dibaca dan ditulis sendiri (ZIP + XML) seperti DOCX dan XLSX.

## 2026-12-12: nomor versi jadi 1.5

Permintaan pemilik: perbaruannya cukup besar, jadi versi ini bernomor **1.5**, bukan 1.2. Semua
"versi 1.2" di dokumen menjadi 1.5, dan halaman canvas "1.2" diganti namanya jadi "1.5". Nomor versi
konstitusi (1.2.0) dan catatan bertanggal di bawah tidak diubah.

Canvas dirapikan: layar lama yang sudah digantikan dihapus dari halaman 1.5 (halaman 1.0 tidak
disentuh):
- Lembar Bagikan lama di papan "Bagikan" (digantikan papan "Cari isi, PDF bisa dicari, Word teks").
- Layar File lama di papan Beranda (digantikan papan "File hasil di tab File").
- Layar "Beranda: tiga terbaru, bercampur", karena spec hanya menyebut campuran di tab File
  (FR-033), bukan di Beranda.

## 2026-12-12: gambar animasi tiap alat

Permintaan pemilik: tiap alat di tab Alat punya gambar sendiri yang bergerak (misal Word → PDF),
supaya dikenali dari gambarnya. Gambar berisi lembar asal → lembar hasil dengan tulisan jenis file.
Di tab Alat gerakannya dua kali lalu diam; di layar "Pilih file" dan proses berulang. Kalau
animasi HP dimatikan, gambar diam. Digambar di canvas dulu; `contracts/ui.md` menyusul setelah
disetujui.

## 2026-12-12: "Dari penyimpanan" menerima file Office, CSV, dan Markdown

Disetujui pemilik, termasuk PowerPoint.

- Gambar dan PDF tetap jadi dokumen seperti sebelumnya.
- Word (.doc, .docx), Excel (.xls, .xlsx), PowerPoint (.ppt, .pptx), CSV, dan Markdown (.md) disalin
  apa adanya ke tab File: bisa dibuka dengan app lain, diganti nama, dibagikan, disimpan ke
  Download, dipindah ke folder, dan dihapus.
- Isinya tidak dibaca dan tidak diubah. PowerPoint tidak punya alat konversi.
- Batas 100 MB per file.

## 2026-12-12: keterangan "Dari penyimpanan"

Permintaan pemilik: "Gambar atau PDF di HP" jadi "Gambar atau file di HP", karena sejak 1.2 app
tidak hanya mengurus PDF. Yang diubah baru teksnya. Jenis file yang diterima belum berubah (gambar
dan PDF) sampai pemilik memutuskan.

## 2026-12-12: tombol layar pertama jadi "Tambah file"

Permintaan pemilik: tombol di layar pertama (belum ada dokumen) bukan lagi "Scan", tapi
"Tambah file". Membuka lembar yang sama dengan di tab File. Tombol "Scan" di Beranda yang sudah
berisi tidak berubah. Menggantikan kalimat "Layar pertama hanya punya Scan" di catatan 1.2.

## 2026-12-12: salin teks langsung di halaman

Permintaan pemilik: menyalin teks seperti fitur bawaan HP, bukan lewat layar teks terpisah.

- Di layar halaman besar (Edit), tahan tulisan → teks terpilih dengan pegangan yang bisa digeser →
  menu "Salin", "Pilih semua", "Bagikan".
- File hasil konversi tampil bercampur dengan dokumen di tab File, diberi label jenis.
- Konstitusi 1.2.0 disetujui pemilik.

## 2026-12-12: versi 1.2, tab Alat dan OCR

Disetujui pemilik. Update besar, jadi versi naik ke 1.2. Desain halaman "1.1" di canvas menjadi acuan
dan masuk ke 1.2.

### Tab Alat (menu bawah jadi empat tab)

- Ubah format: Foto ke PDF, PDF ke Gambar, Word ke PDF, Word ke Markdown, Markdown ke PDF,
  Markdown ke Word, Excel ke CSV, CSV ke Excel.
- Alat PDF: Gabung, Pisah, Kecilkan, Tanda tangan. Teks di PDF tetap bisa dicari dan diblok.
- Tanda tangan di PDF berupa gambar yang ditempel, bukan tanda tangan digital bersertifikat.
- Word ke PDF hanya menjaga isi dokumen sederhana; tata letaknya bisa berbeda.
- Hasil konversi tersimpan di tab File (jenis file baru di luar dokumen scan).

### OCR (membaca teks dari hasil scan)

- Salin teks, PDF yang bisa dicari, cari berdasarkan isi, scan ke Word berisi teks, nama dokumen
  otomatis, putar otomatis, salin data KTP.
- Mesin: ML Kit versi bundled (model ikut di APK). Alasan: lebih akurat untuk foto kamera daripada
  Tesseract. Diterima pemilik: bagian ini kodenya tertutup.
- Syarat pemilik: tidak ada yang dikirim ke cloud tanpa izin pengguna, app tetap tanpa internet, dan
  dokumen harus aman.
- Ditolak: sensor NIK otomatis (sudah ada Penghapus).

### Tab File

Tombol "Impor file" diganti **"Tambah file"** (bukan "Scan" seperti di canvas), supaya jelas bisa
memotret maupun mengambil file yang sudah ada. Pilihannya: "Scan", "Dari galeri", "Dari
penyimpanan". Layar pertama hanya punya "Scan". Canvas perlu disesuaikan.

### Belum ada desainnya

Layar salin teks dan data KTP, pilihan Word teks, alur tiap alat selain "Word ke PDF" (termasuk tanda
tangan di PDF), dan file hasil konversi di tab File. Papan Pengaturan bahasa Inggris (terang dan
gelap) masih tiga tab. Digambar sebelum koding.

## 2026-12-11: perbaikan hasil analisis spec

Disetujui pemilik.

- **Spec**: tambah kasus app tertutup setelah foto sisi depan kartu. Saat dibuka lagi, app menawarkan
  melanjutkan ke sisi belakang.
- Draf mencatat dokumen tujuan dan mode kamera, supaya "Tambah halaman" yang terputus kembali ke
  dokumen yang benar.
- Batas impor: gambar maks 100 megapiksel; PDF maks 100 halaman, tiap halaman dirender maks 4000 px
  di sisi panjang.
- Ekspor JPG/PNG dapat tes otomatis; SC-001 dan SC-002 dapat langkah uji.
- Konstitusi 1.1.1: komponen buatan sendiri boleh kalau alasannya dicatat di plan.

## 2026-12-11: aturan keamanan dan APK release

Disetujui pemilik. Spec tidak berubah.

- Delapan aturan di `security.md` bagian 3 masuk ke `tasks.md`.
- APK yang dipakai sehari-hari dibuat versi release bertanda tangan sendiri, bukan debug.
- Tangkapan layar **tidak** diblokir (tanpa `FLAG_SECURE`).

## 2026-12-11: logo dan ikon versi gelap

(FR-039 baru) Di mode gelap logo dalam app jadi putih, dan ikon app di layar HP berganti ke versi
latar biru tua (warna yang sama dengan desain mode gelap). Diketahui dan diterima pemilik: penggantian ikon bisa telat, dan di sebagian HP
pintasan di layar utama bisa pindah atau hilang.

## 2026-12-11: nama app ScanSaku dan logo

Nama app dari "Scan Dokumen" jadi **ScanSaku**. Logo: tulisan miring tebal dengan dua garis dan
bayangan geser, biru-putih. ID paket jadi `id.pribadi.scansaku` (belum ada kode, jadi bebas diganti).

## 2026-12-11: tab Pengaturan dan kontak

(FR-038 baru) Menu bawah jadi tiga tab: Beranda, File, Pengaturan. Isi Pengaturan: Tampilan,
Bahasa, dan Kontak (email saja, untuk lapor bug atau saran). Tombol bahasa dan tampilan di Beranda
dipindah ke sini (FR-026, FR-037).

## 2026-12-11: bahasa Inggris dan ikon tampilan

(FR-037 baru) Teks app tersedia dalam bahasa Indonesia (bawaan) dan Inggris, dipilih lewat tombol
"ID"/"EN" di Beranda. Konstitusi, CLAUDE.md, dan PRODUCT.md ikut disesuaikan.
(FR-026) Ikon pengaturan tampilan diganti: matahari saat terang, bulan saat gelap.

## 2026-12-11: penghapus mengikuti warna kertas

(FR-025) Penghapus tidak lagi menimpa dengan putih polos. Warnanya diambil otomatis dari kertas di
sekitar usapan. Tidak ada pilihan warna manual.

## 2026-12-11: "Urungkan" redup sebelum ada yang dihapus

(FR-025) "Urungkan" redup dan tidak bisa ditekan selama belum ada coretan penghapus.

## 2026-12-11: kaca pembesar saat menarik sudut

(FR-036 baru) Selama titik sudut ditarik, muncul kaca pembesar supaya pojok kertas yang tertutup
jari tetap kelihatan.

## 2026-12-11: putar ke kiri dan ke kanan

(FR-035) "Putar 90°" diganti dua tombol: "Putar kiri" dan "Putar kanan".

## 2026-12-11: balik kiri-kanan dan atas-bawah

(FR-035 baru) Halaman bisa dibalik (dicerminkan). Akibatnya "Putar" tidak lagi sekali ketuk: ia
membuka layar sendiri berisi "Putar 90°", "Balik kiri-kanan", "Balik atas-bawah", lalu "Pakai". Nama tombolnya "Putar/Balik" supaya orang tahu ada fitur balik.

## 2026-12-11: lampu kilat punya tiga pilihan

(FR-034 baru) Tombol lampu kilat di kamera membuka pilihan Mati, Otomatis, Nyala terus.

## 2026-12-11: tab File hanya menampilkan yang terbaru

(FR-033 baru) Tab File menampilkan tiga folder dan tiga dokumen terbaru, masing-masing dengan
tautan "Lihat semua folder" / "Lihat semua dokumen". Judul "Semua dokumen" jadi "Dokumen".

## 2026-12-11: tanya dulu sebelum membuang perubahan edit

(FR-032 baru) Kembali dari layar alat edit saat ada perubahan yang belum dipakai: muncul
"Buang perubahan?". Tanpa perubahan: langsung kembali.

## 2026-12-11: ukuran kuas penghapus pakai penggeser

(FR-025) Tiga tombol ukuran diganti penggeser, dengan tulisan "Ukuran kuas" (Kecil, Sedang, Besar)
dan pratinjau lingkaran seukuran kuas.
Diubah lagi: tulisan ukuran dihapus, cukup penggeser dan pratinjau.

## 2026-12-11: cari di tab File dan di dalam folder

(FR-020 diperluas) Kolom cari tidak hanya di Beranda. Di tab File mencari folder dan dokumen; di
dalam folder mencari dokumen di folder itu.

## 2026-12-11: "Impor file" di layar pertama hanya dua pilihan

Layar pertama kali sudah punya tombol "Scan dokumen pertama", jadi lembarnya hanya Galeri dan
Penyimpanan. Tab File tetap tiga pilihan.

## 2026-12-11: pilihan saat "Impor file"

(FR-031, baru) Tombol "Impor file" menampilkan tiga pilihan: Kamera, Galeri, Penyimpanan. Dulu
langsung membuka penyimpanan, dan galeri hanya bisa dicapai lewat layar kamera.

## 2026-12-11: nama folder di isi dokumen

Di bawah nama dokumen tampil nama foldernya. Dokumen di luar folder hanya menampilkan namanya.
Petunjuk "ketuk untuk memilih" pindah ke atas daftar halaman.

## 2026-12-11: pilih halaman di isi dokumen

(FR-030, baru) Ketuk halaman untuk memilih. Tanpa pilihan, Edit dan Bagikan berlaku untuk semua
halaman. Dengan pilihan, hanya untuk yang dipilih, dan muncul tombol Hapus (dengan konfirmasi),
jadi tidak perlu masuk ke Edit untuk menghapus.

## 2026-12-11: tiap alat edit punya layar sendiri, dan pembanding

- Layar edit hanya berisi gambar dan barisan alat. Filter pindah ke layarnya sendiri, seperti Sudut,
  Tanda tangan, dan Penghapus. Putar tetap sekali ketuk. "Hapus halaman" jadi ikon di atas.
- **Pembanding** (FR-029, baru): di layar Filter, Tanda tangan, dan Penghapus, tahan tombol untuk
  melihat halaman sebelum diubah. "Sebelum" = keadaan saat layar alat itu dibuka.

## 2026-12-11: daftar aplikasi di lembar Bagikan

Tombol "Kirim ke aplikasi lain" diganti daftar aplikasi di HP yang bisa menerima file itu (FR-015),
ditambah "Lainnya" untuk lembar berbagi bawaan Android. "Simpan ke Download" pindah ke bawahnya.

## 2026-12-11: mode "KTP" jadi "Depan belakang"

Nama mode di kamera diganti supaya jelas bisa dipakai untuk kartu apa saja (KTP, SIM, kartu pelajar).
Cara kerjanya tetap: dua sisi seukuran kartu di satu halaman A4.

## 2026-12-11: ukuran file ekspor, scan KTP, penyamaan dokumen

- **Ukuran file** (FR-027, baru): pilih Kecil, Sedang, atau Asli saat ekspor. Alasan: formulir daring
  sering membatasi ukuran. Setelah tersimpan, app menampilkan ukuran filenya.
- **Scan KTP** (FR-028, baru): foto sisi depan dan belakang, jadi satu halaman A4 ukuran kartu asli.
- **FR-016** semula "tanpa internet setelah persiapan pertama". Syarat itu berasal dari unduhan modul
  ML Kit yang sudah tidak dipakai, jadi sekarang "tanpa internet sama sekali".
- Ditambah user story untuk alat edit (US5), folder dan cari (US6), ukuran file (US7), KTP (US8).
- Foto yang sudah diambil tetapi belum ditekan Selesai disimpan sebagai draf, supaya tetap sesuai
  konstitusi III (data tidak boleh hilang).
- `plan.md`, `tasks.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md`, dan
  `CLAUDE.md` disamakan dengan spec.

## 2026-12-11: tombol mode tampilan

Pengguna bisa memilih tampilan: Ikut HP (bawaan), Terang, Gelap. Tombolnya ikon pengaturan di
Beranda. Sebelumnya tidak ada di spec.

## 2026-12-11: fitur edit dan hasil desain

**Alasan**: desain biru-putih (canvas Claude "Scan Dokumen") sudah berkembang melebihi spec.

### Fitur baru

| Fitur | Isi | Sebelumnya di spec |
|---|---|---|
| Putar | Putar halaman 90 derajat | Tidak ada |
| Atur sudut lagi | Ubah kotak potong halaman yang sudah tersimpan | "tidak termasuk versi pertama (scan ulang halamannya)" |
| Tanda tangan | Gambar tanda tangan dengan jari, tempel di halaman | Di luar cakupan |
| Penghapus | Kuas putih untuk menutup coretan atau noda | Tidak ada |

Konsekuensi: foto asli (sebelum dipotong) harus ikut disimpan, jadi ruang yang dipakai kira-kira
dua kali lipat.

### Menyamakan dengan keputusan desain

- Kamera dan atur sudut dibuat sendiri, tanpa Google Play Services (lihat `research.md` nomor 1).
- Kamera tidak menampilkan kotak saat memotret; kotak muncul setelah foto diambil.
- Alur: foto → atur sudut → edit → Selesai (baru tersimpan). Banyak foto diperiksa dengan swipe.
- Filter bisa diterapkan ke satu foto atau semua foto.
- Urutan halaman diubah dengan tahan lalu seret.
- Folder satu tingkat. Menghapus folder tidak menghapus dokumen di dalamnya.

## 2026-12-11: ukuran halaman PDF mengikuti hasil scan

**Alasan**: waktu dicoba di HP, PDF A4 punya bidang putih di atas dan bawah karena bentuk hasil
scan jarang sama persis dengan A4. Pengguna memilih halaman mengikuti bentuk scan.

- FR-012: tiap halaman PDF berbentuk sama dengan hasil scan, sisi panjang setara A4 (842 pt),
  tanpa bidang putih. Saat dicetak, printer yang menyesuaikan ke kertas.
- Halaman kartu depan belakang tetap A4, supaya ukuran cetaknya asli.
- DOCX tidak berubah (tetap A4).

## 2026-12-11: pesan "tersimpan" mengambang, tampilan disamakan dengan canvas

**Alasan**: waktu dicoba di HP, pemilik proyek ingin pesan "tersimpan" berupa notifikasi
mengambang, dan tampilan app belum mengikuti canvas desain.

- Setelah "Simpan ke Download" berhasil, lembar bagikan menutup dan muncul notifikasi mengambang
  di bawah layar: "<nama>.pdf · <ukuran> tersimpan di Download" dengan tombol "Bagikan" (membuka
  lembar bagikan lagi), sesuai papan 6.
- Tampilan mengikuti canvas (warna, panel putih, ikon, susunan), tetapi ukuran menu bawah, tombol,
  dan daftar tetap yang ringkas sesuai permintaan sebelumnya.

## 2026-12-11: isian penghapus tanpa OpenCV

**Alasan**: `Photo.inpaint` butuh library bawaan HP, jadi tidak bisa dites di laptop, padahal syarat
"yang ditutup tidak bocor" harus terbukti lewat tes.

- Isian dibuat sendiri (Kotlin biasa): gambar dibagi kotak kecil, warna kertas tiap kotak diambil
  dari piksel terang di luar coretan, kotak yang tertutup penuh mengikuti tetangganya.
- Perilaku bagi pengguna tidak berubah.

## 2026-12-11: warna dan tebal garis tanda tangan

**Alasan**: garis tanda tangan terasa terlalu tebal; pengguna ingin bisa mengatur sendiri.

- Layar gambar tanda tangan: pilihan warna hitam (bawaan), biru, merah, dan penggeser "Tebal garis".
  Berlaku untuk seluruh tanda tangan, juga kalau diubah sesudah digambar.
- Layar letakkan: penggeser ukuran diberi tulisan "Ukuran".

## 2026-12-11: keluarkan dokumen dari folder

**Alasan**: dokumen yang sudah masuk folder hanya bisa keluar kalau foldernya dihapus.

- Di "Pindah ke folder" ada tombol "Keluarkan dari folder", hanya kalau dokumen ada di dalam folder.
- Tanpa konfirmasi, karena tidak ada yang terhapus.

## 2026-12-11: logo dihapus dari Beranda

**Alasan**: logo di atas Beranda memakan tempat.

- Beranda langsung mulai dengan kolom cari; layar pertama (masih kosong) juga tanpa logo.
- Ikon app tidak berubah.

## 2026-12-11: lisensi ganti ke PolyForm Noncommercial 1.0.0

**Alasan**: orang tidak boleh menjual app ini atau menyalinnya untuk dipasangi iklan.

- Boleh: memakai, menyalin, mengubah, memperbaiki bug, dan membagikan untuk tujuan nonkomersial.
- Dilarang: pemakaian komersial.
- Kodenya tetap terbuka untuk dibaca, tapi bukan lagi "open source" menurut definisi resmi.
- Pemilik tetap bebas menerbitkan app ini, termasuk di Play Store.

## 2026-12-11: sisa foto sementara dibersihkan

**Alasan**: dari cek keamanan. Kalau app mati saat memotret atau impor, foto mentahnya tertinggal di cache.

- Saat app dibuka, sisa foto itu dihapus.

## 2026-12-11: deteksi tepi untuk kartu

**Alasan**: kartu (KTP, ATM, kartu mahasiswa) tidak terdeteksi atau kotaknya meleset. Pencari kertas
mengandalkan satu warna kertas, sedangkan kartu berwarna-warni dan mengilap. Percobaan pertama
(menurunkan luas minimum) gagal di HP.

- Ditambah pencari khusus kartu: semua kotak di foto dicoba, yang proporsinya seperti kartu (1,586) dan
  tepinya jelas menang. Dipakai di semua mode.
- Untuk benda besar, hasil pencari kertas tetap didahulukan.
- Diuji dengan tiruan Python: 12 foto kertas tidak berubah; dari 8 foto kartu (diambil dari tangkapan
  layar) 5 meleset paling banyak 3% lebar kartu, 1 meleset 9%, 2 tetap kotak bawaan.
- Pemilik sudah mencoba di HP: berhasil.

## 2026-12-11: watermark, gabung dokumen, versi 1.0

**Alasan**: permintaan pemilik. Desain: papan 12, 13, 14 di canvas.

- **Watermark**: di menu Bagikan. Tulisan miring berulang, hanya di file yang dikirim atau disimpan,
  berlaku untuk semua format. Dokumen di app tidak berubah.
- **Gabung dokumen**: dari titik tiga dokumen. Pilih dokumen berurutan (minimal 2), beri nama. Hasilnya
  dokumen baru berisi salinan halaman, di folder yang sama dengan dokumen pertama. Aslinya tetap ada.
- **Pengaturan**: ditambah baris Versi (1.0) dan teks hak cipta "© 2026 ScanSaku".

## 2026-12-11: tanda tangan lebih dari satu

**Alasan**: permintaan pemilik. Tombol "Hapus tanda tangan" juga menempel dengan "Tahan untuk lihat
sebelumnya", rawan salah pencet. Desain: papan 15.

- Satu halaman boleh berisi beberapa tanda tangan, ditambah lewat "+ Tambah tanda tangan".
- Ketuk untuk memilih; yang terpilih bisa dipindah, diubah ukurannya, atau dihapus lewat tanda silang.
- Hapus selalu ditanya dulu.
- Dokumen lama tetap terbaca.

## 2026-12-11: tombol kembali yang kelihatan

**Alasan**: orang yang belum biasa tidak tahu bisa geser untuk kembali. Desain: papan 16.

- Layar cek sudut dan edit punya tombol "Kembali" (panah dan tulisan).
- Mode Banyak foto: di cek sudut ada "+ Tambah foto lagi".
- Kamera menampilkan "Selesai (N)" selama sudah ada foto, di mode apa pun.
- Isian watermark bisa ditutup dengan tanda silang.

## 2026-12-11: alamat email kontak diganti

**Alasan**: alamat sebelumnya keliru. Yang benar: `scansaku.official@gmail.com` (di app, README, dan dokumen).

## 2026-12-12: ilustrasi beranimasi di tab Alat

**Alasan**: pemilik melihat tab Alat di app tanpa gambar, padahal desain (canvas halaman 1.5, papan "Konverter") punya.
Ilustrasi itu ada di desain tetapi tidak pernah ditulis ke `ui.md`, jadi tidak ikut dibuat. Bukan fitur baru; ini
menyamakan spec dengan desain yang sudah disetujui. Tidak ada izin atau pustaka baru.

- Tiap tile alat memuat **ilustrasi** (digambar dengan kode, bukan berkas gambar): ikon file asal, panah, ikon file hasil,
  dengan lencana format (JPG, PDF, DOCX, MD, XLSX, CSV, PPTX, PNG). Ukuran di tile 76×44 dp.
- **Animasi**: ikon hasil masuk dari kiri (geser, membesar, muncul) dua kali lalu berhenti. Gerak khusus: Pisah PDF (halaman
  turun dan naik), Kecilkan file (mengecil), tiga alat Tanda tangan (garis tanda tangan tergambar).
- Layar Pilih file, Proses, dan Hasil memuat ilustrasi besar (220×128 dp) alat yang dipakai; animasinya **berulang**.
- Bila pengguna mematikan animasi di sistem (hapus animasi), gambar tampil diam di keadaan akhir.
- Pembaca layar: ilustrasi diabaikan (dekorasi); nama alat tetap dibaca dari tulisan tile.

## 2026-12-12: ilustrasi alat tanpa animasi

**Alasan**: permintaan pemilik. Animasi terasa berat di HP. Menggantikan butir "Animasi" pada entri
"ilustrasi beranimasi di tab Alat" di atas; ilustrasinya tetap ada, hanya diam.

- Semua ilustrasi (tile 76×44 dp; layar Pilih file, Proses, dan Hasil 220×128 dp) berupa gambar diam, tampil di keadaan akhir
  desain (ikon file hasil sudah di tempatnya). Tidak ada gerakan, ulangan, atau pengaturan khusus animasi sistem.

## 2026-12-12: tanya dulu sebelum keluar dari alat bila sudah ada file

**Alasan**: permintaan pemilik. Menekan kembali (tombol di layar atau gerakan kembali sistem) langsung membuang file yang sudah
dipilih, rawan salah sentuh.

- Di layar pilih file semua alat konversi: bila daftar sudah berisi file, kembali menampilkan dialog "Keluar dari alat ini?" /
  "File yang sudah kamu pilih akan hilang dari daftar." Tombol "Tetap di sini" / "Keluar" (merah).
- Daftar kosong, layar Proses, dan layar Hasil tidak berubah: kembali langsung.

## 2026-12-12: dua peran biru ditulis di tabel warna

**Alasan**: kritik desain (F4). Papan canvas memakai `#1D4ED8` untuk teks, tautan, dan ikon biru (235 tempat), sedangkan tabel
warna hanya menyebut `#2563EB`. Kodenya sudah benar (`primary` dan `tertiary`); yang kurang hanya tulisan di `ui.md`.

- Tabel warna: peran "Utama" (isian tombol, penanda aktif) tetap `#2563EB`; ditambah "Teks biru" `#1D4ED8` (terang) dan
  `#8AB4FF` (gelap) untuk teks, tautan, dan ikon biru di atas permukaan putih. Kontras `#1D4ED8` di atas putih 6,7:1.
- Tidak ada perubahan tampilan. Ilustrasi alat memakai peran "Teks biru" dari tema, bukan warna yang ditulis langsung.

## 2026-12-12: tab Alat lebih ringan dan lebih jelas (tindak lanjut kritik UX)

**Alasan**: kritik desain 2026-12-12 (F1, F2, F5, F6, F7, F8, F10, F12) dan persetujuan pemilik ("lakuin ini ya"). Tidak ada alat atau
izin baru; hanya urutan, teks, dan satu tombol.

- **F1 urutan**: kelompok Alat diurutkan menurut pemakaian: Foto dan gambar, Word dan teks, **Alat file**, Tabel, Presentasi, Tanda
  tangan (paling bawah, karena jarang dipakai dan paling banyak istilah). Tiga alat tanda tangan tidak digabung jadi satu tile.
- **F8 terakhir dipakai**: di atas kelompok muncul "Terakhir dipakai" berisi dua alat yang terakhir dibuka (hanya bila pencarian kosong
  dan sudah pernah memakai alat). Disimpan di HP, tidak dikirim ke mana pun.
- **F2 pembeda**: lima tile yang tumpang tindih dengan fitur lain diberi subjudul satu baris: Foto ke PDF "Foto dari galeri", Ubah gambar
  "JPG · PNG · HEIC", Gabung PDF "PDF dari penyimpanan", Kecilkan file "File dari penyimpanan", Tanda tangan gambar "Gambar di halaman PDF".
- **F5 huruf**: lencana jenis file (DOCX, PDF, dan seterusnya) di baris daftar minimal 11 sp (tadinya 10). Huruf lencana dibuang dari
  ilustrasi tile 76 dp, karena di ukuran itu hanya sekitar 6 dp dan tidak terbaca; warna tetap membedakan format. Ilustrasi besar
  (220 dp) tetap berhuruf.
- **F6 hasil**: layar Hasil konversi dapat tombol "Lihat di tab File" (membuka tab File), di antara "Simpan ke Download" dan "Kembali".
- **F7 penjelasan**: layar pertama Tanda tangan digital diawali "Tanda tangan digital membuktikan PDF tidak diubah sejak kamu
  menandatanganinya."; di hasil Periksa tanda tangan, "Dikenal di HP ini" diberi penjelasan satu baris.
- **F10 tombol**: tombol di papan Ttd setinggi 48 (tadinya 44).
- **F12 papan**: papan "Konverter" (terang dan gelap) ditampilkan tanpa animasi, sama dengan app.
- **Ditunda (F11)**: "Urungkan" setelah hapus halaman. Hapus halaman kini langsung menghapus berkas foto; membuat undo berarti
  menunda penghapusan berkas (tempat sampah sementara). Itu perubahan lapisan data dan tidak dikerjakan menjelang rilis 1.5. Dialog
  konfirmasi tetap.

## 2026-12-12: tab Alat dan daftar file, kritik ke-2 (G1 sampai G9)

**Alasan**: kritik desain ke-2 (arsip `.impeccable/critique/2026-12-12T13-37-09Z...`) dan persetujuan pemilik ("boleh. G1 - G9 dan papan
1b"). Tidak ada alat, izin, atau pengaturan baru.

- **Keputusan pemilik**: tidak ada tombol atau lipatan "Lainnya". Semua 19 alat tetap terlihat di tab Alat supaya orang tahu apa saja
  yang bisa dipakai. Subjudul dipasang di **semua** tile (bukan hanya lima), jadi tinggi dan irama tile sama.
- **G1**: dua tile dalam satu baris selalu sama tinggi (kode tidak lagi membiarkan tile bersubjudul lebih tinggi dari tetangganya).
- **G2**: 14 subjudul baru, ditulis dari sisi masukan: "File .docx", "File .md atau .txt", "File .xlsx", "File .csv", "File .pptx",
  "File .pdf", "Tiap halaman jadi gambar", "Ambil halaman pilihan", "Sertifikat .p12 atau .pfx", "PDF yang sudah ditandatangani".
- **G3**: baris file di layar pilih file diberi lencana jenis (huruf jenis berkas, minimal 11 sp). Penolakan tipe yang salah saat
  memilih sudah ada (pesan "tidak cocok"), tidak berubah.
- **G4**: setelah ✕ pada satu file, muncul pesan "File dibuang" dengan tombol "Urungkan" (file kembali di tempat semula).
  Hapus halaman (F11) tetap ditunda.
- **G5**: judul kelompok dibaca sebagai judul (heading) oleh pembaca layar; tile bersifat tombol dan fokus/ripple mengikuti sudut 16 dp.
- **G6**: kelompok "Alat file" diganti nama "PDF dan ukuran" (Inggris: "PDF and size").
- **G7**: tombol ✕ di baris file memakai ikon gambar, bukan karakter teks.
- **G8**: "Terakhir dipakai" memuat empat alat (tadinya dua).
- **G9 dan papan 1b**: papan tambahan untuk huruf 200% dan tablet (lebar 600 dp ke atas memakai empat kolom tile); posisi geser
  papan 1b diperiksa dengan render.

## 2026-12-12: teks layar penyimpanan bersama (T103), melengkapi FR-079 sampai FR-081

**Alasan**: `ui.md` memuat layar izin tetapi belum teks layar proses pindah dan lembar "Penyimpanan dokumen". Tidak ada fitur baru.

- **Layar izin** (Android 11 ke atas "Akses semua file"; Android 10 izin penyimpanan lewat dialog sistem): teks di `ui.md`. Di Android 10 tombol
  "Buka pengaturan" lebih dulu meminta izin lewat dialog sistem; kalau sudah ditolak dua kali, tombol itu membuka pengaturan app.
- **Layar proses pindah** (hanya bila ada dokumen 1.0 di penyimpanan privat): "Memindahkan dokumen", "n dari m", "Jangan tutup ScanSaku
  sampai selesai."; gagal: "Gagal memindahkan dokumen. Dokumen lama tetap aman di ScanSaku.", tombol "Coba lagi".
- **Lembar "Penyimpanan dokumen"** (Pengaturan): lokasi "Documents/ScanSaku", "n dokumen", status "Izin diberikan" atau "Izin belum diberikan",
  dan "Dokumen tetap ada kalau ScanSaku dihapus. Hapus folder ini lewat app File kalau ingin menghapusnya."
- Draf foto belum disimpan dan teks OCR tetap di penyimpanan privat (FR-078).

## 2026-12-12: tanda tangan digital, penyesuaian teknis saat dikoding (US18)

**Alasan**: pembuktian awal (T111) di JVM dan pilihan yang lebih sederhana ditemukan saat menulis kode. Tidak ada fitur baru.

- **Pustaka**: BouncyCastle 1.72 sudah ikut PdfBox-Android, jadi tidak ada tambahan ukuran APK dan tidak ada pustaka baru.
- **Tanda tangan**: `ETSI.CAdES.detached` dengan SHA-256 dan atribut ESS signing-certificate-v2, lewat tanda tangan luar PdfBox (`saveIncrementalForExternalSigning`).
  Tes JVM dengan kunci RSA dan EC buatan membuktikan tanda tangan terbaca utuh, dan berubah bila satu byte diubah atau ada tambahan sesudahnya.
  Belum dibuktikan: dibuka di Adobe Reader, kunci Android Keystore, Android 10 dan 11 ke atas (butuh HP).
- **Autentikasi**: memakai layar kunci layar sistem (`KeyguardManager.createConfirmDeviceCredentialIntent`), bukan pustaka biometrik. Karena itu
  izin `USE_BIOMETRIC` tidak ditambahkan (lebih sedikit izin dari rencana di `security.md` aturan 17). Kunci berlaku 30 detik sesudah
  konfirmasi dan konfirmasi diminta setiap kali menandatangani, jadi tiap tanda tangan tetap butuh pengguna.
- **Kotak tanda tangan di halaman (FR-089)**: gambar tanda tangan diratakan lebih dulu seperti rencana; kotak bidang tanda tangan yang
  bisa diketuk di pembaca PDF tidak dibuat (tanda tangan tidak terlihat sebagai bidang). Tanda tangan tetap tercatat di dalam berkas dan
  bisa diperiksa di app dan di pembaca PDF. Bisa ditambah nanti.
- **Tanda tangan kedua (FR-093)**: tanda tangan lama dibuang (bidangnya dihapus) sebelum menandatangani; ini belum bisa diuji di JVM
  (PdfBox-Android butuh sumber daya Android untuk membuka form) dan masuk daftar uji di HP.

## 2026-12-13: batas halaman PDF saat impor jadi 500

**Alasan**: permintaan pemilik setelah mencoba app di HP: batas impor PDF ke dokumen harus 500 halaman, bukan 100, sama dengan alat PDF lain.

- Batas impor PDF ke dokumen: 500 halaman (menggantikan 100 di catatan batas impor dan `security.md` aturan 3).
- Satu halaman tetap dirender satu per satu dan langsung disimpan sebagai berkas, jadi memori tidak naik menurut jumlah halaman; ini perlu diuji di HP dengan PDF besar.

## 2026-12-13: subjudul tile satu baris, dan geser pegangan teks (hasil coba di HP)

**Alasan**: pemilik mencoba app di HP. Subjudul tile "Tiap halaman jadi gambar" turun ke dua baris dan tile jadi tidak sama tinggi, padahal `ui.md` menetapkan satu baris.

- Subjudul diperpendek supaya muat satu baris di layar 360 dp (maks sekitar 15 karakter) dan tile menolak baris kedua (satu baris, dipotong titik tiga sebagai pengaman): "Foto di galeri", "Tiap halaman", "PDF di HP", "Halaman pilihan", "File di HP", "Gambar di PDF", "Sertifikat .p12", "File .pdf". Inggris disamakan.
- Bukan fitur baru. Perbaikan galat: pegangan pilihan teks (FR-063) tidak bisa digeser karena gerak tangan membaca pilihan yang basi.

## 2026-12-13: Salin, Pilih semua, Bagikan mengambang di dekat pilihan teks

**Alasan**: pemilik mencoba di HP: tiga tombol itu harus mengambang dekat pilihan, sesuai papan desain `Teks` (papan 2 dan 3), bukan baris tetap di bawah layar yang membuat halaman berubah ukuran.

- `ui.md` (Layar teks): tiga tombol (Salin, Pilih semua, Bagikan) tampil dalam satu bilah mengambang, tengah di atas pilihan; kalau tidak muat di atas, di bawah pilihan. Latar gelap bersudut bulat dengan bayangan, tinggi tombol 48 dp. Satu baris di bawah halaman tetap ada dan ukurannya tidak berubah (petunjuk, "Teks disalin", "Membaca teks…").
- Teks baru: "Pilihan teks" / "Text selection" (label aksesibilitas bilah).

## 2026-12-13: tab Alat tidak bergeser saat alat dibuka; layar alat tidak menampilkan sisa alat sebelumnya

**Alasan**: pemilik melihat tile di belakang bergerak saat mengetuk alat. Penyebab: daftar "Terakhir dipakai" langsung berubah saat alat diketuk, jadi tile bergeser selagi layar alat masuk dari samping.

- "Terakhir dipakai" tetap disimpan saat alat dibuka, tetapi tampil baru saat tab Alat dibuka lagi (bukan saat layar alat sedang masuk). Perilaku yang terlihat pemilik tidak berubah selain tile tidak lagi bergeser.
- Layar alat tidak menggambar isi sebelum model menunjuk alat itu, supaya file atau hasil alat sebelumnya tidak sempat berkedip.

## 2026-12-13: Beranda juga menampilkan folder dan file hasil alat (permintaan pemilik, belum dikerjakan)

**Alasan**: pemilik ingin orang tidak perlu membuka tab File untuk melihat yang terbaru.

- Beranda ("Terbaru") menampilkan dokumen scan dan file hasil alat bersama, yang terbaru dulu, memakai daftar campuran yang sama dengan tab File (`libraryEntries`), ditambah folder.
- Belum diputuskan (tanya pemilik sebelum membuat): berapa baris "Terbaru" yang tampil, apakah folder tampil sebagai baris tersendiri di atas daftar, dan apakah pencarian Beranda ikut mencari file hasil alat.
- Dikerjakan setelah audit keamanan (`/security-audit`) selesai membaca kode, supaya basis audit tidak berubah di tengah jalan. Perlu papan desain `Dokumen` diperbarui lebih dulu.
