package org.tubespbo.service;

import org.tubespbo.dto.KelasResponse;
import org.tubespbo.repository.KelasRepository;

import java.util.List;
import org.tubespbo.domain.Kelas;
import org.tubespbo.dto.KelasRequest;

public class KelasService {
    private final KelasRepository kelasRepository;

    public KelasService(KelasRepository kelasRepository) {
        this.kelasRepository = kelasRepository;
    }

    
    public boolean update(int idKelas, KelasRequest request) {
        Kelas kelas = new Kelas(
                idKelas,
                request.namaKelas,
                request.angkatan,
                request.prodi
        );
        return kelasRepository.update(kelas);
    }

    public boolean delete(int idKelas) {
        return kelasRepository.delete(idKelas);
    }

    public KelasResponse create(KelasRequest req) {
        return kelasRepository.create(
            req.namaKelas,
            req.angkatan,
            req.prodi
        );
    }


    public List<KelasResponse> list() {
        return kelasRepository.findAll();
    }
}
