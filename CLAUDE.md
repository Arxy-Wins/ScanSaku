# ScanSaku

App Android pribadi mirip CamScanner: scan kertas, deteksi tepi otomatis (bisa digeser),
ekspor PDF / DOCX / JPG / PNG. Versi 1.5 menambah OCR dan tab Alat (konversi file).
Dipasang lewat APK. Tanpa server.

## Baca sesuai kebutuhan

| Kebutuhan | File |
|---|---|
| Prinsip proyek | `.specify/memory/constitution.md` |
| Apa yang dibuat | `specs/001-doc-scanner/spec.md` |
| Cara membuatnya | `specs/001-doc-scanner/plan.md` |
| Urutan tugas | `specs/001-doc-scanner/tasks.md` |
| Tampilan | `specs/001-doc-scanner/contracts/ui.md` |
| Keamanan | `specs/001-doc-scanner/security.md` |

## Arah teknis (rinciannya di plan.md)

- Kotlin + Jetpack Compose, CameraX + OpenCV, sepenuhnya offline (tanpa izin internet).
- 1.5: ML Kit bundled (OCR), PdfBox-Android, commonmark.
- Lingkungan WSL2: JDK 17 di `~/.local/jdk-17`, Android SDK di `~/Android/Sdk`
  (platform 36, build-tools 36.0.0). Variabel `JAVA_HOME` dan `ANDROID_HOME` ada di `~/.bashrc`.

## Aturan

- Jangan tambah fitur di luar spec.
- Sebelum mengubah spec, tulis dulu catatannya di `specs/001-doc-scanner/catatan-perubahan.md`.
- Teks tampilan app dalam bahasa Indonesia (bawaan) dan Inggris.
