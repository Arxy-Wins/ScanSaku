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

## Versi 1.5
- PDF dari dokumen scan membawa lapisan teks tak terlihat.
- Word punya dua pilihan: "Gambar" (seperti di atas) atau "Teks" (paragraf dari OCR, halaman dipisah
  pergantian halaman).

### Hasil tab Alat
| Alat | Nama file | MIME |
|---|---|---|
| Foto ke PDF, Word ke PDF, Markdown ke PDF, PPT ke PDF, Gabung, Pisah, Kecilkan, Tanda tangan | `<nama hasil>.pdf` | `application/pdf` |
| PDF ke Gambar | `<nama hasil>_01.jpg` / `.png`, … | `image/jpeg`, `image/png` |
| Markdown ke Word, PPT ke Word | `<nama hasil>.docx` | seperti DOCX di atas |
| PDF ke PPT, Word ke PPT | `<nama hasil>.pptx` | `application/vnd.openxmlformats-officedocument.presentationml.presentation` |
| Word ke Markdown | `<nama hasil>.md` | `text/markdown` |
| CSV ke Excel | `<nama hasil>.xlsx` | `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` |
| Excel ke CSV | `<nama hasil>.csv`; banyak sheet: `<nama hasil>_<sheet>.csv` | `text/csv` |
