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
| 10c | Tab File → Impor file | Muncul Kamera, Galeri, Penyimpanan; ketiganya jalan. Di layar kosong tanpa Kamera |
| 10d | Di Penghapus, usap lalu tekan tutup atau kembali HP; ulangi tanpa mengusap | Ditanya "Buang perubahan?"; tanpa perubahan langsung tertutup |
| 11 | Impor foto dari galeri | Tepi terdeteksi, sudut bisa diatur |
| 12 | Impor file gambar dari Download | Masuk utuh, orientasi benar |
| 13 | Impor PDF 5 halaman | Dokumen 5 halaman, urut, latar putih |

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

Format file: [contracts/export-files.md](contracts/export-files.md). Data: [data-model.md](data-model.md).
