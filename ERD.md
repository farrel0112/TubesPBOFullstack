### 1. Entitas: ADMIN
Tabel ini menyimpan data administrator sistem.
* **Primary Key:** `id_admin` (Angka/Integer)
* **Atribut:**
    * `Nama` (Teks)
    * `password` (Teks)
    * `username` (Teks)

---

### 2. Entitas: DOSEN
Tabel ini menyimpan data pengajar.
* **Primary Key:** `nip` (Teks/Varchar - Nomor Induk Pegawai)
* **Atribut:**
    * `nama_dosen` (Teks)
    * `username` (Teks)
    * `password` (Teks)
* **Relasi:** Satu dosen dapat mengajar banyak **Kelas**.

---

### 3. Entitas: Matakuliah
Tabel ini menyimpan daftar mata kuliah yang tersedia.
* **Primary Key:** `kode_mk` (Teks/Varchar)
* **Atribut:**
    * `nama_matakuliah` (Teks)
    * `sks` (Angka)
* **Relasi:** Satu mata kuliah dapat dibuka di banyak **Kelas**.

---

### 4. Entitas: Kelas
Tabel ini menghubungkan Dosen dan Mata Kuliah dalam satu sesi ajar tertentu.
* **Primary Key:** `id_kelas` (Angka/Integer)
* **Foreign Key (Penghubung):**
    * `nip` (Mengambil dari tabel **DOSEN**)
    * `kode_mk` (Mengambil dari tabel **Matakuliah**)
* **Atribut:**
    * `tahun_ajaran` (Teks)
    * `semester` (Teks)
* **Relasi:**
    * Memiliki hubungan ke tabel **Presensi** (Dicatat di presensi).
    * Memiliki hubungan ke tabel **MAHASISWA** (Mahasiswa terdaftar di kelas).

---

### 5. Entitas: MAHASISWA
Tabel ini menyimpan data mahasiswa.
* **Primary Key:** `nim` (Teks/Varchar - Nomor Induk Mahasiswa)
* **Atribut:**
    * `nama_mahasiswa` (Teks)
    * `prodi` (Teks - Program Studi)
    * `username` (Teks)
* **Relasi:**
    * Mahasiswa terdaftar di **Kelas**.
    * Mahasiswa memiliki data di **Presensi**.

---

### 6. Entitas: Presensi
Tabel ini mencatat kehadiran mahasiswa dalam suatu kelas.
* **Primary Key:** `id_absensi` (Angka/Integer)
* **Foreign Key (Penghubung):**
    * `id_kelas` (Mengambil dari tabel **Kelas**)
    * `nim` (Mengambil dari tabel **MAHASISWA**)
* **Atribut:**
    * `status` (Pilihan: 'Hadir', 'Izin', 'Alfa')
    * `tanggal` (Tanggal/Date)
    * `pertemuan_ke` (Angka)