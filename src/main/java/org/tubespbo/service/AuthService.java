package org.tubespbo.service;

import org.tubespbo.dto.LoginResponse;
import org.tubespbo.exception.DuplicateUsernameException;
import org.tubespbo.repository.AdminRepository;
import org.tubespbo.repository.DosenRepository;
import org.tubespbo.repository.MahasiswaRepository;

import java.util.Optional;
import org.tubespbo.domain.Dosen;
import org.tubespbo.domain.Mahasiswa;

public class AuthService {

    private final AdminRepository adminRepository;
    private final DosenRepository dosenRepository;
    private final MahasiswaRepository mahasiswaRepository;

    public AuthService(AdminRepository adminRepository,
                       DosenRepository dosenRepository,
                       MahasiswaRepository mahasiswaRepository) {
        this.adminRepository = adminRepository;
        this.dosenRepository = dosenRepository;
        this.mahasiswaRepository = mahasiswaRepository;
    }
    public LoginResponse login(String username, String password) {
        // Cek admin
        Optional<LoginResponse> admin = adminRepository
                .findByUsernameAndPassword(username, password)
                .map(a -> new LoginResponse("ADMIN", "admin", a.getUsername()));
        if (admin.isPresent()) {
            return admin.get();
        }

        Optional<LoginResponse> dosen = dosenRepository
                .findByUsernameAndPassword(username, password)
                .map(d -> new LoginResponse("DOSEN", d.getNip(), d.getNama()));
        if (dosen.isPresent()) {
            return dosen.get();
        }

        Optional<LoginResponse> mahasiswa = mahasiswaRepository
                .findByUsernameAndPassword(username, password)
                .map(m -> new LoginResponse("MAHASISWA", m.getNim(), m.getNama()));

        return mahasiswa.orElseThrow(() ->
                new IllegalArgumentException("Username atau password salah"));
    }
    public boolean isUsernameUsed(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }

        boolean usedInAdmin     = adminRepository.existsByUsername(username);
        boolean usedInDosen     = dosenRepository.existsByUsername(username);
        boolean usedInMahasiswa = mahasiswaRepository.existsByUsername(username);

        return usedInAdmin || usedInDosen || usedInMahasiswa;
    }
    
    public void registerDosen(String nip, String namaDosen, String username, String password) {
        ensureUsernameAvailable(username);
        dosenRepository.save(new Dosen(nip, namaDosen, username, password));
    }
    
    public void registerMahasiswa(String nim, String nama, String prodi, String username, String password) {
        ensureUsernameAvailable(username);
        mahasiswaRepository.save(new Mahasiswa(nim, nama, prodi, username, password));
    }
    
    public void ensureUsernameAvailable(String username) {
        if (isUsernameUsed(username)) {
            throw new DuplicateUsernameException(
                    "Username sudah digunakan oleh akun lain. Silakan pilih username yang berbeda.");
        }
    }
}
