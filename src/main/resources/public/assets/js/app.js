/* global form */

const API_BASE = ""; // kalau backend beda origin/port, isi misal "http://localhost:8001"

const state = {
    user: null,
    kelas: [],
    matakuliah: [],
    dosen: []
};

function qs(sel) { return document.querySelector(sel); }
function qsa(sel) { return document.querySelectorAll(sel); }

function showScreen(id) {
    qsa(".screen").forEach(s => s.classList.remove("screen-active"));
    const target = document.getElementById(id);
    if (target) target.classList.add("screen-active");

    qsa(".nav-item").forEach(btn => {
        const screen = btn.getAttribute("data-screen");
        btn.classList.toggle("active", screen === id);
    });
}

function showAlert(id, message) {
    const el = document.getElementById(id);
    if (!el) return;
    if (message) {
        el.textContent = message;
        el.style.display = "block";
    } else {
        el.textContent = "";
        el.style.display = "none";
    }
}

function showAlertAuto(id, message, timeout = 3000) {
    const el = document.getElementById(id);
    if (!el) return;

    if (message) {
        el.textContent = message;
        el.style.display = "block";
        el.style.opacity = "1";

        // auto hide
        setTimeout(() => {
            el.style.opacity = "0";
            setTimeout(() => {
                el.style.display = "none";
                el.textContent = "";
            }, 300); // waktu fade out
        }, timeout);
    } else {
        el.style.display = "none";
        el.textContent = "";
    }
}

/* ============ FUNGSI API GENERIK ============ */

async function apiGet(path) {
    const res = await fetch(API_BASE + path);
    if (!res.ok) throw new Error("GET " + path + " status " + res.status);
    return res.json();
}

async function apiPost(path, body) {
    const res = await fetch(API_BASE + path, {
        method: "POST",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(body)
    });
    if (!res.ok) {
        const text = await res.text();
        throw new Error(text || "POST " + path + " status " + res.status);
    }
    return res.json();
}

async function apiPut(path, body) {
    const res = await fetch(API_BASE + path, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(body)
    });
    if (!res.ok) {
        const text = await res.text();
        throw new Error(text || "PUT " + path + " status " + res.status);
    }
    return res.json();
}

async function apiDelete(path) {
    const res = await fetch(API_BASE + path, { method: "DELETE" });
    if (!res.ok) throw new Error("DELETE " + path + " status " + res.status);
    return res.text();
}

/* ============ LOGIN & ROLE ============ */

async function handleLogin(e) {
    e.preventDefault();
    showAlertAuto("login-error", null, 3000);

    const form = e.target;
    const username = form.username.value.trim();
    const password = form.password.value.trim();

    if (!username || !password) {
        showAlertAuto("login-error", "Username/NIM/NIP dan password wajib diisi.", 4000);
        return;
    }

    try {
        const data = await apiPost("/login", { username, password });

        // Harapan: data.role = "ADMIN" | "DOSEN" | "MAHASISWA"
        state.user = data;
        // Kalau mahasiswa: anggap NIM datang di data.nim ATAU data.id ATAU data.username
        if (state.user.role === "MAHASISWA") {
            state.user.nim = state.user.nim || state.user.id || state.user.username || null;
        }
        // Kalau dosen (kalau suatu saat butuh nip)
        if (state.user.role === "DOSEN") {
            state.user.nip = state.user.nip || state.user.id || state.user.username || null;
        }

        const displayName =
            data.name ||
            data.nama ||
            data.nama_mahasiswa ||
            data.namaMahasiswa ||
            data.nama_dosen ||
            data.namaDosen ||
            username;

        qs("#user-name").textContent = displayName;
        qs("#user-role").textContent = data.role || "-";
        qs("#user-pill").style.display = "inline-flex";

        applyRoleVisibility();
        showScreen("dashboard-screen");
        loadDashboard();
        loadKelas();
        loadMk();
        loadDosen();
        loadMahasiswa();
    } catch (err) {
        console.error(err);
        showAlertAuto("login-error", "Login gagal. Periksa kredensial atau konfigurasi backend.", 3000);
    }
}

function handleLogout() {
    state.user = null;
    qs("#user-pill").style.display = "none";

    // 🔥 reset form login
    const formLogin = qs("#form-login");
    if (formLogin) {
        formLogin.reset();            // kosongkan username + password
    }
    showAlert("login-error", null);    // hilangkan pesan error login kalau ada

    // 🔥 optional: reset form register juga kalau mau
    const formRegister = qs("#form-register");
    if (formRegister) {
        formRegister.reset();
        const hiddenRole = document.getElementById("register-role");
        if (hiddenRole) hiddenRole.value = "";
        setRegisterRole("");  // sembunyikan semua field role
        showAlert("register-error", null);
        showAlert("register-success", null);
    }

    applyRoleVisibility();
    showScreen("login-screen");
}


function applyRoleVisibility() {
    const role = state.user?.role || "GUEST";

    qsa(".nav-item").forEach(btn => {
        const allowed = btn.getAttribute("data-role") || "ALL";
        let visible = false;

        if (allowed === "GUEST") {
            visible = (role === "GUEST");
        } else if (allowed === "ALL") {
            visible = (role !== "GUEST");
        } else if (allowed === "ADMIN") {
            visible = (role === "ADMIN");
        } else if (allowed === "DOSEN") {
            visible = (role === "DOSEN" || role === "ADMIN");
        } else if (allowed === "MAHASISWA") {
            visible = (role === "MAHASISWA" || role === "ADMIN");
        } else if (allowed === "ADMIN_DOSEN") {
            visible = (role === "ADMIN" || role === "DOSEN");
        }

        btn.style.display = visible ? "flex" : "none";
    });

    if (role === "GUEST") {
        showScreen("login-screen");
    }
}

