package org.tubespbo.service;

import org.tubespbo.domain.PresensiStatus;
import org.tubespbo.dto.PresensiInputRequest;
import org.tubespbo.dto.PresensiResponse;
import org.tubespbo.repository.PresensiRepository;

import java.time.LocalDate;
import java.util.List;
import org.tubespbo.dto.LaporanPresensiRow;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.io.ByteArrayOutputStream;
import java.awt.Color;
import org.tubespbo.repository.KelasRepository;

public class PresensiService {
    private final PresensiRepository presensiRepository;
    private final KelasRepository kelasRepository;

    public PresensiService(PresensiRepository presensiRepository, KelasRepository kelasRepository) {
        this.presensiRepository = presensiRepository;
        this.kelasRepository = kelasRepository;
    }

    public PresensiResponse inputOlehDosen(PresensiInputRequest request) {
        validateInput(request);
        PresensiStatus status = parseStatus(request.status);
        LocalDate tanggal = request.tanggal != null ? LocalDate.parse(request.tanggal) : LocalDate.now();
        return presensiRepository.insertOrUpdate(request.idKelas, request.kodeMk, request.nim, status, tanggal, request.pertemuanKe);
    }

    public PresensiResponse inputOlehMahasiswa(PresensiInputRequest request) {
        validateInput(request);
        PresensiStatus status = parseStatus(request.status);
        LocalDate tanggal = request.tanggal != null ? LocalDate.parse(request.tanggal) : LocalDate.now();
        return presensiRepository.insertOrUpdate(request.idKelas, request.kodeMk, request.nim,  status, tanggal, request.pertemuanKe);
    }
    
    public List<LaporanPresensiRow> getLaporanPresensi(
            int idKelas,
            LocalDate from,
            LocalDate to
    ) {
        return presensiRepository.findLaporan(idKelas, from, to);
    }
    
    public String getNamaKelas(int idKelas) {
        return kelasRepository.findNamaKelasById(idKelas);
    }

    public byte[] generateLaporanPdf(String namaKelas, LocalDate from, LocalDate to, List<LaporanPresensiRow> data) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Document doc = new Document(PageSize.A4, 36, 36, 54, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            // =========================
            // LOGO + HEADER
            // =========================
            Image logo = Image.getInstance(
                getClass().getClassLoader()
                    .getResource("Telkom-University-Logo.png")
            );
            logo.scaleToFit(80, 80);
            logo.setAlignment(Image.ALIGN_CENTER);
            doc.add(logo);

            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
            Paragraph title = new Paragraph(
                "LAPORAN ABSENSI MAHASISWA", titleFont
            );
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(10);
            doc.add(title);

            Font subtitleFont = new Font(Font.HELVETICA, 11);
            Paragraph subtitle = new Paragraph(
                "Universitas Telkom\n\n", subtitleFont
            );
            subtitle.setAlignment(Element.ALIGN_CENTER);
            doc.add(subtitle);

            // =========================
            // INFO LAPORAN
            // =========================
            Font infoFont = new Font(Font.HELVETICA, 10);
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(15);

            infoTable.addCell(infoCell("Kelas"));
            infoTable.addCell(infoCell(namaKelas));
            
            infoTable.addCell(infoCell("Periode"));
            infoTable.addCell(infoCell(from + " s/d " + to));

            infoTable.addCell(infoCell("Tanggal Cetak"));
            infoTable.addCell(infoCell(java.time.LocalDate.now().toString()));

            doc.add(infoTable);

            // =========================
            // TABEL ABSENSI
            // =========================
            PdfPTable table = new PdfPTable(7);
            table.setWidthPercentage(100);
            table.setWidths(new int[]{1, 4, 2, 2, 3, 3, 2});

            Font headerFont = new Font(Font.HELVETICA, 10, Font.BOLD);
            Color headerBg = new Color(220, 220, 220);

            table.addCell(headerCell("ID Absensi", headerFont, headerBg));
            table.addCell(headerCell("Nama Mahasiswa", headerFont, headerBg));
            table.addCell(headerCell("Pertemuan", headerFont, headerBg));
            table.addCell(headerCell("Status", headerFont, headerBg));
            table.addCell(headerCell("Mata Kuliah", headerFont, headerBg));
            table.addCell(headerCell("Dosen Pengampu", headerFont, headerBg));
            table.addCell(headerCell("Tanggal", headerFont, headerBg));

            for (LaporanPresensiRow row : data) {
                table.addCell(String.valueOf(row.idAbsensi()));
                table.addCell(row.namaMahasiswa());
                table.addCell(String.valueOf(row.pertemuanKe()));
                table.addCell(row.status());
                table.addCell(row.namaMk());
                table.addCell(row.namaDosen());
                table.addCell(row.tanggal());
            }
            doc.add(table);

            // =========================
            // FOOTER
            // =========================
            Paragraph footer = new Paragraph(
                "\nDicetak melalui Sistem Absensi TELU",
                new Font(Font.HELVETICA, 9, Font.ITALIC)
            );
            footer.setAlignment(Element.ALIGN_RIGHT);
            doc.add(footer);

            doc.close();
            return out.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Gagal generate PDF laporan", e);
        }
    }
    
    private PdfPCell infoCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(4);
        return cell;
    }

    private PdfPCell headerCell(String text, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(6);
        return cell;
    }

    public boolean perbaikiStatus(int idAbsensi, String statusBaru) {
        PresensiStatus status = parseStatus(statusBaru);
        return presensiRepository.updateStatus(idAbsensi, status);
    }

    public List<PresensiResponse> rekap(Integer idKelas, LocalDate tanggal) {
        return presensiRepository.findByKelasAndDate(idKelas, tanggal);
    }

    public List<PresensiResponse> rekapByMatakuliah(
            String kodeMk,
            LocalDate tanggal
    ) {
        if (kodeMk == null || tanggal == null) {
            throw new IllegalArgumentException("Mata kuliah dan tanggal wajib diisi");
        }
        return presensiRepository.findRekapByMatakuliah(kodeMk, tanggal);
    }
    
    public List<PresensiResponse> findRekap(String nim, Integer idKelas, LocalDate tanggal) {
        if (nim != null && !nim.isEmpty() && idKelas != null && tanggal != null) {
            return presensiRepository.findByNimAndKelasAndTanggal(nim, idKelas, tanggal);
        }
        return presensiRepository.findByKelasAndDate(idKelas, tanggal);
    }

    public List<PresensiResponse> findAllPresensi() {
        return presensiRepository.findAllPresensi();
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
