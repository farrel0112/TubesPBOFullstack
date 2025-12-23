package org.tubespbo.domain;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Mahasiswa sebagai aktor pengguna sistem.
 */
public class Mahasiswa extends User implements ILihatPresensi {
    private String nim;
    private String nama;
    private String prodi;
    private Kelas kelas;
    private Integer idKelas; // optional linkage to DB kelas

    public Mahasiswa(String username, String password, String nim, String nama, String prodi) {
        super(username, password);
        this.nim = nim;
        this.nama = nama;
        this.prodi = prodi;
    }

    public Presensi absensiOnline(PresensiStatus status) {
        return new Presensi(this, null, LocalDate.now(), status, LocalTime.now());
    }

    @Override
    public void lihatPresensi(Kelas kelas) {
        // Placeholder: tampilkan ringkasan presensi untuk kelas terkait.
        if (kelas != null) {
            System.out.println("Melihat presensi untuk kelas: " + kelas.getIdKelas());
        }
    }

    public String getNim() {
        return nim;
    }

    public void setNim(String nim) {
        this.nim = nim;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public String getProdi() {
        return prodi;
    }

    public void setProdi(String prodi) {
        this.prodi = prodi;
    }

    public Kelas getKelas() {
        return kelas;
    }

    public void setKelas(Kelas kelas) {
        this.kelas = kelas;
    }

    public Integer getIdKelas() {
        return idKelas;
    }

    public void setIdKelas(Integer idKelas) {
        this.idKelas = idKelas;
    }
}