/* ============ DASHBOARD & KELAS ============ */

async function loadDashboard() {
    if (!state.user) return;
    showAlertAuto("dashboard-error", null, 3000);
    try {
        const [dosen, mhs, kelas] = await Promise.all([
            apiGet("/dosen"),
            apiGet("/mahasiswa"),
            apiGet("/kelas")
        ]);

        state.kelas = Array.isArray(kelas) ? kelas : [];
        renderKelasToSelect(["select-kelas", "rekap-kelas", "edit-kelas", "online-kelas", "laporan-kelas"]);

        qs("#stat-dosen").textContent = Array.isArray(dosen) ? dosen.length : "-";
        qs("#stat-mahasiswa").textContent = Array.isArray(mhs) ? mhs.length : "-";
        qs("#stat-kelas").textContent = Array.isArray(kelas) ? kelas.length : "-";

        qs("#stat-presensi").textContent = "-"; // bisa diisi kalau ada endpoint total presensi
    } catch (err) {
        console.error(err);
        showAlertAuto("dashboard-error", "Gagal memuat ringkasan. Pastikan API & database berjalan.", 3000);
    }
}

async function loadKelas() {
    const tbody = document.getElementById("kelas-body");
    if (!tbody) return;

    tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Memuat data kelas...</td></tr>`;
    showAlertAuto("kelas-error", null, 3000);
    showAlertAuto("kelas-success", null, 3000);

    try {
        const data = await apiGet("/kelas");
        state.kelas = Array.isArray(data) ? data : [];

        if (!state.kelas.length) {
            tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Belum ada data kelas.</td></tr>`;
        } else {
            tbody.innerHTML = "";
            state.kelas.forEach(k => {
                const idKelas = k.id_kelas ?? k.idKelas;
                const nama = k.nama_kelas || k.namaKelas || idKelas;
                const angkatan = k.angkatan || "";
                const prodi = k.prodi || "";

                const tr = document.createElement("tr");
                tr.innerHTML = `
                    <td>${idKelas}</td>
                    <td>${nama}</td>
                    <td>${angkatan}</td>
                    <td>${prodi}</td>
                    <td>
                        <button type="button" class="btn-secondary btn-sm" onclick="editKelasRow('${idKelas}')">Edit</button>
                        <button type="button" class="btn-ghost btn-sm" onclick="hapusKelas('${idKelas}')">Hapus</button>
                    </td>
                `;
                tbody.appendChild(tr);
            });
        }

        renderKelasToSelect([
            "mk-kelas",
            "rekap-kelas",
            "edit-kelas",
            "online-kelas",
            "laporan-kelas"
        ]);

    } catch (err) {
        console.error(err);
        tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Gagal memuat data kelas.</td></tr>`;
        showAlertAuto("kelas-error", "Gagal mengambil data kelas dari API.", 3000);
    }
}

function editKelasRow(idKelas) {
    console.log("editKelasRow dipanggil dengan id:", idKelas);

    const form = document.getElementById("form-kelas");
    if (!form) {
        console.warn("Form #form-kelas tidak ditemukan");
        return;
    }

    // cari data kelas di state
    const k = state.kelas.find(x => String(x.id_kelas ?? x.idKelas) === String(idKelas));
    if (!k) {
        console.warn("Kelas tidak ditemukan di state.kelas untuk id:", idKelas, state.kelas);
        return;
    }

    const modeInput      = form.querySelector('input[name="mode"]');
    const idKelasInput   = form.querySelector('input[name="idKelas"]');
    const namaInput      = form.querySelector('input[name="nama_kelas"]');
    const angkatanInput  = form.querySelector('input[name="angkatan"]');
    const prodiInput     = form.querySelector('input[name="prodi"]');

    if (!modeInput || !idKelasInput || !namaInput) {
        console.warn("Beberapa input form kelas tidak ditemukan");
        return;
    }

    modeInput.value    = "edit";
    idKelasInput.value = idKelas;
    namaInput.value    = k.nama_kelas || k.namaKelas || "";

    if (angkatanInput) angkatanInput.value = k.angkatan || "";
    if (prodiInput)    prodiInput.value    = k.prodi || "";

    const btnText = document.getElementById("btn-kelas-text");
    if (btnText) btnText.textContent = "Simpan Perubahan";

    console.log("Form kelas setelah set nilai:", {
        mode: modeInput.value,
        idKelas: idKelasInput.value,
        nama_kelas: namaInput.value,
        angkatan: angkatanInput?.value,
        prodi: prodiInput?.value
    });
}

async function simpanKelas(e) {
    e.preventDefault();
    showAlertAuto("kelas-error", null);
    showAlertAuto("kelas-success", null);

    const form = e.target;
    const mode = form.mode.value;
    const idKelas = form.idKelas.value;
    const nama_kelas = form.nama_kelas.value.trim();
    const angkatan = form.angkatan ? form.angkatan.value.trim() : "";
    const prodi = form.prodi ? form.prodi.value.trim() : "";

    if (!nama_kelas) {
        showAlertAuto("kelas-error", "Nama/kode kelas wajib diisi.");
        return;
    }

    const payload = {
        namaKelas: nama_kelas,
        angkatan,
        prodi
    };

    try {
        if (mode === "edit" && idKelas) {
            await apiPut(`/kelas/${encodeURIComponent(idKelas)}`, payload);
            showAlertAuto("kelas-success", "Data kelas berhasil diperbarui.");
        } else {
            await apiPost("/kelas", payload);
            showAlertAuto("kelas-success", "Data kelas berhasil ditambahkan.");
        }

        form.reset();
        form.mode.value = "create";
        form.idKelas.value = "";
        document.getElementById("btn-kelas-text").textContent = "Tambah Kelas";
        loadKelas();
    } catch (err) {
        console.error(err);
        showAlertAuto("kelas-error", "Gagal menyimpan data kelas. Sesuaikan payload dengan DTO backend.");
    }
}

async function hapusKelas(idKelas) {
    if (!confirm("Yakin ingin menghapus kelas ini?")) return;

    try {
        await apiDelete(`/kelas/${encodeURIComponent(idKelas)}`);
        loadKelas();
    } catch (err) {
        console.error(err);
        showAlert("kelas-error", "Gagal menghapus kelas.");
    }
}


function renderKelasToSelect(ids) {
    ids.forEach(id => {
        const el = document.getElementById(id);
        if (!el) return;

        const optional = (id === "edit-kelas");
        el.innerHTML = "";

        const opt = document.createElement("option");
        opt.value = "";
        opt.textContent = optional ? "Semua kelas" : "Pilih kelas...";
        el.appendChild(opt);

        state.kelas.forEach(k => {
            const o = document.createElement("option");
            const idKelas = k.id_kelas ?? k.idKelas;
            const nama = k.nama_kelas || k.namaKelas || idKelas;
            o.value = idKelas;
            o.textContent = `${nama}`;
            el.appendChild(o);
        });
    });
}

/* ============ ADMIN: KELOLA DOSEN ============ */

async function loadDosen() {
    const tbody = qs("#dosen-body");
    if (!tbody) return;

    tbody.innerHTML = `<tr><td colspan="3" class="muted text-center">Memuat data...</td></tr>`;
    showAlertAuto("dosen-error", null);
    showAlertAuto("dosen-success", null);

    try {
        const data = await apiGet("/dosen");
        state.dosen = Array.isArray(data) ? data : [];

        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `<tr><td colspan="3" class="muted text-center">Belum ada data dosen.</td></tr>`;
        } else {
            tbody.innerHTML = "";
            data.forEach(d => {
                const nip  = d.nip || "";
                const nama = d.nama_dosen || d.nama || "";
                const tr = document.createElement("tr");
                tr.innerHTML = `
                    <td>${nip}</td>
                    <td>${nama}</td>
                    <td>
                        <button class="btn-secondary btn-sm"
                                onclick="editDosenRow('${nip.replace(/'/g, "\\'")}', '${nama.replace(/'/g, "\\'")}')">
                            Edit
                        </button>
                        <button class="btn-ghost btn-sm"
                                onclick="hapusDosen('${nip.replace(/'/g, "\\'")}')">
                            Hapus
                        </button>
                    </td>
                `;
                tbody.appendChild(tr);
            });
        }

        const selectMkDosen = document.getElementById("mk-dosen");
        if (selectMkDosen) {
            selectMkDosen.innerHTML = "";
            data.forEach(d => {
                const nip  = d.nip || "";
                const nama = d.nama_dosen || d.nama || "";
                const opt  = document.createElement("option");
                opt.value = nip;
                opt.textContent = `${nip} - ${nama}`;
                selectMkDosen.appendChild(opt);
            });
        }
    } catch (err) {
        console.error(err);
        tbody.innerHTML = `<tr><td colspan="3" class="muted text-center">Gagal memuat data dosen.</td></tr>`;
        showAlertAuto("dosen-error", "Gagal mengambil data dosen dari API.");
    }
}


function editDosenRow(nip, nama) {
    const form = qs("#form-dosen");
    if (!form) return;
    form.mode.value = "edit";
    form.idDosen.value = nip;
    form.nip.value = nip;
    form.nama_dosen.value = nama;
    qs("#btn-dosen-text").textContent = "Simpan Perubahan";
}

async function simpanDosen(e) {
    e.preventDefault();
    showAlertAuto("dosen-error", null);
    showAlertAuto("dosen-success", null);

    const form = e.target;
    const mode = form.mode.value;
    const nip = form.nip.value.trim();
    const nama_dosen = form.nama_dosen.value.trim();
    const username = form.username.value.trim();
    const password = form.password.value.trim();

    if (!nip || !nama_dosen || !username || !password) {
        showAlertAuto("dosen-error", "NIP, Nama, Username, Password wajib diisi.");
        return;
    }

    const payload = {
        nip,
        namaDosen: nama_dosen,
        username,
        password
    };

    try {
        if (mode === "edit") {
            await apiPut(`/dosen/${encodeURIComponent(form.idDosen.value)}`, payload);
            showAlertAuto("dosen-success", "Data dosen berhasil diperbarui.");
        } else {
            await apiPost("/dosen", payload);
            showAlertAuto("dosen-success", "Data dosen berhasil ditambahkan.");
        }
        form.reset();
        form.mode.value = "create";
        form.idDosen.value = "";
        qs("#btn-dosen-text").textContent = "Tambah Dosen";
        loadDosen();
    } catch (err) {
        console.error(err);
        showAlertAuto("dosen-error", "Gagal menyimpan data dosen.");
    }
}

async function hapusDosen(nip) {
    if (!confirm("Yakin ingin menghapus dosen ini?")) return;
    try {
        await apiDelete(`/dosen/${encodeURIComponent(nip)}`);
        loadDosen();
    } catch (err) {
        console.error(err);
        showAlertAuto("dosen-error", "Gagal menghapus dosen.");
    }
}

/* ============ ADMIN: KELOLA MAHASISWA ============ */

async function loadMahasiswa() {
    const tbody = qs("#mhs-body");
    if (!tbody) return;
    tbody.innerHTML = `<tr><td colspan="3" class="muted text-center">Memuat data...</td></tr>`;
    showAlertAuto("mhs-error", null);
    showAlertAuto("mhs-success", null);

    try {
        const data = await apiGet("/mahasiswa");
        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `<tr><td colspan="3" class="muted text-center">Belum ada data mahasiswa.</td></tr>`;
            return;
        }
        tbody.innerHTML = "";
        data.forEach(m => {
            const nim = m.nim || "";
            const nama = m.nama_mahasiswa || m.namaMahasiswa || m.nama || "";
            const prodi = m.prodi || "";
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${nim}</td>
                <td>${nama}</td>
                <td>${prodi}</td>
                <td>
                    <button class="btn-secondary btn-sm" onclick="editMhsRow('${nim.replace(/'/g, "\\'")}', '${nama.replace(/'/g, "\\'")}')">Edit</button>
                    <button class="btn-ghost btn-sm" onclick="hapusMahasiswa('${nim.replace(/'/g, "\\'")}')">Hapus</button>
                </td>
            `;
            tbody.appendChild(tr);
        });
    } catch (err) {
        console.error(err);
        tbody.innerHTML = `<tr><td colspan="3" class="muted text-center">Gagal memuat data mahasiswa.</td></tr>`;
        showAlertAuto("mhs-error", "Gagal mengambil data mahasiswa dari API.");
    }
}

