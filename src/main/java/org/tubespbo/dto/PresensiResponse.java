package org.tubespbo.dto;

public class PresensiResponse {
    public Integer idAbsensi;
    public Integer idKelas;
    public String namaKelas;
    public String nim;
    public String mahasiswa;
    public String matakuliah;
    public String kodeMk;
    public String status;
    public String tanggal;
    public Integer pertemuanKe;
    public String waktuPresensi;

    public PresensiResponse(Integer idAbsensi, Integer idKelas, String namaKelas, String nim, String mahasiswa, String matakuliah, String kodeMk, String status, String tanggal, Integer pertemuanKe, String waktuPresensi) {
        this.idAbsensi = idAbsensi;
        this.idKelas = idKelas;
        this.namaKelas = namaKelas;
        this.nim = nim;
        this.mahasiswa = mahasiswa;
        this.matakuliah = matakuliah;
        this.kodeMk = kodeMk;
        this.status = status;
        this.tanggal = tanggal;
        this.pertemuanKe = pertemuanKe;
        this.waktuPresensi = waktuPresensi;
    }
}
