package org.tubespbo.service;

import org.tubespbo.domain.Dosen;
import org.tubespbo.repository.DosenRepository;

import java.util.List;
import org.tubespbo.dto.KelasResponse;
import org.tubespbo.repository.KelasRepository;

public class DosenService {
    private final DosenRepository dosenRepository;
    private final KelasRepository kelasRepository;

    public DosenService(DosenRepository dosenRepository, KelasRepository kelasRepository) {
        this.dosenRepository = dosenRepository;
        this.kelasRepository = kelasRepository;
    }

    public List<Dosen> list() {
        return dosenRepository.findAll();
    }

    public Dosen create(Dosen dosen) {
        return dosenRepository.save(dosen);
    }
    
    public List<KelasResponse> getKelasYangDiajar(String nip) {
        if (nip == null || nip.isBlank()) {
            throw new IllegalArgumentException("NIP dosen tidak valid");
        }
        return kelasRepository.findByDosen(nip);
    }

    public boolean update(Dosen dosen) {
        return dosenRepository.update(dosen);
    }

    public boolean delete(String nip) {
        return dosenRepository.delete(nip);
    }
}
