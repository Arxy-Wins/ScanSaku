# Kontrak File Ekspor

Semua hasil memakai edit tiap halaman (sudut, penghapus, filter, tanda tangan, balik, putaran) dan urutan
halaman saat itu. Resolusi dan kualitas JPEG mengikuti pilihan ukuran di `../research.md` nomor 7.

| Format | Nama file | Isi | MIME |
|---|---|---|---|
| PDF | `<nama>.pdf` | Satu gambar per halaman; halaman berbentuk sama dengan gambar, sisi panjang 842 pt (A4), tanpa bidang putih | `application/pdf` |
| DOCX | `<nama>.docx` | A4, satu gambar per halaman, proporsi terjaga | `application/vnd.openxmlformats-officedocument.wordprocessingml.document` |
| JPG | `<nama>_01.jpg`, `_02`, … | satu file per halaman | `image/jpeg` |
| PNG | `<nama>_01.png`, `_02`, … | satu file per halaman | `image/png` |

- Halaman KTP: A4 putih, depan di atas dan belakang di bawah, masing-masing 85,6 x 53,98 mm.
- Karakter `/ \ : * ? " < > |` pada nama diganti `_`.
- Nama sudah ada di Download → Android menambah nomor, file lama tidak ditimpa.
- Ekspor gagal → tidak meninggalkan file setengah jadi.
