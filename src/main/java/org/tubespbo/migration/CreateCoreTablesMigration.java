package org.tubespbo.migration;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * Initializes the core tables based on the latest schema (phpMyAdmin dump).
 */
public class CreateCoreTablesMigration implements Migration {

    private static final List<String> STATEMENTS = List.of(

            // 1) admin
            """
            CREATE TABLE IF NOT EXISTS admin (
                id_admin INT NOT NULL AUTO_INCREMENT,
                nama VARCHAR(100) NOT NULL,
                username VARCHAR(50) NOT NULL,
                password VARCHAR(255) NOT NULL,
                created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (id_admin),
                UNIQUE KEY uq_admin_username (username)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """,

            // 2) dosen
            """
            CREATE TABLE IF NOT EXISTS dosen (
                nip VARCHAR(30) NOT NULL,
                nama_dosen VARCHAR(100) NOT NULL,
                username VARCHAR(50) NOT NULL,
                password VARCHAR(255) NOT NULL,
                created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (nip),
                UNIQUE KEY uq_dosen_username (username)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """,

            // 3) kelas (skema terbaru: nama_kelas, angkatan, prodi)
            """
            CREATE TABLE IF NOT EXISTS kelas (
                id_kelas INT NOT NULL AUTO_INCREMENT,
                nama_kelas VARCHAR(50) NOT NULL,
                angkatan INT NOT NULL,
                prodi VARCHAR(50) NOT NULL,
                PRIMARY KEY (id_kelas)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """,

            // 4) mahasiswa (FK ke kelas)
            """
            CREATE TABLE IF NOT EXISTS mahasiswa (
                nim VARCHAR(30) NOT NULL,
                nama_mahasiswa VARCHAR(100) NOT NULL,
                prodi VARCHAR(50) NOT NULL,
                username VARCHAR(50) NOT NULL,
                password VARCHAR(255) NOT NULL,
                id_kelas INT DEFAULT NULL,
                created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (nim),
                UNIQUE KEY uq_mhs_username (username),
                KEY idx_mahasiswa_id_kelas (id_kelas),
                CONSTRAINT fk_mahasiswa_kelas
                    FOREIGN KEY (id_kelas) REFERENCES kelas(id_kelas)
                    ON DELETE SET NULL
                    ON UPDATE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """,

            // 5) matakuliah (FK ke kelas)
            """
            CREATE TABLE IF NOT EXISTS matakuliah (
                kode_mk VARCHAR(20) NOT NULL,
                nama_mk VARCHAR(100) NOT NULL,
                sks INT NOT NULL,
                id_kelas INT NOT NULL,
                tahun_ajaran VARCHAR(20) NOT NULL,
                semester VARCHAR(10) NOT NULL,
                PRIMARY KEY (kode_mk),
                KEY idx_mk_id_kelas (id_kelas),
                CONSTRAINT fk_mk_kelas
                    FOREIGN KEY (id_kelas) REFERENCES kelas(id_kelas)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """,

            // 6) matakuliah_dosen (pivot MK <-> dosen)
            """
            CREATE TABLE IF NOT EXISTS matakuliah_dosen (
                kode_mk VARCHAR(20) NOT NULL,
                nip VARCHAR(50) NOT NULL,
                PRIMARY KEY (kode_mk, nip),
                KEY idx_mk_dosen_nip (nip),
                CONSTRAINT fk_mk_dosen_mk
                    FOREIGN KEY (kode_mk) REFERENCES matakuliah(kode_mk)
                    ON DELETE CASCADE
                    ON UPDATE CASCADE,
                CONSTRAINT fk_mk_dosen_dosen
                    FOREIGN KEY (nip) REFERENCES dosen(nip)
                    ON UPDATE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """,

            // 7) presensi (FK ke kelas & mahasiswa, plus unique constraint)
            """
            CREATE TABLE IF NOT EXISTS presensi (
                id_absensi INT NOT NULL AUTO_INCREMENT,
                kode_mk VARCHAR(20) NOT NULL,
                id_kelas INT NOT NULL,
                nim VARCHAR(30) NOT NULL,
                status ENUM('Hadir','Izin','Alfa') NOT NULL,
                tanggal DATE NOT NULL,
                pertemuan_ke INT NOT NULL,
                waktu_presensi TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (id_absensi),
                UNIQUE KEY uc_presensi (kode_mk, nim, pertemuan_ke),
                KEY idx_presensi_nim (nim),
                KEY idx_presensi_kelas (id_kelas),
                KEY idx_presensi_mk (kode_mk),
                CONSTRAINT fk_presensi_kelas
                    FOREIGN KEY (id_kelas) REFERENCES kelas(id_kelas)
                    ON DELETE CASCADE
                    ON UPDATE CASCADE,
                CONSTRAINT fk_presensi_mahasiswa
                    FOREIGN KEY (nim) REFERENCES mahasiswa(nim)
                    ON DELETE CASCADE
                    ON UPDATE CASCADE,
                CONSTRAINT fk_presensi_mk
                    FOREIGN KEY (kode_mk) REFERENCES matakuliah(kode_mk)
                    ON DELETE CASCADE
                    ON UPDATE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
            """
    );

    @Override
    public String getName() {
        return "Create core tables (latest)";
    }

    @Override
    public void apply(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            for (String sql : STATEMENTS) {
                statement.addBatch(sql);
            }
            statement.executeBatch();
        }
    }
}
