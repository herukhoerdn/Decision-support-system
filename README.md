# Sistem Pendukung Keputusan Penilaian Kinerja Pegawai Kelurahan Menggunakan Metode ARAS

Aplikasi desktop Sistem Pendukung Keputusan (SPK) untuk membantu proses penilaian dan pemeringkatan kinerja pegawai kelurahan menggunakan metode **Additive Ratio Assessment (ARAS)**.

## Teknologi yang Digunakan
- Java 21
- JavaFX 21
- SQLite
- Maven

## Fitur Aplikasi

1. **Login** – Membatasi akses aplikasi melalui autentikasi username dan password.

2. **Menu Utama** – Menyediakan navigasi untuk mengakses seluruh fitur pengelolaan dan penilaian.

3. **Data Pegawai** – Mengelola informasi pegawai yang menjadi alternatif dalam proses penilaian kinerja.

4. **Data Periode** – Mengatur periode penilaian dan jumlah hari kerja efektif.

5. **Data Kriteria (Bobot ROC)** – Mengelola lima kriteria penilaian, jenis atribut, bobot ROC, dan sumber data kriteria.

6. **Data Sub-Kriteria** – Mengatur konversi predikat atau kategori penilaian menjadi nilai numerik.

7. **C1 – Absensi Harian & Rekap** – Mencatat kehadiran pegawai dan menghitung nilai absensi berdasarkan kehadiran serta hari kerja efektif.

8. **C2 – Kemampuan Teknis** – Menilai empat aspek keterampilan teknis pegawai dan menentukan nilai akhir berdasarkan predikat yang paling sering muncul (modus).

9. **C3 & C4 – Kedisiplinan dan Kualitas Pelayanan** – Menginput penilaian kedisiplinan dan kualitas pelayanan berdasarkan predikat yang dikonversi menjadi nilai numerik.

10. **C5 – Kerja Sama Tim & Kegiatan Sosial** – Mengelola kegiatan sosial, mencatat kehadiran pegawai, dan menghitung nilai kerja sama tim.

11. **Pengolahan Data (Konversi C1–C5)** – Menampilkan bobot ROC dan hasil konversi seluruh nilai kriteria menjadi matriks keputusan yang siap dihitung.

12. **Perhitungan & Hasil ARAS** – Menjalankan tahapan perhitungan metode ARAS, menampilkan nilai akhir, peringkat, kategori kinerja, serta riwayat hasil perhitungan.

13. **Output Laporan PDF** – Menghasilkan laporan yang berisi tahapan perhitungan, hasil pemeringkatan, kategori kinerja, dan kesimpulan akhir.

## Panduan Instalasi dan Penggunaan

Aplikasi tersedia dalam bentuk file ZIP yang berisi executable (.exe), runtime, dan database SQLite.

Langkah menjalankan aplikasi:
1. Unduh file **SPK-ARAS-Windows.zip** melalui [GitHub Releases](https://github.com/herukhoerdn/Decision-support-system/releases/tag/v1.0.0).
2. Ekstrak file ZIP menggunakan Windows Explorer atau WinRAR.
3. Buka folder hasil ekstraksi `SPK-ARAS`.
4. Jalankan file `SPK-ARAS.exe`.
5. Login menggunakan akun berikut:

   - Username: `kelurahan`
   - Password: `kelurahan12345`

Aplikasi dapat langsung digunakan tanpa instalasi Java maupun konfigurasi database secara manual.

## Database

Aplikasi menggunakan SQLite sebagai database lokal. Database awal disiapkan secara otomatis ketika aplikasi pertama kali dijalankan. Seluruh perubahan data akan tersimpan pada komputer masing-masing pengguna dan tidak tersinkronisasi dengan komputer lain.

## Dokumentasi Proyek

Dokumen pendukung proyek tersedia pada folder [`docs`](./docs), meliputi:
- Laporan/Jurnal penelitian.
- File perhitungan Excel metode ARAS.

## Source Code

Source code aplikasi dapat diakses melalui repository ini:

https://github.com/herukhoerdn/Decision-support-system

## Anggota Kelompok dan Pembagian Tugas

| No. | Nama | Tugas |
|---|---|---|
| 1 | Heru Khoerudin | Pengembangan sistem dan perhitungan Excel |
| 2 | Agfa Revalldy Muhtar | Perhitungan Excel dan Laporan | 
| 3 | Ananda Sahrul Pratama | Laporan dan perhitungan Excel |
| 4 | Dendi Gunawan | Perhitungan Excel dan pengumpulan data |
| 5 | Haura Najla Arifin | PowerPoint dan laporan |
| 6 | Bunga Agestya Setiawan | Laporan dan PowerPoint |

## Metode

Metode pengambilan keputusan yang digunakan adalah **Additive Ratio Assessment (ARAS)**.
