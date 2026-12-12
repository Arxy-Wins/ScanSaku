# Quickstart: Build dan Uji

## Prasyarat
- `source ~/.bashrc` (`JAVA_HOME`, `ANDROID_HOME`)
- SDK `platforms/android-37.2` terpasang
- HP Android 10+ (arm64)

## Build
```bash
./gradlew testDebugUnitTest   # semua tes lulus
./gradlew assembleDebug       # untuk uji coba: app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # untuk dipakai (butuh keystore.properties, T058): app/build/outputs/apk/release/app-release.apk
```

## Pasang
Kirim APK ke HP, buka, izinkan "Instal dari sumber tidak dikenal".

## Uji di HP

### Scan sampai PDF (US1)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 1 | Foto kertas di meja gelap | Setelah dijepret, kotak mengikuti tepi kertas |
| 1b | Hitung waktu dari buka app sampai PDF satu halaman tersimpan | Kurang dari 30 detik |
| 1c | Di meja berwarna kontras, cahaya cukup, scan 10 kali | Minimal 9 terdeteksi tanpa geser sudut |
| 2 | Tarik satu sudut (cek kaca pembesar muncul dan hilang saat jari diangkat), lanjut ke edit, Selesai | Potongan mengikuti sudut baru, dokumen muncul di Beranda |
| 3 | Mode banyak: foto 3 lembar, swipe, terapkan filter ke semua | Satu dokumen 3 halaman, filter sama |
| 3b | Di kamera, tekan lampu kilat; coba Mati, Otomatis, Nyala terus | Lampu mengikuti pilihan; ikon berubah; mati saat kamera ditutup |
| 4 | Coba keempat filter, kembali ke Asli | Tampilan berubah, asli utuh |
| 5 | Simpan PDF ke Download, buka di Drive | Tidak ada bidang putih, tidak gepeng |
| 6 | Kirim PDF ke WhatsApp | File terlampir |
| 7 | Tutup paksa app setelah memotret, sebelum Selesai; buka lagi | Foto bisa dilanjutkan |
| 8 | Tolak izin kamera | Penjelasan, tombol pengaturan, impor file |

### Kelola dokumen (US2)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 9 | Ganti nama, tambah halaman, seret urutan, hapus halaman | Tersimpan setelah app dibuka ulang |
| 10 | Hapus dokumen, tekan Batal | Tidak ada yang terhapus |
| 10b | Pilih 2 halaman: bagikan, lalu hapus | File berisi 2 halaman; hapus minta konfirmasi |

### Impor (US3)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 10c | Tab File → Tambah file | Muncul Scan, Dari galeri, Dari penyimpanan; ketiganya jalan |
| 10d | Di Penghapus, usap lalu tekan tutup atau kembali HP; ulangi tanpa mengusap | Ditanya "Buang perubahan?"; tanpa perubahan langsung tertutup |
| 11 | Impor foto dari galeri | Tepi terdeteksi, sudut bisa diatur |
| 12 | Impor file gambar dari Download | Masuk utuh, orientasi benar |
| 13 | Impor PDF 5 halaman | Dokumen 5 halaman, urut, latar putih |
| 13b | (1.5) Dari penyimpanan: pilih file Word, Excel, PowerPoint, CSV, dan Markdown | Masing-masing muncul di tab File dengan label jenis; bisa dibuka dengan app lain dan dibagikan, isinya sama persis |

### Format lain (US4)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 14 | Dokumen 3 halaman → Word, buka di Google Docs | 3 halaman berurutan |
| 15 | Ekspor JPG dan PNG | 3 file bernomor urut |

### Alat edit (US5)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 16 | Putar kiri, putar kanan, balik kiri-kanan, balik atas-bawah, Pakai, lalu ekspor | Hasil sama dengan pratinjau |
| 17 | Hapus noda, lalu ubah sudut | Noda tetap tertutup |
| 17b | Hapus tulisan di kertas krem atau berbayang, lalu ekspor | Bekasnya menyatu dengan warna kertas; tulisan tidak terlihat |
| 17c | Buka Penghapus; geser ukuran kuas; usap, lalu Urungkan sampai habis | Pratinjau kuas ikut berubah; "Urungkan" redup sebelum mengusap dan setelah habis |
| 18 | Tanda tangan, tempel, ekspor PDF | Tanda tangan ada di posisi yang sama |
| 18b | Ganti filter, tahan tombol pembanding, lepas | Tampil "Sebelum", lalu kembali ke hasil baru |

