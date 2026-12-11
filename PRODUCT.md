# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Kotlin + Jetpack Compose. Rincian di `specs/001-doc-scanner/plan.md`.

## Users

Siapa saja yang perlu memindai kertas dengan HP. Awalnya dibuat pemilik proyek untuk dipakai
sendiri, lalu kodenya dibuka (bebas dipakai, bukan untuk dijual). Jenis kertasnya campur: dokumen resmi, tugas, catatan,
nota. Pemakaian yang paling sering: memindai banyak halaman sekaligus menjadi satu file.

## Product Purpose

Mengubah foto kertas menjadi dokumen yang rapi: tepi terdeteksi otomatis, bisa disesuaikan,
diberi filter agar terbaca, lalu diekspor ke PDF, DOCX, JPG, atau PNG. Berhasil kalau dokumen
banyak halaman selesai dan terkirim tanpa hambatan.

## Positioning

Scanner dokumen berkode terbuka yang menyimpan semua foto hanya di HP: tanpa akun, tanpa server,
tanpa iklan.

## Operating Context

Foto dari kamera atau galeri → sesuaikan sudut → tersimpan → filter → ekspor → simpan ke Download
atau bagikan ke app lain.

## Capabilities and Constraints

- Android 10 ke atas, tanpa Google Play Services. Kamera dan layar geser sudut dibuat sendiri
  (CameraX + OpenCV), jadi bisa didesain bebas dan kodenya terbuka penuh. App meminta izin kamera.
- Tanpa OCR, tanpa cloud.
- Teks tampilan berbahasa Indonesia (bawaan) dan Inggris.
- Nama app: ScanSaku.
- Lisensi: PolyForm Noncommercial 1.0.0 (file `LICENSE`): bebas dipakai dan diubah, dilarang untuk
  tujuan komersial.

## Evidence on Hand

Logo ada di `specs/001-doc-scanner/contracts/logo/`. Belum ada kode, tangkapan layar, atau pengguna. Jangan mengarang testimoni atau angka.

## Product Principles

1. Banyak halaman harus terasa ringan.
2. Dokumen tidak keluar dari HP tanpa tindakan pengguna.
3. Data tidak boleh hilang diam-diam.
4. Orang yang baru pertama pakai bisa selesai tanpa panduan.
5. Sederhana, supaya kontributor mudah ikut.

## Accessibility & Inclusion

Dipakai kalangan umum: mendukung ukuran huruf sistem, TalkBack, kontras yang cukup, dan area sentuh
minimal 48dp.
