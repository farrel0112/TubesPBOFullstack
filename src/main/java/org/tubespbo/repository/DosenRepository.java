package org.tubespbo.repository;

import org.tubespbo.db.ConnectionProvider;
import org.tubespbo.domain.Dosen;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DosenRepository {
    private final ConnectionProvider connectionProvider;

    public DosenRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public List<Dosen> findAll() {
        String sql = "SELECT nip, nama_dosen, username, password FROM dosen";
        List<Dosen> result = new ArrayList<>();
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Dosen dosen = mapRow(rs);
                result.add(dosen);
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil daftar dosen", ex);
        }
        return result;
    }

    public Optional<Dosen> findByNip(String nip) {
        String sql = "SELECT nip, nama_dosen, username, password FROM dosen WHERE nip = ?";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, nip);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil dosen", ex);
        }
    }

    public Optional<Dosen> findByUsernameAndPassword(String username, String password) {
        String sql = "SELECT nip, nama_dosen, username, password FROM dosen WHERE username = ? AND password = ?";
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
            throw new RuntimeException("Gagal mengambil dosen", ex);
        }
    }

    public Dosen save(Dosen dosen) {
        String sql = "INSERT INTO dosen (nip, nama_dosen, username, password) VALUES (?, ?, ?, ?)";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, dosen.getNip());
            ps.setString(2, dosen.getNama());
            ps.setString(3, dosen.getUsername());
            ps.setString(4, dosen.getPassword());
            ps.executeUpdate();
            return dosen;
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal menyimpan dosen", ex);
        }
    }

    public boolean update(Dosen dosen) {
        String sql = "UPDATE dosen SET nama_dosen = ?, username = ?, password = ? WHERE nip = ?";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, dosen.getNama());
            ps.setString(2, dosen.getUsername());
            ps.setString(3, dosen.getPassword());
            ps.setString(4, dosen.getNip());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal memperbarui dosen", ex);
        }
    }

    public boolean delete(String nip) {
        String sqlDeleteRel = "DELETE FROM matakuliah_dosen WHERE nip = ?";
        String sqlDeleteDosen = "DELETE FROM dosen WHERE nip = ?";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psRel = conn.prepareStatement(sqlDeleteRel);
                 PreparedStatement psDosen = conn.prepareStatement(sqlDeleteDosen)) {

                psRel.setString(1, nip);
                psRel.executeUpdate();

                psDosen.setString(1, nip);
                int rows = psDosen.executeUpdate();

                conn.commit();
                return rows > 0;
            } catch (SQLException ex) {
                conn.rollback();
                throw new RuntimeException("Gagal menghapus dosen", ex);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal menghapus dosen", ex);
        }
    }


    private Dosen mapRow(ResultSet rs) throws SQLException {
        Dosen dosen = new Dosen(
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("nip"),
                rs.getString("nama_dosen")
        );
        return dosen;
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
