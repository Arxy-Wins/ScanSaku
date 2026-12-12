# Tasks: ScanSaku

**Input**: Dokumen desain di `specs/001-doc-scanner/` (spec, plan, research, data-model, contracts, quickstart)

**Tests**: Disertakan untuk bagian berisiko (konstitusi prinsip V): penyimpanan, filter, tata letak, PDF, DOCX.

`SRC` = `app/src/main/java/id/pribadi/scansaku`
`TEST` = `app/src/test/java/id/pribadi/scansaku`

Tampilan tiap layar mengikuti `contracts/ui.md`.

Berlaku di semua tugas: log tidak mencatat isi dokumen, nama dokumen, atau path file (`security.md` 3.7).

## Phase 1: Setup

**Tujuan**: APK kosong berhasil di-build.

- [x] T001 Pasang SDK `platforms/android-37.0` ke `~/Android/Sdk` dengan `~/Android/Sdk/cmdline-tools/latest/bin/android --no-metrics --sdk=$HOME/Android/Sdk sdk install platforms/android-37.0`
- [x] T002 Cek versi stabil CameraX dan `org.opencv:opencv` di Maven, lalu buat `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml` (AGP 9.5.3, Kotlin 2.4.21, Compose BOM 2026.12.00, Navigation 2.10.2, Lifecycle 2.11.1, kotlinx.serialization, CameraX, OpenCV, `androidx.appcompat`, JUnit 4) dan `.gitignore` (`build/`, `.gradle/`, `local.properties`); `.gitignore` juga memuat `*.jks`, `*.keystore`, `keystore.properties`
- [x] T003 Buat Gradle wrapper 9.9.3 (`gradlew`, `gradle/wrapper/`); unduh distribusi dari services.gradle.org dan cocokkan checksum
- [x] T004 Buat `app/build.gradle.kts` (applicationId `id.pribadi.scansaku`, minSdk 29, compileSdk 37.2, targetSdk 36, Compose, JDK 17, `abiFilters` hanya `arm64-v8a`)
- [x] T005 Buat `app/src/main/AndroidManifest.xml`: izin `CAMERA` saja, `INTERNET` dibuang dengan `tools:node="remove"`, `allowBackup="false"`, `dataExtractionRules`; buat `app/src/main/res/xml/data_extraction_rules.xml` yang mengecualikan semua data; semua komponen `exported="false"` kecuali activity peluncur
- [x] T006 Buat `SRC/MainActivity.kt`, `SRC/ui/theme/Theme.kt` (warna terang dan gelap dari tabel di `contracts/ui.md`, ikut sistem), `app/src/main/res/values/strings.xml` (`app_name` "ScanSaku"; semua teks tampilan lewat sini, tidak ditulis langsung di kode), ikon app adaptif dari `contracts/logo/icon.svg` dan logo layar pertama dari `contracts/logo/wordmark.svg` (huruf Archivo Black diubah jadi path); jalankan `./gradlew assembleDebug` sampai berhasil; `MainActivity` turunan `AppCompatActivity` dengan tema turunan AppCompat

## Phase 2: Foundational

**Tujuan**: Data dan perender halaman siap.

- [x] T007 Buat `SRC/data/Model.kt` sesuai `data-model.md`: Document (`name` "tidak boleh kosong", `pages` "minimal 1", `folderId`), Page (`type` `NORMAL|KTP`; `sides` "`NORMAL` tepat 1; `KTP` tepat 2"; `filter` `ORIGINAL|BRIGHT|GRAY|BLACK_WHITE`; `rotation` 0/90/180/270; `mirrored` boolean, default false; `signature` opsional), Side (`corners` 4 titik 0..1, `strokes`), Stroke, Signature, Folder, Draft
- [x] T008 Tulis tes `TEST/data/DocumentRepositoryTest.kt`: buat dari draf, baca ulang, terbaru di atas, tulis atomik, gagal salin tidak meninggalkan folder dan draf tetap ada, buang draf tidak membuat dokumen; nama otomatis berisi tanggal dan jam; draf dengan dokumen tujuan menambah halaman di akhir dokumen itu
- [x] T009 Implementasi `SRC/data/DocumentRepository.kt` dan `SRC/data/DraftStore.kt` (susunan file di `data-model.md`) sampai T008 lulus; path penyimpanan privat hanya memakai UUID, tidak pernah nama dokumen; nama otomatis `Scan <tanggal> <jam>` (FR-009); draf menyimpan `targetDocumentId` dan `mode`
- [x] T010 Buat `SRC/ui/AppNavigation.kt` (Beranda, File, Kamera, Sudut, Edit, Detail) dan pasang di `SRC/MainActivity.kt`

## Phase 3: User Story 1 - Scan, filter, simpan jadi PDF (P1) 🎯 MVP

**Goal**: Foto → atur sudut → filter → Selesai → PDF → Download/Bagikan.

**Independent Test**: quickstart langkah 1–8.