### Folder dan cari (US6)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 19 | Buat folder, masukkan 2 dokumen, hapus folder | Dokumen tetap ada |
| 20 | Di Beranda, tab File, dan dalam folder: cari nama yang ada dan yang tidak ada | Hasil benar; keterangan tidak ketemu |
| 20b | Dengan lebih dari 3 folder dan dokumen, buka tab File lalu tekan tiap "Lihat semua" | Tab File hanya 3 terbaru; daftar lengkap terbuka |

### Ukuran file dan depan belakang (US7, US8)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 21 | Ekspor 5 halaman: Kecil, Sedang, Asli | Makin besar berurutan; Kecil di bawah 2 MB |
| 22 | Mode Depan belakang: scan KTP, cetak PDF skala 100% | Dua sisi, tiap kartu 8,6 x 5,4 cm |

### Menyeluruh
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 23 | Di Pengaturan → Tampilan, pilih Terang, Gelap, Ikut HP; buka ulang app | Pilihan tersimpan |
| 23b | Di Pengaturan → Bahasa, pilih English; buka ulang app; kembalikan ke Indonesia | Semua teks berganti, pilihan tersimpan, nama dokumen tetap |
| 23c | Di Pengaturan, tekan Kontak | Aplikasi email terbuka dengan alamat terisi |
| 23d | Pilih Gelap, keluar ke layar utama HP, tunggu sebentar; lalu pilih Terang lagi | Ikon app berganti biru tua lalu biru terang; app tetap bisa dibuka dari ikonnya |
| 24 | Mode pesawat, ulangi 1–5 | Tetap jalan |
| 25 | Ekspor 10 halaman | Kurang dari 10 detik |

### OCR (versi 1.5)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 26 | Scan surat cetak, tahan tulisan di halaman, Pilih semua, Salin, tempel di app catatan | Teks terbaca; cari 10 kata, minimal 9 ketemu |
| 27 | Scan KTP, buka Data kartu | NIK, Nama, Alamat bisa disalin |
| 28 | Tutup satu kata dengan Penghapus, lalu cari kata itu, salin teks, ekspor PDF dan Word teks | Kata itu tidak muncul di mana pun |
| 29 | Ekspor PDF, cari kata di app pembaca PDF | Ketemu, tampilan halaman sama |
| 30 | Foto surat berjudul dalam keadaan terbalik, Selesai | Tegak, nama memakai judul |
| 31 | Perbarui dari 1.0 yang sudah berisi dokumen | Dokumen lama utuh dan bisa dicari isinya |
| 32 | Mode pesawat, di HP atau emulator tanpa Google Play Services, ulangi 26 | Tetap jalan |

