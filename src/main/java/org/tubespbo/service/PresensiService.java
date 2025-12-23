package org.tubespbo.service;

import org.tubespbo.domain.PresensiStatus;
import org.tubespbo.dto.PresensiInputRequest;
import org.tubespbo.dto.PresensiResponse;
import org.tubespbo.repository.PresensiRepository;

import java.time.LocalDate;
import java.util.List;

public class PresensiService {
    private final PresensiRepository presensiRepository;

    public PresensiService(PresensiRepository presensiRepository) {
        this.presensiRepository = presensiRepository;
    }

    public PresensiResponse inputOlehDosen(PresensiInputRequest request) {
        validateInput(request);
        PresensiStatus status = parseStatus(request.status);
        LocalDate tanggal = request.tanggal != null ? LocalDate.parse(request.tanggal) : LocalDate.now();
        return presensiRepository.insertOrUpdate(request.idKelas, request.nim, status, tanggal, request.pertemuanKe);
    }

    public PresensiResponse inputOlehMahasiswa(PresensiInputRequest request) {
        validateInput(request);
        PresensiStatus status = parseStatus(request.status);
        LocalDate tanggal = request.tanggal != null ? LocalDate.parse(request.tanggal) : LocalDate.now();
        return presensiRepository.insertOrUpdate(request.idKelas, request.nim, status, tanggal, request.pertemuanKe);
    }

    public boolean perbaikiStatus(int idAbsensi, String statusBaru) {
        PresensiStatus status = parseStatus(statusBaru);
        return presensiRepository.updateStatus(idAbsensi, status);
    }

    public List<PresensiResponse> rekap(Integer idKelas, String tanggalStr) {
        LocalDate tanggal = tanggalStr != null ? LocalDate.parse(tanggalStr) : null;
        return presensiRepository.findByKelasAndDate(idKelas, tanggal);
    }

    public List<PresensiResponse> riwayat(String nim) {
        return presensiRepository.findByNim(nim);
    }

    private void validateInput(PresensiInputRequest request) {
        if (request.idKelas == null || request.nim == null || request.pertemuanKe == null || request.status == null) {
            throw new IllegalArgumentException("idKelas, nim, pertemuanKe, dan status wajib diisi");
        }
    }

    private PresensiStatus parseStatus(String status) {
        if (status == null) {
            throw new IllegalArgumentException("Status presensi wajib diisi");
        }
        return switch (status.trim().toLowerCase()) {
            case "hadir" -> PresensiStatus.HADIR;
            case "izin" -> PresensiStatus.IZIN;
            case "alfa" -> PresensiStatus.ALFA;
            default -> throw new IllegalArgumentException("Status tidak valid. Gunakan: Hadir, Izin, Alfa");
        };
    }
}