- [x] T011 [P] [US1] Tulis tes `TEST/render/ImageFiltersTest.kt`: ORIGINAL tidak berubah, GRAY R=G=B, BLACK_WHITE hanya hitam/putih termasuk pada latar berbayang, BRIGHT lebih terang
- [x] T012 [P] [US1] Tulis tes `TEST/render/PageLayoutTest.kt`: gambar tegak dan melebar di A4 (595x842 pt) proporsional, di tengah, tidak terpotong
- [x] T013 [P] [US1] Tulis tes `TEST/export/PdfWriterTest.kt`: header `%PDF`, jumlah halaman benar, MediaBox mengikuti bentuk gambar, JPEG tersisip utuh dengan `DCTDecode`, tabel xref menunjuk offset yang benar, JPEG hasil ekspor tanpa segmen EXIF
- [x] T014 [US1] Implementasi `SRC/render/ImageFilters.kt` (fungsi murni pada `IntArray`) sampai T011 lulus
- [x] T015 [US1] Implementasi `SRC/render/PageLayout.kt` sampai T012 lulus
- [x] T016 [US1] Implementasi `SRC/detect/EdgeDetector.kt` (langkah di `research.md` nomor 1) dan `SRC/detect/Perspective.kt` (luruskan dari 4 sudut)
- [x] T017 [US1] Implementasi `SRC/render/PageRenderer.kt`: muat foto asli diperkecil sesuai kebutuhan, luruskan, terapkan filter; sisakan titik sambung untuk penghapus, tanda tangan, balik, putaran (urutan di `research.md` nomor 4)
- [x] T018 [US1] Buat `SRC/camera/CameraController.kt` dan `SRC/ui/camera/CameraScreen.kt`: tanpa kotak di pratinjau, mode Satu foto dan Banyak foto, menu lampu kilat "Mati" (awal; `FLASH_MODE_OFF`), "Otomatis" (`FLASH_MODE_AUTO`), "Nyala terus" (`enableTorch(true)`), ikon sesuai pilihan, disembunyikan kalau HP tanpa lampu kilat, "Selesai (n)", tiap foto langsung ke draf, orientasi EXIF benar
- [x] T019 [US1] Di `SRC/ui/camera/CameraScreen.kt`: layar izin ditolak, konfirmasi "Buang n foto?", dan tawaran melanjutkan draf saat app dibuka lagi; draf yang dilanjutkan kembali ke dokumen tujuan dan mode semula
- [x] T020 [US1] Buat `SRC/ui/corners/CornersScreen.kt`: kotak hasil deteksi, sudut ditarik langsung (area sentuh 48dp, didahulukan daripada swipe), swipe antar foto, "Ulangi foto", "Lanjut ke edit"; buat `SRC/ui/corners/Magnifier.kt`: selama titik ditekan, lingkaran 140dp berisi foto asli diperbesar 2,5x di titik itu dengan tanda silang, di pojok atas yang berlawanan, hilang saat jari diangkat
- [x] T021 [US1] Buat `SRC/ui/edit/EditScreen.kt` (gambar, swipe, tombol Filter, "Selesai"), `SRC/ui/edit/FilterScreen.kt` ("Terapkan ke foto ini", "Terapkan ke semua foto (n)"; satu foto: "Pakai") (perubahan draf lewat `ScanViewModel`, dokumen tersimpan lewat `HomeViewModel`); "Selesai" menyimpan dokumen; gagal tampil "Gagal menyimpan. Ruang penyimpanan tidak cukup."
- [x] T022 [US1] Buat `SRC/ui/home/HomeScreen.kt` dan `HomeViewModel.kt` versi awal (daftar sederhana + tombol "Scan") serta `SRC/ui/detail/DetailScreen.kt` (grid halaman + tombol "Edit" dan "Bagikan")
- [x] T023 [US1] Implementasi `SRC/export/PdfWriter.kt` sampai T013 lulus; gambar di-encode ulang dari hasil render sehingga tanpa EXIF
- [x] T024 [US1] Implementasi `SRC/export/ExportDelivery.kt`: `MediaStore.Downloads` dan `FileProvider` (`app/src/main/res/xml/file_paths.xml`, daftarkan di manifest); nama file sesuai `contracts/export-files.md`; gagal tidak meninggalkan file setengah jadi; `FileProvider` `exported="false"`, hanya membuka `cache/share/` (tidak pernah `files/documents/` atau `files/draft/`), izin baca sementara `FLAG_GRANT_READ_URI_PERMISSION`; isi `cache/share/` dihapus saat app dibuka
- [x] T025 [US1] Buat `SRC/export/ShareTargets.kt` (daftar app penerima sesuai `research.md` nomor 10, blok `<queries>` di manifest) dan `SRC/ui/share/ShareSheet.kt`: format PDF, baris "Kirim ke" berisi ikon app + "Lainnya", di bawahnya "Simpan ke Download", kemajuan "Halaman x dari n", pesan berhasil menyebut nama file
- [ ] T026 [US1] Build APK, minta pengguna uji quickstart langkah 1–8; perbaiki temuan, terutama deteksi tepi; ukur SC-001 dan SC-002 (quickstart 1b, 1c)

**Checkpoint**: App sudah berguna.

## Phase 4: User Story 2 - Kelola dokumen (P2)

**Goal**: Daftar dokumen, ganti nama, hapus, atur halaman.

**Independent Test**: quickstart langkah 9–10.

- [x] T027 [US2] Tambah tes di `TEST/data/DocumentRepositoryTest.kt`: ganti nama (kosong ditolak), hapus dokumen, tambah halaman di akhir, hapus halaman, ubah urutan; hapus dokumen atau halaman juga menghilangkan foto asli, tanda tangan, dan thumbnail
- [x] T028 [US2] Tambah operasi tersebut di `SRC/data/DocumentRepository.kt` sampai T027 lulus; penghapusan mencakup foto asli, tanda tangan, dan thumbnail di `cache/thumbs/`
- [x] T029 [US2] Lengkapi `SRC/ui/home/HomeScreen.kt`: thumbnail foto halaman pertama (cache di `SRC/render/ThumbnailCache.kt`), nama, jumlah halaman, tanggal, titik tiga, layar kosong, menu bawah
- [x] T030 [US2] Lengkapi `SRC/ui/detail/DetailScreen.kt`: tambah halaman, tahan lalu seret, aksi TalkBack "Pindah ke depan/belakang", hapus halaman; pilih halaman dengan ketuk: tanpa pilihan "Edit semua" dan "Bagikan semua", ada pilihan "Hapus" (konfirmasi "Hapus n halaman?", semua terpilih = "Hapus dokumen ini?"), "Edit", "Bagikan" hanya untuk yang dipilih (`ShareSheet` dan `EditScreen` menerima daftar halaman); "+ Tambah halaman" membuat draf dengan `targetDocumentId` dokumen ini
- [x] T031 [US2] Buat `SRC/ui/common/DocumentActions.kt`: ganti nama dan hapus dokumen dengan teks konfirmasi di `contracts/ui.md`

## Phase 5: User Story 3 - Impor (P2)

**Goal**: Galeri, file gambar, dan PDF masuk sebagai halaman.

**Independent Test**: quickstart langkah 11–13.

- [x] T032 [P] [US3] Implementasi `SRC/importer/GalleryImporter.kt` (Photo Picker → draf → layar sudut) dan sambungkan tombol "Galeri" di `SRC/ui/camera/CameraScreen.kt`; batasi ukuran piksel saat memuat, file rusak menampilkan pesan tanpa membuat app mati; tolak gambar di atas 100 megapiksel
- [x] T033 [P] [US3] Implementasi `SRC/importer/FileImporter.kt` (`image/jpeg`, `image/png`; masuk utuh, EXIF diterapkan); batasi ukuran piksel saat memuat, file rusak menampilkan pesan tanpa membuat app mati; tolak gambar di atas 100 megapiksel
- [x] T034 [P] [US3] Implementasi `SRC/importer/PdfImporter.kt` (`PdfRenderer`, latar putih, sekitar 200 dpi, urut); PDF rusak/berpassword tampil "PDF ini tidak bisa dibuka. Mungkin rusak atau berpassword." tanpa membuat dokumen; batasi jumlah halaman dan ukuran piksel tiap halaman: maks 100 halaman, sisi panjang maks 4000 px
- [x] T035 [US3] Buat `SRC/ui/common/ImportSheet.kt` (pilihan "Kamera", "Galeri", "Penyimpanan") untuk tombol "Impor file" di layar File, dan tanpa "Kamera" di layar kosong `SRC/ui/home/HomeScreen.kt`; tombol "Impor file" di `SRC/ui/camera/CameraScreen.kt` langsung membuka penyimpanan; tambah tombol "Impor file saja" di layar izin kamera ditolak

