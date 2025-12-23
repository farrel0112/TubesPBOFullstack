package org.tubespbo.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Dosen extends User implements ILihatPresensi {
    private String nip;
    private String nama;
    private final List<Matakuliah> daftarMataKuliah = new ArrayList<>();

    public Dosen(String username, String password, String nip, String nama) {
        super(username, password);
        this.nip = nip;
        this.nama = nama;
    }

    public Presensi inputPresensi(Mahasiswa mahasiswa, Kelas kelas, PresensiStatus status) {
        Presensi presensi = new Presensi(mahasiswa, null, LocalDate.now(), status, LocalTime.now());
        if (kelas != null) {
            kelas.tambahPresensi(presensi);
        }
        return presensi;
    }

    @Override
    public void lihatPresensi(Kelas kelas) {
        if (kelas != null) {
            System.out.println("Dosen melihat presensi kelas: " + kelas.getIdKelas());
        }
    }

    public void cetakRekapKehadiran() {
        // Placeholder untuk rekap kehadiran.
    }

    public String getNip() {
        return nip;
    }

    public void setNip(String nip) {
        this.nip = nip;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public List<Matakuliah> getDaftarMataKuliah() {
        return Collections.unmodifiableList(daftarMataKuliah);
    }

    public void tambahMataKuliah(Matakuliah mataKuliah) {
        if (mataKuliah != null) {
            daftarMataKuliah.add(mataKuliah);
        }
    }
}
