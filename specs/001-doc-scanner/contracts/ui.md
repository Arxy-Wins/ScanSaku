# Kontrak Tampilan

Acuan visual: canvas desain <https://claude.ai/artifact/57A3BDQVZL9pGQAVhKhYJb> (nomor papan di
bawah). Kalau canvas dan file ini berbeda, perbarui salah satunya sebelum coding. Sejak 1.5 acuannya
halaman canvas "1.5".

## Warna
| Peran | Terang | Gelap |
|---|---|---|
| Utama | `#2563EB` | `#8AB4FF` |
| Teks di atas utama | `#FFFFFF` | `#06204D` |
| Teks biru (teks, tautan, ikon di atas permukaan; `tertiary` di tema) | `#1D4ED8` | `#8AB4FF` |
| Latar | `#E8F0FE` | `#0F1625` |
| Permukaan | `#FFFFFF` | `#1B2436` |
| Teks | `#141414` | `#E6EAF2` |
| Teks kedua | `#556075` | `#A9B6CF` |
| Bahaya | `#B42318` | `#FFB4AB` |

Huruf Roboto. Area sentuh minimal 48dp. Layar kamera dan edit foto selalu gelap.

## Beranda dan File (papan 1)
- Menu bawah empat tab: **Beranda**, **File**, **Alat**, dan **Pengaturan**.
- Beranda: kolom "Cari dokumen", daftar "Terbaru" (thumbnail foto halaman
  pertama, nama, jumlah halaman, tanggal, titik tiga), tombol "Scan".
- File: kolom "Cari file atau folder" (hasil: folder, dokumen, file hasil), "Tambah file", "Buat folder", bagian "Folder" (3 terbaru)
  dan "Dokumen" (3 terbaru). Di kanan judul: "Lihat semua folder" / "Lihat semua dokumen". Bagian yang
  kosong (folder atau dokumen) disembunyikan. Kosong semua: "Belum ada file", "Foto kertas, atau ambil dari
  galeri dan penyimpanan.", tombol "Tambah file" dan "Buat folder".
- Semua folder / Semua dokumen: tombol kembali, judul, kolom "Cari folder" / "Cari dokumen", daftar
  lengkap dari yang terbaru.
- Beranda dan layar pertama tanpa logo, supaya tidak memakan tempat.
- Pengingat pembaruan (1.5, sebulan sekali, FR-083): kotak di tengah layar, judul "Cek pembaruan", "Sudah sebulan.
  Cek apakah ada versi baru ScanSaku? Pembaruan bisa memuat fitur baru dan perbaikan keamanan. Halaman rilis
  dibuka di browser.", tombol "Nanti" dan "Cek pembaruan".
- Kosong: "Belum ada dokumen", satu tombol "Tambah file".
- **File hasil di tab File (papan "FileHasil")**: dokumen scan dan file dari alat atau dari penyimpanan tampil bersama, yang terbaru
  di atas. Baris file: lencana jenis (huruf minimal 11 sp), nama, "CSV · 4 KB · Hari ini"; ketuk membuka dengan app lain. Titik tiga:
  "Buka dengan aplikasi lain", "Bagikan", "Simpan ke Download", "Ganti nama", "Pindah ke folder", "Hapus file" (merah). Hapus: "Hapus
  <nama>?" / "File ini hilang dan tidak bisa dikembalikan. Salinan di Download tetap ada." / "Batal", "Hapus file". Isi folder
  memuat dokumen dan file bersama; angka di baris folder menghitung keduanya.
- Cari tidak ketemu (papan 9): `Tidak ada "<kata>"`, tombol "Hapus pencarian".

## Tambah file
- "Tambah file" (tab File dan layar pertama) membuka lembar bawah berjudul "Tambah file":
  **Scan** ("Foto dokumen sekarang") → layar kamera;
  **Dari galeri** ("Pilih foto yang sudah ada") → atur sudut → edit → Selesai;
  **Dari penyimpanan** ("Gambar atau file di HP") → gambar dan PDF langsung jadi dokumen; Word,
  Excel, PowerPoint, CSV, dan Markdown disimpan apa adanya di tab File.
