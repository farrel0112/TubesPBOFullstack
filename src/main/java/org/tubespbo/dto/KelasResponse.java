package org.tubespbo.dto;

public class KelasResponse {
    public Integer idKelas;
    public String namaKelas;
    public Integer angkatan;
    public String prodi;

    public KelasResponse(Integer idKelas, String namaKelas, Integer angkatan, String prodi) {
        this.idKelas = idKelas;
        this.namaKelas = namaKelas;
        this.angkatan = angkatan;
        this.prodi = prodi;
    }
}
