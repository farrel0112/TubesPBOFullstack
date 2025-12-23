package org.tubespbo.dto;

import java.util.List;

public class MatakuliahRequest {
    private String kodeMk;
    private String namaMatakuliah;
    private int sks;
    private int idKelas;
    private String tahunAjaran;
    private String semester;
    private List<String> nips;   // dosen pengampu

    public String getKodeMk() { return kodeMk; }
    public void setKodeMk(String kodeMk) { this.kodeMk = kodeMk; }

    public String getNamaMatakuliah() { return namaMatakuliah; }
    public void setNamaMatakuliah(String namaMatakuliah) { this.namaMatakuliah = namaMatakuliah; }

    public int getSks() { return sks; }
    public void setSks(int sks) { this.sks = sks; }

    public int getIdKelas() { return idKelas; }
    public void setIdKelas(int idKelas) { this.idKelas = idKelas; }

    public String getTahunAjaran() { return tahunAjaran; }
    public void setTahunAjaran(String tahunAjaran) { this.tahunAjaran = tahunAjaran; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public List<String> getNips() { return nips; }
    public void setNips(List<String> nips) { this.nips = nips; }
}