- Di layar kamera, "Galeri" membuka galeri (→ atur sudut → edit → Selesai) dan "Impor file" membuka
  penyimpanan (gambar atau PDF langsung jadi dokumen).
- Layar izin kamera ditolak: "Buka pengaturan", "Galeri", "Impor file saja".

## Kamera (papan 2)
- Tanpa kotak di pratinjau. Mode: "Satu foto", "Banyak foto", "Depan belakang".
- Lampu kilat: tekan membuka menu "Mati" (awal), "Otomatis", "Nyala terus". Ikon: petir dicoret,
  petir berhuruf A, petir kuning penuh (dipakai di tombol dan di tiap baris menu). HP tanpa lampu kilat: tombol disembunyikan.
- Tombol: tutup, lampu kilat, "Galeri", ambil foto, "Impor file". Mode banyak: "Selesai (n)".
- Satu foto → layar "Periksa foto": tarik sudut langsung; "Ulangi foto" atau "Lanjut ke edit".
- Banyak foto → swipe antar foto, sudut bisa ditarik; "Ulangi foto ini" atau "Lanjut ke edit".
  Tarikan pada titik sudut didahulukan daripada swipe.
- Semua layar atur sudut: selama titik ditekan, muncul kaca pembesar bulat (140dp, 2,5x) dengan tanda
  silang, di pojok atas yang berlawanan dengan titik itu.

## Depan belakang (papan 3c)
- "Foto sisi depan" → atur sudut → "Foto sisi belakang" → atur sudut → edit dengan pratinjau A4
  berisi dua sisi → "Selesai".

## Edit (papan 3 dan 3b)
- Layar edit hanya berisi gambar, barisan alat, dan "Selesai" di atas. Barisan alat:
  **Filter · Putar/Balik · Sudut · Tanda tangan · Penghapus**. Tiap alat membuka layar sendiri.
- Filter: Asli, Cerah, Abu-abu, Hitam-Putih. Banyak foto: "Terapkan ke foto ini" dan
  "Terapkan ke semua foto (n)". Satu foto: "Pakai". Halaman tersimpan: "Pakai" dan
  "Terapkan ke semua halaman".
- Pembanding (Filter, Tanda tangan, Penghapus): "Tahan untuk lihat sebelumnya". Selama ditahan tampil
  halaman sebelum layar itu dibuka, berlabel "Sebelum". TalkBack: ketuk untuk berganti.
- Putar/Balik: layar "Putar dan balik": "Putar kiri", "Putar kanan" (90 derajat), "Balik kiri-kanan", "Balik atas-bawah",
  "Pakai".
- Sudut: tarik titik, "Deteksi otomatis lagi", "Pakai". Halaman depan belakang: tanya "Sisi depan" atau "Sisi belakang".
- Tanda tangan: gambar, pilih "Warna" (Hitam, Biru, Merah) dan "Tebal garis" ("Ulangi", "Lanjut") → letakkan,
  seret, ubah "Ukuran" ("Pakai", "Hapus tanda tangan").
- Penghapus: warna isian otomatis mengikuti kertas sekitar (tidak ada pilihan warna). Satu baris berisi pratinjau lingkaran seukuran kuas, penggeser ukuran (tanpa tulisan;
  label TalkBack "Ukuran kuas"), dan "Urungkan" (redup dan nonaktif sampai ada coretan). Lingkaran juga tampil di halaman. "Pakai" di atas.

## Isi dokumen (papan 5)
- Atas: nama dokumen; di bawahnya ikon dan nama folder kalau ada di folder (di luar folder: nama saja).
- Di atas daftar halaman: "Ketuk untuk memilih, tahan untuk memindahkan".
- Grid halaman bernomor, "+ Tambah halaman". Urutan diubah dengan tahan lalu seret; sediakan aksi
  aksesibilitas "Pindah ke depan" dan "Pindah ke belakang" untuk TalkBack.
- Ketuk halaman untuk memilih atau batal memilih (tahan tetap untuk memindahkan).
- Tanpa pilihan: dua tombol bawah **Edit semua** dan **Bagikan semua**.
- Ada pilihan: judul "n dipilih", tombol batal dan "Pilih semua"; tiga tombol bawah **Hapus**,
  **Edit**, **Bagikan** untuk halaman terpilih. "+ Tambah halaman" disembunyikan.
