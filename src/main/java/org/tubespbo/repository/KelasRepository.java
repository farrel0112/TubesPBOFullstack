package org.tubespbo.repository;

import org.tubespbo.db.ConnectionProvider;
import org.tubespbo.dto.KelasResponse;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import org.tubespbo.domain.Kelas;

public class KelasRepository {
    private final ConnectionProvider connectionProvider;

    public KelasRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    /**
     * Menyimpan data kelas baru ke tabel kelas.
     *
     * @param namaKelas nama atau kode kelas (mis: IT-47-03)
     * @param angkatan  tahun angkatan (mis: 2023)
     * @param prodi     program studi (mis: "S1 Teknologi Informasi")
     * @return 
     */
    public KelasResponse create(String namaKelas, Integer angkatan, String prodi) {
        String sql = "INSERT INTO kelas (nama_kelas, angkatan, prodi) VALUES (?, ?, ?)";
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, namaKelas);
            ps.setInt(2, angkatan);
            ps.setString(3, prodi);

            ps.executeUpdate();

            Integer id = null;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    id = keys.getInt(1);
                }
            }

            return new KelasResponse(id, namaKelas, angkatan, prodi);

        } catch (SQLException ex) {
            throw new RuntimeException("Gagal menyimpan kelas", ex);
        }
    }
    
    public boolean update(Kelas kelas) {
        String sql =
                "UPDATE kelas " +
                "SET nama_kelas = ?, angkatan = ?, prodi = ? " +
                "WHERE id_kelas = ?";

        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kelas.getNamaKelas());
            ps.setInt(2, kelas.getAngkatan());
            ps.setString(3, kelas.getProdi());
            ps.setInt(4, kelas.getIdKelas());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal meng-update kelas", e);
        }
    }

    public boolean delete(int idKelas) {
        String sqlDelPresensi = "DELETE FROM presensi WHERE id_kelas = ?";
        String sqlDelRelMkDos = "DELETE FROM matakuliah_dosen WHERE kode_mk IN " +
                                "(SELECT kode_mk FROM matakuliah WHERE id_kelas = ?)";
        String sqlDelMk       = "DELETE FROM matakuliah WHERE id_kelas = ?";
        String sqlDelKelas    = "DELETE FROM kelas WHERE id_kelas = ?";

        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);
            try (
                PreparedStatement psPres = conn.prepareStatement(sqlDelPresensi);
                PreparedStatement psRel  = conn.prepareStatement(sqlDelRelMkDos);
                PreparedStatement psMk   = conn.prepareStatement(sqlDelMk);
                PreparedStatement psKls  = conn.prepareStatement(sqlDelKelas)
            ) {
                // presensi
                psPres.setInt(1, idKelas);
                psPres.executeUpdate();

                // relasi mk–dosen
                psRel.setInt(1, idKelas);
                psRel.executeUpdate();

                // matakuliah di kelas ini
                psMk.setInt(1, idKelas);
                psMk.executeUpdate();

                // kelasnya
                psKls.setInt(1, idKelas);
                int rows = psKls.executeUpdate();

                conn.commit();
                return rows > 0;
            } catch (SQLException ex) {
                conn.rollback();
                throw new RuntimeException("Gagal menghapus kelas", ex);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Gagal menghapus kelas", ex);
        }
    }
    /**
     * Mengambil seluruh data kelas.
     * @return 
     */
    public List<KelasResponse> findAll() {
        String sql = "SELECT id_kelas, nama_kelas, angkatan, prodi FROM kelas";
        List<KelasResponse> list = new ArrayList<>();

        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;

        } catch (SQLException ex) {
            throw new RuntimeException("Gagal mengambil daftar kelas", ex);
        }
    }
    
    public String findNamaKelasById(int idKelas) {
        String sql = "SELECT nama_kelas FROM kelas WHERE id_kelas = ?";

        try (Connection c = connectionProvider.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, idKelas);

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("nama_kelas");
            }

            return "-";

        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil nama kelas", e);
        }
    }
    
    public List<KelasResponse> findByDosen(String nip) {
        String sql = """
            SELECT DISTINCT
                k.id_kelas,
                k.nama_kelas,
                k.angkatan,
                k.prodi
            FROM kelas k
            JOIN matakuliah mk ON mk.id_kelas = k.id_kelas
            JOIN matakuliah_dosen md ON md.kode_mk = mk.kode_mk
            WHERE md.nip = ?
            ORDER BY k.nama_kelas
        """;

        List<KelasResponse> result = new ArrayList<>();

        try (
            Connection c = connectionProvider.getConnection();
            PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setString(1, nip);

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(new KelasResponse(
                    rs.getInt("id_kelas"),
                    rs.getString("nama_kelas"),
                    rs.getInt("angkatan"),
                    rs.getString("prodi")
                ));
            }

            return result;

        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil kelas dosen", e);
        }
    }

    private KelasResponse mapRow(ResultSet rs) throws SQLException {
        Integer idKelas   = rs.getInt("id_kelas");
        String namaKelas  = rs.getString("nama_kelas");
        Integer angkatan  = rs.getInt("angkatan");
        String prodi      = rs.getString("prodi");

        return new KelasResponse(idKelas, namaKelas, angkatan, prodi);
    }
}
