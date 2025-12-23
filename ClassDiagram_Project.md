### 1\. Abstract Class: User

Kelas induk abstrak yang mendefinisikan atribut dasar pengguna sistem.

* **Atribut (Private):**
    * `username` (String)
    * `password` (String)
* **Method (Public):**
    * `login()`
    * `logout()`
    * `getUsername()` / `setUsername()`
    * `getPassword()` / `setPassword()`

-----

### 2\. Interface: ILihatPresensi

Antarmuka (Interface) yang menyediakan kontrak fungsi untuk melihat presensi.

* **Method:**
    * `lihatPresensi(k: Kelas)`
* **Implementasi:** Diimplementasikan oleh kelas **Admin**, **Dosen**, dan **Mahasiswa**.

-----

### 3\. Class: Admin

Pengelola sistem utama.

* **Inheritance:** Mewarisi **User**.
* **Implements:** Mengimplementasikan **ILihatPresensi**.
* **Method:**
    * `kelolaDataDosen()`
    * `kelolaDataMahasiswa()`
    * `kelolaDataKelas()`
    * `kelolaDataMataKuliah()`
    * `lihatPresensi(k: Kelas)`
    * `perbaikiPresensi(mhs, kelas, tanggal, statusBaru)`
    * `cetakLaporan()`

-----

### 4\. Class: Dosen

Pengajar yang mengelola kegiatan belajar mengajar.

* **Inheritance:** Mewarisi **User**.
* **Implements:** Mengimplementasikan **ILihatPresensi**.
* **Atribut (Private):**
    * `kodeDosen` (String)
    * `nama` (String)
    * `daftarMataKuliah` (List\<MataKuliah\>)
* **Method:**
    * Constructor `Dosen(...)`
    * `inputPresensi(mhs, kelas, status)`
    * `lihatPresensi(k: Kelas)`
    * `cetakRekapKehadiran()`
* **Hubungan:** 1 Dosen mengajar banyak (\*) **Matakuliah**.

-----

### 5\. Class: Mahasiswa

Peserta didik dalam sistem.

* **Inheritance:** Mewarisi **User**.
* **Implements:** Mengimplementasikan **ILihatPresensi**.
* **Atribut (Private):**
    * `nim` (String)
    * `nama` (String)
    * `kelas` (Kelas)
* **Method:**
    * Constructor `Mahasiswa(...)`
    * `absensiOnline(status)`
    * `lihatPresensi(k: Kelas)`
    * `getNim()` / `setNim()`
* **Hubungan:**
    * Banyak (\*) Mahasiswa terdaftar di 1 **Kelas**.
    * Mahasiswa memiliki banyak (\*) data di **Presensi**.

-----

### 6\. Class: Matakuliah

Merepresentasikan mata kuliah yang diajarkan.

* **Atribut (Private):**
    * `idMatkul` (String)
    * `nama` (String)
    * `dosenPengajar` (Dosen)
    * `tanggal` (Date)
    * `kelas` (Kelas)
* **Method:**
    * Constructor `Matakuliah(...)`
    * `info()`
* **Hubungan:**
    * 1 Matakuliah memiliki 1 **Kelas**.
    * 1 Matakuliah memiliki banyak (\*) **Presensi**.

-----

### 7\. Class: Kelas

Wadah yang mengelompokkan mahasiswa dan presensi.

* **Atribut (Private):**
    * `idKelas` (String)
    * `daftarMahasiswa` (List\<Mahasiswa\>)
    * `daftarPresensi` (List\<Presensi\>)
* **Method:**
    * Constructor `Kelas(...)`
    * `tambahPresensi(p)`
    * `getPresensi()`
    * `tambahMahasiswa(m)`
    * `getDaftarMahasiswa()`
    * `getPresensiByTanggal(date)`
    * `getRekapPresensiMahasiswa()`
* **Hubungan:**
    * 1 Kelas terhubung ke 1 **Laporan**.

-----

### 8\. Class: Presensi

Entitas pencatatan kehadiran.

* **Atribut (Private):**
    * `mahasiswa` (Mahasiswa)
    * `mataKuliah` (MataKuliah)
    * `tanggal` (Date)
    * `status` (String)
    * `waktuPresensi` (Time)
* **Method:**
    * Constructor `Presensi(...)`
    * Getter dan Setter untuk tanggal, status, dan waktu.
* **Hubungan:** Menghubungkan **Mahasiswa** dan **Matakuliah**.

-----

### 9\. Class: Laporan

Entitas untuk pembuatan laporan sistem.

* **Atribut (Private):**
    * `kelas` (Kelas)
    * `jenisLaporan` (String)
    * `tanggalLaporan` (Date)
* **Method:**
    * Constructor `Laporan(k: Kelas)`
    * Setter untuk jenis dan tanggal laporan.
    * `tampilkanLaporanHarian(date)`
    * `tampilkanRekapPresensi()`
    * `generatePDF()`: Menghasilkan File output.



### 1. Hubungan & Hierarki Utama

