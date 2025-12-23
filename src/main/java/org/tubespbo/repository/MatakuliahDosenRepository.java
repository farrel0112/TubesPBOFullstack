package org.tubespbo.repository;

import org.tubespbo.db.ConnectionProvider;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MatakuliahDosenRepository {

    private final ConnectionProvider connectionProvider;

    public MatakuliahDosenRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public void insert(String kodeMk, String nip) {
        String sql = "INSERT INTO matakuliah_dosen (kode_mk, nip) VALUES (?, ?)";
        try (Connection con = connectionProvider.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, kodeMk);
            ps.setString(2, nip);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal insert matakuliah_dosen", e);
        }
    }

    public void deleteByKodeMk(String kodeMk) {
        String sql = "DELETE FROM matakuliah_dosen WHERE kode_mk = ?";
        try (Connection con = connectionProvider.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, kodeMk);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal delete matakuliah_dosen", e);
        }
    }

    public List<String> findNipsByKodeMk(String kodeMk) {
        String sql = "SELECT nip FROM matakuliah_dosen WHERE kode_mk = ?";
        List<String> result = new ArrayList<>();

        try (Connection con = connectionProvider.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, kodeMk);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                result.add(rs.getString("nip"));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Gagal load dosen pengampu", e);
        }

        return result;
    }
}
