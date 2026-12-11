# Kontrak Tampilan

Acuan visual: canvas desain <https://claude.ai/artifact/57A3BDQVZL9pGQAVhKhYJb> (nomor papan di
bawah). Kalau canvas dan file ini berbeda, perbarui salah satunya sebelum coding.

## Warna
| Peran | Terang | Gelap |
|---|---|---|
| Utama | `#2563EB` | `#8AB4FF` |
| Teks di atas utama | `#FFFFFF` | `#06204D` |
| Latar | `#E8F0FE` | `#0F1625` |
| Permukaan | `#FFFFFF` | `#1B2436` |
| Teks | `#141414` | `#E6EAF2` |
| Teks kedua | `#556075` | `#A9B6CF` |
| Bahaya | `#B42318` | `#FFB4AB` |

Huruf Roboto. Area sentuh minimal 48dp. Layar kamera dan edit foto selalu gelap.

## Beranda dan File (papan 1)
- Menu bawah tiga tab: **Beranda**, **File**, dan **Pengaturan**.
- Beranda: kolom "Cari dokumen", daftar "Terbaru" (thumbnail foto halaman
  pertama, nama, jumlah halaman, tanggal, titik tiga), tombol "Scan".
- File: kolom "Cari file atau folder" (hasil: folder dan dokumen), "Impor file", "Buat folder", bagian "Folder" (3 terbaru)
  dan "Dokumen" (3 terbaru). Di kanan judul: "Lihat semua folder" / "Lihat semua dokumen". Bagian yang
  kosong (folder atau dokumen) disembunyikan. Kosong semua: "Belum ada file", "Impor file atau buat folder
  lewat tombol di atas."
- Semua folder / Semua dokumen: tombol kembali, judul, kolom "Cari folder" / "Cari dokumen", daftar
  lengkap dari yang terbaru.
- Beranda dan layar pertama tanpa logo, supaya tidak memakan tempat.
- Kosong: "Belum ada dokumen", tombol "Scan dokumen pertama" dan "Impor file".
- Cari tidak ketemu (papan 9): `Tidak ada "<kata>"`, tombol "Hapus pencarian".

## Impor file (papan 1)
- "Impor file" membuka lembar bawah. Di tab File tiga pilihan; di layar kosong tanpa "Kamera":
  **Kamera** ("Foto dokumen sekarang") → layar kamera;
  **Galeri** ("Pilih foto yang sudah ada") → atur sudut → edit → Selesai;
  **Penyimpanan** ("Gambar atau PDF di HP") → langsung jadi dokumen.
- Di layar kamera, "Galeri" dan "Impor file" tetap langsung membuka galeri dan penyimpanan.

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
- Judul "Pengaturan", tiga baris:
  - "Tampilan" dengan pilihan aktif dan ikon (matahari saat terang, bulan saat gelap) → lembar
    "Tampilan": "Ikut HP" (bawaan), "Terang", "Gelap".
  - "Bahasa" dengan bahasa aktif → lembar "Bahasa / Language": "Bahasa Indonesia" (bawaan), "English".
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
| Keluar kamera | "Buang n foto?" / "Foto belum disimpan menjadi dokumen. Kalau keluar sekarang, fotonya hilang." |
| Izin kamera ditolak | "Kamera belum diizinkan"; tombol "Buka pengaturan", "Impor file saja" |
| PDF gagal dibuka | "PDF ini tidak bisa dibuka. Mungkin rusak atau berpassword." |
| Memori penuh | "Gagal menyimpan. Ruang penyimpanan tidak cukup." |

## Watermark, gabung dokumen, versi (papan 12, 13, 14)

- Bagikan: baris "Watermark" membuka isian di lembar yang sama: contoh halaman, kolom tulisan, tiga saran,
  "Pakai watermark", "Hapus watermark".
- Titik tiga dokumen: "Gabung dengan dokumen lain" (kalau ada minimal dua dokumen). Layar pilih dengan nomor
  urut, tombol "Gabung N dokumen", lalu dialog nama.
- Pengaturan: baris "Versi", di bawahnya hak cipta dan lisensi.
