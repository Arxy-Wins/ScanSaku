# Data Model

## Document
| Field | Tipe | Aturan |
|---|---|---|
| id | teks (UUID) | tetap, juga nama folder |
| name | teks | tidak boleh kosong; default `Scan 2026-12-10 14.30` |
| nameIsDefault | boolean | 1.5; true selama nama masih otomatis, jadi boleh diganti judul hasil OCR. Dokumen lama: false |
| createdAt | waktu (epoch ms) | tetap |
| updatedAt | waktu (epoch ms) | berubah setiap dokumen diubah |
| folderId | teks atau kosong | kosong = di luar folder |
| pages | daftar Page | minimal 1; urutan daftar = urutan halaman |

## Page
| Field | Tipe | Aturan |
|---|---|---|
| id | teks (UUID) | tetap |
| type | `NORMAL`, `KTP` | default `NORMAL` |
| sides | daftar Side | `NORMAL` tepat 1; `KTP` tepat 2 (depan, belakang) |
| filter | `ORIGINAL`, `BRIGHT`, `GRAY`, `BLACK_WHITE` | default `ORIGINAL` |
| rotation | 0, 90, 180, 270 | default 0; searah jarum jam, dipakai setelah `mirrored` |
| mirrored | boolean | default false; cermin kiri-kanan, dipakai sebelum `rotation`. Tombol: Putar kanan → `rotation+90`; Putar kiri → `rotation-90`; Balik kiri-kanan → `rotation = 360-rotation`, `mirrored` dibalik; Balik atas-bawah → `rotation = 180-rotation`, `mirrored` dibalik (semua mod 360) |
| signature | Signature atau kosong | tanda tangan pertama |
| moreSignatures | daftar Signature | tanda tangan berikutnya, digambar di atas yang pertama |

## Side
| Field | Tipe | Aturan |
|---|---|---|
| id | teks (UUID) | tetap; nama file foto asli `<id>.jpg` (sebelum dipotong), tidak pernah ditimpa |
| corners | 4 titik (x, y) 0..1 | urutan kiri-atas, kanan-atas, kanan-bawah, kiri-bawah; dalam foto asli |
| strokes | daftar Stroke | coretan penghapus, urut waktu |

## Stroke
| Field | Tipe | Aturan |
|---|---|---|
| points | daftar titik (x, y) 0..1 | dalam koordinat foto asli |
| width | angka 0..1 | relatif terhadap lebar foto asli |

## Signature
| Field | Tipe | Aturan |
|---|---|---|
| fileName | teks | PNG transparan |
| x, y, width | angka 0..1 | pada halaman yang sudah diluruskan, **sebelum** diputar |

## Folder
| Field | Tipe | Aturan |
|---|---|---|
| id | teks (UUID) | tetap |
| name | teks | tidak boleh kosong |

Satu tingkat saja.

## Draft
Isi `draft.json`. Paling banyak satu draf.

| Field | Tipe | Aturan |
|---|---|---|
| targetDocumentId | teks atau kosong | kosong = dokumen baru; terisi = "Tambah halaman" ke dokumen itu |
| mode | `SINGLE`, `MULTI`, `KTP` | mode kamera saat difoto |
| pages | daftar Page | halaman `KTP` di draf boleh baru punya 1 sisi; saat disimpan harus 2 |

## PageText (1.5)
| Field | Tipe | Aturan |
|---|---|---|
| editKey | teks | sidik edit halaman saat dibaca; tidak cocok = teks diabaikan dan dibaca ulang |
| lines | daftar baris | tiap baris berisi kata dengan kotak (x, y, lebar, tinggi) 0..1 pada halaman jadi |

## FileItem (1.5, hasil tab Alat dan file dari penyimpanan)
| Field | Tipe | Aturan |
|---|---|---|
| id | teks (UUID) | tetap, juga nama folder |
| name | teks | tidak boleh kosong; tanpa ekstensi |
| extension | `pdf`, `jpg`, `png`, `doc`, `docx`, `md`, `xls`, `xlsx`, `ppt`, `pptx`, `csv` | tetap |
| createdAt, updatedAt | waktu (epoch ms) | |
| folderId | teks atau kosong | kosong = di luar folder |

Konversi yang menghasilkan banyak file (PDF ke Gambar, Excel ke CSV) membuat satu FileItem per file.

## SignerCertificate (1.5)
Tidak disimpan sebagai berkas. Satu entri Android Keystore dengan alias tetap; pemilik, penerbit, dan masa berlaku dibaca dari rantai sertifikat di Keystore. Menghapus sertifikat menghapus entri itu. Berkas .p12 asal dan sandinya tidak disimpan (`security.md` aturan 17).

## TrustedIssuer (1.5)
Satu berkas sertifikat penerbit (.cer atau .crt) per entri di penyimpanan privat app (`files/trusted/`), bukan di `Documents/ScanSaku` (bukan data pengguna yang harus bertahan). Nama, masa berlaku, dan sidik jari dibaca dari sertifikat. Berkas dibatasi ukurannya dan diperiksa saat dibaca (`security.md` aturan 17).

## Susunan file

```text
Documents/ScanSaku/          # 1.5: penyimpanan bersama, tetap ada setelah app dihapus
├── folders.json
├── documents/<document-id>/
│   ├── doc.json
│   ├── <side-id>.jpg
│   └── <signature-id>.png
└── items/<item-id>/
    ├── item.json
    └── content.<ext>

files/                         # penyimpanan privat app, ikut terhapus bersama app
├── ocr/<document-id>/<page-id>.text.json   # 1.5, dibaca ulang kalau hilang
└── draft/                     # foto yang belum ditekan Selesai
    ├── draft.json
    └── <side-id>.jpg
cache/thumbs/                  # boleh dihapus kapan saja
```

Sampai 1.0, `documents/` dan `folders.json` ada di `files/`. Sejak 1.5 dipindah (FR-080).

## Perubahan keadaan
- Foto diambil → langsung ditulis ke `draft/`.
- Selesai → pindahkan ke `documents/<id>/` (atau tambahkan ke dokumen `targetDocumentId`; kalau dokumennya sudah tidak ada, buat baru) → tulis `doc.json` → hapus draf.
- Keluar dari kamera → konfirmasi → hapus draf. Tidak ada dokumen dibuat.
- App tertutup di tengah jalan → saat dibuka lagi, tawarkan melanjutkan draf.
- Hapus halaman terakhir → konfirmasi hapus dokumen.
- Hapus folder → `folderId` dokumen dan file di dalamnya dikosongkan, lalu folder dihapus.
- Halaman disimpan atau diedit → teks dibaca ulang di belakang layar. Halaman dihapus → teksnya ikut dihapus.
- Konversi → tulis ke file sementara di cache → pindahkan ke `items/<id>/` hanya kalau berhasil.
- `doc.json` dan `folders.json` ditulis ke file sementara lalu diganti nama.
- Gagal menyalin gambar (misal memori penuh) → folder setengah jadi dihapus, draf tetap, tampil pesan.
