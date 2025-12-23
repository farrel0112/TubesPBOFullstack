package org.tubespbo.service;

import org.tubespbo.domain.Dosen;
import org.tubespbo.repository.DosenRepository;

import java.util.List;

public class DosenService {
    private final DosenRepository dosenRepository;

    public DosenService(DosenRepository dosenRepository) {
        this.dosenRepository = dosenRepository;
    }

    public List<Dosen> list() {
        return dosenRepository.findAll();
    }

    public Dosen create(Dosen dosen) {
        return dosenRepository.save(dosen);
    }

    public boolean update(Dosen dosen) {
        return dosenRepository.update(dosen);
    }

    public boolean delete(String nip) {
        return dosenRepository.delete(nip);
    }
}