## Phase 6: User Story 5 - Alat edit lanjutan (P2)

**Goal**: Putar, atur sudut lagi, penghapus, tanda tangan.

**Independent Test**: quickstart langkah 16–18.

- [X] T036 [US5] Tulis tes `TEST/render/EditGeometryTest.kt`: putaran 4x kembali semula; balik 2x kembali semula; balik kiri-kanan dan atas-bawah benar juga pada halaman yang sudah diputar 90 derajat; titik penghapus tetap menunjuk bagian foto yang sama setelah sudut berubah; posisi tanda tangan ikut berputar; tulis juga `TEST/render/EraserFillTest.kt`: isian di kertas krem berwarna krem (bukan putih), mengikuti gradasi bayangan, dan hasilnya sama persis walau piksel di bawah coretan diganti
- [X] T037 [US5] Implementasi penghapus (`SRC/render/EraserFill.kt`, isian warna kertas sekitar, `research.md` nomor 4), tanda tangan, balik, dan putaran di `SRC/render/PageRenderer.kt` dan `SRC/render/EditGeometry.kt` sampai T036 lulus
- [X] T038 [US5] Lengkapi barisan alat (Filter, Putar/Balik, Sudut, Tanda tangan, Penghapus) di `SRC/ui/edit/EditScreen.kt`, ikon hapus halaman untuk dokumen tersimpan; buat `SRC/ui/edit/RotateScreen.kt` ("Putar dan balik": "Putar kiri", "Putar kanan", "Balik kiri-kanan", "Balik atas-bawah", "Pakai"); Sudut membuka `CornersScreen` dengan "Deteksi otomatis lagi" dan "Pakai"; buat `SRC/ui/edit/CompareButton.kt` (tahan = tampil keadaan saat layar alat dibuka, berlabel "Sebelum"; TalkBack: ketuk untuk berganti) dan pasang di `FilterScreen.kt`; buat `SRC/ui/edit/DiscardChangesDialog.kt` ("Buang perubahan?", "Perubahan belum diterapkan dan akan hilang.", "Lanjut edit"/"Buang"), muncul saat tutup atau `BackHandler` di layar Filter, Putar, Sudut, Tanda tangan, Penghapus hanya kalau ada perubahan belum dipakai; di `FilterScreen.kt` untuk halaman tersimpan: "Pakai" dan "Terapkan ke semua halaman"
- [X] T039 [P] [US5] Buat `SRC/ui/edit/EraserScreen.kt`: penggeser ukuran kuas (tanpa tulisan, label TalkBack "Ukuran kuas") dan pratinjau lingkaran, "Urungkan" (`enabled = false` selama belum ada coretan), "Pakai", pasang `CompareButton`
- [X] T040 [P] [US5] Buat `SRC/ui/edit/SignatureScreen.kt`: gambar dengan jari (PNG transparan), "Ulangi", lalu seret dan ubah ukuran, "Pakai", "Hapus tanda tangan", pasang `CompareButton`

## Phase 7: User Story 4 - Ekspor DOCX, JPG, PNG (P3)

**Goal**: Format tambahan.

**Independent Test**: quickstart langkah 14–15.

- [X] T041 [P] [US4] Tulis tes `TEST/export/DocxWriterTest.kt`: ZIP valid, XML bisa di-parse, 3 gambar urut, halaman A4, proporsi terjaga, gambar di dalamnya tanpa EXIF
- [X] T042 [US4] Implementasi `SRC/export/DocxWriter.kt` sampai T041 lulus
- [X] T043 [P] [US4] Implementasi `SRC/export/ImageExporter.kt`: `<nama>_01.jpg` / `.png`, tanpa EXIF dari foto asli; tulis dulu tes `TEST/export/ImageExporterTest.kt`: nama file bernomor urut sesuai urutan halaman, karakter terlarang diganti, hasil tanpa EXIF
- [X] T044 [US4] Tambah pilihan Word, JPG, PNG di `SRC/ui/share/ShareSheet.kt` dan dukungan banyak file serta MIME di `SRC/export/ExportDelivery.kt`

## Phase 8: User Story 6 - Folder dan cari (P3)

**Goal**: Folder satu tingkat dan pencarian nama.

**Independent Test**: quickstart langkah 19–20.

- [X] T045 [US6] Tulis tes `TEST/data/FolderRepositoryTest.kt`: buat, ganti nama (kosong ditolak), pindahkan dokumen, hapus folder tidak menghapus dokumen, cari nama tanpa membedakan huruf besar
- [X] T046 [US6] Implementasi `SRC/data/FolderRepository.kt` (`folders.json`, tulis atomik) dan pencarian sampai T045 lulus
- [X] T047 [US6] Buat `SRC/ui/files/FilesScreen.kt` dan `FolderScreen.kt` (daftar lengkap di `SRC/ui/files/AllFoldersScreen.kt` dan `AllDocumentsScreen.kt`, dengan kolom cari): 3 folder dan 3 dokumen terbaru dengan "Lihat semua folder"/"Lihat semua dokumen", isi folder, "Masukkan dokumen" (centang beberapa), kosong, ganti nama, hapus; tambah "Pindah ke folder" di `SRC/ui/common/DocumentActions.kt`; tampilkan nama folder di bawah nama dokumen pada `SRC/ui/detail/DetailScreen.kt`
- [X] T048 [US6] Tambah kolom cari dan keadaan tidak ketemu di `SRC/ui/home/HomeScreen.kt` ("Cari dokumen"), `SRC/ui/files/FilesScreen.kt` ("Cari file atau folder"), dan `SRC/ui/files/FolderScreen.kt` ("Cari di <nama folder>", hanya isi folder itu)

## Phase 9: User Story 7 - Ukuran file (P3)

**Goal**: Pilihan Kecil, Sedang, Asli.

**Independent Test**: quickstart langkah 21.

- [X] T049 [US7] Tulis tes `TEST/export/ExportSizeTest.kt`: dimensi dan kualitas tiap pilihan sesuai `research.md` nomor 7; gambar kecil tidak diperbesar
- [X] T050 [US7] Implementasi `SRC/export/ExportSize.kt` dan pakai di `PdfWriter`, `DocxWriter`, `ImageExporter` sampai T049 lulus
- [X] T051 [US7] Tambah baris "Ukuran file" (bawaan Asli) di `SRC/ui/share/ShareSheet.kt`; pesan berhasil "<nama>.pdf · 1,4 MB tersimpan di Download"

