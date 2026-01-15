package org.tubespbo.service;

import org.tubespbo.domain.Matakuliah;
import org.tubespbo.repository.MatakuliahRepository;
import org.tubespbo.repository.MatakuliahDosenRepository;

import java.util.List;

public class MatakuliahService {

    private final MatakuliahRepository matakuliahRepository;
    private final MatakuliahDosenRepository matakuliahDosenRepository;

    public MatakuliahService(MatakuliahRepository matakuliahRepository,
                             MatakuliahDosenRepository matakuliahDosenRepository) {
        this.matakuliahRepository = matakuliahRepository;
        this.matakuliahDosenRepository = matakuliahDosenRepository;
    }

    // ---------------- CREATE ----------------
    public Matakuliah create(Matakuliah mk, List<String> nips) {

        // Simpan MK
        matakuliahRepository.save(mk);

        // Simpan relasi ke dosen
        for (String nip : nips) {
            matakuliahDosenRepository.insert(mk.getKodeMk(), nip);
        }

        return mk;
    }
    
    public List<Matakuliah> findByKelas(int idKelas) {
        return matakuliahRepository.findByKelas(idKelas);
    }
    
    public List<Matakuliah> listUntukUser(String role, String nip, Integer idKelas) {

        // DOSEN → hanya MK yang dia ajar
        if ("DOSEN".equals(role)) {
            return matakuliahRepository.findByDosen(nip);
        }

        // ADMIN → SEMUA matakuliah (INI YANG KURANG)
        if ("ADMIN".equals(role)) {
            return matakuliahRepository.findAllMatkul();
        }

        // MAHASISWA → berdasarkan kelas
        if (idKelas != null) {
            return matakuliahRepository.findByKelas(idKelas);
        }

        // fallback aman
        return List.of();
    }

    public List<Matakuliah> getByDosenAndKelas(String nip, int idKelas) {
        if (nip == null || nip.isBlank()) {
            throw new IllegalArgumentException("NIP dosen tidak valid");
        }
        if (idKelas <= 0) {
            throw new IllegalArgumentException("ID kelas tidak valid");
        }

        return matakuliahRepository.findByDosenAndKelas(nip, idKelas);
    }
    
    // ---------------- UPDATE ----------------
    public boolean update(Matakuliah mk, List<String> nips) {

        boolean ok = matakuliahRepository.update(mk);
        if (!ok) return false;

        // Hapus semua dosen sebelumnya
        matakuliahDosenRepository.deleteByKodeMk(mk.getKodeMk());

        // Tambahkan dosen baru
        if (nips != null) {
            for (String nip : nips) {
                matakuliahDosenRepository.insert(mk.getKodeMk(), nip);
            }
        }

        return true;
    }

    // ---------------- DELETE ----------------
    public boolean delete(String kodeMk) {
        // Hapus relasi dosen dulu (FK safe)
        matakuliahDosenRepository.deleteByKodeMk(kodeMk);
        return matakuliahRepository.delete(kodeMk);
    }

    // ---------------- LIST ----------------
    public List<Matakuliah> list() {
        return matakuliahRepository.findAll();
    }

    // ---------------- GET DOSEN ----------------
    public List<String> getDosenForMatakuliah(String kodeMk) {
        return matakuliahDosenRepository.findNipsByKodeMk(kodeMk);
    }
}
