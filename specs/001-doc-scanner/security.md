# Keamanan dan Privasi: ScanSaku

Yang disimpan app ini sensitif: foto KTP, surat, tanda tangan. Dokumen ini menjadi daftar periksa
saat koding. Belum ada kode, jadi semua di bawah adalah **rencana**, belum terbukti.

## 1. Apa yang dilindungi

| Data | Letak |
|---|---|
| Foto asli (termasuk bagian yang sudah dihapus atau dipotong) | penyimpanan privat app, `files/documents/`, `files/draft/` |
| Tanda tangan (PNG) | penyimpanan privat app |
| Nama dokumen dan folder | `doc.json`, `folders.json` |
| Thumbnail | `cache/thumbs/` |
| Hasil ekspor | folder Download atau app tujuan; **di luar kendali app** setelah keluar |

## 2. Ancaman yang ditangani

| Ancaman | Penanganan | Sumber | Cara cek |
|---|---|---|---|
| Dokumen terkirim ke internet | Tidak ada izin `INTERNET`, dibuang juga kalau terbawa library (`tools:node="remove"`) | FR-016, research 11, T005 | T058: periksa manifest gabungan |
| Dokumen ikut cadangan cloud atau pindah HP | `allowBackup="false"` dan aturan ekstraksi data yang mengecualikan semua | FR-017, T005 | Periksa manifest gabungan |
| App lain membaca dokumen | Hanya penyimpanan privat app; tidak minta izin penyimpanan | research 2, 3, 10 | Periksa daftar izin: hanya `CAMERA` |
| Isi yang dihapus masih terlihat di file yang dikirim | Ekspor dibuat dari halaman hasil render, bukan foto asli; isian penghapus hanya memakai piksel di luar coretan | FR-025, research 4, T036 | `EraserFillTest`, quickstart 17b |

## 3. Aturan saat koding

Disetujui 2026-12-11 dan sudah masuk `tasks.md`: aturan 1–2 (T024), 3 (T005, T056, T058), 4 (T032–T034),
5 (T013, T023, T041, T043), 6 (T009), 7 (semua tugas, dicek di T058), 8 (T027, T028).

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
- Tidak ada cadangan: dokumen hilang kalau app dihapus atau HP rusak.

## 6. Kontak

- Laporan bug dan masalah keamanan: `scansaku.official@gmail.com`.