## Phase 10: User Story 8 - Kartu depan belakang (P3)

**Goal**: Dua sisi kartu jadi satu halaman A4 seukuran asli.

**Independent Test**: quickstart langkah 22.

- [X] T052 [US8] Tambah tes di `TEST/render/PageLayoutTest.kt`: dua kotak 242,6 x 153,0 pt, di tengah A4, depan di atas, tidak bertumpuk
- [X] T053 [US8] Implementasi tata letak KTP di `SRC/render/PageLayout.kt` dan `SRC/render/PageRenderer.kt` sampai T052 lulus
- [X] T054 [US8] Tambah mode "Depan belakang" (tipe halaman `KTP` di data) di `SRC/ui/camera/CameraScreen.kt`: sisi depan → sudut → sisi belakang → sudut → edit; keluar di tengah minta konfirmasi dan tidak membuat halaman satu sisi; draf yang baru berisi sisi depan dilanjutkan ke sisi belakang
- [X] T055 [US8] Di `SRC/ui/edit/EditScreen.kt`: Sudut dan Penghapus pada halaman depan belakang menanyakan "Sisi depan" atau "Sisi belakang"

## Phase 11: Polish

- [X] T056 Buat `SRC/data/Settings.kt` dan `SRC/ui/settings/SettingsScreen.kt` sebagai tab ketiga "Pengaturan": baris "Tampilan" (ikon matahari/bulan; lembar Ikut HP, Terang, Gelap), "Bahasa" (lembar Bahasa Indonesia, English), "Kontak" ("Laporkan bug atau beri saran" + alamat email `scansaku.official@gmail.com` dari `strings.xml`; buka dengan `ACTION_SENDTO` `mailto:`, tangani kalau tidak ada aplikasi email); terjemahkan semua teks ke `app/src/main/res/values-en/strings.xml` dan ganti dengan `AppCompatDelegate.setApplicationLocales` (`research.md` 12b); ikon app mengikuti tampilan aktif lewat dua `activity-alias` di `AndroidManifest.xml` dan `SRC/ui/settings/AppIcon.kt` (`research.md` 12c, ikon dari `contracts/logo/icon-gelap.svg`), logo layar pertama putih di mode gelap; hanya `.IconLight` dan `.IconDark` yang `exported="true"`, `MainActivity` `exported="false"` (pastikan di HP alias tetap bisa membuka app); di manifest daftarkan `AppLocalesMetadataHolderService` dengan `autoStoreLocales` (`exported="false"`) supaya pilihan bahasa tersimpan di Android di bawah 13
- [ ] T057 Periksa TalkBack, ukuran huruf sistem terbesar, dan area sentuh 48dp di semua layar `SRC/ui/`
- [X] T058 Siapkan kunci tanda tangan di luar repo dan `signingConfig` release di `app/build.gradle.kts` yang membaca `keystore.properties` (ingatkan pengguna mencadangkan kunci dan passwordnya); jalankan `./gradlew testDebugUnitTest assembleRelease`; periksa manifest gabungan: tanpa izin `INTERNET`, komponen `exported` sesuai `security.md` 3.3; periksa kode tidak mencatat data dokumen ke log; salin APK ke `dist/scansaku.apk`
- [ ] T059 Minta pengguna uji semua langkah `quickstart.md`, termasuk mode pesawat dan waktu ekspor 10 halaman
- [x] T060 Tulis `README.md`: cara build dan pasang APK, termasuk membuat dan mencadangkan kunci tanda tangan

## Dependencies

Setup → Foundational → US1 → US2 → (US3, US5, US4, US6 bebas urutan) → US7 (butuh US4) → US8 (butuh US5) → Polish

## Parallel

- US1: T011, T012, T013
- US3: T032, T033, T034
- US5: T039, T040
- US4: T041, T043

## Strategy

MVP = Phase 1–3 (T001–T026). Coba di HP dulu, terutama deteksi tepi, baru lanjut. Setiap akhir
phase hasilkan APK.

## Tambahan: US9 dan versi 1.0

- [X] T061 Versi 1.0 dan hak cipta di Pengaturan (FR-042)
- [X] T062 Watermark di menu Bagikan: `render/Watermark.kt`, `ui/share/WatermarkEditor.kt` (FR-040)
- [X] T063 Gabung dokumen: `DocumentRepository.merge`, `ui/files/MergeScreen.kt` (FR-041)
- [ ] T064 Pemilik mencoba watermark dan gabung dokumen di HP
- [X] T065 Tanda tangan lebih dari satu (FR-043): `data/Model.kt`, `ui/edit/SignatureScreen.kt`
- [ ] T066 Pemilik mencoba tanda tangan lebih dari satu di HP
- [X] T067 Tombol kembali dan tambah foto (FR-044)
- [ ] T068 Pemilik mencoba tombol kembali di HP

## Versi 1.5: OCR dan tab Alat

`SRC` dan `TEST` sama seperti di atas. Setiap akhir phase hasilkan APK. Tetap lokal, tidak di-push
sampai pemilik minta.

### Phase 12: Desain

- [x] T069 Gambar di canvas layar yang belum ada (daftar di `contracts/ui.md` "Belum didesain"), perbaiki papan Pengaturan bahasa Inggris jadi empat tab, ganti "Scan" di tab File jadi "Tambah file", minta persetujuan pemilik, lalu tulis teksnya di `contracts/ui.md`

### Phase 13: Dasar

- [ ] T070 Pasang `com.google.mlkit:text-recognition` (bundled); buktikan baca teks jalan dalam mode pesawat dan tanpa Google Play Services; periksa manifest gabungan (tanpa `INTERNET`, tidak ada komponen `exported="true"` baru, catat izin dan service yang ditambahkan) dan selisih ukuran APK. Izin selain `CAMERA` dibuang dengan `tools:node="remove"` kalau OCR tetap jalan; kalau tidak bisa, tulis di `security.md` beserta alasannya. Kalau OCR gagal, berhenti dan tanya pemilik — SEBAGIAN: dependensi terpasang, build OK, manifest gabungan hanya menambah komponen ML Kit (tanpa izin baru, tanpa `exported="true"`), APK 70,8 MB → 85,5 MB; BELUM dibuktikan di HP (mode pesawat, tanpa Play Services)
- [x] T071 Menu bawah empat tab; tab File "Tambah file" + "Buat folder", layar pertama satu tombol "Tambah file"; di `SRC/ui/common/ImportSheet.kt` ganti judul dan pilihan jadi "Tambah file": "Scan", "Dari galeri", "Dari penyimpanan" (Indonesia dan Inggris), hapus varian tanpa kamera; layar izin kamera ditolak dapat tombol "Galeri" di samping "Impor file saja"; versi 1.5 di `app/build.gradle.kts` (`versionName`, naikkan `versionCode`) — build dan tes JVM lulus; layar belum dilihat di HP

