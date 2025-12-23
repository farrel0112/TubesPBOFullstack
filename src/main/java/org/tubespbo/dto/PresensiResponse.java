package org.tubespbo.dto;

public class PresensiResponse {
    public Integer idAbsensi;
    public Integer idKelas;
    public String nim;
    public String status;
    public String tanggal;
    public Integer pertemuanKe;
    public String waktuPresensi;

    public PresensiResponse(Integer idAbsensi, Integer idKelas, String nim, String status, String tanggal, Integer pertemuanKe, String waktuPresensi) {
        this.idAbsensi = idAbsensi;
        this.idKelas = idKelas;
        this.nim = nim;
        this.status = status;
        this.tanggal = tanggal;
        this.pertemuanKe = pertemuanKe;
        this.waktuPresensi = waktuPresensi;
    }
}
