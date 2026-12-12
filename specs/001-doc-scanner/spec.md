# Feature Specification: ScanSaku

**Feature Branch**: `001-doc-scanner`
**Created**: 2026-12-10
**Status**: Draft (versi 1.0 sudah dibuat; versi 1.5 belum)
**Input**: "App Android scan dokumen atau foto dari kertas, otomatis mengotakkan kertas, bisa disesuaikan
kalau salah, lalu diekspor jadi PDF atau ditempel di Docs. Mirip CamScanner, dipakai sendiri."

## User Scenarios & Testing

### Alur Penggunaan

1. **Foto**: pengguna memotret satu atau banyak kertas (atau memilih gambar dari galeri atau penyimpanan HP).
   Kamera tidak menampilkan kotak saat memotret.
2. **Deteksi**: setelah foto diambil, app otomatis mencari kotak kertas dan menampilkannya.
3. **Sesuaikan**: pengguna menarik sudut kalau kurang pas. Banyak foto diperiksa dengan swipe.
4. **Edit**: filter, putar dan balik, tanda tangan, penghapus.
5. **Simpan**: pengguna menekan Selesai, dokumen tersimpan di HP.
6. **Ekspor**: pengguna memilih format PDF, DOCX, JPG, atau PNG.
7. **Kirim**: simpan ke folder Download atau bagikan ke app lain.

Sejak 1.5 ada dua tambahan: tab **Alat** untuk mengubah format file dan mengolah PDF, dan app bisa
**membaca teks** dari hasil scan (OCR). Semuanya dikerjakan di HP.

### User Story 1 - Scan dan simpan jadi PDF (Priority: P1)
Pengguna memotret kertas. Tepi kertas terdeteksi otomatis, bisa digeser kalau salah, lalu hasilnya
diedit, disimpan, dan diekspor sebagai PDF.

**Why this priority**: inti app. Dengan ini saja app sudah berguna.
**Independent Test**: scan satu lembar, buka PDF hasilnya di app lain.

**Acceptance Scenarios**:

1. **Given** kamera terbuka, **When** pengguna memotret kertas, **Then** foto tampil dengan kotak yang mengikuti tepi kertas.
2. **Given** kotak salah, **When** pengguna menggeser sudutnya, **Then** hasil potongan mengikuti sudut baru.
3. **Given** sudut sudah pas, **When** pengguna lanjut ke edit lalu menekan Selesai, **Then** dokumen tersimpan di HP.
4. **Given** dokumen tersimpan, **When** pengguna memilih filter, **Then** tampilan halaman berubah, dan bisa dikembalikan ke asli kapan saja.
5. **Given** dokumen tersimpan, **When** pengguna mengekspor PDF, **Then** PDF bisa disimpan ke folder Download atau dibagikan.

### User Story 2 - Kelola dokumen (Priority: P2)
Pengguna melihat daftar dokumen, membukanya, mengganti nama, menghapus, serta menambah, menghapus,
dan mengurutkan halaman.

**Why this priority**: supaya scan lama bisa dipakai lagi.
**Independent Test**: scan dua dokumen, tutup app, buka lagi, ubah salah satunya.

**Acceptance Scenarios**:

1. **Given** ada dokumen tersimpan, **When** app dibuka ulang, **Then** daftar menampilkan thumbnail, nama, dan tanggal.
2. **Given** dokumen terbuka, **When** pengguna menambah halaman, **Then** halaman baru masuk di urutan akhir.
3. **Given** dokumen banyak halaman, **When** urutan diubah, **Then** ekspor mengikuti urutan baru.
4. **Given** pengguna menekan hapus, **When** konfirmasi ditolak, **Then** tidak ada yang terhapus.
5. **Given** dokumen 6 halaman dengan 2 halaman dipilih, **When** pengguna menekan Bagikan, **Then** file hanya berisi 2 halaman itu, sesuai urutannya.
6. **Given** tidak ada halaman dipilih, **When** pengguna menekan Bagikan atau Edit, **Then** semua halaman ikut.

### User Story 3 - Impor dari galeri atau penyimpanan (Priority: P2)
Pengguna memakai foto yang sudah ada di galeri, dengan deteksi tepi dan penyesuaian yang sama.

**Why this priority**: banyak dokumen sudah terlanjur difoto biasa.
**Independent Test**: pilih satu foto kertas dari galeri, jadikan PDF.

**Acceptance Scenarios**:

1. **Given** foto kertas di galeri, **When** diimpor lewat layar scan, **Then** tepi terdeteksi dan bisa disesuaikan.
2. **Given** file gambar di penyimpanan HP, **When** dipilih, **Then** gambar masuk utuh sebagai halaman (tanpa potong otomatis) dan bisa diberi filter serta diekspor.
3. **Given** PDF 5 halaman di penyimpanan HP, **When** diimpor, **Then** muncul dokumen berisi 5 halaman dengan urutan yang sama.

### User Story 4 - Ekspor ke DOCX, JPG, dan PNG (Priority: P3)
Pengguna mengekspor dokumen sebagai file Word berisi gambar halaman, atau sebagai gambar JPG atau PNG.

**Why this priority**: format tambahan, PDF sudah menutup kebutuhan utama.
**Independent Test**: ekspor dokumen 3 halaman, buka DOCX di Google Docs.

**Acceptance Scenarios**:

1. **Given** dokumen 3 halaman, **When** diekspor DOCX, **Then** file berisi 3 halaman A4, satu gambar per halaman, urut.
2. **Given** dokumen 3 halaman, **When** diekspor JPG atau PNG, **Then** dihasilkan 3 file gambar bernomor urut.

### User Story 5 - Alat edit lanjutan (Priority: P2)
Pengguna memutar halaman, mengatur ulang sudutnya, menandatanganinya, dan menutup noda dengan penghapus.

**Why this priority**: memperbaiki hasil tanpa memotret ulang atau mencetak.
**Independent Test**: ambil satu dokumen, pakai keempat alat, ekspor, cek hasilnya.

**Acceptance Scenarios**:

1. **Given** halaman tersimpan, **When** pengguna membuka Putar/Balik, menekan "Putar kiri" atau "Putar kanan", lalu "Pakai", **Then** halaman berputar 90 derajat ke arah itu.
2. **Given** halaman tersimpan, **When** sudutnya diubah, **Then** potongan mengikuti sudut baru dan coretan penghapus tetap menutup bagian foto yang sama.
3. **Given** halaman tersimpan, **When** pengguna menggambar dan menempel tanda tangan, **Then** tanda tangan ikut di hasil ekspor.
4. **Given** pengguna mengusap dengan penghapus, **When** menekan Urungkan, **Then** usapan terakhir hilang.
5. **Given** pengguna sedang mengganti filter, **When** menahan tombol pembanding, **Then** tampil halaman sebelum diubah, dan hasil baru tampil lagi saat dilepas.

