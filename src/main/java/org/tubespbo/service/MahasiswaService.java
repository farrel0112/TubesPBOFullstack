package org.tubespbo.service;

import org.tubespbo.domain.Mahasiswa;
import org.tubespbo.repository.MahasiswaRepository;

import java.util.List;

public class MahasiswaService {
    private final MahasiswaRepository mahasiswaRepository;

    public MahasiswaService(MahasiswaRepository mahasiswaRepository) {
        this.mahasiswaRepository = mahasiswaRepository;
    }

    public List<Mahasiswa> list() {
        return mahasiswaRepository.findAll();
    }

    public Mahasiswa create(Mahasiswa mahasiswa) {
        return mahasiswaRepository.save(mahasiswa);
    }

    public boolean update(Mahasiswa mahasiswa) {
        return mahasiswaRepository.update(mahasiswa);
    }

    public boolean delete(String nim) {
        return mahasiswaRepository.delete(nim);
    }
}