- Hapus: "Hapus n halaman?". Kalau semua halaman dipilih: "Hapus dokumen ini?".
- Edit dari pilihan: swipe hanya antar halaman terpilih, "Terapkan ke semua" hanya untuk yang itu.
- Edit: halaman besar, swipe antar halaman, barisan alat, ikon hapus halaman dan "Selesai" di atas.

## Bagikan (papan 5 dan 6)
1. Format: PDF, Word, JPG, PNG.
2. Ukuran file: Kecil, Sedang, Asli (bawaan).
3. "Kirim ke": ikon dan nama app di HP yang bisa menerima format terpilih (satu baris, bisa digeser),
   diakhiri "Lainnya" (lembar berbagi Android). Daftar mengikuti format. Ketuk app → file dibuat →
   langsung terbuka di app itu.
4. Di bawahnya: "Simpan ke Download".
5. Proses: "Membuat PDF…" dan "Halaman x dari n". Berhasil: lembar menutup, muncul notifikasi
   mengambang "<nama>.pdf · 1,4 MB tersimpan di Download" dengan tombol "Bagikan".

## Pilihan dokumen, folder, hapus (papan 7, 8, 9)
- Titik tiga: "Ganti nama", "Pindah ke folder", "Hapus dokumen".
- "Pindah ke folder": folder sekarang diberi centang, "+ Folder baru", dan "Keluarkan dari folder"
  (hanya kalau dokumen ada di dalam folder; tanpa konfirmasi).
- "Buat folder": dialog "Folder baru", kolom "Nama folder", "Batal" / "Buat folder". Nama kosong:
  tombol buat tidak aktif.
- Di dalam folder: kolom "Cari di <nama folder>". Tidak ketemu: sama seperti Beranda.
- Folder: isi, "+ Masukkan dokumen" (centang beberapa), keadaan kosong, ganti nama, hapus.

## Pengaturan (papan 1 dan 10)
- Judul "Pengaturan", baris:
  - "Tampilan" dengan pilihan aktif dan ikon (matahari saat terang, bulan saat gelap) → lembar
    "Tampilan": "Ikut HP" (bawaan), "Terang", "Gelap".
  - "Bahasa" dengan bahasa aktif → lembar "Bahasa / Language": "Bahasa Indonesia" (bawaan), "English".
  - "Penyimpanan dokumen" (1.5), nilai "Documents/ScanSaku · n dokumen" → lembar "Penyimpanan dokumen": lokasi
    folder, jumlah dokumen, status izin, "Dokumen tetap ada kalau ScanSaku dihapus. Hapus folder ini lewat
    app File kalau ingin menghapusnya."
  - "Tanda tangan digital" (1.5), keterangan "Sertifikat dan penerbit tepercaya" → kelola sertifikat dan
    "Penerbit tepercaya" tanpa membuka alat (layar sama dengan di bawah).
  - "Cek pembaruan" (1.5), keterangan "Versi 1.5 · buka halaman rilis di browser" → membuka halaman rilis app
    di browser HP.
  - "Kontak", "Laporkan bug atau beri saran", alamat email `scansaku.official@gmail.com`. Ditekan: buka aplikasi
    email.
- Teks di dokumen ini adalah versi Indonesia; versi Inggris di `values-en/strings.xml`.

## Nama dan logo (papan 11)
- Nama app: **ScanSaku**.
- Logo tulisan (`logo/wordmark.svg`): huruf Archivo Black miring, dua "S" besar, "can" di bawah,
  "aku" di atas, garis di atas dan bawah, blok bayangan geser. Biru di latar terang, putih di latar biru.