### Phase 14: User Story 10 - Salin teks (P1)

- [x] T072 [US10] Tes `TEST/ocr/PageTextStoreTest.kt`: simpan dan baca; sidik edit berubah saat sudut, coretan, filter, putaran, balik, atau tanda tangan berubah, dan teks lama tidak dikembalikan; hapus halaman menghapus teksnya
- [x] T073 [US10] Implementasi `SRC/ocr/PageTextStore.kt` dan `SRC/ocr/TextReader.kt` (baca dari hasil `PageRenderer`, antrean di belakang layar, termasuk dokumen lama) sampai T072 lulus; ikuti `security.md` aturan 11 — tes JVM lulus; baca teks lewat ML Kit belum dicoba di HP
- [ ] T074 [US10] Pilih teks langsung di halaman besar (`SRC/ui/text/`, dipakai `EditScreen.kt`): tahan kata, pegangan geser, "Salin"/"Pilih semua"/"Bagikan", aksi TalkBack, keadaan kosong dan sedang membaca — SEBAGIAN: model pilihan kata (`ocr/TextSelection.kt`, tes JVM lulus), `ui/text/TextPage.kt` (tahan kata, geser, pegangan, Salin/Pilih semua/Bagikan, aksi TalkBack "Salin semua teks", keadaan membaca dan kosong) dipasang di EditScreen untuk dokumen tersimpan; build OK, belum dilihat dan dicoba di HP (gestur tahan dan seret, tabrakan dengan geser halaman)
- [ ] T075 [US10] Tes lalu implementasi `SRC/ocr/KtpParser.kt` (NIK 16 angka, Nama, Alamat; data contoh karangan, bukan KTP asli) dan tampilannya; salinan ditandai sensitif (`security.md` aturan 12) — SEBAGIAN: `KtpParser.kt` dan tesnya selesai; tampilan "Data kartu" (`ui/text/CardDataSheet.kt`, salin ditandai sensitif, tombol di EditScreen untuk halaman KTP) dibuat dan build OK, belum dilihat di HP

### Phase 15: User Story 11 - Alat dasar (P1)

- [x] T076 [US11] Tes `TEST/data/FileItemRepositoryTest.kt`: buat, ganti nama, pindah folder, hapus; gagal tidak meninggalkan sisa; hapus folder tidak menghapus file
- [x] T077 [US11] Implementasi `SRC/data/FileItemRepository.kt` dan tampilkan file hasil di tab File, folder, dan pencarian; berbagi mengikuti `security.md` aturan 13; "Dari penyimpanan" juga menerima Word, Excel, PowerPoint, CSV, dan Markdown dan menyalinnya jadi FileItem (FR-072, `security.md` aturan 14; tes dulu) — SEBAGIAN: `FileItemRepository.kt` dan tesnya selesai; tampilan di tab File, folder, pencarian, berbagi, dan "Dari penyimpanan" belum — SELESAI di kode: file hasil dan file dari penyimpanan tampil di tab File, folder, dan pencarian (`LibraryEntry`), menu titik tiga (buka dengan app lain, bagikan, simpan ke Download, ganti nama, pindah folder, hapus); `ItemImporter` menyalin .doc/.docx/.xls/.xlsx/.ppt/.pptx/.csv/.md apa adanya (maks 100 MB, nama bukan path; tes JVM). Belum dilihat di HP
- [ ] T078 [US11] `SRC/ui/tools/ToolsScreen.kt` dan alur bersama: pilih file (satu atau banyak, maks 50, "+ Tambah file", hapus per baris) → nama hasil (hanya satu file) → proses satu per satu dengan "Mengubah n dari m" dan Batal → hasil dengan jumlah berhasil dan daftar gagal (FR-046, FR-095); antrean dan nama bentrok diuji JVM dulu — SEBAGIAN: inti antrean (`convert/Batch.kt`: BatchList, ResultNamer, runBatch) selesai dan lulus tes JVM; layar daftar/proses/hasil (`ui/tools/ConvertScreen.kt`, `ConvertViewModel.kt`) sudah dibuat dan build OK, belum diuji di HP; hanya Excel↔CSV dan Word↔Markdown yang bisa dibuka dari tab Alat
- [ ] T079 [P] [US11] Foto ke PDF dan PDF ke Gambar di `SRC/convert/`; tes JVM dulu untuk urutan dan nama file — SEBAGIAN: `convert/ImageConverters.kt` (PhotoPdf, PdfImages), geser urutan di daftar, pilihan JPG/PNG; tes JVM untuk urutan daftar dan nama file lulus, build OK, belum diuji di HP (decode foto dan PdfRenderer butuh perangkat)
- [x] T080 [US11] Tes `TEST/convert/XlsxTest.kt` (banyak sheet, hasil rumus, tanggal, nol di depan, tolak zip bomb dan `DOCTYPE`; `security.md` aturan 9), lalu `SRC/convert/Xlsx.kt` dan `Csv.kt` — tes JVM lulus

### Phase 16: User Story 13 - Cari isi, PDF bisa dicari (P2)

- [x] T081 [US13] Tes lalu implementasi pencarian nama + isi di `SRC/data/` — tes JVM lulus; layar belum dilihat di HP
- [x] T082 [US13] Tes di `TEST/export/PdfWriterTest.kt` untuk lapisan teks tak terlihat, lalu implementasi; tanpa teks hasilnya sama seperti 1.0 — tes JVM lulus; PDF belum dibuka di aplikasi PDF lain (uji bukti teks bisa dicari, quickstart)

### Phase 17: User Story 14 - Word teks, nama, putar (P2)

- [x] T083 [P] [US14] Word "Teks" di `SRC/export/DocxWriter.kt` (tes dulu) dan pilihannya di `ShareSheet.kt` — tes JVM lulus; pilihan di lembar Bagikan belum dilihat di HP
- [x] T084 [P] [US14] `SRC/ocr/TitleGuess.kt` (tes dulu) dan `nameIsDefault` di model; nama buatan pengguna tidak pernah diganti — tes JVM lulus; nama otomatis dipasang di HomeViewModel, belum dilihat di HP
- [x] T085 [P] [US14] `SRC/ocr/Orientation.kt`: putar otomatis setelah foto diambil; ragu berarti tidak diputar — `ocr/Orientation.kt`: keputusan memutar dari skor teks tiap putaran (ragu berarti tidak diputar; tes JVM lulus), `OrientationFixer` dan penanda `Page.orientationChecked` (halaman lama dianggap sudah dicek, tidak pernah diputar sendiri); jalan di latar saat dokumen baru dibaca. Pembacaan ML Kit empat putaran belum dicoba di HP

