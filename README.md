# Sistem Pendukung Keputusan Penilaian Kinerja Pegawai Menggunakan Metode ARAS

Aplikasi desktop Sistem Pendukung Keputusan (SPK) untuk membantu proses penilaian kinerja pegawai kelurahan menggunakan metode **Additive Ratio Assessment (ARAS)**.

## Teknologi
- Java 21
- JavaFX 21
- SQLite
- Maven

## Fitur Aplikasi
- Manajemen data pegawai
- Manajemen periode penilaian
- Pengelolaan kriteria dan subkriteria
- Pengelolaan absensi harian
- Penilaian kemampuan teknis
- Penilaian kedisiplinan
- Penilaian kualitas pelayanan
- Penilaian kerja sama tim
- Pengolahan data penilaian
- Perhitungan menggunakan metode ARAS
- Pemeringkatan hasil penilaian
- Ekspor hasil perhitungan ke PDF

## Database
Aplikasi menggunakan SQLite sebagai database lokal.

Database awal tersedia pada:
- `database/aras_spk.db`
- `src/main/resources/db/aras_spk.db`

Saat aplikasi pertama kali dijalankan, database awal akan disalin secara otomatis ke direktori penyimpanan lokal pengguna jika belum tersedia.

## Cara Menjalankan Aplikasi Windows

1. Buka bagian **Releases** pada repository ini.
2. Unduh `SPK-ARAS-Windows.zip`.
3. Ekstrak file ZIP.
4. Buka folder `SPK-ARAS`.
5. Jalankan `SPK-ARAS.exe`.
6. Login menggunakan akun berikut:

    - Username: `kelurahan`
    - Password: `kelurahan12345`

Tidak diperlukan instalasi Java atau konfigurasi database secara manual.

## Source Code
Source code aplikasi tersedia pada repository ini dan dapat dikembangkan menggunakan IntelliJ IDEA atau IDE Java lainnya yang mendukung Maven.

## Metode
Metode pengambilan keputusan yang digunakan adalah **Additive Ratio Assessment (ARAS)**.
