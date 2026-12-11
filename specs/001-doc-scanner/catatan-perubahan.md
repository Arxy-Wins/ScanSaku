# Catatan Perubahan Spec

Tulis rencana perubahan di sini **sebelum** mengubah `spec.md`.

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