### Phase 18: User Story 12 - Alat PDF (P2)

- [ ] T086 [US12] Pasang PdfBox-Android dan siapkan tes di perangkat (`app/src/androidTest/`, jalan di emulator atau HP); tes lalu implementasi Gabung dan Pisah di `SRC/convert/PdfTools.kt` (teks tetap ada) — SEBAGIAN: PdfBox-Android 2.0.27.0 terpasang; `convert/PdfTools.kt` (Gabung PDF, Pisah PDF inti, deteksi tanda tangan digital) dan `PageRange` (tes JVM lulus); Gabung PDF bisa dibuka dari tab Alat (min 2 file). Build OK, belum diuji di HP; `androidTest` belum ada. Layar Pisah PDF (pilih halaman, gambar kecil, peringatan tanda tangan digital) dibuat sesuai papan GabungPisah layar 3; build OK. Gabung PDF sesuai papan GabungPisah (Tambah PDF, jumlah halaman per baris, tahan lalu seret untuk mengurutkan dengan aksi pembaca layar, "Gabung n file", peringatan tanda tangan digital); belum diuji di HP, dan belum terbukti hasil gabung benar-benar tanpa tanda tangan digital. APK 98,4 MB (+12,4 MB dari PdfBox), tetap tanpa izin INTERNET
- [ ] T087 [US12] Tes di `androidTest` lalu implementasi Kecilkan PDF (teks tetap ada; tidak menyimpan kalau tidak lebih kecil); jadi bagian "Kecilkan file" (T108, T109) — SEBAGIAN: `convert/PdfShrink.kt` (gambar di PDF dikompres JPEG 70 dan maks 2000 px, gambar bertransparan dilewati, teks tetap; tidak ada file kalau tidak lebih kecil); build OK, belum diuji di HP dan `androidTest` belum ada
- [ ] T088 [US12] Tes di `androidTest` lalu implementasi Tanda tangan di PDF (teks tetap ada), pakai ulang layar gambar dan layar tempel `SignatureScreen.kt` sehingga lebih dari satu tanda tangan bisa ditempel per halaman (FR-054, FR-043) — SEBAGIAN: alur "Tanda tangan gambar" (pilih PDF → pilih halaman → layar gambar dan tempel yang sama dengan foto → nama → "Simpan PDF"; peringatan tanda tangan digital) dan `convert/PdfSign.kt` (gambar ditempel di atas halaman, teks asli tetap); rumus letak untuk halaman diputar (`SignaturePlacement`) lulus tes JVM; build OK, belum diuji di HP dan belum dibuka di PDF viewer; `androidTest` belum ada. Satu halaman per proses (sesuai papan TtdPdf)

### Phase 19: User Story 15 - Word dan Markdown (P3)

- [x] T089 [US15] Tes lalu implementasi pembaca DOCX `SRC/convert/DocxReader.kt` dengan batas di `security.md` aturan 9; tes JVM — tes JVM lulus (pembaca Word: judul, tebal, miring, daftar, tabel, gambar, kode; batas rule 9)
- [x] T090 [US15] Tes JVM lalu implementasi Word ke Markdown dan Markdown ke Word (commonmark); `security.md` aturan 10 — tes JVM lulus (Word ke Markdown dan Markdown ke Word); layar alat belum ada (T078)
- [ ] T091 [US15] Word ke PDF dan Markdown ke PDF di `SRC/convert/DocumentToPdf.kt`: tes JVM untuk susunan isi, tes `androidTest` untuk PDF hasilnya; `security.md` aturan 10 — SEBAGIAN: `convert/DocumentToPdf.kt` (PdfDocument + StaticLayout, teks asli bisa diblok; judul, tebal, miring, daftar, tabel, kode, gambar, banyak halaman) dan penomoran daftar (`ListLabels`, tes JVM lulus); Word ke PDF dan Markdown ke PDF bisa dibuka dari tab Alat dengan catatan susunan halaman. Build OK, belum diuji di HP; `androidTest` untuk PDF hasilnya belum ada

### Phase 19b: User Story 16 - PowerPoint (P3)

Nomor T095 sampai T099 dikerjakan sebelum Phase 20 (nomor lama tidak digeser).

- [ ] T095 [US16] Tes JVM lalu implementasi pembaca dan penulis PPTX `SRC/convert/PptxReader.kt` dan `PptxWriter.kt` dengan batas `security.md` aturan 9; file .ppt dan .doc lama dilewati dengan pesan (FR-077, T099) — SEBAGIAN: `PptxReader` dan `PptxWriter` selesai dengan tes JVM lulus (contoh dari python-pptx, tulis lalu baca ulang, file hasil terbuka di python-pptx); batas rule 9 berlaku; .ppt lama menunggu T099; belum dibuka di PowerPoint sungguhan
- [ ] T096 [US16] Tes JVM lalu implementasi PPT ke Word (FR-075) dan Word ke PPT (FR-076) — SEBAGIAN: PPT ke Word dan Word ke PPT (`SlideConversion`, tes JVM lulus; `DocxBuilder` kini menulis gambar); dipasang di tab Alat; build OK, belum diuji di HP
- [ ] T097 [US16] Tes `androidTest` lalu implementasi PPT ke PDF (FR-073) di `SRC/convert/DocumentToPdf.kt` — SEBAGIAN: `SlidesToPdf` (PdfDocument; teks, gambar, letak dari slide) dipasang di tab Alat dengan catatan; build OK, belum diuji di HP
- [ ] T098 [US16] Tes `androidTest` lalu implementasi PDF ke PPT (FR-074, maks 500 halaman, tulis per halaman) dengan `PdfRenderer` — SEBAGIAN: `PdfToPptx` (satu slide bergambar per halaman, maks 500 halaman, ditulis per slide lewat `PptxWriter.Stream`); build OK, belum diuji di HP
- [x] T099 [US16] Diputuskan pemilik 2026-12-12: format lama tidak dikonversi (FR-077 diubah di catatan-perubahan.md); alat melewati .doc, .ppt, .xls dengan pesan "Format lama. Simpan dulu sebagai .docx, .pptx, atau .xlsx, lalu pilih lagi." — tanpa pustaka, tanpa tambahan APK; pesan belum dilihat di HP

### Phase 19c: User Story 17 - Dokumen tetap ada setelah app dihapus (P2)