function editMhsRow(nim, nama, prodi) {
    const form = qs("#form-mahasiswa");
    if (!form) return;
    form.mode.value = "edit";
    form.idMahasiswa.value = nim;
    form.nim.value = nim;
    form.nama_mahasiswa.value = nama;
    if (form.prodi) form.prodi.value = prodi || "";
    qs("#btn-mhs-text").textContent = "Simpan Perubahan";
}

async function simpanMahasiswa(e) {
    e.preventDefault();
    showAlertAuto("mhs-error", null);
    showAlertAuto("mhs-success", null);

    const form = e.target;
    const mode = form.mode.value;
    const nim = form.nim.value.trim();
    const nama_mahasiswa = form.nama_mahasiswa.value.trim();
    const prodi = form.prodi.value.trim();
    const username = form.username.value.trim();
    const password = form.password.value.trim();

    if (!nim || !nama_mahasiswa || !prodi || !username || !password) {
        showAlertAuto("mhs-error", "NIM, Nama, Prodi, Username, Password wajib diisi.");
        return;
    }

    const payload = {
        nim,
        nama: nama_mahasiswa,
        prodi,
        username,
        password
    };

    try {
        if (mode === "edit") {
            await apiPut(`/mahasiswa/${encodeURIComponent(form.idMahasiswa.value)}`, payload);
            showAlertAuto("mhs-success", "Data mahasiswa berhasil diperbarui.");
        } else {
            await apiPost("/mahasiswa", payload);
            showAlertAuto("mhs-success", "Data mahasiswa berhasil ditambahkan.");
        }
        form.reset();
        form.mode.value = "create";
        form.idMahasiswa.value = "";
        qs("#btn-mhs-text").textContent = "Tambah Mahasiswa";
        loadMahasiswa();
    } catch (err) {
        console.error(err);
        showAlertAuto("mhs-error", "Gagal menyimpan data mahasiswa.");
    }
}

