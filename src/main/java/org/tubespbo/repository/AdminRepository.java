package org.tubespbo.repository;

import org.tubespbo.db.ConnectionProvider;
import org.tubespbo.domain.Admin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class AdminRepository {
    private final ConnectionProvider connectionProvider;

    public AdminRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public Optional<Admin> findByUsernameAndPassword(String username, String password) {
        String sql = "SELECT id_admin, nama, username, password FROM admin WHERE username = ? AND password = ?";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Admin admin = new Admin(rs.getString("username"), rs.getString("password"));
                admin.setUsername(rs.getString("username"));
                admin.setPassword(rs.getString("password"));
                return Optional.of(admin);
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil admin", ex);
        }
    }

    public void ensureDefaultAdmin() {
        String sql = """
                INSERT INTO admin (nama, username, password)
                SELECT 'Super Admin', 'admin', 'admin123' FROM dual
                WHERE NOT EXISTS (SELECT 1 FROM admin WHERE username = 'admin')
                """;
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal memastikan admin default ada", ex);
        }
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
