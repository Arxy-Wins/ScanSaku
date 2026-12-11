# Feature Specification: ScanSaku

**Feature Branch**: `001-doc-scanner`
**Created**: 2026-12-10
**Status**: Draft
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

### Edge Cases
- Pengguna keluar setelah memotret sisi depan: ditanya apakah foto dibuang; tidak ada halaman kartu satu sisi.
- App tertutup sebelum menekan Selesai: foto yang sudah diambil bisa dilanjutkan saat app dibuka lagi.
- App tertutup setelah memotret sisi depan kartu: saat dibuka lagi, ditawarkan melanjutkan ke sisi belakang.
- PDF berpassword atau rusak: muncul pesan tidak bisa dibuka, tidak ada dokumen dibuat.
- Tepi tidak terdeteksi (latar sewarna kertas): pengguna tetap bisa mengatur sudut manual.
- Pengguna membatalkan scan: tidak ada dokumen kosong tersimpan.
- Penyimpanan HP penuh: muncul pesan gagal, dokumen lama utuh.
- Izin kamera ditolak: muncul penjelasan, tombol ke pengaturan, dan pilihan impor file.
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
- **FR-020**: Pengguna HARUS bisa mencari berdasarkan nama lewat kolom cari di bagian atas: dokumen di Beranda, folder dan dokumen di tab File, dan dokumen di dalam folder yang sedang dibuka.
- **FR-034**: Di kamera, tombol lampu kilat HARUS membuka tiga pilihan: Mati (awal), Otomatis (menyala saat memotret kalau gelap), dan Nyala terus (menyala selama kamera terbuka). Ikon tombol menunjukkan pilihan yang aktif.
- **FR-033**: Tab File HARUS menampilkan paling banyak tiga folder dan tiga dokumen terbaru. Sejajar dengan judul "Folder" ada "Lihat semua folder", dan sejajar dengan judul "Dokumen" ada "Lihat semua dokumen"; masing-masing membuka daftar lengkap dengan kolom cari.
- **FR-021**: Pengguna HARUS bisa membuat folder (satu tingkat) untuk mengelompokkan dokumen, memindahkan dokumen ke dalamnya dan mengeluarkannya lagi, mengganti nama, dan menghapus folder. Isi dokumen menampilkan nama foldernya kalau dokumen ada di dalam folder.
- **FR-008**: App HARUS menyimpan dokumen di HP dan tetap ada setelah app ditutup.
- **FR-009**: App HARUS memberi nama otomatis berisi tanggal dan jam, dan nama bisa diganti.
- **FR-010**: Pengguna HARUS bisa menambah, menghapus, dan mengurutkan halaman (tahan lalu seret; tetap bisa dipakai dengan TalkBack).
- **FR-011**: Pengguna HARUS bisa menghapus dokumen, dengan konfirmasi.
- **FR-012**: App HARUS mengekspor ke PDF dengan bentuk halaman mengikuti hasil scan (sisi panjang setara A4), tanpa bidang putih, gambar tidak gepeng atau terpotong. Halaman kartu depan belakang tetap A4.
- **FR-013**: App HARUS mengekspor ke DOCX ukuran A4, satu gambar per halaman.
- **FR-014**: App HARUS mengekspor halaman sebagai file JPG atau PNG terpisah.
- **FR-015**: Hasil ekspor HARUS bisa disimpan ke folder Download atau dibagikan ke app lain. Lembar Bagikan menampilkan daftar app di HP yang bisa menerima format yang dipilih, dengan "Lainnya" untuk sisanya.
- **FR-016**: Semua fitur HARUS jalan tanpa internet.
- **FR-017**: Foto dan dokumen HARUS disimpan hanya di HP, tidak diunggah dan tidak ikut cadangan cloud otomatis.
- **FR-022**: Pengguna HARUS bisa memutar halaman 90 derajat.
- **FR-023**: Pengguna HARUS bisa mengatur ulang sudut potong halaman yang sudah tersimpan.
- **FR-044**: Layar cek sudut dan edit HARUS punya tombol "Kembali" yang terlihat. Di mode Banyak foto, cek sudut HARUS menyediakan "Tambah foto lagi" yang membuka kamera tanpa membuang foto lama. Selama sudah ada foto, kamera HARUS menampilkan tombol "Selesai".
- **FR-043**: Satu halaman HARUS bisa berisi lebih dari satu tanda tangan. Mengetuk salah satu memilihnya; yang terpilih bisa dipindah, diubah ukurannya, atau dihapus lewat tanda silang di pojoknya setelah konfirmasi.
- **FR-024**: Pengguna HARUS bisa menggambar tanda tangan dengan jari, memilih warnanya (hitam, biru, merah) dan tebal garisnya, lalu menempatkan dan mengatur ukurannya di halaman.
- **FR-025**: Pengguna HARUS bisa menutup bagian halaman dengan kuas penghapus yang warnanya otomatis mengikuti kertas di sekitar usapan (termasuk bayangan), dan membatalkan coretannya. Isi yang tertutup tidak boleh terlihat di file hasil ekspor. Ukuran kuas diatur dengan penggeser, dengan pratinjau ukurannya. "Urungkan" redup dan tidak bisa ditekan selama belum ada coretan, dan terang begitu ada.
- **FR-026**: Pengguna HARUS bisa memilih tampilan Ikut HP (bawaan), Terang, atau Gelap dari tab Pengaturan; pilihan tersimpan. Ikonnya matahari saat tampilan terang dan bulan saat gelap.
- **FR-040**: Di menu Bagikan, pengguna HARUS bisa mengisi watermark (maksimal 60 huruf) dengan contoh tampilannya. Watermark ditulis miring berulang di setiap halaman semua format, hanya di file hasil, dan tidak disimpan setelah menu ditutup.
- **FR-041**: Dari titik tiga dokumen, pengguna HARUS bisa menggabungkan minimal dua dokumen sesuai urutan pilihan menjadi dokumen baru di folder dokumen pertama. Dokumen asli tidak berubah.
- **FR-042**: Pengaturan HARUS menampilkan versi app, hak cipta "© 2026 ScanSaku", dan keterangan lisensi.
- **FR-039**: Logo dan ikon app HARUS mengikuti tampilan aktif: terang memakai versi biru, gelap memakai versi biru tua. Ikon di layar HP boleh berganti belakangan (paling lambat setelah app dibuka lagi lalu ditutup).
- **FR-038**: Menu bawah HARUS berisi Beranda, File, dan Pengaturan. Pengaturan berisi Tampilan, Bahasa, dan Kontak. Kontak hanya alamat email untuk lapor bug atau saran; menekannya membuka aplikasi email dengan alamat itu terisi. Kalau tidak ada aplikasi email, alamatnya tetap terbaca di layar.
- **FR-037**: Pengguna HARUS bisa memilih bahasa Indonesia (bawaan) atau Inggris dari tab Pengaturan. Semua teks app ikut berganti; nama dokumen dan folder tidak diterjemahkan. Pilihan tersimpan.
- **FR-035**: Pengguna HARUS bisa memutar halaman 90 derajat ke kiri atau ke kanan dan membaliknya (cermin) kiri-kanan atau atas-bawah, di layar Putar/Balik, lalu memakainya dengan "Pakai".
- **FR-029**: Di layar Filter, Tanda tangan, dan Penghapus, pengguna HARUS bisa membandingkan hasil dengan keadaan sebelum layar itu dibuka: tahan untuk melihat "Sebelum", lepas untuk kembali (dengan TalkBack: ketuk untuk berganti).
- **FR-032**: Di layar Filter, Putar, Sudut, Tanda tangan, dan Penghapus, kalau ada perubahan yang belum dipakai dan pengguna menekan tutup atau tombol kembali HP, app HARUS bertanya dulu: lanjut edit, atau buang perubahan. Tanpa perubahan, layar langsung ditutup.
- **FR-030**: Di isi dokumen, pengguna HARUS bisa memilih satu atau beberapa halaman dengan mengetuknya. Edit dan Bagikan berlaku untuk halaman terpilih, atau semua halaman kalau tidak ada yang dipilih. Saat ada pilihan, tersedia Hapus dengan konfirmasi.
- **FR-031**: Tombol "Impor file" HARUS menampilkan pilihan: Kamera, Galeri, Penyimpanan di tab File; Galeri dan Penyimpanan saja di layar kosong (sudah ada tombol scan).
- **FR-027**: Pengguna HARUS bisa memilih ukuran file ekspor: Kecil, Sedang, atau Asli (bawaan). Setelah disimpan, app menampilkan besar filenya.
- **FR-028**: Pengguna HARUS bisa memindai sisi depan dan belakang kartu (mode "Depan belakang") menjadi satu halaman A4 dengan ukuran kartu asli.