async function hapusMahasiswa(nim) {
    if (!confirm("Yakin ingin menghapus mahasiswa ini?")) return;
    try {
        await apiDelete(`/mahasiswa/${encodeURIComponent(nim)}`);
        loadMahasiswa();
    } catch (err) {
        console.error(err);
        showAlertAuto("mhs-error", "Gagal menghapus mahasiswa.");
    }
}

/* ============ ADMIN: KELOLA MATA KULIAH ============ */

async function loadMk() {
    const tbody = document.getElementById("mk-body");
    if (!tbody) return;

    tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Memuat data...</td></tr>`;
    showAlertAuto("mk-error", null);
    showAlertAuto("mk-success", null);

    try {
        // Pastikan kelas sudah ada di state (kalau belum, load dulu)
        if (!state.kelas || !state.kelas.length) {
            try {
                const dataKelas = await apiGet("/kelas");
                state.kelas = Array.isArray(dataKelas) ? dataKelas : [];
            } catch (e) {
                console.error("Gagal memuat kelas untuk MK:", e);
            }
        }

        renderKelasToSelect(["mk-kelas"]); // isi dropdown kelas di form mata kuliah

        const data = await apiGet("/matakuliah");
        state.matakuliah = Array.isArray(data) ? data : [];
        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Belum ada data mata kuliah.</td></tr>`;
            return;
        }

        tbody.innerHTML = "";
        data.forEach(mk => {
            const kode = mk.kode_mk || mk.kodeMk || "";
            const nama = mk.nama_mk || mk.namaMk || mk.namaMatakuliah || mk.nama || "";
            const sks = mk.sks ?? "";
            const idKelas = mk.id_kelas ?? mk.idKelas ?? "";

            // Cari nama kelas dari state.kelas
            const kelasObj = state.kelas.find(k => (k.id_kelas ?? k.idKelas) === idKelas);
            const namaKelas = kelasObj ? (kelasObj.nama_kelas || kelasObj.namaKelas || idKelas) : idKelas;

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${kode}</td>
                <td>${nama}</td>
                <td>${sks}</td>
                <td>${namaKelas}</td>
                <td class="mk-dosen" data-kode="${kode}">Memuat...</td>  <!-- kolom dosen -->
                <td>
                    <button class="btn-secondary btn-sm" onclick="editMkRow('${kode.replace(/'/g, "\\'")}')">Edit</button>
                    <button class="btn-ghost btn-sm" onclick="hapusMk('${kode.replace(/'/g, "\\'")}')">Hapus</button>
                </td>
            `;
            tbody.appendChild(tr);

            // muat daftar dosen untuk mk ini
            loadDosenPengampuForMk(kode);
        });
    } catch (err) {
        console.error(err);
        tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Gagal memuat data mata kuliah.</td></tr>`;
        showAlertAuto("mk-error", "Gagal mengambil data mata kuliah.");
    }
}