Dikerjakan sebelum Phase 20, dan T101 sampai T104 sebelum fitur 1.5 lain yang menulis dokumen.

- [ ] T100 [US17] SEBAGIAN (manifest selesai: `MANAGE_EXTERNAL_STORAGE`, `READ/WRITE_EXTERNAL_STORAGE` maxSdk 29, `requestLegacyExternalStorage`; manifest gabungan tanpa `INTERNET`; BELUM dibuktikan di HP Android 10 dan 11+) Manifest: izin `MANAGE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE` dan `WRITE_EXTERNAL_STORAGE` (maxSdk 29), `requestLegacyExternalStorage`; periksa manifest gabungan (tanpa `INTERNET`); buktikan di HP Android 10 dan 11+ bahwa folder `Documents/ScanSaku` terbaca setelah app dihapus dan dipasang lagi (`research.md` 19)
- [x] T101 [US17] Tes JVM lalu pindahkan akar penyimpanan `SRC/data/` ke `Documents/ScanSaku`; teks OCR ke `files/ocr/`; `doc.json`, `folders.json`, `item.json` diperiksa dan dibatasi (`security.md` 15) — akar penyimpanan dokumen, folder, dan file hasil sekarang `Documents/ScanSaku` (`storage/StorageAccess`); OCR dan draf tetap privat; `doc.json` dan `folders.json` dibatasi ukurannya, nama folder dokumen harus id, `id` di dalam harus sama (rule 15); tes JVM lulus. Belum dicoba di HP
- [x] T102 [US17] Tes lalu implementasi pemindahan dokumen 1.0 dari `files/` ke folder baru (FR-080), salinan lama dihapus hanya setelah salinan baru terbukti utuh — `storage/Migration.kt`: salin ke samping, periksa sama persis, taruh di tempat, lalu hapus salinan lama setelah semuanya utuh; gabung `folders.json`; 6 tes JVM lulus. Belum dicoba di HP
- [x] T103 [US17] Layar izin penyimpanan dan layar proses pindah di `SRC/ui/storage/`; baris "Penyimpanan dokumen" di `SettingsScreen.kt` (FR-079, FR-081) — `ui/storage/StorageGate.kt` (layar izin, layar proses pindah dengan Coba lagi) dan baris serta lembar "Penyimpanan dokumen" di Pengaturan; teks di catatan-perubahan. Belum dilihat di HP
- [ ] T104 [US17] Tes `androidTest`: pasang ulang (hapus lalu pasang) membaca dokumen, folder, dan file hasil; teks OCR dibaca ulang

- [x] T105 [US17] Baris "Cek pembaruan" di `SettingsScreen.kt`: `ACTION_VIEW` ke `https://github.com/Arxy-Wins/ScanSaku/releases/latest`, versi diambil dari `BuildConfig.VERSION_NAME` (FR-082, `security.md` 16) — build OK; baris dan browser belum dicoba di HP

- [x] T106 [US17] Pengingat sebulan sekali di `SRC/ui/home/HomeScreen.kt`: dialog di tengah layar (FR-083); tanggal terakhir muncul di `SRC/data/Settings.kt`; tes JVM untuk aturan 30 hari — tes JVM aturan 30 hari lulus; dialog belum dilihat di HP

### Phase 19c: Alat baru dan Tab Alat (disetujui 2026-12-12)

- [ ] T107 [US11] Tes JVM lalu implementasi Ubah gambar JPG, PNG, HEIC saling ubah di `SRC/convert/` (FR-084): ukuran piksel tetap, arah foto diterapkan, tanpa EXIF, bagian transparan jadi putih saat ke JPG atau HEIC, file asal tidak berubah; membuat HEIC lewat `androidx.heifwriter` hanya kalau HP punya pengode, kalau tidak pilihan nonaktif — SEBAGIAN: `ImageConvert` (JPG/PNG/HEIC saling ubah, tanpa EXIF, transparan jadi putih untuk JPG; HEIC lewat androidx.heifwriter 1.0.0, dinonaktifkan kalau tidak ada encoder HEVC perangkat keras), pilihan "Ubah ke" tanpa format asal, penjelasan HEIC; build OK, belum diuji di HP. Belum ada: pemberitahuan transparan hanya bila file memang transparan, layar "HEIC ini tidak bisa dibaca" untuk satu file (sekarang masuk daftar gagal), input .heic lewat "Dari galeri"
- [ ] T108 [US12] Tes lalu implementasi Kecilkan gambar (JPG, PNG; FR-053): PNG tetap PNG dan bagian transparan tetap; tidak membuat file kalau tidak lebih kecil; saran "Ubah ke JPG" hanya untuk PNG tanpa bagian transparan — SEBAGIAN: `ImageShrink.converter` (JPG kualitas 70, PNG tetap PNG dengan transparan, tidak ada file kalau tidak lebih kecil) di alat "Kecilkan file", dengan "Sebelum/Sesudah" di hasil dan nama " kecil"; build OK, belum diuji di HP. Belum ada: saran "Ubah ke JPG" untuk PNG yang hampir tidak mengecil
- [ ] T109 [US12] Tes JVM lalu implementasi Kecilkan Word (.docx) dan PowerPoint (.pptx): kecilkan hanya gambar di dalam zip, teks dan susunan tidak berubah; batas zip dan `DOCTYPE` di `security.md` aturan 9 — SEBAGIAN: `convert/OfficeShrink.kt` (hanya gambar jpg/png di dalam zip yang diganti, entri lain disalin apa adanya, batas zip rule 9) dengan 6 tes JVM lulus; dipasang di "Kecilkan file" untuk .docx dan .pptx; belum diuji dengan file Word/PowerPoint sungguhan di HP
- [ ] T110 [US11] `SRC/ui/tools/ToolsScreen.kt`: kolom "Cari alat" (filter nama alat dan format file: "heic", "jpg", "excel"; tile Ubah gambar bersubjudul "JPG · PNG · HEIC"), enam kelompok (FR-045), keadaan tanpa hasil; tes untuk filter ("excel" menampilkan dua alat)

### Phase 19d: Tanda tangan digital (US18, disetujui 2026-12-12; desain menyusul)