### Tab Alat (versi 1.5)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| 33 | Foto ke PDF (3 foto), PDF ke Gambar | Urutan benar; hasil ada di tab File |
| 34 | Excel 3 sheet ke CSV; CSV berisi nomor HP berawalan 0 ke Excel | 3 CSV; nol di depan utuh |
| 35 | Gabung, Pisah, Kecilkan file, Tanda tangan pada PDF berisi teks; tempel dua tanda tangan di satu halaman | Teks masih bisa dicari; kedua tanda tangan ada |
| 36 | Word ke PDF dan ke Markdown; Markdown ke PDF dan ke Word | Judul, tebal, daftar, tabel terbawa |
| 37 | Pilih PDF berpassword dan file rusak di tiap alat | Pesan tampil, app tidak mati |
| 38 | File hasil: ganti nama, pindah folder, bagikan, hapus | Jalan; hapus minta konfirmasi |
| 39 | PPT ke PDF dan ke Word; PDF ke PPT; Word ke PPT; pilih file .ppt dan .doc lama di alat PowerPoint dan Word; PDF 500 halaman ke PPT | Judul, poin, gambar terbawa; file lama diubah otomatis dulu; 500 halaman jadi tanpa app mati |
| 40 | Scan dua dokumen dan satu folder, hapus app, pasang APK lagi, beri izin "Akses semua file"; perbarui dari 1.0 yang berisi dokumen | Semua dokumen, folder, dan file hasil muncul lagi; dokumen 1.0 dipindah tanpa ada yang hilang; teks OCR terbaca ulang |
| 41 | Di Pengaturan, tekan "Cek pembaruan" (dengan internet, lalu dengan mode pesawat) | Browser membuka halaman rilis; di mode pesawat browser menampilkan galat sendiri dan ScanSaku tidak mati; daftar izin app tidak memuat `INTERNET` |
| 42 | Ubah tanggal HP maju 31 hari, buka Beranda; tekan "Nanti", lalu buka Beranda lagi; maju 31 hari lagi, tekan "Cek pembaruan" | Kotak pengingat muncul di tengah layar; setelah "Nanti" tidak muncul lagi sampai 30 hari berikutnya; "Cek pembaruan" membuka browser |
| 43 | Ubah gambar: JPG ke PNG; PNG dengan bagian transparan ke JPG; HEIC ke JPG dan ke PNG; JPG ke HEIC | Ukuran piksel sama; bagian transparan jadi putih, app memberi tahu, PNG asal utuh; hasil dari HEIC tanpa lokasi (EXIF); di HP tanpa pengode HEIC pilihan HEIC nonaktif |
| 44 | Kecilkan file: JPG besar, PNG dengan bagian transparan, Word dan PPT berisi gambar besar, Word berisi teks saja | Tampil sebelum dan sesudah; PNG tetap transparan; yang teks saja menampilkan "Sudah paling kecil" |
| 45 | Tab Alat: cari "excel", lalu cari "paspor" | Dua alat; lalu pesan tidak ada hasil dengan "Hapus pencarian" |
| 46 | Alat Tanda tangan digital tanpa sertifikat; impor .p12 uji; coba sandi salah; HP tanpa kunci layar | Ditawari "Impor sertifikat"; pemilik, penerbit, masa berlaku tampil; pesan jelas untuk sandi salah dan tanpa kunci layar |
| 47 | Tandatangani PDF berisi teks dengan dua gambar tanda tangan; buka di Adobe Reader dan pembaca PDF lain | Tanda tangan ada dan tidak berubah (penerbit tidak dikenal untuk sertifikat uji); teks bisa dicari |
| 48 | Ubah satu karakter di PDF bertanda tangan; Periksa tanda tangan; periksa juga PDF polos | "Berubah setelah ditandatangani"; "PDF ini tidak punya tanda tangan digital" |
| 49 | Pilih PDF bertanda tangan di Gabung, Pisah, Kecilkan, watermark; Bagikan dan Simpan ke Download file bertanda tangan | Peringatan "Tanda tangan digital akan hilang"; file yang dibagikan dan disimpan sama byte-nya |
| 50 | Hapus sertifikat; hapus lalu pasang kunci layar baru setelah mengimpor | Kartu hilang dan tanda tangan minta impor lagi; pesan minta impor ulang |
| 51 | Periksa PDF bertanda tangan dengan penerbit belum dikenal; tambah berkas .cer penerbitnya di "Penerbit tepercaya"; periksa lagi | Pertama "Belum dikenal di HP ini" dengan tombol menambah penerbit; sesudahnya "Dikenal di HP ini"; hasil selalu menulis pencabutan tidak dicek dan tanpa cap waktu |
| 52 | Ubah gambar dengan 30 foto HEIC sekaligus (pilih, tambah, hapus satu, ubah ke JPG); Word ke PDF dengan 3 file satu rusak | 30 JPG di tab File tanpa lokasi; dua PDF dibuat, satu disebut gagal, tidak ada yang berhenti |

Format file: [contracts/export-files.md](contracts/export-files.md). Data: [data-model.md](data-model.md).