async function loadDosenPengampuForMk(kodeMk) {
    try {
        const listNip = await apiGet(`/matakuliah/${encodeURIComponent(kodeMk)}/dosen`);
        const cell = qs(`td.mk-dosen[data-kode="${kodeMk}"]`);
        if (!cell) return;

        if (!Array.isArray(listNip) || listNip.length === 0) {
            cell.textContent = "-";
            return;
        }

        // mapping NIP → "nip - nama dosen"
        const labels = listNip.map(nip => {
            const d = state.dosen.find(x => x.nip === nip);
            const nama = d?.nama_dosen || d?.namaDosen || "";
            return nama ? `${nip} - ${nama}` : nip;
        });

        cell.textContent = labels.join(", ");
    } catch (err) {
        console.error(err);
        const cell = qs(`td.mk-dosen[data-kode="${kodeMk}"]`);
        if (cell) cell.textContent = "(gagal memuat)";
    }
}

function editMkRow(kode_mk) {
    const form = document.getElementById("form-mk");
    if (!form) return;

    const mk = state.matakuliah.find(m =>
        (m.kode_mk || m.kodeMk) === kode_mk
    );
    if (!mk) return;

    form.mode.value = "edit";
    form.idMk.value = kode_mk;
    form.kode_mk.value = mk.kode_mk || mk.kodeMk || "";
    form.nama_mk.value = mk.nama_mk || mk.namaMk || mk.namaMatakuliah || "";
    form.sks.value = mk.sks ?? 3;
    form.id_kelas.value = mk.id_kelas ?? mk.idKelas ?? "";
    form.tahun_ajaran.value = mk.tahun_ajaran ?? mk.tahunAjaran ?? "";
    form.semester.value = mk.semester ?? mk.semesterMk ?? "";
    document.getElementById("btn-mk-text").textContent = "Simpan Perubahan";
}


async function simpanMk(e) {
    e.preventDefault();
    showAlertAuto("mk-error", null);
    showAlertAuto("mk-success", null);

    const form = e.target;
    const mode = form.mode.value;

    const kode_mk   = form.kode_mk.value.trim();
    const nama_mk   = form.nama_mk.value.trim();
    const sks       = form.sks.value ? Number(form.sks.value) : 3;
    const id_kelas  = form.id_kelas.value;
    const tahun_ajaran = form.tahun_ajaran.value.trim();
    const semester  = form.semester.value.trim();

    // ambil semua NIP dosen yang dipilih
    const nips = Array
        .from(form.querySelectorAll("#mk-dosen option:checked"))
        .map(o => o.value);

    if (!kode_mk || !nama_mk || !id_kelas || !tahun_ajaran || !semester) {
        showAlertAuto("mk-error", "Kode MK, Nama MK, Kelas, Tahun Ajaran, dan Semester wajib diisi.");
        return;
    }
    if (!nips.length) {
        showAlertAuto("mk-error", "Minimal pilih satu dosen pengampu.");
        return;
    }

    const payload = {
        kodeMk: kode_mk,
        namaMatakuliah: nama_mk,
        sks: Number(sks),
        idKelas: Number(id_kelas),
        tahunAjaran: tahun_ajaran,
        semester: semester,
        nips: nips           // <— daftar NIP dosen pengampu
    };

    try {
        if (mode === "edit" && form.idMk.value) {
            await apiPut(`/matakuliah/${encodeURIComponent(form.idMk.value)}`, payload);
            showAlertAuto("mk-success", "Mata kuliah berhasil diperbarui.");
        } else {
            await apiPost("/matakuliah", payload);
            showAlertAuto("mk-success", "Mata kuliah berhasil ditambahkan.");
        }

        form.reset();
        form.mode.value = "create";
        form.idMk.value = "";
        document.getElementById("btn-mk-text").textContent = "Tambah Mata Kuliah";

        loadMk(); // refresh tabel

    } catch (err) {
        console.error(err);
        showAlertAuto("mk-error", "Gagal menyimpan data mata kuliah.");
    }
}



async function hapusMk(kode_mk) {
    if (!confirm("Yakin ingin menghapus mata kuliah ini?")) return;

    try {
        await apiDelete(`/matakuliah/${encodeURIComponent(kode_mk)}`);
        loadMk();
    } catch (err) {
        console.error(err);
        showAlertAuto("mk-error", "Gagal menghapus mata kuliah.");
    }
}

