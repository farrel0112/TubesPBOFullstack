package org.tubespbo.domain;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Entitas pencatatan kehadiran.
 */
public class Presensi {
    private Mahasiswa mahasiswa;
    private Matakuliah mataKuliah;
    private LocalDate tanggal;
    private PresensiStatus status;
    private LocalTime waktuPresensi;

    public Presensi(Mahasiswa mahasiswa, Matakuliah mataKuliah, LocalDate tanggal, PresensiStatus status, LocalTime waktuPresensi) {
        this.mahasiswa = mahasiswa;
        this.mataKuliah = mataKuliah;
        this.tanggal = tanggal;
        this.status = status;
        this.waktuPresensi = waktuPresensi;
    }

    public Mahasiswa getMahasiswa() {
        return mahasiswa;
    }

    public void setMahasiswa(Mahasiswa mahasiswa) {
        this.mahasiswa = mahasiswa;
    }

    public Matakuliah getMataKuliah() {
        return mataKuliah;
    }

    public void setMataKuliah(Matakuliah mataKuliah) {
        this.mataKuliah = mataKuliah;
    }

    public LocalDate getTanggal() {
        return tanggal;
    }

    public void setTanggal(LocalDate tanggal) {
        this.tanggal = tanggal;
    }

    public PresensiStatus getStatus() {
        return status;
    }

    public void setStatus(PresensiStatus status) {
        this.status = status;
    }

    public LocalTime getWaktuPresensi() {
        return waktuPresensi;
    }

    public void setWaktuPresensi(LocalTime waktuPresensi) {
        this.waktuPresensi = waktuPresensi;
    }
}
