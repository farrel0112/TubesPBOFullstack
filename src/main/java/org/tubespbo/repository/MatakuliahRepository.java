package org.tubespbo.repository;

import org.tubespbo.db.ConnectionProvider;
import org.tubespbo.domain.Matakuliah;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MatakuliahRepository {
    private final ConnectionProvider connectionProvider;

    public MatakuliahRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public List<Matakuliah> findAll() {
        String sql = "SELECT kode_mk, nama_mk, sks, id_kelas, tahun_ajaran, semester FROM matakuliah";
        List<Matakuliah> result = new ArrayList<>();
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil daftar matakuliah", ex);
        }
        return result;
    }

    public Optional<Matakuliah> findByKode(String kodeMk) {
        String sql = """
                SELECT kode_mk, nama_mk, sks, id_kelas, tahun_ajaran, semester
                FROM matakuliah
                WHERE kode_mk = ?
                """;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kodeMk);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil matakuliah", ex);
        }
    }
    
    public List<Matakuliah> findByKelas(int idKelas) {
        String sql = """
            SELECT kode_mk, nama_mk, sks, id_kelas, tahun_ajaran, semester
            FROM matakuliah
            WHERE id_kelas = ?
            ORDER BY nama_mk
        """;

        try (Connection c = connectionProvider.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, idKelas);
            ResultSet rs = ps.executeQuery();

            List<Matakuliah> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new Matakuliah(
                    rs.getString("kode_mk"),
                    rs.getString("nama_mk"),
                    rs.getInt("sks"),
                    rs.getInt("id_kelas"),
                    rs.getString("tahun_ajaran"),
                    rs.getString("semester")
                ));
            }
            return result;

        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil matakuliah berdasarkan kelas", e);
        }
    }
    
    public List<Matakuliah> findByDosen(String nip) {
        String sql = """
            SELECT mk.*
            FROM matakuliah mk
            JOIN matakuliah_dosen md ON mk.kode_mk = md.kode_mk
            WHERE md.nip = ?
        """;

        try (Connection c = connectionProvider.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, nip);
            ResultSet rs = ps.executeQuery();

            List<Matakuliah> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
    
    public List<Matakuliah> findAllMatkul() {
        String sql = """
            SELECT kode_mk, nama_mk, sks, id_kelas, tahun_ajaran, semester
            FROM matakuliah
            ORDER BY nama_mk
        """;

        try (Connection c = connectionProvider.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            List<Matakuliah> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new Matakuliah(
                    rs.getString("kode_mk"),
                    rs.getString("nama_mk"),
                    rs.getInt("sks"),
                    rs.getInt("id_kelas"),
                    rs.getString("tahun_ajaran"),
                    rs.getString("semester")
                ));
            }
            return result;

        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil semua mata kuliah", e);
        }
    }
    
    public List<Matakuliah> findByDosenAndKelas(String nip, int idKelas) {
        String sql = """
            SELECT
                mk.kode_mk,
                mk.nama_mk,
                mk.sks,
                mk.id_kelas,
                mk.tahun_ajaran,
                mk.semester
            FROM matakuliah mk
            JOIN matakuliah_dosen md ON md.kode_mk = mk.kode_mk
            WHERE md.nip = ?
              AND mk.id_kelas = ?
            ORDER BY mk.nama_mk
        """;

        try (
            Connection c = connectionProvider.getConnection();
            PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setString(1, nip);
            ps.setInt(2, idKelas);

            ResultSet rs = ps.executeQuery();
            List<Matakuliah> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new Matakuliah(
                    rs.getString("kode_mk"),
                    rs.getString("nama_mk"),
                    rs.getInt("sks"),
                    rs.getInt("id_kelas"),
                    rs.getString("tahun_ajaran"),
                    rs.getString("semester")
                ));
            }

            return result;

        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil mata kuliah dosen", e);
        }
    }

    public Matakuliah save(Matakuliah mk) {
        String sql = "INSERT INTO matakuliah " +
                     "(kode_mk, nama_mk, sks, id_kelas, tahun_ajaran, semester) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, mk.getKodeMk());
            ps.setString(2, mk.getNama());
            ps.setInt(3, mk.getSks());
            ps.setInt(4, mk.getIdKelas());
            ps.setString(5, mk.getTahunAjaran());
            ps.setString(6, mk.getSemester());
            ps.executeUpdate();
            return mk;
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal menyimpan matakuliah", ex);
        }
    }

    public boolean update(Matakuliah mk) {
        String sql = "UPDATE matakuliah " +
                     "SET nama_mk = ?, sks = ?, id_kelas = ?, tahun_ajaran = ?, semester = ? " +
                     "WHERE kode_mk = ?";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, mk.getNama());
            ps.setInt(2, mk.getSks());
            ps.setInt(3, mk.getIdKelas());
            ps.setString(4, mk.getTahunAjaran());
            ps.setString(5, mk.getSemester());
            ps.setString(6, mk.getKodeMk());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal memperbarui matakuliah", ex);
        }
    }

    public boolean delete(String kodeMk) {
        String sqlDelPresensi = "DELETE FROM presensi WHERE kode_mk = ?";
        String sqlDelRel      = "DELETE FROM matakuliah_dosen WHERE kode_mk = ?";
        String sqlDelMk       = "DELETE FROM matakuliah WHERE kode_mk = ?";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement(sqlDelPresensi);
                 PreparedStatement ps2 = conn.prepareStatement(sqlDelRel);
                 PreparedStatement ps3 = conn.prepareStatement(sqlDelMk)) {

                ps1.setString(1, kodeMk);
                ps1.executeUpdate();

                ps2.setString(1, kodeMk);
                ps2.executeUpdate();

                ps3.setString(1, kodeMk);
                int rows = ps3.executeUpdate();

                conn.commit();
                return rows > 0;
            } catch (SQLException ex) {
                conn.rollback();
                throw new RuntimeException("Gagal menghapus matakuliah", ex);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal menghapus matakuliah", ex);
        }
    }

    private Matakuliah mapRow(ResultSet rs) throws SQLException {
        return new Matakuliah(
                rs.getString("kode_mk"),
                rs.getString("nama_mk"),
                rs.getInt("sks"),
                rs.getInt("id_kelas"),
                rs.getString("tahun_ajaran"),
                rs.getString("semester")
        );
    }
}
