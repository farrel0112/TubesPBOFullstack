package org.tubespbo.domain;

/**
 * Pengelola sistem utama.
 */
public class Admin extends User implements ILihatPresensi {
    public Admin(String username, String password) {
        super(username, password);
    }

    public void kelolaDataDosen() {
        // Placeholder untuk manajemen data dosen.
    }

    public void kelolaDataMahasiswa() {
        // Placeholder untuk manajemen data mahasiswa.
    }

    public void kelolaDataKelas() {
        // Placeholder untuk manajemen data kelas.
    }

    public void kelolaDataMataKuliah() {
        // Placeholder untuk manajemen data mata kuliah.
    }

    @Override
    public void lihatPresensi(Kelas kelas) {
        if (kelas != null) {
            System.out.println("Admin melihat presensi kelas: " + kelas.getIdKelas());
        }
    }

    public void perbaikiPresensi(Presensi presensi, PresensiStatus statusBaru) {
        if (presensi != null && statusBaru != null) {
            presensi.setStatus(statusBaru);
        }
    }

    public void cetakLaporan() {
        // Placeholder untuk pencetakan laporan.
    }
}
