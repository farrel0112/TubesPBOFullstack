package org.tubespbo.dto;

public class PresensiInputRequest {
    public Integer idKelas;
    public String kodeMk;
    public String nim;
    public String status; // Hadir/Izin/Alfa
    public Integer pertemuanKe;
    public String tanggal; // optional, ISO-8601 yyyy-MM-dd
}