- Ikon app (`logo/icon.svg`): satu "S" di antara dua garis, putih di latar biru #2563EB.
- Mode gelap: `logo/wordmark-gelap.svg` (putih) dan `logo/icon-gelap.svg` (putih di latar biru tua #1B2436).

## Konfirmasi dan pesan
| Kejadian | Teks |
|---|---|
| Hapus halaman | "Hapus halaman 2?" / "Halaman ini hilang dari <nama> dan tidak bisa dikembalikan." |
| Hapus halaman terakhir | "Hapus dokumen ini?" / "Ini halaman terakhir. Menghapusnya juga menghapus dokumen <nama>." |
| Tutup layar alat, ada perubahan | "Buang perubahan?" / "Perubahan belum diterapkan dan akan hilang." Tombol "Lanjut edit" / "Buang" |
| Hapus dokumen | "Hapus <nama>?" / "Dokumen dan n halamannya hilang dan tidak bisa dikembalikan." |
| Hapus folder | "Hapus folder <nama>?" / "n dokumen di dalamnya tidak ikut terhapus. Semuanya dipindah ke luar folder." |
| Kembali dari alat konversi, sudah ada file di daftar | "Keluar dari alat ini?" / "File yang sudah kamu pilih akan hilang dari daftar." Tombol "Tetap di sini" / "Keluar". Berlaku juga untuk gerakan kembali sistem. Daftar kosong, layar Proses, dan layar Hasil tidak bertanya |
| Keluar kamera | "Buang n foto?" / "Foto belum disimpan menjadi dokumen. Kalau keluar sekarang, fotonya hilang." |
| Izin kamera ditolak | "Kamera belum diizinkan"; tombol "Buka pengaturan", "Galeri", "Impor file saja" |
| PDF gagal dibuka | "PDF ini tidak bisa dibuka. Mungkin rusak atau berpassword." |
| Memori penuh | "Gagal menyimpan. Ruang penyimpanan tidak cukup." |

## Watermark, gabung dokumen, versi (papan 12, 13, 14)

- Bagikan: baris "Watermark" membuka isian di lembar yang sama: contoh halaman, kolom tulisan, tiga saran,
  "Pakai watermark", "Hapus watermark".
- Titik tiga dokumen: "Gabung dengan dokumen lain" (kalau ada minimal dua dokumen). Layar pilih dengan nomor
  urut, tombol "Gabung N dokumen", lalu dialog nama.
- Pengaturan: nomor versi tampil di baris "Cek pembaruan" (tidak ada baris "Versi" terpisah); di bawah daftar ada
  hak cipta dan lisensi.

## Tab Alat (1.5, papan "Konverter")
- Judul "Alat". Di bawahnya kolom "Cari alat" (memfilter nama alat dan format file; contoh "excel" menampilkan "Excel ke CSV" dan
  "CSV ke Excel"). Tanpa hasil: `Tidak ada "paspor"`, "Coba kata lain. Pencarian melihat nama alat.", tombol
  "Hapus pencarian".
- "Terakhir dipakai" (2026-12-12): di atas kelompok, empat alat yang terakhir dibuka (tile sama). Hanya tampil bila kolom cari kosong dan
  sudah pernah membuka alat.
- Enam kelompok menurut pemakaian (grid dua kolom; empat kolom di layar selebar 600 dp ke atas; paling banyak empat alat per kelompok). Semua 19 alat selalu terlihat, tanpa tombol atau lipatan "Lainnya" (keputusan pemilik, 2026-12-12). **Setiap tile punya subjudul satu baris** (keterangan masukan) dan dua tile sebaris selalu sama tinggi. Judul kelompok dibaca pembaca layar sebagai judul; tile adalah tombol:
  - "Foto dan gambar": "Foto ke PDF" (subjudul "Foto di galeri"), "PDF ke Gambar" ("Tiap halaman"), "Ubah gambar" (subjudul "JPG · PNG · HEIC").
  - "Word dan teks": "Word ke PDF", "Word ke Markdown" (keduanya "File .docx"), "Markdown ke PDF", "Markdown ke Word" (keduanya "File .md atau .txt").
  - "PDF dan ukuran" (tadinya "Alat file"): "Gabung PDF" (subjudul "PDF di HP"), "Pisah PDF" ("Halaman pilihan"), "Kecilkan file" (subjudul "File di HP").
  - "Tabel": "Excel ke CSV" ("File .xlsx"), "CSV ke Excel" ("File .csv").
  - "Presentasi": "PPT ke PDF", "PPT ke Word" ("File .pptx"), "PDF ke PPT" ("File .pdf"), "Word ke PPT" ("File .docx").
  - "Tanda tangan": "Tanda tangan gambar" (subjudul "Gambar di PDF"), "Tanda tangan digital" ("Sertifikat .p12"), "Periksa tanda tangan" ("File .pdf").
- **Ilustrasi tile (papan "Konverter", disetujui 2026-12-12; tanpa animasi, 2026-12-12)**: tiap tile punya gambar diam 76×44 dp di
  atas nama: ikon file asal, panah, ikon file hasil, dengan lencana format (mis. JPG → PDF). Digambar dengan kode (tanpa berkas
  gambar atau pustaka baru). Di tile (76 dp) lencana tanpa huruf, hanya warna; di ukuran besar berhuruf. Layar Pilih file, Proses, dan Hasil memuat gambar alat yang sama berukuran 220×128 dp. Pembaca layar
  mengabaikan gambar.
- **Pisah PDF (FR-052, papan GabungPisah layar 3)**: satu PDF. "Pilih file" lalu tampil "<nama>.pdf · 9 halaman", petunjuk "Ketuk
  halaman yang mau diambil.", tombol teks "Pilih semua", "Kosongkan", "Pilih file", kotak gambar kecil tiga kolom (nomor di pojok, ✓ dan
  bingkai tebal bila dipilih; pembaca layar: "Halaman n"), kolom "Nama hasil", tombol "Ambil 3 halaman" (nonaktif bila belum ada yang
  dipilih). PDF bertanda tangan digital: dialog "Tanda tangan digital akan hilang" sebelum membuat. Hasil memakai layar hasil bersama.
