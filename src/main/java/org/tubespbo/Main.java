package org.tubespbo;

import org.tubespbo.config.DatabaseConfig;
import org.tubespbo.db.ConnectionProvider;
import org.tubespbo.db.MySqlConnectionProvider;
import org.tubespbo.exception.DatabaseException;
import org.tubespbo.migration.CreateCoreTablesMigration;
import org.tubespbo.migration.MigrationRunner;
import org.tubespbo.api.ApiServer;
import org.tubespbo.repository.AdminRepository;
import org.tubespbo.repository.DosenRepository;
import org.tubespbo.repository.MahasiswaRepository;
import org.tubespbo.repository.MatakuliahRepository;
import org.tubespbo.repository.KelasRepository;
import org.tubespbo.repository.PresensiRepository;
import org.tubespbo.service.AuthService;
import org.tubespbo.service.DosenService;
import org.tubespbo.service.MahasiswaService;
import org.tubespbo.service.MatakuliahService;
import org.tubespbo.service.KelasService;
import org.tubespbo.service.PresensiService;

import java.util.List;
import org.tubespbo.repository.MatakuliahDosenRepository;

public class Main {
    public static void main(String[] args) {
        DatabaseConfig config = DatabaseConfig.fromEnv();
        ConnectionProvider connectionProvider = new MySqlConnectionProvider(config);
        MigrationRunner migrationRunner = new MigrationRunner(connectionProvider, List.of(new CreateCoreTablesMigration()));

        int apiPort = parsePortEnv("API_PORT", 8001);

        System.out.printf("Menghubungkan ke database %s:%d/%s...%n", config.getHost(), config.getPort(), config.getDatabase());

        try {
            migrationRunner.run();
            System.out.println("Koneksi berhasil dan migrasi selesai.");
        } catch (DatabaseException ex) {
            System.err.println("Inisialisasi database gagal: " + ex.getMessage());
            ex.printStackTrace();
            return;
        }

        // Inisialisasi komponen aplikasi
        AdminRepository adminRepository = new AdminRepository(connectionProvider);
        DosenRepository dosenRepository = new DosenRepository(connectionProvider);
        MahasiswaRepository mahasiswaRepository = new MahasiswaRepository(connectionProvider);
        MatakuliahRepository matakuliahRepository = new MatakuliahRepository(connectionProvider);
        MatakuliahDosenRepository matakuliahDosenRepository = new MatakuliahDosenRepository(connectionProvider);
        KelasRepository kelasRepository = new KelasRepository(connectionProvider);
        PresensiRepository presensiRepository = new PresensiRepository(connectionProvider);

        adminRepository.ensureDefaultAdmin();

        AuthService authService = new AuthService(adminRepository, dosenRepository, mahasiswaRepository);
        DosenService dosenService = new DosenService(dosenRepository, kelasRepository);
        MahasiswaService mahasiswaService = new MahasiswaService(mahasiswaRepository);
        MatakuliahService matakuliahService =
            new MatakuliahService(matakuliahRepository, matakuliahDosenRepository);
        KelasService kelasService = new KelasService(kelasRepository);
        PresensiService presensiService = new PresensiService(presensiRepository, kelasRepository);

        ApiServer apiServer = new ApiServer(authService, dosenService, mahasiswaService, matakuliahService, presensiService, kelasService);
        apiServer.start(apiPort);
        System.out.printf("REST API berjalan di http://localhost:%d%n", apiPort);
    }

    private static int parsePortEnv(String key, int defaultPort) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            return defaultPort;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return defaultPort;
        }
    }
}
