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

public class PresensiRepository {
    private final ConnectionProvider connectionProvider;

    public PresensiRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public PresensiResponse insertOrUpdate(int idKelas, String nim, PresensiStatus status, LocalDate tanggal, int pertemuanKe) {
        String sql = """
                INSERT INTO presensi (id_kelas, nim, status, tanggal, pertemuan_ke)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status = VALUES(status), tanggal = VALUES(tanggal)
                """;
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, idKelas);
            ps.setString(2, nim);
            ps.setString(3, status.getDbValue());
            ps.setDate(4, Date.valueOf(tanggal));
            ps.setInt(5, pertemuanKe);
            ps.executeUpdate();
            Integer idAbsensi = findId(connection, idKelas, nim, pertemuanKe).orElse(null);
            return new PresensiResponse(idAbsensi, idKelas, nim, status.getDbValue(), tanggal.toString(), pertemuanKe, LocalDateTime.now().toString());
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
        StringBuilder sql = new StringBuilder("SELECT id_absensi, id_kelas, nim, status, tanggal, pertemuan_ke, waktu_presensi FROM presensi WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (idKelas != null) {
            sql.append("AND id_kelas = ? ");
            params.add(idKelas);
        }
        if (tanggal != null) {
            sql.append("AND tanggal = ? ");
            params.add(Date.valueOf(tanggal));
        }
        sql.append("ORDER BY tanggal DESC, pertemuan_ke DESC");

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

    public List<PresensiResponse> findByNim(String nim) {
        String sql = "SELECT id_absensi, id_kelas, nim, status, tanggal, pertemuan_ke, waktu_presensi FROM presensi WHERE nim = ? ORDER BY tanggal DESC, pertemuan_ke DESC";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, nim);
            ResultSet rs = ps.executeQuery();
            List<PresensiResponse> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil riwayat presensi", ex);
        }
    }

    private Optional<Integer> findId(Connection connection, int idKelas, String nim, int pertemuanKe) throws SQLException {
        String sql = "SELECT id_absensi FROM presensi WHERE id_kelas = ? AND nim = ? AND pertemuan_ke = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, idKelas);
            ps.setString(2, nim);
            ps.setInt(3, pertemuanKe);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(rs.getInt("id_absensi"));
            }
            return Optional.empty();
        }
    }

    private PresensiResponse mapRow(ResultSet rs) throws SQLException {
        return new PresensiResponse(
                rs.getInt("id_absensi"),
                rs.getInt("id_kelas"),
                rs.getString("nim"),
                rs.getString("status"),
                rs.getDate("tanggal").toString(),
                rs.getInt("pertemuan_ke"),
                rs.getTimestamp("waktu_presensi").toString()
        );
    }
}
