# Implementation Plan: ScanSaku

**Branch**: `001-doc-scanner` | **Date**: 2026-12-11 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-doc-scanner/spec.md`

## Summary

App Android satu modul. Kamera dan layar atur sudut dibuat sendiri (CameraX + OpenCV). Foto asli
disimpan di folder privat app; semua edit (sudut, penghapus, filter, tanda tangan, balik, putaran) disimpan
sebagai data dan diterapkan saat ditampilkan dan diekspor. Ekspor ke PDF, DOCX, JPG, PNG dengan
pilihan ukuran, lalu disimpan ke Download atau dibagikan.

## Technical Context

**Language/Version**: Kotlin 2.4.21, JDK 17

**Primary Dependencies**: Jetpack Compose (BOM 2026.12.00), Navigation Compose 2.10.2,
Lifecycle 2.11.1, kotlinx.serialization, `androidx.appcompat`, CameraX dan OpenCV (versi dicek saat build pertama)

**Storage**: File di penyimpanan privat app (satu folder per dokumen, `doc.json`, `folders.json`)

**Testing**: JUnit di JVM untuk penyimpanan, filter, tata letak, PDF, dan DOCX; manual di HP untuk
kamera, deteksi tepi, dan tampilan

**Target Platform**: Android 10 ke atas (minSdk 29), compileSdk 37.2, targetSdk 36, ABI `arm64-v8a`

**Project Type**: mobile-app

**Build**: Android Gradle Plugin 9.5.3, Gradle 9.9.3 (wrapper), di WSL2

**Performance Goals**: scan sampai PDF < 30 detik (SC-001); ekspor 10 halaman < 10 detik (SC-003)

**Constraints**: sepenuhnya offline, tanpa izin `INTERNET`; tanpa Google Play Services; tanpa
cadangan cloud

**Scale/Scope**: 1 pengguna, ratusan dokumen

Cocok-tidaknya kombinasi versi di atas baru terbukti pada build pertama.

## Constitution Check

| Prinsip | Rencana | Hasil |
|---|---|---|
| I. Lokal dan Privat | Tanpa izin internet, `allowBackup=false`, tanpa server atau analitik | Lolos |
| II. Sederhana Dulu | File JSON tanpa database, satu modul. Kamera, deteksi tepi, dan alat edit dibuat sendiri, bukan komponen siap pakai | Lolos dengan catatan (lihat Complexity Tracking) |
| III. Data Tidak Boleh Hilang | Foto langsung ditulis ke draf, metadata ditulis atomik, foto asli tidak ditimpa, hapus selalu dikonfirmasi | Lolos |
| IV. Cepat Bisa Dipakai | Urutan: kerangka → kamera + sudut + simpan + filter + PDF → fitur lain; tiap tahap ada APK | Lolos |
| V. Teruji di Bagian Berisiko | Tes otomatis untuk penyimpanan, PDF, DOCX | Lolos |

## Project Structure

### Documentation (this feature)

```text
specs/001-doc-scanner/
├── spec.md
├── catatan-perubahan.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── security.md
├── contracts/
│   ├── ui.md
│   └── export-files.md
└── tasks.md
```

### Source Code (repository root)

```text
settings.gradle.kts
build.gradle.kts
gradle/libs.versions.toml
app/
├── build.gradle.kts
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── java/id/pribadi/scansaku/
    │   │   ├── MainActivity.kt
    │   │   ├── data/      # model, repository, draf, folder, pengaturan
    │   │   ├── camera/    # CameraX
    │   │   ├── detect/    # deteksi tepi dan pelurusan (OpenCV)
    │   │   ├── render/    # penghapus, filter, tanda tangan, balik, putaran, tata letak A4/KTP
    │   │   ├── importer/  # galeri, file gambar, PDF
    │   │   ├── export/    # PDF, DOCX, gambar, simpan, bagikan
    │   │   └── ui/        # home, files, camera, corners, edit, detail, share, settings, common, theme
    │   └── res/
    └── test/java/id/pribadi/scansaku/
```

**Structure Decision**: Satu modul `app`, dipisah per paket sesuai tanggung jawab.

## Complexity Tracking

| Pelanggaran | Kenapa perlu | Alternatif yang ditolak |
|---|---|---|
| Kamera dan atur sudut dibuat sendiri | Pemilik proyek ingin desain sendiri dan app tanpa Google Play Services | ML Kit Document Scanner: tampilan tidak bisa diubah |
| Penulis PDF sendiri | Perlu kendali kompresi untuk pilihan ukuran file | `PdfDocument`: tidak bisa mengatur kompresi |
