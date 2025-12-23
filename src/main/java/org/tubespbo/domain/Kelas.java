package org.tubespbo.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Wadah yang mengelompokkan mahasiswa dan presensi.
 */
public class Kelas {
    private int idKelas;
    private String namaKelas;
    private int angkatan;
    private String prodi;
    private final List<Mahasiswa> daftarMahasiswa = new ArrayList<>();
    private final List<Presensi> daftarPresensi = new ArrayList<>();

    public Kelas(int idKelas, String namaKelas, int angkatan, String prodi) {
        this.idKelas = idKelas;
        this.namaKelas = namaKelas;
        this.angkatan = angkatan;
        this.prodi = prodi;
    }

    public void tambahPresensi(Presensi presensi) {
        if (presensi != null) {
            daftarPresensi.add(presensi);
        }
    }

    public List<Presensi> getPresensi() {
        return Collections.unmodifiableList(daftarPresensi);
    }

    public void tambahMahasiswa(Mahasiswa mahasiswa) {
        if (mahasiswa != null && !daftarMahasiswa.contains(mahasiswa)) {
            daftarMahasiswa.add(mahasiswa);
            mahasiswa.setKelas(this);
        }
    }

    public List<Mahasiswa> getDaftarMahasiswa() {
        return Collections.unmodifiableList(daftarMahasiswa);
    }

    public List<Presensi> getPresensiByTanggal(LocalDate tanggal) {
        return daftarPresensi.stream()
                .filter(p -> Objects.equals(p.getTanggal(), tanggal))
                .toList();
    }

    public Map<String, Long> getRekapPresensiMahasiswa() {
        return daftarPresensi.stream()
                .filter(p -> p.getMahasiswa() != null)
                .collect(Collectors.groupingBy(p -> p.getMahasiswa().getNim(), Collectors.counting()));
    }

    public int getIdKelas() {
        return idKelas;
    }

    public void setIdKelas(int idKelas) {
        this.idKelas = idKelas;
    }

    public String getNamaKelas() {
        return namaKelas;
    }

    public void setNamaKelas(String tahunAjaran) {
        this.namaKelas = tahunAjaran;
    }

    public int angkatan() {
        return angkatan;
    }

    public void setAngkatan(int angkatan) {
        this.angkatan = angkatan;
    }
    
    public int getAngkatan() {
        return angkatan;
    }
    
    public String getProdi() {
        return prodi;
    }

    public void setProdi(String prodi) {
        this.prodi = prodi;
    }
}
