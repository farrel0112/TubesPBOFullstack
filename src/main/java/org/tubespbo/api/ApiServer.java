package org.tubespbo.api;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import org.tubespbo.domain.Dosen;
import org.tubespbo.domain.Mahasiswa;
import org.tubespbo.domain.Matakuliah;
import org.tubespbo.dto.*;
import org.tubespbo.exception.DuplicateUsernameException;
import org.tubespbo.service.*;

import static spark.Spark.*;

public class ApiServer {
    private final Gson gson = JsonUtil.gson();
    private final AuthService authService;
    private final DosenService dosenService;
    private final MahasiswaService mahasiswaService;
    private final MatakuliahService matakuliahService;
    private final PresensiService presensiService;
    private final KelasService kelasService;

    public ApiServer(AuthService authService,
                     DosenService dosenService,
                     MahasiswaService mahasiswaService,
                     MatakuliahService matakuliahService,
                     PresensiService presensiService,
                     KelasService kelasService) {
        this.authService = authService;
        this.dosenService = dosenService;
        this.mahasiswaService = mahasiswaService;
        this.matakuliahService = matakuliahService;
        this.presensiService = presensiService;
        this.kelasService = kelasService;
    }

    public void start(int port) {
        port(port);
        
        staticFiles.location("/public");
        
        initExceptionHandler(ex -> {
            System.err.println("Gagal memulai REST API: " + ex.getMessage());
            ex.printStackTrace();
        });
        before((req, res) -> {
            res.type("application/json");
            res.header("Access-Control-Allow-Origin", "*");
            res.header("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
            res.header("Access-Control-Allow-Headers", "Content-Type,Authorization");
        });

        // Untuk preflight
        options("/*", (req, res) -> {
            res.status(200);
            return "OK";
        });


        exception(IllegalArgumentException.class, (ex, req, res) -> {
            res.status(400);
            res.body(gson.toJson(new ErrorResponse(ex.getMessage())));
        });
        exception(RuntimeException.class, (ex, req, res) -> {
            ex.printStackTrace();
            
            res.status(500);
            res.body(gson.toJson(new ErrorResponse("Terjadi kesalahan: " + ex.getMessage())));
        });

        post("/login", (req, res) -> {
            LoginRequest request = gson.fromJson(req.body(), LoginRequest.class);
            if (request == null || request.username == null || request.password == null) {
                throw new IllegalArgumentException("Username dan password wajib diisi");
            }
            LoginResponse response = authService.login(request.username, request.password);
            return response;
        }, gson::toJson);

        get("/dosen", (req, res) -> dosenService.list(), gson::toJson);

        post("/dosen", (req, res) -> {
            DosenRequest body = gson.fromJson(req.body(), DosenRequest.class);

            // optional: validasi manual
            if (body.nip == null || body.nip.isBlank()
                    || body.namaDosen == null || body.namaDosen.isBlank()
                    || body.username == null || body.username.isBlank()
                    || body.password == null || body.password.isBlank()) {

                res.status(400);
                return new ErrorResponse("NIP, Nama, Username, Password wajib diisi.");
            }

            // ✅ pakai constructor penuh
            Dosen dosen = new Dosen(
                    body.username,
                    body.password,
                    body.nip,
                    body.namaDosen   // masuk ke field `nama` 
            );

            Dosen saved = dosenService.create(dosen);
            res.status(201);
            return saved;
        }, gson::toJson);

        put("/dosen/:nip", (req, res) -> {
            DosenRequest request = gson.fromJson(req.body(), DosenRequest.class);
            validateDosen(request);
            String nip = req.params(":nip");
            Dosen dosen = new Dosen(request.username, request.password, nip, request.namaDosen);
            boolean updated = dosenService.update(dosen);
            if (!updated) {
                res.status(404);
                return new ErrorResponse("Dosen tidak ditemukan");
            }
            return dosen;
        }, gson::toJson);

        delete("/dosen/:nip", (req, res) -> {
            boolean deleted = dosenService.delete(req.params(":nip"));
            if (!deleted) {
                res.status(404);
                return new ErrorResponse("Dosen tidak ditemukan");
            }
            return new SuccessResponse("Dosen dihapus");
        }, gson::toJson);

        get("/mahasiswa", (req, res) -> mahasiswaService.list(), gson::toJson);

        post("/mahasiswa", (req, res) -> {
            MahasiswaRequest body = gson.fromJson(req.body(), MahasiswaRequest.class);
            if (body.nim == null || body.nim.isBlank() ||
                body.nama == null || body.nama.isBlank() ||
                body.prodi == null || body.prodi.isBlank() ||
                body.username == null || body.username.isBlank() ||
                body.password == null || body.password.isBlank()) {

                res.status(400);
                return new ErrorResponse("NIM, Nama, Prodi, Username, Password wajib diisi.");
            }

            Mahasiswa m = new Mahasiswa(
                body.username,
                body.password,
                body.nim,
                body.nama,
                body.prodi
            );

            Mahasiswa saved = mahasiswaService.create(m);
            res.status(201);
            return saved;
        }, gson::toJson);



        put("/mahasiswa/:nim", (req, res) -> {
            MahasiswaRequest request = gson.fromJson(req.body(), MahasiswaRequest.class);
            validateMahasiswa(request);
            String nim = req.params(":nim");
            Mahasiswa mahasiswa = new Mahasiswa(request.username, request.password, nim, request.nama, request.prodi);
            mahasiswa.setIdKelas(request.idKelas);
            boolean updated = mahasiswaService.update(mahasiswa);
            if (!updated) {
                res.status(404);
                return new ErrorResponse("Mahasiswa tidak ditemukan");
            }
            return mahasiswa;
        }, gson::toJson);

        delete("/mahasiswa/:nim", (req, res) -> {
            boolean deleted = mahasiswaService.delete(req.params(":nim"));
            if (!deleted) {
                res.status(404);
                return new ErrorResponse("Mahasiswa tidak ditemukan");
            }
            res.status(204);
            return "";
        });

                // ---------- MATAKULIAH (dengan banyak dosen) ----------
        get("/matakuliah", (req, res) -> matakuliahService.list(), gson::toJson);

        post("/matakuliah", (req, res) -> {
            MatakuliahRequest body = gson.fromJson(req.body(), MatakuliahRequest.class);
            validateMatakuliah(body);

            Matakuliah mk = new Matakuliah(
                    body.getKodeMk(),
                    body.getNamaMatakuliah(),
                    body.getSks(),
                    body.getIdKelas(),
                    body.getTahunAjaran(),
                    body.getSemester()
            );

            var nips = body.getNips();
            if (nips == null || nips.isEmpty()) {
                res.status(400);
                return new ErrorResponse("Minimal 1 dosen harus dipilih untuk matakuliah ini.");
            }

            Matakuliah saved = matakuliahService.create(mk, nips);
            res.status(201);
            return saved;
        }, gson::toJson);

        put("/matakuliah/:kode", (req, res) -> {
            MatakuliahRequest body = gson.fromJson(req.body(), MatakuliahRequest.class);
            validateMatakuliah(body);

            String kode = req.params(":kode");

            Matakuliah mk = new Matakuliah(
                    kode,
                    body.getNamaMatakuliah(),
                    body.getSks(),
                    body.getIdKelas(),
                    body.getTahunAjaran(),
                    body.getSemester()
            );

            boolean updated = matakuliahService.update(mk, body.getNips());
            if (!updated) {
                res.status(404);
                return new ErrorResponse("Matakuliah tidak ditemukan");
            }
            return mk;
        }, gson::toJson);

        delete("/matakuliah/:kode", (req, res) -> {
            boolean deleted = matakuliahService.delete(req.params(":kode"));
            if (!deleted) {
                res.status(404);
                return new ErrorResponse("Matakuliah tidak ditemukan");
            }
            return new SuccessResponse("Matakuliah dihapus");
        }, gson::toJson);

        // ambil daftar nip dosen untuk 1 mk
        get("/matakuliah/:kode/dosen", (req, res) -> {
            String kode = req.params(":kode");
            return matakuliahService.getDosenForMatakuliah(kode);
        }, gson::toJson);

        get("/kelas", (req, res) -> kelasService.list(), gson::toJson);

        post("/kelas", (req, res) -> {
            KelasRequest body = gson.fromJson(req.body(), KelasRequest.class);

            if (body == null || body.namaKelas == null || body.namaKelas.isBlank()
                || body.angkatan == null
                || body.prodi == null || body.prodi.isBlank()) {
                res.status(400);
                return new ErrorResponse("namaKelas, angkatan, prodi wajib diisi");
            }

            kelasService.create(body);
            res.status(201);
            return new SuccessResponse("Kelas berhasil dibuat");
        }, gson::toJson);
        
        put("/kelas/:id", (req, res) -> {
            int id = Integer.parseInt(req.params(":id"));
            KelasRequest body = gson.fromJson(req.body(), KelasRequest.class);

            if (body == null || body.namaKelas == null || body.namaKelas.isBlank()
                || body.angkatan == null
                || body.prodi == null || body.prodi.isBlank()) {
                res.status(400);
                return new ErrorResponse("namaKelas, angkatan, prodi wajib diisi");
            }

            boolean updated = kelasService.update(id, body);
            if (!updated) {
                res.status(404);
                return new ErrorResponse("Kelas tidak ditemukan");
            }
            return new SuccessResponse("Kelas berhasil diperbarui");
        }, gson::toJson);

        delete("/kelas/:idKelas", (req, res) -> {
            int idKelas = Integer.parseInt(req.params(":idKelas"));

            boolean deleted = kelasService.delete(idKelas);
            if (!deleted) {
                res.status(404);
                return new ErrorResponse("Kelas tidak ditemukan");
            }
            return new SuccessResponse("Kelas dihapus");
        }, gson::toJson);

        post("/presensi/dosen", (req, res) -> {
            PresensiInputRequest request = gson.fromJson(req.body(), PresensiInputRequest.class);
            return presensiService.inputOlehDosen(request);
        }, gson::toJson);

        post("/presensi/mahasiswa", (req, res) -> {
            PresensiInputRequest request = gson.fromJson(req.body(), PresensiInputRequest.class);
            return presensiService.inputOlehMahasiswa(request);
        }, gson::toJson);

        put("/presensi/:id", (req, res) -> {
            PresensiUpdateRequest request = gson.fromJson(req.body(), PresensiUpdateRequest.class);
            if (request == null || request.status == null) {
                throw new IllegalArgumentException("Status wajib diisi");
            }
            int id = Integer.parseInt(req.params(":id"));
            boolean updated = presensiService.perbaikiStatus(id, request.status);
            if (!updated) {
                res.status(404);
                return new ErrorResponse("Data presensi tidak ditemukan");
            }
            return new SuccessResponse("Status presensi diperbarui");
        }, gson::toJson);

        get("/presensi/rekap", (req, res) -> {
            Integer idKelas = req.queryParams("id_kelas") != null ? Integer.parseInt(req.queryParams("id_kelas")) : null;
            String tanggal = req.queryParams("tanggal");
            return presensiService.rekap(idKelas, tanggal);
        }, gson::toJson);

        get("/presensi/mahasiswa/:nim", (req, res) -> presensiService.riwayat(req.params(":nim")), gson::toJson);

        // Mulai server dan pastikan siap sebelum keluar dari main thread.
        init();
        awaitInitialization();
        
        exception(RuntimeException.class, (ex, req, res) -> {
            res.type("application/json");
            if (ex.getCause() instanceof java.sql.SQLIntegrityConstraintViolationException) {
                res.status(409); // Conflict
                res.body(gson.toJson(new ErrorResponse(
                        "Data tidak dapat dihapus karena masih dipakai oleh tabel lain (foreign key)."
                )));
                return;
            }
            res.status(500);
            res.body(gson.toJson(new ErrorResponse(
                    "Terjadi kesalahan server: " + ex.getMessage()
            )));
        });
    }

    private void validateDosen(DosenRequest request) {
        if (request == null || request.nip == null || request.namaDosen == null || request.username == null || request.password == null) {
            throw new IllegalArgumentException("nip, namaDosen, username, password wajib diisi");
        }
    }

    private void validateMahasiswa(MahasiswaRequest request) {
        if (request == null || request.nim == null || request.nama == null || request.prodi == null || request.username == null || request.password == null) {
            throw new IllegalArgumentException("nim, nama, prodi, username, password wajib diisi");
        }
    }

    private static void validateMatakuliah(MatakuliahRequest body) {
        if (body == null) {
            throw new IllegalArgumentException("Body tidak boleh null");
        }
        if (isBlank(body.getKodeMk())) {
            throw new IllegalArgumentException("Kode MK wajib diisi");
        }
        if (isBlank(body.getNamaMatakuliah())) {
            throw new IllegalArgumentException("Nama matakuliah wajib diisi");
        }
        if (body.getSks() <= 0) {
            throw new IllegalArgumentException("SKS harus lebih dari 0");
        }
        if (body.getIdKelas() <= 0) {
            throw new IllegalArgumentException("ID kelas tidak valid");
        }
        if (isBlank(body.getTahunAjaran())) {
            throw new IllegalArgumentException("Tahun ajaran wajib diisi");
        }
        if (isBlank(body.getSemester())) {
            throw new IllegalArgumentException("Semester wajib diisi");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

}