### User Story 6 - Folder dan pencarian (Priority: P3)
Pengguna mengelompokkan dokumen ke folder dan mencari dokumen berdasarkan nama.

**Why this priority**: baru terasa perlu saat dokumen sudah banyak.
**Independent Test**: buat folder, masukkan dua dokumen, cari salah satunya.

**Acceptance Scenarios**:

1. **Given** ada dokumen, **When** pengguna membuat folder dan memasukkan dokumen, **Then** dokumen tampil di folder itu.
2. **Given** folder berisi dokumen, **When** folder dihapus, **Then** dokumennya tetap ada di luar folder.
3. **Given** kata cari tidak cocok, **When** dicari, **Then** tampil keterangan tidak ketemu dan tombol hapus pencarian.

### User Story 7 - Atur ukuran file (Priority: P3)
Pengguna memilih ukuran Kecil, Sedang, atau Asli sebelum mengekspor.

**Why this priority**: supaya file bisa diunggah ke formulir yang membatasi ukuran.
**Independent Test**: ekspor dokumen yang sama dengan ketiga ukuran, bandingkan besar filenya.

**Acceptance Scenarios**:

1. **Given** dokumen 5 halaman, **When** diekspor ukuran Kecil, **Then** filenya lebih kecil daripada ukuran Sedang, dan Sedang lebih kecil daripada Asli.
2. **Given** ekspor ke Download berhasil, **When** pesan tampil, **Then** pesan menyebut besar filenya.

### User Story 8 - Scan kartu depan belakang (Priority: P3)
Pengguna memakai mode "Depan belakang" untuk memotret kedua sisi kartu (KTP, SIM, kartu pelajar),
jadi satu halaman A4.

**Why this priority**: sering diminta untuk urusan administrasi.
**Independent Test**: scan satu kartu, cetak PDF-nya tanpa perbesaran, ukur kartunya.

**Acceptance Scenarios**:

1. **Given** mode Depan belakang, **When** sisi depan difoto dan sudutnya pas, **Then** app meminta sisi belakang.
2. **Given** kedua sisi selesai, **When** disimpan, **Then** jadi satu halaman A4 berisi depan di atas dan belakang di bawah, ukuran 85,6 x 54 mm.
3. **Given** halaman depan belakang tersimpan, **When** pengguna memilih atur sudut, **Then** app menanyakan sisi mana.

### User Story 9 - Watermark dan gabung dokumen (Priority: P3)