/* ============ DOSEN: INPUT PRESENSI ============ */

async function handleInputPresensi() {
    showAlertAuto("input-presensi-success", null);
    showAlertAuto("input-presensi-error", null);

    const form = qs("#form-input-presensi");
    const id_kelas = form.id_kelas.value;
    const nim = form.nim.value.trim();
    const status = form.status.value;
    const pertemuan_ke = form.pertemuan_ke.value;
    const tanggal = form.tanggal.value || null;

    if (!id_kelas || !nim || !status || !pertemuan_ke) {
        showAlertAuto("input-presensi-error", "Semua field wajib diisi kecuali tanggal.");
        return;
    }

    const payload = {
        idKelas: Number(id_kelas),
        nim,
        status,
        pertemuanKe: Number(pertemuan_ke),
        tanggal
    };

    try {
        await apiPost("/presensi/dosen", payload);
        showAlertAuto("input-presensi-success", "Presensi berhasil disimpan.");
        form.reset();
        renderKelasToSelect(["select-kelas"]);
    } catch (err) {
        console.error(err);
        showAlertAuto("input-presensi-error", "Gagal menyimpan presensi.");
    }
}

/* ============ DOSEN/ADMIN: REKAP ============ */

async function handleRekap(e) {
    e.preventDefault();
    showAlertAuto("rekap-error", null);

    const form = e.target;
    const id_kelas = form.id_kelas.value;
    const tanggal = form.tanggal.value;

    if (!id_kelas || !tanggal) {
        showAlertAuto("rekap-error", "Kelas dan tanggal wajib diisi.");
        return;
    }

    const tbody = qs("#rekap-body");
    tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Memuat rekap...</td></tr>`;

    try {
        const data = await apiGet(`/presensi/rekap?id_kelas=${encodeURIComponent(id_kelas)}&tanggal=${encodeURIComponent(tanggal)}`);
        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Tidak ada data presensi pada hari tersebut.</td></tr>`;
            return;
        }
        tbody.innerHTML = "";
        data.forEach(r => {
            const nama = r.nama_mahasiswa ?? r.namaMahasiswa ?? r.nama ?? "";
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${r.nim ?? ""}</td>
                <td>${nama}</td>
                <td>${r.status ?? ""}</td>
                <td>${r.pertemuan_ke ?? r.pertemuanKe ?? ""}</td>
                <td>${r.jam ?? r.waktuPresensi ?? ""}</td>
            `;
            tbody.appendChild(tr);
        });
    } catch (err) {
        console.error(err);
        showAlertAuto("rekap-error", "Gagal memuat rekap. Sesuaikan endpoint di backend.");
        tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Gagal memuat data.</td></tr>`;
    }
}

/* ============ ADMIN: PERBAIKI ABSENSI ============ */