- **Banyak file (FR-095)**, berlaku di semua alat konversi (bukan Pisah PDF, Tanda tangan gambar, Tanda tangan digital,
  Periksa tanda tangan):
  - Layar pilih: tombol "Pilih file" (bisa pilih banyak sekaligus). Sesudahnya tampil **daftar file**: tiap baris berisi
    lencana jenis (huruf minimal 11 sp), nama, besar, dan tombol hapus ("Hapus <nama>", ikon silang gambar, bukan karakter teks; lencana: kotak 44×52 dp bergaris biru "Teks biru" berisi huruf jenis berkas, mis. DOCX; bila satu file dibuang muncul pesan "File dibuang" dengan tombol "Urungkan" beberapa detik yang mengembalikannya ke tempat semula); di bawah daftar "+ Tambah file" (pilihan banyak lagi) dan
    ringkasan "3 file · 8,2 MB". Maksimal 50; melewati itu: "Paling banyak 50 file sekali jalan."
  - Satu file: kolom "Nama hasil". Banyak file: kolom diganti keterangan "Hasil memakai nama asli tiap file."
  - Tombol mulai memuat jumlah: "Ubah 3 file ke JPG", "Ubah ke PDF"; nonaktif kalau daftar kosong.
  - Proses: "Mengubah 3 dari 12", nama file yang sedang diproses, bar kemajuan, tombol "Batal" ("Yang sudah selesai tetap
    tersimpan.").
  - Semua layar Hasil punya tombol "Lihat di tab File" (membuka tab File) di antara "Simpan ke Download" dan "Kembali".
  - Hasil: "Selesai" dan "12 gambar tersimpan di tab File." atau, kalau ada yang gagal, "10 berhasil, 2 gagal" dengan daftar
    gagal (nama dan alasan: "Rusak", "Berpassword", "Tidak bisa dibaca di HP ini", "Terlalu besar") dan "Bagikan", "Simpan ke
    Download" untuk semua hasil. File yang dilewati disebut: "1 file sudah berformat JPG, dilewati."
- Alur (contoh Word ke PDF): "Pilih file Word", "File diubah di HP ini, tidak dikirim ke mana pun.",
  tombol "Pilih file .docx" → nama dan besar file, "Nama hasil", "Susunan halaman bisa sedikit berbeda
  dari aslinya.", "Ubah ke PDF" → "Selesai", "<nama>.pdf, n halaman. Tersimpan di tab File.", "Bagikan",
  "Simpan ke Download".
- Layar Markdown (Word ke Markdown, Markdown ke PDF, Markdown ke Word) diawali: "Markdown (.md) adalah catatan teks
  biasa dengan tanda sederhana, misalnya # untuk judul."
- "Ubah gambar": judul "Ubah gambar", daftar file (nama dan besar; lihat Banyak file), "Ubah ke" dengan dua pilihan: format selain format file asal (JPG, PNG, atau HEIC; file HEIC memakai lencana "HEIC"), "Nama hasil",
  tombol "Ubah ke JPG" (atau PNG, HEIC). Hanya untuk PNG transparan: "JPG tidak bisa transparan,
  jadi bagian transparan jadi putih. File PNG asalmu tidak berubah." Untuk file HEIC: "Lokasi dan data kamera tidak ikut ke hasil.
  File HEIC asalmu tidak berubah." HP yang tidak bisa membuat HEIC: pilihan "HEIC" nonaktif dan tulisan "HP ini belum bisa membuat HEIC. Pilih PNG."
  Penjelasan satu baris di bawah pilihan bila HEIC terlibat: "HEIC: format foto baru di HP. Kecil, tetapi tidak semua app dan komputer bisa membukanya. JPG paling aman untuk dibagikan." Catatan transparan mengikuti pilihan ("JPG tidak bisa transparan, ..." atau "HEIC tidak bisa transparan, ..."). Alasan HEIC nonaktif tepat di bawah baris pilihan (bukan di bagian bawah layar). Hasil: tambah "Hasil bisa lebih besar dari file asal." HEIC tidak terbaca (satu file): layar "HEIC ini tidak bisa dibaca di HP ini." dengan tombol "Pilih file lain"; di daftar banyak file: baris diberi tanda "Tidak bisa dibaca" dan file lain tetap diproses. Hasil: "Selesai", "1 gambar tersimpan di tab File.",
  nama file dan ukuran, "Bagikan", "Simpan ke Download".
- "Kecilkan file" (judul "Kecilkan file"): baris file, "Nama hasil", tombol "Kecilkan". Teks bantu menurut jenis: PDF
  "Teks tetap bisa dicari. Gambar di dalamnya dikompres."; JPG/PNG "Ukuran gambar (lebar × tinggi) tetap sama."; Word dan
  PowerPoint "Hanya gambar di dalam file yang dikecilkan. Teks dan susunan halaman tidak berubah." Hasil: "Selesai",
  "Sebelum" dan "Sesudah" (besar file), "<nama> tersimpan di tab File.", "Bagikan", "Simpan ke Download". PNG tanpa bagian
  transparan yang hampir tidak mengecil: tambahan "PNG sulit dikecilkan; ubah ke JPG kalau mau jauh lebih kecil." dan
  tombol "Ubah ke JPG". Tidak bisa lebih kecil: "Sudah paling kecil", "File ini tidak bisa dikecilkan lagi, jadi tidak
  ada file baru dibuat.", tombol "Pilih file lain".
- "Tanda tangan gambar" di PDF (bukan tanda tangan digital): "Pilih halaman" → layar gambar dan layar tempel yang sama dengan edit foto (tanda silang merah
  di pojok tanda tangan terpilih, "+ Tambah tanda tangan", "Tahan untuk lihat sebelumnya") → "Simpan PDF".

## Layar 1.5 lain (sudah di canvas, disetujui pemilik 2026-12-12)
- Header layar Edit (semua keadaan): pil "Kembali", ikon hapus halaman (hanya untuk dokumen tersimpan), "Selesai";
  judul "Edit" (satu foto) atau "Halaman N dari M" dengan "Geser untuk melihat foto lain". Selalu gelap.
- Layar teks: satu baris di bawah halaman, "Tahan sebuah kata untuk memilih dan menyalin teks di halaman."
  Sesudah kata dipilih, bilah mengambang "Pilihan teks" berisi Salin, Pilih semua, Bagikan muncul di tengah atas pilihan (di bawah
  pilihan bila tidak muat di atas); tidak ada baris tombol tetap, jadi halaman tidak berubah ukuran (papan `Teks`).
- "Data kartu" (menggantikan "Data KTP"): NIK, Nama, Alamat dengan tombol salin; "Cocokkan dengan kartunya. Hasil baca
  bisa salah."
- Izin penyimpanan: layar pertama "Izinkan akses ke semua file" dengan tiga langkah (1. Tekan Buka pengaturan.
  2. Nyalakan "Izinkan akses ke semua file" untuk ScanSaku. 3. Kembali ke ScanSaku.). Izin ditolak: "Dokumen belum
  bisa disimpan", "ScanSaku butuh izin akses ke semua file untuk menyimpan dokumen di folder Documents/ScanSaku.",
  tiga langkah yang sama, "Belum siap? Tutup ScanSaku dan beri izin nanti lewat Pengaturan HP.", tombol "Buka pengaturan".
- Lembar Bagikan: "Bagikan sebagai" (PDF, Word, JPG, PNG), "Isi file Word" (Gambar, Teks; hanya untuk Word),
  "Ukuran file", baris info file ("<nama>.pdf · n halaman"), baris "Watermark", "Kirim ke", "Simpan ke Download".
  Watermark: tanda silang, contoh hasil, "Tulisan watermark", saran, "Pakai watermark", "Hapus watermark".
- Dialog dan keadaan: "Lanjutkan scan?" ("Ada N foto yang belum disimpan.", Buang/Lanjutkan); "Sisi yang mana?" (Sisi depan,
  Sisi belakang); titik tiga folder (Ganti nama, Hapus folder) dan dialog "Ganti nama"; "Mengimpor halaman N…";
  "Menggabungkan…"; pesan galat dengan "Tutup"; "Tidak ada aplikasi email di HP ini. Kirim ke scansaku.official@gmail.com.";
  Gabung nonaktif "Pilih minimal 2 dokumen"; Filter dokumen tersimpan ("Pakai", "Terapkan ke semua halaman").
- Isi folder berisi: titik tiga folder dan "+ Masukkan dokumen".

## Tanda tangan digital (1.5, papan `TtdDigital`, `TtdDigitalGalat`, `PeriksaTtd`; disetujui pemilik 2026-12-12)
Teks Indonesia; Inggris di `values-en/strings.xml`. Teks tidak pernah memakai kata "sah" dan tidak menyebut nama penyedia sertifikat.
- **Belum ada sertifikat**: judul "Tanda tangan digital", baris pertama "Tanda tangan digital membuktikan PDF tidak diubah sejak kamu
  menandatanganinya.", "Impor sertifikatmu", "ScanSaku tidak menyediakan sertifikat. Impor
  berkas .p12 atau .pfx milikmu. Kuncinya disimpan di HP ini dan tidak bisa dikeluarkan lagi.", "Sertifikat didapat dari penyedia
  sertifikat elektronik, bukan dari ScanSaku.", tombol "Pilih berkas sertifikat" (file picker).
- **Sandi**: judul "Impor sertifikat", baris berkas (nama dan besar), kolom "Sandi sertifikat" dengan tombol mata, "Sandi hanya dipakai
  sekarang untuk membuka berkas. Tidak disimpan.", tombol "Impor".
- **Sertifikat aktif**: kartu nama pemilik, "Penerbit: …", "Berlaku sampai …"; baris "Penerbit tepercaya" ("n penerbit"); "Pilih PDF yang
  mau ditandatangani. Gambar tanda tangan yang sudah ditempel ikut tampil di halaman."; tombol "Pilih PDF", "Ganti sertifikat",
  "Hapus sertifikat". Sertifikat kedaluwarsa: lencana "Kedaluwarsa", "Sertifikat ini sudah kedaluwarsa. Impor sertifikat yang masih
  berlaku untuk menandatangani.", "Pilih PDF" nonaktif.
- **Pilih tampilan di halaman**: baris PDF (nama, halaman); "Tampilan di halaman" dengan dua pilihan: "Dengan gambar tanda tangan"
  ("Gambar atau tempel tanda tangan di halaman, lalu PDF ditandatangani. Terlihat dan bisa diperiksa.") dan "Tanpa gambar"
  ("Tidak ada yang terlihat di halaman. Tanda tangan hanya ada di dalam berkas."); "Layar gambar dan letakkan sama dengan alat
  Tanda tangan gambar."; tombol "Lanjut".
- **Simpan**: "siap ditandatangani", ringkasan halaman dan jumlah tanda tangan gambar, "Nama hasil", "Memakai hash SHA-256.", "Tanpa
  internet, tidak ada cap waktu dari server.", "Setelah ditandatangani, mengubah PDF ini merusak tanda tangannya.", tombol
  "Tanda tangani".
- **Kunci layar**: layar sistem Android ("Konfirmasi dengan kunci layar", "Untuk menandatangani <nama>.pdf. Layar ini dari sistem Android,
  bukan dari ScanSaku."), Batal. Wajib tiap tanda tangan.
- **Menandatangani**: "Menandatangani…". **Hasil**: "Selesai", "<nama> ditandatangani.pdf, n halaman. Ditandatangani digital oleh <nama>
  · SHA-256. Tersimpan di tab File.", "Bagikan", "Simpan ke Download". Bagikan dan simpan mengirim byte persis apa adanya.
- **Galat**: "Sandi salah. Coba lagi."; "Pasang kunci layar dulu" (tombol "Buka pengaturan"); "Impor sertifikatmu lagi" (kunci tidak berlaku
  setelah kunci layar berubah, tombol "Impor lagi"); "Jenis kunci ini belum didukung" (RSA dan EC P-256/P-384/P-521, tombol "Pilih berkas
  lain"); "Sertifikat sudah kedaluwarsa"; "Berkas ini tidak berisi kunci pribadi".
- **Dialog**: "Hapus sertifikat?" ("Kuncinya dihapus dari HP ini. PDF yang sudah kamu tandatangani tetap bertanda tangan. Untuk menandatangani
  lagi, impor sertifikat lagi.", Batal / Hapus sertifikat, merah); "Tanda tangan digital akan hilang" (muncul bila alat lain mengubah PDF
  bertanda tangan: "PDF ini sudah bertanda tangan digital. Kalau dilanjutkan, hasilnya tidak lagi bertanda tangan digital.", tombol "Hapus
  tanda tangan", merah).
- **Periksa tanda tangan**: "Periksa PDF yang kamu terima", "Pilih PDF, lalu ScanSaku memeriksa apakah tanda tangan digitalnya masih utuh.
  Diperiksa di HP ini, tidak dikirim ke mana pun.", tombol "Pilih PDF" (file picker, bukan Tambah file); "Memeriksa…".
- **Hasil periksa** (empat keadaan, per penandatangan bila lebih dari satu: "2 tanda tangan digital"):
  - "Tidak berubah sejak ditandatangani": Penandatangan, Penerbit + "Dikenal di HP ini" atau "Belum dikenal di HP ini" (satu baris penjelasan: "Dikenal berarti penerbit sertifikatnya ada di daftar tepercaya
    HP ini."), "Tanggal di tanda
    tangan" ("Menurut jam HP penandatangan"), Algoritma "SHA-256", baris "Belum dicek": "Pencabutan sertifikat dan cap waktu" ("Pencabutan
    sertifikat tidak dicek, dan tanda tangan tidak punya cap waktu, karena app tanpa internet."), tombol "Pilih PDF lain". Penerbit belum
    dikenal: tombol "Tambah penerbit tepercaya".
  - "Berubah setelah ditandatangani": "Isi PDF ini berbeda dari saat ditandatangani oleh <nama>. Minta pengirim mengirim ulang file aslinya."
  - "Rusak atau tidak bisa dibaca": "Tanda tangan digital di PDF ini tidak bisa dibaca. Minta pengirimnya mengirim ulang."
  - "PDF ini tidak punya tanda tangan digital": "Mungkin PDF ini hanya memakai gambar tanda tangan, yang tidak bisa diperiksa."
- **Penerbit tepercaya**: daftar (nama, "Berlaku sampai …"), "ScanSaku menilai penerbit dari daftar bawaan Android dan daftar ini. Tambahkan
  hanya penerbit yang kamu percaya.", tombol "Tambah penerbit (.cer)". Konfirmasi "Tambah penerbit": baris berkas, Nama, Berlaku sampai,
  "Sidik jari SHA-256", "Cocokkan sidik jari ini dengan yang diberikan penerbitmu. Hanya tambahkan kalau kamu yakin berkas ini benar-benar dari
  penerbitnya. PDF yang rantainya sampai ke penerbit ini akan tampil "Dikenal di HP ini".", tombol "Percayai penerbit ini", "Batal".
