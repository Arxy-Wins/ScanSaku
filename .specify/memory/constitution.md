<!--
Sync Impact Report
Version change: 1.2.0 -> 1.3.0
Modified principles: I (dokumen disimpan di folder yang tetap ada setelah app dihapus)
Modified sections: Batasan (izin akses penyimpanan diizinkan; `INTERNET` tetap dilarang)
Added sections: tidak ada
Removed sections: tidak ada
Follow-up TODOs: tidak ada
-->

# Konstitusi ScanSaku

## Core Principles

### I. Lokal dan Privat
Dokumen disimpan dan diproses di HP. Tidak ada server, akun, iklan, atau pelacakan buatan app.
Dokumen hanya keluar dari HP kalau pengguna sendiri membagikannya.
Dokumen disimpan di folder `Documents/ScanSaku` supaya tetap ada setelah app dihapus. Akibatnya app lain
yang punya izin akses semua file bisa membacanya; pemilik menerima hal ini.

### II. Sederhana Dulu
App untuk pemakaian pribadi. Fitur yang tidak ada di spesifikasi tidak dibuat.
Pakai komponen siap pakai sebelum membuat sendiri; membuat sendiri boleh kalau alasannya dicatat di
rencana teknis.

### III. Data Tidak Boleh Hilang
Hasil scan langsung tersimpan. Menghapus dokumen atau halaman selalu minta konfirmasi.
Ekspor yang gagal tidak boleh merusak dokumen asli.

### IV. Cepat Bisa Dipakai
Setiap tahap menghasilkan APK yang bisa dipasang dan dicoba di HP asli.
Alur utama (scan sampai PDF) selesai lebih dulu daripada fitur lain.

### V. Teruji di Bagian Berisiko
Pembuatan file ekspor, konversi file, dan penyimpanan data punya tes otomatis.
Tampilan dan kamera cukup dites manual di HP.

## Batasan

- Platform: Android saja, dipasang lewat file APK (tanpa Play Store).
- Bahasa tampilan: Indonesia (bawaan) dan Inggris.
- OCR dan konversi file dikerjakan di HP, tanpa izin internet.
- Izin yang boleh: `CAMERA` dan akses penyimpanan (untuk folder dokumen). Izin `INTERNET` dilarang.
- Library tertutup boleh dipakai kalau berjalan di HP dan alasannya dicatat di rencana teknis.
- Tanpa biaya layanan.

## Alur Kerja

Spesifikasi → rencana teknis → daftar tugas → implementasi. Perubahan kebutuhan
ditulis ke spesifikasi dulu, baru ke kode.

## Governance

Konstitusi ini menjadi acuan rencana dan tugas. Perubahan prinsip harus disetujui pemilik proyek
dan dicatat dengan menaikkan versi
(MAJOR: prinsip dihapus/diubah arti, MINOR: prinsip baru, PATCH: perbaikan kalimat).
Kepatuhan dicek saat membuat rencana dan daftar tugas.

**Versi**: 1.3.0 | **Disahkan**: 2026-12-10 | **Terakhir diubah**: 2026-12-12