async function handleCariAbsensi(e) {
    e.preventDefault();
    showAlertAuto("edit-absensi-error", null);
    showAlertAuto("edit-absensi-success", null);

    const form = e.target;
    const nim = form.nim.value.trim();
    const id_kelas = form.id_kelas.value;
    const tanggal = form.tanggal.value;

    const tbody = qs("#edit-absensi-body");
    tbody.innerHTML = `<tr><td colspan="6" class="muted text-center">Memuat data...</td></tr>`;

    try {
        const params = new URLSearchParams();
        if (nim) params.append("nim", nim);
        if (id_kelas) params.append("id_kelas", id_kelas);
        if (tanggal) params.append("tanggal", tanggal);

        const data = await apiGet(`/presensi/search?${params.toString()}`);
        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `<tr><td colspan="6" class="muted text-center">Tidak ada data absensi yang cocok.</td></tr>`;
            return;
        }
        tbody.innerHTML = "";
        data.forEach(p => {
            const id = p.id_absensi ?? p.idAbsensi;
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${id}</td>
                <td>${p.nim ?? ""}</td>
                <td>${p.id_kelas ?? p.idKelas ?? ""}</td>
                <td>${p.tanggal ?? ""}</td>
                <td>
                    <select data-id="${id}" class="edit-status">
                        <option value="HADIR" ${p.status === "HADIR" ? "selected" : ""}>Hadir</option>
                        <option value="IZIN"  ${p.status === "IZIN"  ? "selected" : ""}>Izin</option>
                        <option value="ALFA"  ${p.status === "ALFA"  ? "selected" : ""}>Alfa</option>
                    </select>
                </td>
                <td>
                    <button class="btn-primary btn-sm" onclick="simpanPerbaikanAbsensi('${id}')">Simpan</button>
                </td>
            `;
            tbody.appendChild(tr);
        });
    } catch (err) {
        console.error(err);
        showAlertAuto("edit-absensi-error", "Gagal mencari data absensi.");
        tbody.innerHTML = `<tr><td colspan="6" class="muted text-center">Gagal memuat data.</td></tr>`;
    }
}

async function simpanPerbaikanAbsensi(id_absensi) {
    showAlertAuto("edit-absensi-success", null);
    showAlertAuto("edit-absensi-error", null);

    const select = qs(`select.edit-status[data-id="${id_absensi}"]`);
    if (!select) return;
    const status = select.value;

    try {
        await apiPut(`/presensi/${encodeURIComponent(id_absensi)}`, { status });
        showAlertAuto("edit-absensi-success", "Status absensi berhasil diperbarui.");
        form.reset();
        form.mode.value = "create";
    } catch (err) {
        console.error(err);
        showAlertAuto("edit-absensi-error", "Gagal memperbarui status absensi.");
    }
}

/* ============ MAHASISWA: ABSENSI ONLINE ============ */

async function handleAbsensiOnline() {
    showAlertAuto("online-success", null);
    showAlertAuto("online-error", null);

    const form = qs("#form-absensi-online");
    const id_kelas = form.id_kelas.value;
    const pertemuan_ke = form.pertemuan_ke.value;
    const status = form.status.value; // 🔽 ambil dari select

    // hanya MAHASISWA (dan ADMIN kalau mau testing)
    if (!state.user || (state.user.role !== "MAHASISWA" && state.user.role !== "ADMIN")) {
        showAlertAuto("online-error", "Hanya akun mahasiswa (atau admin untuk testing) yang dapat absensi online.");
        return;
    }

    if (!id_kelas || !pertemuan_ke || !status) {
        showAlertAuto("online-error", "Kelas, pertemuan, dan status wajib diisi.");
        return;
    }

    // NIM diambil dari data login, bukan dari input bebas (biar tidak bisa pakai NIM orang lain)
    const nim = state.user.nim || state.user.id;
    if (!nim) {
        showAlertAuto("online-error", "NIM pengguna tidak ditemukan. Pastikan login berhasil.");
        return;
    }

    try {
        await apiPost("/presensi/mahasiswa", {
            nim,
            idKelas: Number(id_kelas),
            pertemuanKe: Number(pertemuan_ke),
            status          // 🔽 kirim ke backend
        });
        showAlertAuto("online-success", "Absensi berhasil direkam.");
        form.reset();
    } catch (err) {
        console.error(err);
        showAlertAuto("online-error", "Gagal melakukan absensi online.");
    }
}


/* ============ MAHASISWA: RIWAYAT ============ */

async function handleRiwayat(e) {
    e.preventDefault();
    showAlertAuto("riwayat-error", null);

    const form = e.target;
    const nim = form.nim.value.trim();
    if (!nim) {
        showAlertAuto("riwayat-error", "NIM wajib diisi.");
        return;
    }

    const tbody = qs("#riwayat-body");
    tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Memuat data...</td></tr>`;

    try {
        const data = await apiGet(`/presensi/mahasiswa/${encodeURIComponent(nim)}`);
        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Tidak ada data presensi untuk NIM tersebut.</td></tr>`;
            return;
        }
        tbody.innerHTML = "";
        data.forEach(p => {
            const namaMk = p.nama_mk ?? p.namaMk ?? p.namaMatakuliah ?? p.kode_mk ?? p.kodeMk ?? "";
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${namaMk}</td>
                <td>${p.pertemuan_ke ?? p.pertemuanKe ?? ""}</td>
                <td>${p.status ?? ""}</td>
                <td>${p.tanggal ?? ""}</td>
                <td>${p.jam ?? p.waktuPresensi ?? ""}</td>
            `;
            tbody.appendChild(tr);
        });
    } catch (err) {
        console.error(err);
        showAlertAuto("riwayat-error", "Gagal mengambil riwayat absensi.");
        tbody.innerHTML = `<tr><td colspan="5" class="muted text-center">Gagal memuat data.</td></tr>`;
    }
}

/* ============ LAPORAN ============ */

function handleLaporan(e) {
    e.preventDefault();
    showAlertAuto("laporan-error", null);

    const form = e.target;
    const id_kelas = form.id_kelas.value;
    const from = form.from.value;
    const to = form.to.value;
    const format = form.format.value;

    if (!id_kelas || !from || !to || !format) {
        showAlertAuto("laporan-error", "Semua field wajib diisi.");
        return;
    }

    const url = `/laporan/export?id_kelas=${encodeURIComponent(id_kelas)}&from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}&format=${encodeURIComponent(format)}`;
    window.open(url, "_blank");
}

/* ============ SIDEBAR RESPONSIVE ============ */

function setupSidebarToggle() {
    const btnMenu = qs("#btn-menu");
    const sidebar = qs("#sidebar");
    if (!btnMenu || !sidebar) return;

    btnMenu.addEventListener("click", () => sidebar.classList.toggle("open"));

    qsa(".nav-item").forEach(btn => {
        btn.addEventListener("click", () => sidebar.classList.remove("open"));
    });
}

/* ============ REGISTER: SUBMIT ============ */

async function handleRegister(e) {
    e.preventDefault();
    showAlertAuto("register-success", null);
    showAlertAuto("register-error", null);

    const form = e.target;
    const role = (document.getElementById("register-role")?.value || "").toUpperCase();

    const username = form.username.value.trim();
    const password = form.password.value.trim();

    if (!role) {
        showAlertAuto("register-error", "Silakan pilih role (Admin / Dosen / Mahasiswa) terlebih dahulu.");
        return;
    }
    if (!username || !password) {
        showAlertAuto("register-error", "Username dan password wajib diisi.");
        return;
    }

    try {
        if (role === "ADMIN") {
            showAlertAuto(
                "register-error",
                "Pembuatan admin baru belum didukung. Gunakan akun default: username 'admin', password 'admin123'."
            );
            return;
        }

        if (role === "DOSEN") {
            const nip = form.nip.value.trim();
            const namaDosen = form.namaDosen.value.trim();
            if (!nip || !namaDosen) {
                showAlertAuto("register-error", "NIP dan Nama Dosen wajib diisi.");
                return;
            }

            await apiPost("/dosen", {
                nip,
                namaDosen,
                username,
                password
            });

            showAlertAuto("register-success", "Akun Dosen berhasil dibuat. Silakan login.");
        }

        if (role === "MAHASISWA") {
            const nim = form.nim.value.trim();
            const namaMhs = form.namaMhs.value.trim();
            const prodi = form.prodi.value.trim();

            if (!nim || !namaMhs || !prodi) {
                showAlertAuto("register-error", "NIM, Nama, dan Prodi wajib diisi.");
                return;
            }

            await apiPost("/mahasiswa", {
                nim,
                nama: namaMhs,
                prodi,
                username,
                password
            });

            showAlertAuto("register-success", "Akun Mahasiswa berhasil dibuat. Silakan login.");
        }

        form.reset();
        document.getElementById("register-role").value = "";
        setRegisterRole(""); // reset tampilan

    } catch (err) {
        console.error(err);
        showAlertAuto("register-error", "Gagal mendaftarkan akun. Cek konfigurasi API / duplikasi data.");
    }
}

