package org.tubespbo.repository;

import org.tubespbo.db.ConnectionProvider;
import org.tubespbo.domain.Mahasiswa;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MahasiswaRepository {
    private final ConnectionProvider connectionProvider;

    public MahasiswaRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public List<Mahasiswa> findAll() {
        String sql = "SELECT nim, nama_mahasiswa, prodi, username, password, id_kelas FROM mahasiswa";
        List<Mahasiswa> result = new ArrayList<>();
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil daftar mahasiswa", ex);
        }
        return result;
    }

    public Optional<Mahasiswa> findByNim(String nim) {
        String sql = "SELECT nim, nama_mahasiswa, prodi, username, password, id_kelas FROM mahasiswa WHERE nim = ?";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, nim);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil mahasiswa", ex);
        }
    }
    
    public String findProdiByNim(String nim) {
        String sql = "SELECT prodi FROM mahasiswa WHERE nim = ?";

        try (Connection c = connectionProvider.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, nim);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getString("prodi");
            }
            throw new RuntimeException("Mahasiswa tidak ditemukan");
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil prodi mahasiswa", ex);
        }
    }

    public Optional<Mahasiswa> findByUsernameAndPassword(String username, String password) {
        String sql = "SELECT nim, nama_mahasiswa, prodi, username, password, id_kelas FROM mahasiswa WHERE username = ? AND password = ?";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil mahasiswa", ex);
        }
    }

    public Mahasiswa save(Mahasiswa mahasiswa) {
        String sql = "INSERT INTO mahasiswa (nim, nama_mahasiswa, prodi, username, password, id_kelas) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, mahasiswa.getNim());
            ps.setString(2, mahasiswa.getNama());
            ps.setString(3, mahasiswa.getProdi());
            ps.setString(4, mahasiswa.getUsername());
            ps.setString(5, mahasiswa.getPassword());
            if (mahasiswa.getIdKelas() != null) {
                ps.setInt(6, mahasiswa.getIdKelas());
            } else {
                ps.setNull(6, java.sql.Types.INTEGER);
            }
            ps.executeUpdate();
            return mahasiswa;
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal menyimpan mahasiswa", ex);
        }
    }

    public boolean update(Mahasiswa mahasiswa) {
        String sql = "UPDATE mahasiswa SET nama_mahasiswa = ?, prodi = ?, username = ?, password = ?, id_kelas = ? WHERE nim = ?";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, mahasiswa.getNama());
            ps.setString(2, mahasiswa.getProdi());
            ps.setString(3, mahasiswa.getUsername());
            ps.setString(4, mahasiswa.getPassword());
            if (mahasiswa.getIdKelas() != null) {
                ps.setInt(5, mahasiswa.getIdKelas());
            } else {
                ps.setNull(5, java.sql.Types.INTEGER);
            }
            ps.setString(6, mahasiswa.getNim());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal memperbarui mahasiswa", ex);
        }
    }

    public boolean delete(String nim) {
        String sqlDelPresensi = "DELETE FROM presensi WHERE nim = ?";
        String sqlDelMhs      = "DELETE FROM mahasiswa WHERE nim = ?";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement(sqlDelPresensi);
                 PreparedStatement ps2 = conn.prepareStatement(sqlDelMhs)) {

                ps1.setString(1, nim);
                ps1.executeUpdate();

                ps2.setString(1, nim);
                int rows = ps2.executeUpdate();

                conn.commit();
                return rows > 0;
            } catch (SQLException ex) {
                conn.rollback();
                throw new RuntimeException("Gagal menghapus mahasiswa", ex);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal menghapus mahasiswa", ex);
        }
    }

    private Mahasiswa mapRow(ResultSet rs) throws SQLException {
        Mahasiswa mahasiswa = new Mahasiswa(
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("nim"),
                rs.getString("nama_mahasiswa"),
                rs.getString("prodi")
        );
        int idKelas = rs.getInt("id_kelas");
        if (!rs.wasNull()) {
            mahasiswa.setIdKelas(idKelas);
        }
        return mahasiswa;
    }
    
    public boolean existsByUsername(String username) {
        String sql = "SELECT 1 FROM admin WHERE username = ? LIMIT 1";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengecek username di tabel admin", e);
        }
    }
}