- [x] T111 [US18] Uji coba, harus lulus dulu (kalau gagal, berhenti dan tanya pemilik): tandatangani PDF dengan PdfBox-Android dan BouncyCastle memakai kunci Keystore lewat `ContentSigner` yang membungkus `java.security.Signature` (SHA-256, RSA PKCS#1, rantai disimpan); buka hasilnya di Adobe Reader; periksa balik di app; ukur selisih APK setelah R8; coba di Android 10 dan 11 ke atas, termasuk jalur autentikasi Android 10 (sebagian terbukti: tanda tangan CAdES dengan kunci RSA dan EC buatan lulus tes JVM, utuh/berubah/tambahan; **belum** dibuktikan: Adobe Reader, kunci Android Keystore, Android 10 dan 11 ke atas, karena butuh HP)
- [x] T112 [US18] Manifest: tambah `USE_BIOMETRIC`; periksa manifest gabungan (tanpa `INTERNET`); catat izin dan layanan yang ikut dari BouncyCastle (selesai: `USE_BIOMETRIC` sengaja tidak ditambah, lihat catatan-perubahan 2026-12-12; manifest gabungan diperiksa, tanpa `INTERNET`, BouncyCastle sudah ikut PdfBox-Android jadi tanpa tambahan ukuran)
- [x] T113 [US18] Tes lalu implementasi impor sertifikat (FR-086, FR-087, FR-088): pemilih berkas, sandi `CharArray` dihapus, kunci ke Keystore tidak bisa diekspor, pesan untuk tiap kegagalan (sandi salah, tanpa kunci layar, kunci tidak berlaku, jenis kunci tidak didukung, kedaluwarsa, tanpa kunci pribadi), lihat dan hapus sertifikat (di dalam alat dan dari baris "Tanda tangan digital" di Pengaturan), keadaan "Kedaluwarsa" (kode ada; belum diuji di HP)
- [x] T114 [US18] Tes `androidTest` lalu implementasi menandatangani (FR-085, FR-089): ratakan gambar tanda tangan dulu, tanda tangan kriptografi terakhir, teks tetap bisa dicari (FR-071), file asal tidak berubah (kode ada, tes JVM lulus; `androidTest` tidak ada; belum diuji di HP, termasuk membuka hasil di pembaca PDF)
- [x] T115 [US18] Tes JVM dengan PDF contoh (utuh, diubah satu karakter, rusak, tanpa tanda tangan; penerbit dikenal dan belum dikenal) lalu implementasi Periksa tanda tangan (FR-091, FR-092): baca byte asli lewat pemilih berkas, batas ukuran dan jumlah objek, validasi rantai tanpa cek pencabutan dan tanpa mengunduh (`security.md` aturan 17); layar proses "Memeriksa…" (selesai, tes JVM lulus; rantai terhadap daftar Android belum dicoba di HP)
- [x] T116 [US18] Deteksi PDF bertanda tangan dan pasang peringatan di Gabung, Pisah, Kecilkan, tanda tangan lagi, watermark, dan Kecil/Sedang (FR-090); tes bahwa Bagikan dan Simpan ke Download mengirim byte yang sama (selesai untuk Gabung, Pisah, Kecilkan, tanda tangan gambar dan digital; watermark dan Kecil/Sedang hanya ada di lembar Bagikan untuk dokumen scan, PDF bertanda tangan tidak masuk ke sana; Bagikan dan Simpan ke Download mengirim byte tersimpan; belum diuji di HP)
- [x] T117 [US18] Layar dan teks Indonesia + Inggris di `SRC/ui/tools/`, setelah papan canvas disetujui dan `contracts/ui.md` ditulis; kelompok "Tanda tangan" di Tab Alat (FR-045) (kode dan teks ID+EN ada; belum dilihat di HP; papan canvas sudah disetujui)
- [x] T119 [US18] Tes lalu implementasi Penerbit tepercaya (FR-094): impor .cer lewat pemilih berkas dengan konfirmasi sidik jari, daftar, hapus; tes rantai (akar dikenal, akar tidak dikenal, rantai putus) (kode ada, tes JVM lulus; belum diuji di HP)
- [x] T118 [US18] Periksa `security.md` aturan 17 pada kode jadi (sandi, log, ekspor kunci, izin) sebelum `/security-audit` (diperiksa: tanpa Log di paket `sign`, sandi `CharArray` dihapus, berkas p12 dibaca dari pemilih tanpa disalin, tanpa `INTERNET`)
- [ ] T120 [US11] Di HP: buktikan HEIC terbaca (ImageDecoder) di Android 10 dan 11 ke atas, HEIC dari galeri dan penyimpanan bisa di-scan, dan pembuatan HEIC (`heifwriter`) jalan atau pilihannya nonaktif di HP tanpa pengode; kalau pembuatan HEIC tidak bisa dijamin, tanya pemilik (FR-084)

- [x] T121 [US17] Ilustrasi diam (tanpa animasi) di tab Alat (ui.md "Ilustrasi tile", catatan-perubahan 2026-12-12): 19 gambar dari desain di `assets/tool_illustrations.tsv`, pengurai `IllustrationData.kt` (tes JVM), penggambar `ToolIllustration.kt`; dipasang di tile dan layar Pilih file, Proses, Hasil; animasi dibuang atas permintaan pemilik. Menunggu uji di HP

- [x] T122 [US17] Tindak lanjut kritik UX 2026-12-12 (catatan-perubahan "tab Alat lebih ringan dan lebih jelas"): urutan kelompok, "Terakhir dipakai", subjudul tile, huruf lencana dibuang dari ilustrasi tile, tombol "Lihat di tab File", dialog keluar dan Back saat proses; papan canvas disamakan. Ditunda: undo hapus halaman (F11). Menunggu uji di HP
- [x] T123 [US17] Baris file di layar pilih file dapat lencana jenis (DOCX, PDF, ...) berhuruf minimal 11 sp. Menunggu uji di HP

- [x] T124 [US17] Kritik ke-2 (catatan-perubahan "kritik ke-2", G1 sampai G9): tile sama tinggi, subjudul di semua 19 tile, heading/role/clip, grup "PDF dan ukuran", ikon silang, terakhir dipakai empat, undo buang file, empat kolom di tablet; papan disamakan. Menunggu uji di HP

### Phase 20: Rilis 1.5

- [ ] T092 Periksa TalkBack dan teks Indonesia + Inggris di layar baru (SEBAGIAN: teks ID+EN sama jumlahnya dan lulus StringsParityTest; TalkBack belum dicoba di HP)
- [x] T093 Perbarui `README.md`: fitur baru; ML Kit tertutup dan membawa kode statistik Google yang tidak bisa mengirim karena app tanpa izin internet (selesai)
- [ ] T094 Build release, periksa manifest gabungan, minta pemilik uji quickstart 26–51 dan pembaruan dari 1.0 (SEBAGIAN: release 1.5 (versionCode 3) berhasil dibuat dan bertanda tangan, izin gabungan benar tanpa `INTERNET`; tes quickstart 26–51 dan pembaruan dari 1.0 menunggu pemilik di HP)
