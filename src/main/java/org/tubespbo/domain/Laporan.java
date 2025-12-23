package org.tubespbo.domain;

import java.time.LocalDate;

/**
 * Entitas untuk pembuatan laporan sistem.
 */
public class Laporan {
    private Kelas kelas;
    private String jenisLaporan;
    private LocalDate tanggalLaporan;

    public Laporan(Kelas kelas) {
        this.kelas = kelas;
    }

    public void setJenisLaporan(String jenisLaporan) {
        this.jenisLaporan = jenisLaporan;
    }

    public void setTanggalLaporan(LocalDate tanggalLaporan) {
        this.tanggalLaporan = tanggalLaporan;
    }

    public void tampilkanLaporanHarian(LocalDate date) {
        // Placeholder: menampilkan laporan harian.
    }

    public void tampilkanRekapPresensi() {
        // Placeholder: menampilkan rekap presensi kelas.
    }

    public void generatePDF() {
        // Placeholder: logika generate PDF.
    }

    public Kelas getKelas() {
        return kelas;
    }

    public String getJenisLaporan() {
        return jenisLaporan;
    }

    public LocalDate getTanggalLaporan() {
        return tanggalLaporan;
    }
}