#### **A. Pewarisan (Inheritance)**
Kelas **User** adalah *parent class* (induk) yang bersifat `abstract`. Tiga kelas utama mewarisi atribut (*username, password*) dan method (*login, logout*) dari User:
* **Admin** `extends` User
* **Dosen** `extends` User
* **Mahasiswa** `extends` User

#### **B. Implementasi Interface**
Interface **`ILihatPresensi`** menyediakan kontrak method `lihatPresensi()`. Ini diimplementasikan oleh aktor yang butuh akses data kehadiran:
* **Admin** (Untuk memantau semua kehadiran)
* **Dosen** (Untuk melihat kehadiran di kelas ajarnya)
* **Mahasiswa** (Untuk melihat kehadiran diri sendiri)

---

### 2. Detail Kelas & Asosiasi (Hubungan)

Berikut adalah rincian hubungan spesifik antar kelas:

#### **1. Kelas `Dosen`**
* **Hubungan ke `Matakuliah` (1 to Many):**
    * **Jenis:** Asosiasi.
    * **Penjelasan:** Satu (1) `Dosen` dapat mengampu banyak (*) `Matakuliah`.
    * **Atribut:** Dosen memiliki list `daftarMataKuliah`.
* **Hubungan ke `Presensi` (Dependency/Usage):**
    * **Label:** "mengisi & melihat".
    * **Penjelasan:** Dosen berinteraksi dengan objek `Presensi` untuk melakukan input kehadiran mahasiswa (`inputPresensi`) dan melihat rekapnya.

#### **2. Kelas `Mahasiswa`**
* **Hubungan ke `Kelas` (Many to 1):**
    * **Jenis:** Agregasi (Bagian dari).
    * **Label:** "Terdaftar di".
    * **Penjelasan:** Banyak (*) `Mahasiswa` terdaftar dalam satu (1) `Kelas` spesifik.
* **Hubungan ke `Presensi` (1 to Many):**
    * **Jenis:** Asosiasi.
    * **Penjelasan:** Satu (1) `Mahasiswa` memiliki banyak (*) catatan `Presensi` (untuk setiap pertemuan/tanggal).

#### **3. Kelas `Kelas`**
Ini adalah pusat dari kegiatan belajar.
* **Hubungan ke `Mahasiswa` (1 to Many):**
    * **Jenis:** Agregasi (*Aggregation* - ditandai dengan diamond kosong pada sisi Kelas).
    * **Penjelasan:** Sebuah `Kelas` terdiri dari kumpulan banyak `Mahasiswa`. Jika Kelas dihapus, data Mahasiswa mungkin masih bisa berdiri sendiri (tergantung logika bisnis, namun simbol agregasi menyiratkan hubungan "memiliki").
* **Hubungan ke `Matakuliah` (1 to 1):**
    * **Jenis:** Asosiasi.
    * **Penjelasan:** Satu `Kelas` terikat pada satu `Matakuliah` tertentu (misal: Kelas A untuk Matakuliah Algoritma).
* **Hubungan ke `Presensi` (1 to Many):**
    * **Jenis:** Komposisi/Agregasi.
    * **Penjelasan:** Satu `Kelas` memiliki daftar banyak (*) record `Presensi`.

#### **4. Kelas `Matakuliah`**
* **Hubungan ke `Dosen` (Many to 1):**
    * **Penjelasan:** Setiap `Matakuliah` dipegang oleh satu `Dosen` penanggung jawab.
* **Hubungan ke `Presensi` (1 to Many):**
    * **Penjelasan:** Data `Presensi` mencatat kehadiran untuk satu `Matakuliah` tertentu.

#### **5. Kelas `Presensi`**
Entitas yang menghubungkan 3 pihak:
* **Ke `Mahasiswa` (Many to 1):** Mencatat "Siapa yang hadir".
* **Ke `Matakuliah` (Many to 1):** Mencatat "Hadir di pelajaran apa".
* **Ke `Kelas` (Many to 1):** Mencatat "Di kelas mana".

#### **6. Kelas `Laporan`**
* **Hubungan ke `Kelas` (Dependency/Association):**
    * **Penjelasan:** Objek `Laporan` dibentuk berdasarkan data dari sebuah `Kelas`. Laporan membutuhkan data `Kelas` untuk men-generate rekapitulasi kehadiran (method `generatePDF` atau `tampilkanRekapPresensi`).

---

### Ringkasan Kardinalitas (Simbol Angka di Garis)
* **Dosen (1) ──── (*) Matakuliah** : 1 Dosen mengajar banyak Matkul.
* **Kelas (1) ──── (*) Mahasiswa** : 1 Kelas berisi banyak Mahasiswa.
* **Kelas (1) ──── (*) Presensi** : 1 Kelas memiliki banyak data Presensi.
* **Mahasiswa (1) ──── (*) Presensi** : 1 Mahasiswa punya banyak riwayat Presensi.
* **Matakuliah (1) ──── (1) Kelas** : 1 Matkul dijalankan di 1 Kelas (dalam konteks diagram ini).