/* ============ REGISTER: SATU FORM UNTUK 3 ROLE ============ */

function setRegisterRole(role) {
    const hiddenRole = document.getElementById("register-role");
    const desc = document.getElementById("register-role-desc");
    if (!hiddenRole || !desc) return;

    hiddenRole.value = role;

    document.querySelectorAll(".register-group").forEach(el => {
        el.style.display = "none";
    });

    if (role === "ADMIN") {
        document.querySelectorAll(".register-admin").forEach(el => el.style.display = "flex");
        desc.textContent = "Mendaftarkan akun Admin. Disarankan hanya dibuat oleh Admin utama.";
    } else if (role === "DOSEN") {
        document.querySelectorAll(".register-dosen").forEach(el => el.style.display = "flex");
        desc.textContent = "Mendaftarkan akun Dosen. NIP + Username dipakai untuk login.";
    } else if (role === "MAHASISWA") {
        document.querySelectorAll(".register-mhs").forEach(el => el.style.display = "flex");
        desc.textContent = "Mendaftarkan akun Mahasiswa. NIM + Username dipakai untuk login.";
    } else {
        desc.textContent = "Pilih role terlebih dahulu untuk mengisi data akun.";
    }
}

/* ============ INIT ============ */

document.addEventListener("DOMContentLoaded", () => {
    loadKelas();
    loadMk();

    const formLogin = qs("#form-login");
    if (formLogin) formLogin.addEventListener("submit", handleLogin);

    const btnLogout = qs("#btn-logout");
    if (btnLogout) btnLogout.addEventListener("click", handleLogout);

    const formRiwayat = qs("#form-riwayat");
    if (formRiwayat) formRiwayat.addEventListener("submit", handleRiwayat);

    const btnSimpanPresensi = qs("#btn-simpan-presensi");
    if (btnSimpanPresensi) btnSimpanPresensi.addEventListener("click", handleInputPresensi);

    const formRekap = qs("#form-rekap");
    if (formRekap) formRekap.addEventListener("submit", handleRekap);

    const formCariAbsensi = qs("#form-cari-absensi");
    if (formCariAbsensi) formCariAbsensi.addEventListener("submit", handleCariAbsensi);

    const btnAbsenOnline = qs("#btn-absen-online");
    if (btnAbsenOnline) btnAbsenOnline.addEventListener("click", handleAbsensiOnline);

    const formLaporan = qs("#form-laporan");
    if (formLaporan) formLaporan.addEventListener("submit", handleLaporan);

    const formDosen = qs("#form-dosen");
    if (formDosen) formDosen.addEventListener("submit", simpanDosen);

    const formMahasiswa = qs("#form-mahasiswa");
    if (formMahasiswa) formMahasiswa.addEventListener("submit", simpanMahasiswa);

    const formKelas = document.getElementById("form-kelas");
    if (formKelas) formKelas.addEventListener("submit", simpanKelas);

    const formMk = document.getElementById("form-mk");
    if (formMk) formMk.addEventListener("submit", simpanMk);

    qsa(".nav-item").forEach(btn => {
        const screen = btn.getAttribute("data-screen");
        if (!screen) return;
        btn.addEventListener("click", () => showScreen(screen));
    });

    const btnRoleAdmin = document.getElementById("btn-role-admin");
    const btnRoleDosen = document.getElementById("btn-role-dosen");
    const btnRoleMhs = document.getElementById("btn-role-mhs");

    if (btnRoleAdmin) btnRoleAdmin.addEventListener("click", () => setRegisterRole("ADMIN"));
    if (btnRoleDosen) btnRoleDosen.addEventListener("click", () => setRegisterRole("DOSEN"));
    if (btnRoleMhs) btnRoleMhs.addEventListener("click", () => setRegisterRole("MAHASISWA"));

    const formRegister = document.getElementById("form-register");
    if (formRegister) formRegister.addEventListener("submit", handleRegister);

    setupSidebarToggle();
    applyRoleVisibility();   // awal: GUEST
    showScreen("login-screen");
});

/* biar fungsi yang dipanggil inline di HTML bisa diakses */
window.editDosenRow = editDosenRow;
window.hapusDosen = hapusDosen;
window.editMhsRow = editMhsRow;
window.hapusMahasiswa = hapusMahasiswa;
window.editMkRow = editMkRow;
window.hapusMk = hapusMk;
window.simpanPerbaikanAbsensi = simpanPerbaikanAbsensi;
window.editKelasRow = editKelasRow;
window.hapusKelas = hapusKelas;
