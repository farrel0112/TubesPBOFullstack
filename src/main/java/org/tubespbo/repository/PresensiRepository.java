package org.tubespbo.repository;

import org.tubespbo.db.ConnectionProvider;
import org.tubespbo.domain.PresensiStatus;
import org.tubespbo.dto.PresensiResponse;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.tubespbo.dto.LaporanPresensiRow;

public class PresensiRepository {
    private final ConnectionProvider connectionProvider;

    public PresensiRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public PresensiResponse insertOrUpdate(int idKelas, String kode_mk, String nim, PresensiStatus status, LocalDate tanggal, int pertemuanKe) {
        String sql = """
                INSERT INTO presensi (kode_mk, id_kelas, nim, status, tanggal, pertemuan_ke)
                VALUES (?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status = VALUES(status), tanggal = VALUES(tanggal)
                """;
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, kode_mk);
            ps.setInt(2, idKelas);
            ps.setString(3, nim);
            ps.setString(4, status.getDbValue());
            ps.setDate(5, Date.valueOf(tanggal));
            ps.setInt(6, pertemuanKe);
            ps.executeUpdate();
            Integer idAbsensi = findId(connection, kode_mk, nim, pertemuanKe).orElse(null);
            return new PresensiResponse(idAbsensi, idKelas, null, nim, null, null, null, status.getDbValue(), tanggal.toString(), pertemuanKe, LocalDateTime.now().toString());
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal menyimpan presensi", ex);
        }
    }

    public boolean updateStatus(int idAbsensi, PresensiStatus status) {
        String sql = "UPDATE presensi SET status = ? WHERE id_absensi = ?";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, status.getDbValue());
            ps.setInt(2, idAbsensi);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal memperbarui presensi", ex);
        }
    }

    public List<PresensiResponse> findByKelasAndDate(Integer idKelas, LocalDate tanggal) {
        StringBuilder sql = new StringBuilder("""
            SELECT 
                p.id_absensi,
                p.id_kelas,
                k.nama_kelas AS nama_kelas,
                p.nim,
                m.nama_mahasiswa AS mahasiswa,
                mk.nama_mk AS matakuliah,
                p.kode_mk,
                p.status,
                p.tanggal,
                p.pertemuan_ke,
                p.waktu_presensi
            FROM presensi p
            JOIN mahasiswa m ON p.nim = m.nim
            JOIN kelas k ON p.id_kelas = k.id_kelas
            JOIN matakuliah mk ON p.kode_mk = mk.kode_mk
            WHERE 1=1
        """);

        List<Object> params = new ArrayList<>();
        if (idKelas != null) {
            sql.append("AND p.id_kelas = ? ");
            params.add(idKelas);
        }
        if (tanggal != null) {
            sql.append("AND p.tanggal = ? ");
            params.add(Date.valueOf(tanggal));
        }
        sql.append("ORDER BY p.tanggal DESC, p.pertemuan_ke DESC");

        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof Integer intVal) {
                    ps.setInt(i + 1, intVal);
                } else if (param instanceof Date dateVal) {
                    ps.setDate(i + 1, dateVal);
                }
            }
            ResultSet rs = ps.executeQuery();
            List<PresensiResponse> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil rekap presensi", ex);
        }
    }
    
    public List<PresensiResponse> findByNimAndKelasAndTanggal(
        String nim, Integer idKelas, LocalDate tanggal) {

        String sql = """
            SELECT
                p.id_absensi,
                p.id_kelas,
                p.nim,
                mk.nama_mk AS matakuliah,
                m.nama_mahasiswa AS mahasiswa,
                p.status,
                p.tanggal,
                p.pertemuan_ke,
                p.waktu_presensi
            FROM presensi p
            JOIN mahasiswa m ON p.nim = m.nim
            JOIN matakuliah mk ON p.kode_mk = mk.kode_mk
            WHERE p.nim = ?
              AND p.id_kelas = ?
              AND p.tanggal = ?
        """;

        try (Connection c = connectionProvider.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, nim);
            ps.setInt(2, idKelas);
            ps.setDate(3, Date.valueOf(tanggal));

            ResultSet rs = ps.executeQuery();
            List<PresensiResponse> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }


    public List<PresensiResponse> findByNim(String nim) {
        String sql = """
            SELECT
                p.id_absensi,
                p.id_kelas,
                p.nim,
                m.nama_mahasiswa AS mahasiswa,
                k.nama_kelas AS nama_kelas,
                mk.nama_mk AS matakuliah,
                p.kode_mk,
                p.status,
                p.tanggal,
                p.pertemuan_ke,
                p.waktu_presensi
            FROM presensi p
            JOIN mahasiswa m ON p.nim = m.nim
            JOIN kelas k ON p.id_kelas = k.id_kelas
            JOIN matakuliah mk ON p.kode_mk = mk.kode_mk
            WHERE p.nim = ?
            ORDER BY p.tanggal DESC, p.pertemuan_ke DESC
        """;

        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, nim);
            ResultSet rs = ps.executeQuery();

            List<PresensiResponse> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new PresensiResponse(
                    rs.getInt("id_absensi"),
                    rs.getInt("id_kelas"),
                    rs.getString("nama_kelas"),
                    rs.getString("nim"),
                    rs.getString("mahasiswa"),
                    rs.getString("matakuliah"),
                    rs.getString("kode_mk"),
                    rs.getString("status"),
                    rs.getDate("tanggal").toString(),
                    rs.getInt("pertemuan_ke"),
                    rs.getTimestamp("waktu_presensi").toString()
                ));
            }
            return result;

        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil riwayat presensi", ex);
        }
    }
    
    public List<PresensiResponse> findAllPresensi() {
        String sql = """
            SELECT
                p.id_absensi,
                p.nim,
                m.nama_mahasiswa,
                k.nama_kelas,
                mk.nama_mk,
                p.status,
                p.pertemuan_ke,
                p.tanggal,
                p.waktu_presensi
            FROM presensi p
            JOIN mahasiswa m ON p.nim = m.nim
            JOIN kelas k ON p.id_kelas = k.id_kelas
            JOIN matakuliah mk ON p.kode_mk = mk.kode_mk
            ORDER BY p.tanggal DESC, p.waktu_presensi DESC
        """;

        List<PresensiResponse> list = new ArrayList<>();

        try (
            Connection c = connectionProvider.getConnection();
            PreparedStatement ps = c.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {
            while (rs.next()) {
                list.add(new PresensiResponse(
                    rs.getInt("id_absensi"),
                    null, // idKelas tidak wajib ditampilkan
                    rs.getString("nama_kelas"),
                    rs.getString("nim"),
                    rs.getString("nama_mahasiswa"),
                    rs.getString("nama_mk"),
                    null,
                    rs.getString("status"),
                    rs.getDate("tanggal").toString(),
                    rs.getInt("pertemuan_ke"),
                    rs.getTimestamp("waktu_presensi").toString()
                ));
            }
            return list;

        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil seluruh presensi", e);
        }
    }

    
    public List<PresensiResponse> findRekapByMatakuliah(
        String kodeMk,
        LocalDate tanggal
    ) {
        String sql = """
            SELECT
                p.id_absensi,
                p.id_kelas,
                k.nama_kelas,
                p.nim,
                m.nama_mahasiswa AS mahasiswa,
                mk.nama_mk AS matakuliah,
                p.kode_mk,
                p.status,
                p.tanggal,
                p.pertemuan_ke,
                p.waktu_presensi
            FROM presensi p
            JOIN mahasiswa m ON p.nim = m.nim
            JOIN kelas k ON p.id_kelas = k.id_kelas
            JOIN matakuliah mk ON p.kode_mk = mk.kode_mk
            WHERE p.kode_mk = ?
              AND p.tanggal = ?
            ORDER BY p.pertemuan_ke ASC, p.waktu_presensi ASC
        """;

        try (Connection c = connectionProvider.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, kodeMk);
            ps.setDate(2, Date.valueOf(tanggal));

            ResultSet rs = ps.executeQuery();
            List<PresensiResponse> result = new ArrayList<>();

            while (rs.next()) {
                result.add(new PresensiResponse(
                    rs.getInt("id_absensi"), 
                    rs.getInt("id_kelas"),
                    rs.getString("nama_kelas"),
                    rs.getString("nim"),
                    rs.getString("mahasiswa"),
                    rs.getString("matakuliah"),
                    rs.getString("kode_mk"),
                    rs.getString("status"),
                    rs.getDate("tanggal").toString(), 
                    rs.getInt("pertemuan_ke"), 
                    rs.getTimestamp("waktu_presensi").toString()
                ));
            }

            return result;

        } catch (SQLException e) {
            throw new RuntimeException("Gagal rekap presensi per matakuliah", e);
        }
    }

    private Optional<Integer> findId(Connection connection, String kodeMk, String nim, int pertemuanKe) throws SQLException {
        String sql = "SELECT id_absensi FROM presensi WHERE kode_mk = ? AND nim = ? AND pertemuan_ke = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, kodeMk);
            ps.setString(2, nim);
            ps.setInt(3, pertemuanKe);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(rs.getInt("id_absensi"));
            }
            return Optional.empty();
        }
    }
    
    public List<LaporanPresensiRow> findLaporan(
            int idKelas,
            LocalDate from,
            LocalDate to
    ) {
        String sql = """
            SELECT
                p.id_absensi,
                m.nama_mahasiswa,
                p.pertemuan_ke,
                p.status,
                mk.nama_mk,
                d.nama_dosen,
                p.tanggal
            FROM presensi p
            JOIN mahasiswa m ON p.nim = m.nim
            JOIN matakuliah mk ON p.kode_mk = mk.kode_mk
            JOIN matakuliah_dosen md ON mk.kode_mk = md.kode_mk
            JOIN dosen d ON md.nip = d.nip
            WHERE p.id_kelas = ?
              AND p.tanggal BETWEEN ? AND ?
            ORDER BY mk.nama_mk, p.pertemuan_ke, m.nama_mahasiswa
        """;

        List<LaporanPresensiRow> list = new ArrayList<>();

        try (Connection c = connectionProvider.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, idKelas);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new LaporanPresensiRow(
                    rs.getInt("id_absensi"),
                    rs.getString("nama_mahasiswa"),
                    rs.getInt("pertemuan_ke"),
                    rs.getString("status"),
                    rs.getString("nama_mk"),
                    rs.getString("nama_dosen"),
                    rs.getDate("tanggal").toString()
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return list;
    }

    private PresensiResponse mapRow(ResultSet rs) throws SQLException {
        return new PresensiResponse(
                rs.getInt("id_absensi"),
                rs.getInt("id_kelas"),
                rs.getString("nama_kelas"),
                rs.getString("nim"),
                rs.getString("mahasiswa"),
                rs.getString("matakuliah"),
                rs.getString("kode_mk"),
                rs.getString("status"),
                rs.getDate("tanggal").toString(),
                rs.getInt("pertemuan_ke"),
                rs.getTimestamp("waktu_presensi").toString()
        );
    }
}
