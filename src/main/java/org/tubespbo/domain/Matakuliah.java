package org.tubespbo.domain;

public class Matakuliah {
    private String kodeMk;
    private String nama;
    private int sks;
    private int idKelas;
    private String tahunAjaran;
    private String semester;

    public Matakuliah(String kodeMk, String nama, int sks, int idKelas, String tahunAjaran, String semester) {
        this.kodeMk = kodeMk;
        this.nama = nama;
        this.sks = sks;
        this.idKelas = idKelas;
        this.tahunAjaran = tahunAjaran;
        this.semester = semester;
    }

    public Matakuliah() { }

    public String getKodeMk() { return kodeMk; }
    public void setKodeMk(String kodeMk) { this.kodeMk = kodeMk; }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }

    public int getSks() { return sks; }
    public void setSks(int sks) { this.sks = sks; }

    public int getIdKelas() { return idKelas; }
    public void setIdKelas(int idKelas) { this.idKelas = idKelas; }

    public String getTahunAjaran() { return tahunAjaran; }
    public void setTahunAjaran(String tahunAjaran) { this.tahunAjaran = tahunAjaran; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }
}
