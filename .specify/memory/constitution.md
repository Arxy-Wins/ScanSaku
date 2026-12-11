<!--
Sync Impact Report
Version change: 1.1.0 -> 1.1.1
Modified principles: II (komponen buatan sendiri boleh dengan alasan tercatat)
Modified sections: tidak ada
Added sections: tidak ada
Removed sections: tidak ada
Follow-up TODOs: tidak ada
-->

# Konstitusi ScanSaku

## Core Principles

### I. Lokal dan Privat
Dokumen disimpan dan diproses di HP. Tidak ada server, akun, iklan, atau pelacakan buatan app.
Dokumen hanya keluar dari HP kalau pengguna sendiri membagikannya.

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
Pembuatan file ekspor dan penyimpanan data punya tes otomatis.
Tampilan dan kamera cukup dites manual di HP.

## Batasan

- Platform: Android saja, dipasang lewat file APK (tanpa Play Store).
- Bahasa tampilan: Indonesia (bawaan) dan Inggris.
- Tanpa OCR dan tanpa biaya layanan.

## Alur Kerja

Spesifikasi → rencana teknis → daftar tugas → implementasi. Perubahan kebutuhan
ditulis ke spesifikasi dulu, baru ke kode.

## Governance

Konstitusi ini menjadi acuan rencana dan tugas. Perubahan prinsip harus disetujui pemilik proyek
dan dicatat dengan menaikkan versi
(MAJOR: prinsip dihapus/diubah arti, MINOR: prinsip baru, PATCH: perbaikan kalimat).
Kepatuhan dicek saat membuat rencana dan daftar tugas.

**Versi**: 1.1.1 | **Disahkan**: 2026-12-10 | **Terakhir diubah**: 2026-12-11