### Key Entities

- **Dokumen**: nama, tanggal dibuat, tanggal diubah, daftar halaman berurutan.
- **Halaman**: foto asli sebelum dipotong, posisi sudut, putaran, balik, filter, coretan penghapus, tanda
  tangan, nomor urut; milik satu dokumen. Foto asli tidak pernah ditimpa.
- **Folder**: nama dan daftar dokumen. Satu dokumen paling banyak berada di satu folder.

## Success Criteria

### Measurable Outcomes

- **SC-001**: Dari buka app sampai PDF satu halaman jadi, kurang dari 30 detik.
- **SC-002**: Di meja berwarna kontras dengan cahaya cukup, 9 dari 10 scan terdeteksi tanpa perlu geser sudut.
- **SC-003**: Dokumen 10 halaman terekspor kurang dari 10 detik.
- **SC-004**: PDF, DOCX, JPG, dan PNG hasil ekspor terbuka benar di Google Drive/Docs.
- **SC-005**: PDF 5 halaman berisi tulisan dengan ukuran Kecil kurang dari 2 MB.

## Assumptions

- Di luar cakupan: OCR/ambil teks, sinkronisasi cloud, akun, kunci app, watermark, tambah teks, hapus pintar (menebak latar), rilis Play Store, iOS.
- Satu pengguna, satu HP Android 10 ke atas. Tidak butuh Google Play Services.
- Semua edit (sudut, putar, balik, filter, tanda tangan, penghapus) bisa diubah lagi setelah disimpan.
- Foto asli ikut disimpan, jadi ruang yang dipakai kira-kira dua kali lipat.
- File yang diimpor utuh (gambar dari penyimpanan, halaman PDF) juga bisa diatur sudutnya.
- Karena tidak ada cadangan cloud, dokumen hilang kalau app dihapus atau HP rusak. File yang sudah
  disimpan ke Download tetap ada.