Sebelum mengirim, pengguna bisa menempelkan tulisan watermark di file hasil (misal fotokopi KTP "Hanya untuk
verifikasi"). Pengguna juga bisa menggabungkan beberapa dokumen jadi satu.

**Acceptance Scenarios**:

1. **Given** menu Bagikan, **When** watermark diisi lalu file dikirim, **Then** tulisan itu terlihat di setiap
   halaman file, sedangkan dokumen di app tetap bersih.
2. **Given** dua dokumen atau lebih, **When** dipilih berurutan lalu digabung, **Then** ada dokumen baru berisi
   salinan semua halaman sesuai urutan, dan dokumen aslinya tetap ada.

### User Story 10 - Salin teks dari hasil scan (Priority: P1, versi 1.5)
Pengguna mengambil teks dari halaman scan, termasuk data penting dari KTP.

**Why this priority**: manfaat OCR yang paling langsung, dan dasar untuk US13 dan US14.
**Independent Test**: scan satu surat cetak dan satu KTP, salin teksnya ke app catatan.

**Acceptance Scenarios**:

1. **Given** halaman berisi tulisan cetak, **When** pengguna menahan sebuah kata di halaman, **Then** kata itu terpilih dengan pegangan yang bisa digeser, dan muncul "Salin", "Pilih semua", "Bagikan".
2. **Given** halaman tanpa tulisan, **When** halaman ditahan, **Then** tampil keterangan tidak ada teks.
3. **Given** halaman KTP, **When** pengguna membuka "Data kartu", **Then** NIK, Nama, dan Alamat tampil terpisah, masing-masing bisa disalin, dengan pengingat untuk mencocokkan dengan kartunya.
4. **Given** sebagian tulisan sudah ditutup Penghapus, **When** teks disalin, **Then** tulisan yang ditutup tidak ada.

### User Story 11 - Ubah foto, PDF, dan tabel (Priority: P1, versi 1.5)
Di tab Alat, pengguna mengubah Foto ke PDF, PDF ke Gambar, Excel ke CSV, dan CSV ke Excel.

**Why this priority**: hasilnya bisa diandalkan, dan membentuk alur yang dipakai semua alat lain.
**Independent Test**: jalankan keempatnya, buka tiap hasilnya di app lain.

**Acceptance Scenarios**:

1. **Given** tab Alat, **When** pengguna memilih alat lalu file, **Then** tampil nama file, kolom "Nama hasil", dan tombol untuk memulai.
2. **Given** konversi selesai, **When** layar hasil tampil, **Then** ada "Bagikan" dan "Simpan ke Download", dan hasilnya ada di tab File.
3. **Given** file Excel dengan 3 sheet, **When** diubah ke CSV, **Then** dihasilkan 3 file CSV.
4. **Given** file rusak atau berpassword, **When** dipilih, **Then** muncul pesan, tidak ada hasil dibuat.
5. **Given** PNG dengan bagian transparan, **When** diubah ke JPG, **Then** bagian transparan menjadi putih, app memberi tahu itu, dan file PNG asal tidak berubah.
6. **Given** pengguna memilih 30 foto HEIC, **When** menekan "Ubah ke JPG" satu kali, **Then** 30 JPG tersimpan di tab File, layar hasil menyebut "30 gambar", dan file asal tidak berubah.
7. **Given** daftar berisi 3 file Word dan satu rusak, **When** diubah ke PDF, **Then** dua PDF dibuat dan layar hasil menyebut satu gagal beserta namanya.

### User Story 12 - Alat file (Priority: P2, versi 1.5)
Pengguna menggabungkan, memisah, dan menandatangani file PDF, serta mengecilkan file PDF, gambar, Word, dan PowerPoint.

**Why this priority**: sering diminta untuk urusan administrasi.
**Independent Test**: pakai keempat alat pada PDF berisi teks, cek teksnya masih bisa dicari.

**Acceptance Scenarios**:

1. **Given** dua PDF, **When** digabung, **Then** hasilnya berisi semua halaman sesuai urutan pilihan, teks tetap bisa diblok.
2. **Given** PDF 10 halaman, **When** halaman 2 sampai 4 dipisah, **Then** hasilnya PDF 3 halaman dan file asal tidak berubah.
3. **Given** PDF hasil foto yang besar, **When** dikecilkan, **Then** tampil besar sebelum dan sesudah.
4. **Given** PDF yang tidak bisa dikecilkan, **When** diproses, **Then** app memberi tahu dan tidak membuat file baru.
5. **Given** PDF, **When** pengguna menempel tanda tangan di satu halaman, **Then** tanda tangan ada di posisi itu dan isi lain tidak berubah.
6. **Given** PDF, **When** pengguna menempel dua tanda tangan di halaman yang sama, **Then** keduanya ada, dan yang dipilih bisa dipindah, diubah ukurannya, atau dihapus.
7. **Given** foto JPG yang besar, **When** dikecilkan, **Then** ukuran pikselnya sama dan tampil besar sebelum dan sesudah.
8. **Given** PNG dengan bagian transparan, **When** dikecilkan, **Then** hasilnya tetap PNG dan bagian transparan tetap.
9. **Given** file Word atau PowerPoint berisi gambar besar, **When** dikecilkan, **Then** hanya gambar di dalamnya yang mengecil dan teks serta susunan tidak berubah; kalau tidak ada gambar besar, app memberi tahu "Sudah paling kecil".

### User Story 13 - Cari isi dan PDF yang bisa dicari (Priority: P2, versi 1.5)
Pengguna menemukan dokumen dari tulisan di dalamnya, dan PDF yang dikirim bisa dicari penerimanya.

**Why this priority**: baru terasa saat dokumen sudah banyak.
**Independent Test**: scan surat, cari satu kata dari isinya; ekspor PDF, cari kata itu di app pembaca PDF.

**Acceptance Scenarios**:

1. **Given** dokumen tersimpan berisi kata "kontrak", **When** pengguna mencari "kontrak", **Then** dokumen itu muncul walau namanya lain.
2. **Given** dokumen hasil scan, **When** diekspor PDF, **Then** teksnya bisa dicari dan diblok di app pembaca PDF, dan tampilan halaman tidak berubah.
3. **Given** dokumen yang dibuat sebelum 1.5, **When** app diperbarui lalu dibuka, **Then** isinya ikut bisa dicari setelah diproses.

### User Story 14 - Word teks, nama otomatis, putar otomatis (Priority: P2, versi 1.5)
Pengguna mendapat file Word yang bisa diedit, dan dokumen baru sudah tegak dan bernama wajar.

**Why this priority**: mengurangi pekerjaan setelah scan.
**Independent Test**: foto surat berjudul dalam keadaan terbalik, simpan, ekspor Word teks.

**Acceptance Scenarios**:

1. **Given** foto halaman terbalik, **When** sudah diambil, **Then** halaman ditegakkan, dan tetap bisa diputar manual.
2. **Given** dokumen baru dengan judul jelas di halaman pertama, **When** disimpan, **Then** nama dokumen memakai judul itu.
3. **Given** nama sudah diganti pengguna, **When** OCR selesai, **Then** nama tidak berubah.
4. **Given** dokumen tersimpan, **When** diekspor Word dengan pilihan "Teks", **Then** file berisi teks yang bisa diedit.

### User Story 15 - Konversi Word dan Markdown (Priority: P3, versi 1.5)
Pengguna mengubah Word ke PDF, Word ke Markdown, Markdown ke PDF, dan Markdown ke Word.

**Why this priority**: paling sulit dan hasilnya terbatas, jadi dikerjakan terakhir.
**Independent Test**: ubah satu dokumen berisi judul, tebal, daftar, tabel, dan gambar ke keempat arah.

**Acceptance Scenarios**:

1. **Given** file Word berisi judul, tebal, miring, daftar, tabel sederhana, dan gambar, **When** diubah ke PDF, **Then** semuanya ada di hasil dengan urutan yang sama.
2. **Given** file Word dengan susunan rumit, **When** diubah, **Then** app tidak mati; tata letak boleh berbeda, dan pengguna sudah diberi tahu sebelum memulai.
3. **Given** file Markdown dengan judul, daftar, dan tabel, **When** diubah ke PDF atau Word, **Then** strukturnya terbawa.

### User Story 16 - Konversi PowerPoint (Priority: P3, versi 1.5)
Pengguna mengubah PPT ke PDF, PDF ke PPT, PPT ke Word, dan Word ke PPT.

**Why this priority**: bergantung pada pembaca file Office dari cerita 15 dan hasilnya terbatas, jadi dikerjakan paling akhir.
**Independent Test**: ubah satu file .pptx berisi judul, poin, dan gambar ke PDF dan Word, lalu ubah PDF dan Word hasilnya kembali ke PPT.

**Acceptance Scenarios**:

1. **Given** file .pptx berisi judul, poin, dan gambar, **When** diubah ke PDF, **Then** satu slide jadi satu halaman dengan isi yang sama, dan pengguna sudah diberi tahu sebelum memulai bahwa animasi, grafik, dan tema tidak ikut.
2. **Given** file PDF tiga halaman, **When** diubah ke PPT, **Then** hasilnya tiga slide, tiap slide berisi satu halaman.
3. **Given** file Word dengan dua judul bab, **When** diubah ke PPT, **Then** hasilnya dua slide atau lebih, judul bab jadi judul slide.
4. **Given** file .ppt atau .doc lama, **When** dipilih di alat PowerPoint atau Word, **Then** app mengubahnya dulu ke .pptx atau .docx otomatis, lalu alat berjalan seperti biasa.

### User Story 17 - Dokumen tetap ada setelah app dihapus (Priority: P2, versi 1.5)
Pengguna menghapus ScanSaku lalu memasangnya lagi, dan dokumennya masih ada.

**Why this priority**: dokumen pribadi tidak boleh hilang hanya karena app dipasang ulang (konstitusi III).
**Independent Test**: scan dua dokumen dan satu folder, hapus app, pasang APK lagi, beri izin, lalu lihat tab File.

**Acceptance Scenarios**:

1. **Given** dokumen dan folder tersimpan, **When** app dihapus lalu dipasang lagi dan izin diberikan, **Then** semua dokumen, folder, dan file hasil muncul lagi tanpa langkah lain.
2. **Given** app 1.0 dengan dokumen di penyimpanan privat, **When** diperbarui ke 1.5 dan izin diberikan, **Then** dokumen dipindah ke folder baru dan semuanya tetap ada.
3. **Given** izin belum diberikan, **When** pengguna membuka app, **Then** muncul penjelasan dan tombol ke pengaturan, dan dokumen belum bisa disimpan.

### User Story 18 - Tanda tangan digital dan periksa tanda tangan (Priority: P2, versi 1.5)
Pengguna menandatangani PDF secara kriptografi dengan sertifikat miliknya sendiri, dan memeriksa tanda tangan pada PDF yang diterima.

**Why this priority**: tanda tangan gambar mudah ditiru; sebagian urusan administrasi meminta tanda tangan elektronik. ScanSaku hanya tempatnya; sertifikat dari pengguna.
**Independent Test**: impor sertifikat uji (.p12), tandatangani satu PDF, buka hasilnya di pembaca PDF lain, ubah satu karakter lalu periksa di app.

**Acceptance Scenarios**:

1. **Given** belum ada sertifikat, **When** pengguna membuka alat Tanda tangan digital, **Then** app menawarkan "Impor sertifikat" dan tidak meminta apa pun yang lain.
2. **Given** berkas .p12 dan sandi yang benar, **When** diimpor, **Then** kunci masuk Keystore tanpa bisa diekspor dan pemilik, penerbit, serta masa berlaku tampil.
3. **Given** sertifikat aktif dan PDF dengan dua gambar tanda tangan, **When** pengguna menandatangani dan memasukkan kunci layar, **Then** hasilnya PDF bertanda tangan digital dengan SHA-256 dan teksnya masih bisa dicari.
4. **Given** PDF bertanda tangan digital, **When** pengguna memilih Gabung, Pisah, Kecilkan, watermark, atau tanda tangan lagi, **Then** app memberi peringatan bahwa tanda tangan digital akan hilang dan baru lanjut setelah disetujui.
5. **Given** PDF bertanda tangan yang satu karakternya diubah, **When** diperiksa, **Then** app menampilkan "Berubah setelah ditandatangani".
6. **Given** PDF tanpa tanda tangan digital, **When** diperiksa, **Then** app menampilkan "PDF ini tidak punya tanda tangan digital".
7. **Given** HP tanpa kunci layar atau kunci layar baru saja dihapus, **When** pengguna menandatangani, **Then** app menjelaskan masalahnya dan, kalau perlu, meminta impor ulang.
8. **Given** PDF bertanda tangan yang akarnya ada di daftar penerbit tepercaya, **When** diperiksa, **Then** penerbit tampil "Dikenal di HP ini"; kalau akarnya tidak ada, tampil "Belum dikenal di HP ini" dengan tombol menambah penerbit.
9. **Given** berkas sertifikat penerbit (.cer), **When** pengguna menambahkannya dan menyetujui konfirmasi, **Then** PDF dengan rantai ke penerbit itu lalu tampil "Dikenal di HP ini".

### Edge Cases
- OCR belum selesai saat pengguna mencari atau mengekspor: pencarian memakai yang sudah ada; ekspor PDF menunggu dengan keterangan proses.
- OCR gagal pada suatu halaman: dokumen tetap tersimpan dan bisa diekspor tanpa teks.
- Halaman diubah (sudut, penghapus, putar, balik, filter): teks lama dibuang dan dibaca ulang.
- File untuk tab Alat terlalu besar atau jenisnya salah: muncul pesan, app tidak mati.
- Penyimpanan penuh saat konversi: muncul pesan gagal, tidak ada file setengah jadi.
- Pengguna keluar setelah memotret sisi depan: ditanya apakah foto dibuang; tidak ada halaman kartu satu sisi.
- App tertutup sebelum menekan Selesai: foto yang sudah diambil bisa dilanjutkan saat app dibuka lagi.
- App tertutup setelah memotret sisi depan kartu: saat dibuka lagi, ditawarkan melanjutkan ke sisi belakang.
- PDF berpassword atau rusak: muncul pesan tidak bisa dibuka, tidak ada dokumen dibuat.
- Tepi tidak terdeteksi (latar sewarna kertas): pengguna tetap bisa mengatur sudut manual.
- Pengguna membatalkan scan: tidak ada dokumen kosong tersimpan.
- Penyimpanan HP penuh: muncul pesan gagal, dokumen lama utuh.
- Izin kamera ditolak: muncul penjelasan, tombol ke pengaturan, dan pilihan impor dari galeri atau file.
- Keluar sebelum menekan Selesai: pengguna ditanya apakah foto dibuang.
- Folder dihapus: dokumen di dalamnya dipindah ke luar folder, tidak ikut terhapus.
- Halaman terakhir dihapus: pengguna ditanya apakah dokumen ikut dihapus.

## Requirements

### Functional Requirements

- **FR-001**: App HARUS bisa memotret dokumen lewat kamera.
- **FR-002**: App HARUS mendeteksi tepi kertas otomatis.
- **FR-003**: Pengguna HARUS bisa menggeser sudut hasil deteksi.
- **FR-036**: Selama titik sudut ditekan atau ditarik, app HARUS menampilkan kaca pembesar berisi bagian foto di titik itu dengan tanda silang di tengahnya, di sisi atas yang tidak tertutup jari. Hilang saat jari diangkat.
- **FR-004**: App HARUS meluruskan perspektif sesuai sudut yang dipilih.
- **FR-005**: Pengguna HARUS bisa memberi dan mengganti filter pada halaman tersimpan (Asli, Cerah, Hitam-Putih, Abu-abu), ke satu halaman atau semua halaman. Gambar asli tidak ditimpa.
- **FR-006**: Pengguna HARUS bisa memindai beberapa halaman dalam satu dokumen.
- **FR-007**: Pengguna HARUS bisa mengimpor foto dari galeri, dengan deteksi tepi.
- **FR-018**: Pengguna HARUS bisa memilih satu atau beberapa file gambar (JPG, PNG) dari penyimpanan HP sebagai halaman.
- **FR-019**: Pengguna HARUS bisa mengimpor file PDF; tiap halaman PDF menjadi satu halaman dokumen (berupa gambar).
- **FR-020**: Pengguna HARUS bisa mencari berdasarkan nama (dan isi dokumen scan, FR-064) lewat kolom cari di bagian atas: dokumen di Beranda, folder dan dokumen di tab File, dan dokumen di dalam folder yang sedang dibuka.
- **FR-034**: Di kamera, tombol lampu kilat HARUS membuka tiga pilihan: Mati (awal), Otomatis (menyala saat memotret kalau gelap), dan Nyala terus (menyala selama kamera terbuka). Ikon tombol menunjukkan pilihan yang aktif.
- **FR-033**: Tab File HARUS menampilkan paling banyak tiga folder dan tiga dokumen atau file hasil terbaru (bercampur, file hasil diberi label jenis). Sejajar dengan judul "Folder" ada "Lihat semua folder", dan sejajar dengan judul "Dokumen" ada "Lihat semua dokumen"; masing-masing membuka daftar lengkap dengan kolom cari.
- **FR-021**: Pengguna HARUS bisa membuat folder (satu tingkat) untuk mengelompokkan dokumen, memindahkan dokumen ke dalamnya dan mengeluarkannya lagi, mengganti nama, dan menghapus folder. Isi dokumen menampilkan nama foldernya kalau dokumen ada di dalam folder.
- **FR-008**: App HARUS menyimpan dokumen di HP dan tetap ada setelah app ditutup.
- **FR-009**: App HARUS memberi nama otomatis berisi tanggal dan jam (diganti judul dari halaman pertama kalau terbaca, FR-066), dan nama bisa diganti.
- **FR-010**: Pengguna HARUS bisa menambah, menghapus, dan mengurutkan halaman (tahan lalu seret; tetap bisa dipakai dengan TalkBack).
- **FR-011**: Pengguna HARUS bisa menghapus dokumen, dengan konfirmasi.
- **FR-012**: App HARUS mengekspor ke PDF dengan bentuk halaman mengikuti hasil scan (sisi panjang setara A4), tanpa bidang putih, gambar tidak gepeng atau terpotong. Halaman kartu depan belakang tetap A4.
- **FR-013**: App HARUS mengekspor ke DOCX ukuran A4, satu gambar per halaman.
- **FR-014**: App HARUS mengekspor halaman sebagai file JPG atau PNG terpisah.
- **FR-015**: Hasil ekspor HARUS bisa disimpan ke folder Download atau dibagikan ke app lain. Lembar Bagikan menampilkan daftar app di HP yang bisa menerima format yang dipilih, dengan "Lainnya" untuk sisanya.
- **FR-016**: Semua fitur HARUS jalan tanpa internet.
- **FR-017**: Foto dan dokumen HARUS disimpan hanya di HP (folder `Documents/ScanSaku`, FR-078), tidak diunggah dan tidak ikut cadangan cloud otomatis.
- **FR-022**: Pengguna HARUS bisa memutar halaman 90 derajat.
- **FR-023**: Pengguna HARUS bisa mengatur ulang sudut potong halaman yang sudah tersimpan.
- **FR-044**: Layar cek sudut dan edit HARUS punya tombol "Kembali" yang terlihat. Di mode Banyak foto, cek sudut HARUS menyediakan "Tambah foto lagi" yang membuka kamera tanpa membuang foto lama. Selama sudah ada foto, kamera HARUS menampilkan tombol "Selesai".
- **FR-043**: Satu halaman HARUS bisa berisi lebih dari satu tanda tangan. Mengetuk salah satu memilihnya; yang terpilih bisa dipindah, diubah ukurannya, atau dihapus lewat tanda silang di pojoknya setelah konfirmasi.
- **FR-024**: Pengguna HARUS bisa menggambar tanda tangan dengan jari, memilih warnanya (hitam, biru, merah) dan tebal garisnya, lalu menempatkan dan mengatur ukurannya di halaman.
- **FR-025**: Pengguna HARUS bisa menutup bagian halaman dengan kuas penghapus yang warnanya otomatis mengikuti kertas di sekitar usapan (termasuk bayangan), dan membatalkan coretannya. Isi yang tertutup tidak boleh terlihat di file hasil ekspor. Ukuran kuas diatur dengan penggeser, dengan pratinjau ukurannya. "Urungkan" redup dan tidak bisa ditekan selama belum ada coretan, dan terang begitu ada.
- **FR-026**: Pengguna HARUS bisa memilih tampilan Ikut HP (bawaan), Terang, atau Gelap dari tab Pengaturan; pilihan tersimpan. Ikonnya matahari saat tampilan terang dan bulan saat gelap.
- **FR-040**: Di menu Bagikan, pengguna HARUS bisa mengisi watermark (maksimal 60 huruf) dengan contoh tampilannya. Watermark ditulis miring berulang di setiap halaman semua format, hanya di file hasil, dan tidak disimpan setelah menu ditutup.
- **FR-041**: Dari titik tiga dokumen, pengguna HARUS bisa menggabungkan minimal dua dokumen sesuai urutan pilihan menjadi dokumen baru di folder dokumen pertama. Dokumen asli tidak berubah.
- **FR-042**: Pengaturan HARUS menampilkan versi app (1.5), hak cipta "© 2026 ScanSaku", dan keterangan lisensi.
- **FR-039**: Logo dan ikon app HARUS mengikuti tampilan aktif: terang memakai versi biru, gelap memakai versi biru tua. Ikon di layar HP boleh berganti belakangan (paling lambat setelah app dibuka lagi lalu ditutup).
- **FR-038**: Menu bawah HARUS berisi Beranda, File, Alat, dan Pengaturan. Pengaturan berisi Tampilan, Bahasa, Penyimpanan dokumen (FR-081), Tanda tangan digital (FR-088), Cek pembaruan (FR-082), dan Kontak. Kontak hanya alamat email untuk lapor bug atau saran; menekannya membuka aplikasi email dengan alamat itu terisi. Kalau tidak ada aplikasi email, alamatnya tetap terbaca di layar.
- **FR-037**: Pengguna HARUS bisa memilih bahasa Indonesia (bawaan) atau Inggris dari tab Pengaturan. Semua teks app ikut berganti; nama dokumen dan folder tidak diterjemahkan. Pilihan tersimpan.
- **FR-035**: Pengguna HARUS bisa memutar halaman 90 derajat ke kiri atau ke kanan dan membaliknya (cermin) kiri-kanan atau atas-bawah, di layar Putar/Balik, lalu memakainya dengan "Pakai".
- **FR-029**: Di layar Filter, Tanda tangan, dan Penghapus, pengguna HARUS bisa membandingkan hasil dengan keadaan sebelum layar itu dibuka: tahan untuk melihat "Sebelum", lepas untuk kembali (dengan TalkBack: ketuk untuk berganti).
- **FR-032**: Di layar Filter, Putar, Sudut, Tanda tangan, dan Penghapus, kalau ada perubahan yang belum dipakai dan pengguna menekan tutup atau tombol kembali HP, app HARUS bertanya dulu: lanjut edit, atau buang perubahan. Tanpa perubahan, layar langsung ditutup.
- **FR-030**: Di isi dokumen, pengguna HARUS bisa memilih satu atau beberapa halaman dengan mengetuknya. Edit dan Bagikan berlaku untuk halaman terpilih, atau semua halaman kalau tidak ada yang dipilih. Saat ada pilihan, tersedia Hapus dengan konfirmasi.
- **FR-031** (diubah di 1.5): Tab File HARUS punya tombol "Tambah file" dan "Buat folder". "Tambah file" menampilkan pilihan: Scan, Dari galeri, Dari penyimpanan. Layar pertama (belum ada dokumen) juga memakai "Tambah file".
- **FR-072** (1.5): "Dari galeri" dan "Dari penyimpanan" HARUS menerima gambar (JPG, PNG, HEIC), PDF, Word (.doc, .docx), Excel (.xls, .xlsx), PowerPoint (.ppt, .pptx), CSV, dan Markdown (.md). Gambar dan PDF jadi dokumen; jenis lain disalin apa adanya (maks 100 MB) ke tab File dan bisa diperlakukan seperti file hasil (FR-059).
- **FR-027**: Pengguna HARUS bisa memilih ukuran file ekspor: Kecil, Sedang, atau Asli (bawaan). Setelah disimpan, app menampilkan besar filenya.
- **FR-028**: Pengguna HARUS bisa memindai sisi depan dan belakang kartu (mode "Depan belakang") menjadi satu halaman A4 dengan ukuran kartu asli.

#### Tab Alat (versi 1.5)

- **FR-045** (diubah di 1.5): Tab Alat HARUS punya kolom "Cari alat" (memfilter nama alat dan format file, misalnya "heic", "jpg", "excel"; kalau tidak ada hasil tampil "Tidak ada \"x\"" dan tombol "Hapus pencarian") dan enam kelompok, masing-masing paling banyak empat alat: "Foto dan gambar" (Foto ke PDF, PDF ke Gambar, Ubah gambar), "Word dan teks" (Word ke PDF, Word ke Markdown, Markdown ke PDF, Markdown ke Word), "Tabel" (Excel ke CSV, CSV ke Excel), "Presentasi" (PPT ke PDF, PDF ke PPT, PPT ke Word, Word ke PPT), "PDF dan ukuran" (Gabung PDF, Pisah PDF, Kecilkan file; tadinya "Alat file"), dan "Tanda tangan" (Tanda tangan gambar, Tanda tangan digital, Periksa tanda tangan).
- **FR-046**: Tiap alat HARUS memakai alur: pilih file (satu atau lebih, FR-095) → nama hasil (hanya untuk satu file) → proses → layar hasil dengan "Bagikan" dan "Simpan ke Download". File asal tidak pernah diubah.
- **FR-047**: Foto ke PDF HARUS menerima satu atau beberapa gambar, urut sesuai pilihan, tanpa potong otomatis.
- **FR-048**: PDF ke Gambar HARUS menghasilkan satu JPG atau PNG per halaman, bernomor urut.
- **FR-049**: Excel (.xlsx) ke CSV HARUS menghasilkan satu CSV per sheet, berisi nilai sel (hasil rumus, tanggal terbaca sebagai tanggal).
- **FR-050**: CSV ke Excel HARUS menghasilkan .xlsx satu sheet; angka dengan nol di depan (misal nomor HP, NIK) tetap utuh.
- **FR-051**: Gabung PDF HARUS menggabungkan minimal dua PDF sesuai urutan pilihan.
- **FR-052**: Pisah PDF HARUS membuat PDF baru dari halaman yang dipilih pengguna.
- **FR-053** (diubah di 1.5): Kecilkan file HARUS menerima PDF, JPG, PNG, Word (.docx), dan PowerPoint (.pptx), menampilkan besar sebelum dan sesudah, dan kalau tidak bisa lebih kecil tidak membuat file ("Sudah paling kecil"). Gambar: ukuran piksel tetap, PNG tetap PNG dan bagian transparannya tidak diratakan. Word dan PowerPoint: hanya gambar di dalamnya yang dikecilkan, teks dan susunan tidak berubah. Kalau PNG tanpa bagian transparan hampir tidak mengecil, app menawarkan "Ubah ke JPG".
- **FR-054** (diubah di 1.5): Tanda tangan di PDF HARUS memakai layar gambar dan layar tempel yang sama dengan edit foto (FR-024), jadi satu halaman PDF bisa berisi lebih dari satu tanda tangan (FR-043): ketuk untuk memilih, seret untuk memindah, tanda silang untuk menghapus setelah konfirmasi, "+ Tambah tanda tangan". Ini gambar yang ditempel, bukan tanda tangan digital (lihat FR-085).
- **FR-071**: Pada FR-051 sampai FR-054 dan FR-085, teks asli di PDF HARUS tetap bisa dicari dan diblok.
- **FR-055**: Word (.docx) ke PDF HARUS menjaga judul, paragraf, tebal, miring, daftar, tabel sederhana, dan gambar. Sebelum memulai, app HARUS memberi tahu bahwa susunan halaman bisa berbeda.
- **FR-056**: Word ke Markdown HARUS menjaga judul, tebal, miring, daftar, dan tabel sederhana.
- **FR-057**: Markdown (.md atau .txt) ke PDF HARUS menjaga judul, tebal, miring, daftar, tabel, dan blok kode.
- **FR-058**: Markdown ke Word HARUS menjaga unsur yang sama dengan FR-057.
- **FR-073** (1.5): PowerPoint (.pptx) ke PDF HARUS membuat satu halaman per slide dengan urutan sama, menjaga teks, gambar, dan letaknya. Animasi, grafik, SmartArt, tema, dan catatan pembicara tidak ikut. Sebelum memulai, app HARUS memberi tahu hal itu.
- **FR-074** (1.5): PDF ke PowerPoint HARUS membuat satu slide per halaman PDF berisi gambar halaman itu (teks di slide tidak bisa diedit), maks 500 halaman. Sebelum memulai, app HARUS memberi tahu bahwa teks tidak bisa diedit.
- **FR-075** (1.5): PowerPoint (.pptx) ke Word HARUS membuat file .docx berisi judul dan poin tiap slide secara berurutan dan gambarnya, dengan pemisah antar slide. Desain slide tidak ikut.
- **FR-076** (1.5): Word (.docx) ke PowerPoint HARUS menjadikan judul bab (Judul 1) judul slide, isi di bawahnya poin, dan gambar ikut. Sebelum memulai, app HARUS memberi tahu bahwa pembagian slide ditebak app dan bisa berbeda dari harapan.
- **FR-077** (diubah di 1.5): Kalau file untuk alat Word, PowerPoint, atau Excel berformat lama (.doc, .ppt, atau .xls), app HARUS melewatinya dan memberi tahu "Format lama. Simpan dulu sebagai .docx, .pptx, atau .xlsx, lalu pilih lagi." Tidak ada konversi otomatis. File asal tidak diubah.
- **FR-078** (1.5): Dokumen, folder, dan file hasil HARUS disimpan di folder `Documents/ScanSaku` di penyimpanan HP dan tetap ada saat app dihapus. Saat app dipasang lagi dan izin diberikan, semuanya HARUS terbaca otomatis. Teks OCR tidak disimpan di folder itu; dibaca ulang di belakang layar (FR-061).
- **FR-079** (1.5): Untuk memakai folder itu, app HARUS meminta izin "Akses semua file" (Android 11 ke atas) atau izin penyimpanan (Android 10) lewat layar penjelasan dengan tombol ke pengaturan. Tanpa izin, dokumen tidak bisa disimpan. App tidak meminta izin internet.
- **FR-080** (1.5): Dokumen dari 1.0 di penyimpanan privat HARUS dipindah otomatis ke folder baru saat izin pertama kali diberikan, dengan layar proses. Salinan lama dihapus hanya setelah salinan baru utuh.
- **FR-081** (1.5): Pengaturan HARUS punya baris "Penyimpanan dokumen" yang menampilkan lokasi folder dan jumlah dokumen, dengan keterangan bahwa dokumen tetap ada kalau app dihapus dan bisa dihapus lewat app File.
- **FR-082** (1.5): Pengaturan HARUS punya baris "Cek pembaruan" yang menampilkan versi terpasang dan, saat ditekan, membuka halaman rilis app di browser HP. App tidak mengecek versi sendiri, tidak mengunduh, dan tidak meminta izin internet.
- **FR-083** (1.5): Sebulan sekali (30 hari setelah pemasangan, lalu 30 hari setelah terakhir muncul), saat Beranda dibuka, app HARUS menampilkan kotak dialog di tengah layar yang mengingatkan cek pembaruan, dengan tombol "Nanti" dan "Cek pembaruan" (FR-082). Keduanya menutup kotak itu sampai 30 hari berikutnya. Tidak muncul di kamera atau layar proses, dan tidak memakai notifikasi sistem.
- **FR-084** (1.5): Ubah gambar HARUS mengubah antara JPG, PNG, dan HEIC (.heic dan .heif), format file yang dipilih boleh campur. Untuk satu file, "Ubah ke" menampilkan dua format selain format file asal; untuk banyak file, tiga format, dan file yang sudah berformat tujuan dilewati dan disebut di hasil. Ukuran piksel tetap, arah foto diterapkan, dan data kamera serta lokasi tidak ikut ke hasil. JPG dan HEIC tidak bisa transparan, jadi bagian transparan PNG menjadi putih; app memberi tahu hal itu hanya kalau file punya bagian transparan, dan file asal tidak berubah (FR-046). Membuat HEIC butuh pengode di HP; kalau HP tidak punya, pilihan HEIC nonaktif dengan tulisan "HP ini belum bisa membuat HEIC." Kalau HEIC tidak bisa dibaca, tampil "HEIC ini tidak bisa dibaca di HP ini." dan tidak ada hasil dibuat. Di dekat pilihan HEIC app HARUS menjelaskan satu baris bahwa HEIC kecil tetapi tidak semua app dan komputer bisa membukanya, dan menyarankan JPG untuk berbagi. Alasan pilihan HEIC nonaktif HARUS tampil tepat di bawah pilihan dan terbaca oleh pembaca layar. Catatan transparan mengikuti format yang dipilih. Hasil bisa lebih besar dari file asal; layar hasil menampilkan ukuran asal dan hasil.
- **FR-085** (1.5): Alat "Tanda tangan digital" HARUS menandatangani PDF secara kriptografi memakai sertifikat milik pengguna: tanda tangan dasar PAdES (`ETSI.CAdES.detached`) dengan hash SHA-256 saja (SHA-1 tidak ditawarkan). App tidak menyediakan sertifikat. Hanya ada di alat PDF, tidak di Bagikan.
- **FR-086** (1.5): Pengguna HARUS bisa mengimpor sertifikat dari berkas .p12 atau .pfx lewat pemilih berkas sistem. Sandi diketik, dipakai hanya saat impor, lalu dihapus dari memori; tidak disimpan dan tidak dicatat di log. Kunci pribadi dimasukkan ke Android Keystore sebagai kunci yang tidak bisa diekspor, bersama rantai sertifikatnya; berkas asal tidak disalin ke penyimpanan app. Satu sertifikat aktif; mengganti berarti mengimpor lagi.
- **FR-087** (1.5): Tiap tanda tangan digital HARUS meminta kunci layar atau sidik jari. App HARUS punya pesan yang menjelaskan dan menunjukkan langkah berikutnya untuk: HP tanpa kunci layar; kunci tidak berlaku lagi setelah kunci layar dihapus atau sidik jari berubah (impor lagi); jenis kunci yang tidak didukung; sandi salah; sertifikat sudah kedaluwarsa; berkas tanpa kunci pribadi.
- **FR-088** (1.5): Pengguna HARUS bisa melihat sertifikat aktif (pemilik, penerbit, berlaku sampai) dan menghapusnya ("Hapus sertifikat", dengan konfirmasi). Kalau belum ada sertifikat, alat menawarkan "Impor sertifikat". Sertifikat aktif dan "Penerbit tepercaya" (FR-094) juga bisa dikelola dari baris "Tanda tangan digital" di Pengaturan. Sertifikat yang sudah kedaluwarsa tampil "Kedaluwarsa" dan tidak bisa dipakai menandatangani.
- **FR-089** (1.5): Tampilan tanda tangan digital di halaman HARUS memakai gambar tanda tangan (FR-054). Semua gambar ditempel dan diratakan dulu, baru tanda tangan kriptografi dibubuhkan, dan kotaknya ada pada gambar tanda tangan yang terakhir ditempel. Sebelum menandatangani, pengguna memilih "Dengan gambar tanda tangan" atau "Tanpa gambar"; tanpa gambar, tanda tangan tidak terlihat di halaman.
- **FR-090** (1.5): PDF yang sudah bertanda tangan digital HARUS dijaga: Gabung, Pisah, Kecilkan, tanda tangan lagi (gambar atau digital), watermark, dan ukuran Kecil atau Sedang di lembar Bagikan memberi peringatan "Tanda tangan digital akan hilang" dan baru lanjut setelah pengguna setuju; hasilnya tanpa tanda tangan digital. "Bagikan" dan "Simpan ke Download" pada file bertanda tangan HARUS mengirim byte apa adanya.
- **FR-091** (1.5): Alat "Periksa tanda tangan" HARUS membaca byte asli berkas PDF yang dipilih lewat pemilih berkas sistem (bukan lewat "Tambah file", yang mengubah PDF jadi dokumen scan) dan menampilkan salah satu: "Tidak berubah sejak ditandatangani", "Berubah setelah ditandatangani", "Rusak atau tidak bisa dibaca", atau "PDF ini tidak punya tanda tangan digital". Kalau ada, tampil penandatangan, penerbit ("Dikenal di HP ini" atau "Belum dikenal di HP ini", lihat FR-092), tanggal di dalam tanda tangan (berasal dari jam HP penandatangan), dan algoritma. Selama menandatangani dan memeriksa, app menampilkan layar proses. Kalau PDF punya lebih dari satu tanda tangan, tiap tanda tangan ditampilkan sendiri-sendiri dengan hasilnya masing-masing.
- **FR-092** (1.5): Penerbit sertifikat HARUS dinilai di HP dengan memeriksa rantai sertifikat di dalam PDF terhadap daftar penerbit tepercaya: daftar bawaan Android ditambah penerbit yang ditambahkan pengguna (FR-094). Hasilnya "Dikenal di HP ini" atau "Belum dikenal di HP ini"; "dikenal" tidak berarti sertifikat belum dicabut. Karena app tanpa izin internet, hasil periksa HARUS menyatakan terus terang bahwa pencabutan sertifikat tidak dicek dan tanda tangan tidak punya cap waktu dari server; pemeriksaan tidak mengunduh apa pun. Teks di app TIDAK BOLEH memakai kata "sah" atau menyebut nama penyelenggara sertifikat.
- **FR-093** (1.5): Tanda tangan digital kedua pada PDF yang sama di luar cakupan 1.5: menandatangani PDF yang sudah bertanda tangan digital memakai peringatan FR-090 dan menggantikan tanda tangan lama.
- **FR-094** (1.5): Pengguna HARUS bisa menambah penerbit tepercaya dari berkas sertifikat penerbit (.cer atau .crt) lewat pemilih berkas, dengan konfirmasi "Percayai penerbit ini" yang menampilkan nama, masa berlaku, dan sidik jari SHA-256; melihat daftarnya; dan menghapus tiap entri. ScanSaku tidak membawa daftar penerbit sendiri.
- **FR-095** (1.5): Alat konversi (Ubah gambar, Kecilkan file, PDF ke Gambar, Word ke PDF, Word ke Markdown, Markdown ke PDF, Markdown ke Word, Excel ke CSV, CSV ke Excel, PPT ke PDF, PDF ke PPT, PPT ke Word, Word ke PPT) HARUS menerima banyak file sekaligus, maksimal 50 per proses. Setelah memilih, pengguna melihat daftar file (nama, besar, jenis), bisa menambah file lagi lewat "+ Tambah file" dan menghapus tiap baris sebelum memulai; tombol mulai aktif selama ada minimal satu file. Satu file: ada kolom "Nama hasil". Banyak file: tanpa "Nama hasil"; tiap hasil memakai nama aslinya dengan ekstensi baru, dan nama yang sama diberi nomor "(2)". File diproses satu per satu dengan layar "Mengubah 3 dari 12" dan tombol "Batal" (yang sudah selesai tetap tersimpan). Satu file yang gagal (rusak, berpassword, terlalu besar) tidak menghentikan yang lain; layar hasil menyebut berapa yang berhasil dan daftar yang gagal beserta alasannya. Tiap hasil jadi satu file di tab File; "Bagikan" dan "Simpan ke Download" berlaku untuk semua hasil. Batas per file mengikuti `security.md` aturan 9. Pisah PDF, Tanda tangan gambar, Tanda tangan digital, dan Periksa tanda tangan tetap satu file.
- **FR-059**: Hasil konversi HARUS tampil di tab File bersama dokumen scan, bisa dibuka dengan app lain, diganti nama, dibagikan, disimpan ke Download, dipindah ke folder, dicari berdasarkan nama, dan dihapus dengan konfirmasi.
- **FR-060**: File yang rusak, berpassword, salah jenis, atau terlalu besar HARUS ditolak dengan pesan, tanpa membuat hasil.

#### OCR (versi 1.5)

- **FR-061**: App HARUS membaca teks berhuruf Latin (Indonesia dan Inggris) dari halaman scan di HP, otomatis di belakang layar setelah disimpan, termasuk dokumen yang sudah ada sebelum 1.5. Tulisan tangan tidak dijamin.
- **FR-062**: Di layar halaman besar, pengguna HARUS bisa menahan tulisan untuk memilihnya, menggeser pegangan untuk memperluas pilihan, lalu menyalin, memilih semua, atau membagikan. Dengan TalkBack, seluruh teks halaman HARUS bisa disalin lewat aksi aksesibilitas.
- **FR-063**: PDF hasil ekspor dokumen scan HARUS bisa dicari dan diblok teksnya, tanpa mengubah tampilan halaman.
- **FR-064**: Pencarian HARUS menemukan dokumen scan dari nama maupun isinya.
- **FR-065**: Ekspor Word HARUS menawarkan "Gambar" (bawaan, FR-013) atau "Teks" (bisa diedit; tata letak tidak sama).
- **FR-066**: Dokumen baru HARUS diberi nama dari judul di halaman pertama kalau terbaca; kalau tidak, nama tanggal dan jam. Nama yang diisi pengguna tidak pernah diganti.
- **FR-067**: Foto yang tulisannya miring 90 atau 180 derajat HARUS ditegakkan otomatis setelah diambil; tetap bisa diputar manual.
- **FR-068**: Untuk halaman KTP, app HARUS menampilkan NIK, Nama, dan Alamat yang terbaca, masing-masing bisa disalin, dengan pengingat untuk mencocokkan dengan kartu.
- **FR-069**: Teks HARUS dibaca dari halaman setelah Penghapus diterapkan. Isi yang ditutup tidak boleh muncul di teks salinan, pencarian, PDF, atau Word.
- **FR-070**: OCR dan semua alat HARUS jalan tanpa internet. App tidak boleh mengirim dokumen atau teksnya ke mana pun kecuali pengguna sendiri yang membagikannya.

### Key Entities

- **Dokumen**: nama, tanggal dibuat, tanggal diubah, daftar halaman berurutan.
- **Halaman**: foto asli sebelum dipotong, posisi sudut, putaran, balik, filter, coretan penghapus, tanda
  tangan, nomor urut; milik satu dokumen. Foto asli tidak pernah ditimpa.
- **Folder**: nama dan daftar dokumen serta file. Satu dokumen atau file paling banyak berada di satu folder.
- **File hasil**: file buatan tab Alat (PDF, gambar, .docx, .md, .xlsx, .csv); nama, jenis, tanggal.
- **Teks halaman**: hasil baca OCR milik satu halaman; ikut terhapus bersama halamannya.

## Success Criteria

### Measurable Outcomes

- **SC-001**: Dari buka app sampai PDF satu halaman jadi, kurang dari 30 detik.
- **SC-002**: Di meja berwarna kontras dengan cahaya cukup, 9 dari 10 scan terdeteksi tanpa perlu geser sudut.
- **SC-003**: Dokumen 10 halaman terekspor kurang dari 10 detik.
- **SC-004**: PDF, DOCX, JPG, dan PNG hasil ekspor terbuka benar di Google Drive/Docs.
- **SC-005**: PDF 5 halaman berisi tulisan dengan ukuran Kecil kurang dari 2 MB.
- **SC-006**: Pada halaman cetak yang difoto dengan cahaya cukup, 9 dari 10 kata contoh ditemukan lewat pencarian.
- **SC-007**: Teks satu halaman siap kurang dari 5 detik setelah disimpan.
- **SC-008**: Semua hasil tab Alat terbuka benar di Google Drive/Docs/Sheets atau app pembaca teks.

## Assumptions

- Di luar cakupan: sinkronisasi cloud, akun, kunci app, tambah teks, hapus pintar (menebak latar), sensor NIK otomatis, terjemahan, membaca tulisan tangan, tabel di foto menjadi Excel, file lama .doc dan .xls, tanda tangan dengan kunci di server penyelenggara (tanpa berkas .p12), cap waktu dan pengecekan pencabutan sertifikat (butuh internet), tanda tangan digital kedua pada PDF yang sama, tanda tangan digital saat Bagikan, rilis Play Store, iOS.
- Satu pengguna, satu HP Android 10 ke atas. Google Play Services tidak perlu ada di HP.
- Semua edit (sudut, putar, balik, filter, tanda tangan, penghapus) bisa diubah lagi setelah disimpan.
- Foto asli ikut disimpan, jadi ruang yang dipakai kira-kira dua kali lipat.
- File yang diimpor utuh (gambar dari penyimpanan, halaman PDF) juga bisa diatur sudutnya.
- Karena tidak ada cadangan cloud, dokumen hilang kalau app dihapus atau HP rusak. File yang sudah
  disimpan ke Download tetap ada.
