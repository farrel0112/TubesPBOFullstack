/* global form */

const API_BASE = ""; // kalau backend beda origin/port, isi misal "http://localhost:8001"

const state = {
    user: null,
    kelas: [],
    matakuliah: [],
    dosen: []
};

const SESSION_KEY = "absensi_session_v1";

function saveSession(user) {
  localStorage.setItem(SESSION_KEY, JSON.stringify(user));
}

function loadSession() {
  try {
    const raw = localStorage.getItem(SESSION_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function clearSession() {
  localStorage.removeItem(SESSION_KEY);
}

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
    
    if (id === "rekap-absensi-dosen") {
        initRekapAbsensiDosen();
    }
    
    if (id === "riwayat-screen") {
        initRiwayatScreen();
    }
    
    if (id === "presensi-admin-screen") {
        loadPresensiAdmin();
    }
    
    if (id === "input-presensi-screen") {
        loadKelasDosen();
    }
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

async function apiGet(url) {
    const res = await fetch(url, {
        method: "GET",
        credentials: "include" // 🔥 WAJIB
    });

    if (!res.ok) {
        throw new Error("API error");
    }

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
        saveSession(data);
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
  clearSession();
  qs("#user-pill").style.display = "none";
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

async function apiGet(url) {
  const res = await fetch(url, {
    headers: {
      "X-Role": state.user?.role,
      "X-NIP": state.user?.nip
    }
  });

  if (!res.ok) throw new Error("API error");
  return res.json();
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

function initRiwayatScreen() {
    const role = state.user?.role;
    const adminFilter = qs("#riwayat-admin-filter");

    if (!adminFilter) return;

    if (role === "ADMIN") {
        adminFilter.style.display = "flex";
    } else {
        adminFilter.style.display = "none";
    }
}

function renderKelasToSelect(selectIds = []) {
    if (!Array.isArray(state.kelas)) return;

    selectIds.forEach(id => {
        const select = document.getElementById(id);
        if (!select) return;

        // RESET SEKALI
        select.innerHTML = `<option value="">Pilih kelas...</option>`;

        // ISI SEMUA KELAS
        state.kelas.forEach(k => {
            const opt = document.createElement("option");
            opt.value = k.id_kelas ?? k.idKelas;
            opt.textContent = k.nama_kelas ?? k.namaKelas ?? opt.value;
            select.appendChild(opt);
        });
    });

    console.log("KELAS DIRENDER KE SELECT:", state.kelas.length);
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

    // set mode edit
    form.mode.value = "edit";
    form.idDosen.value = nip;

    // isi field
    form.nip.value = nip;
    form.nama_dosen.value = nama;

    // 🔒 KUNCI FIELD NIP
    form.nip.readOnly = true;          // tidak bisa diketik
    form.nip.classList.add("readonly"); // opsional styling

    qs("#btn-dosen-text").textContent = "Simpan Perubahan";
}

function resetFormDosen() {
    const form = qs("#form-dosen");
    if (!form) return;

    form.reset();
    form.mode.value = "create";
    form.idDosen.value = "";

    // 🔓 BUKA KUNCI NIP
    form.nip.readOnly = false;
    form.nip.classList.remove("readonly");

    qs("#btn-dosen-text").textContent = "Tambah Dosen";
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
        resetFormDosen();     // ← KEMBALIKAN KE MODE NORMAL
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
        state.mahasiswa = Array.isArray(data) ? data : [];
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
                    <button class="btn-secondary btn-sm" onclick="editMhsRow('${nim.replace(/'/g, "\\'")}')">Edit</button>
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

function editMhsRow(nim) {
    const form = qs("#form-mahasiswa");
    if (!form) return;

    const mhs = state.mahasiswa.find(m =>
        (m.nim || m.idMahasiswa) === nim
    );
    if (!mhs) return;

    form.mode.value = "edit";
    form.idMahasiswa.value = nim;

    form.nim.value = nim;
    form.nim.readOnly = true;
    form.nim.classList.add("readonly");

    form.nama_mahasiswa.value = mhs.nama_mahasiswa || mhs.namaMahasiswa || "";
    form.prodi.value = mhs.prodi || "";

    qs("#btn-mhs-text").textContent = "Simpan Perubahan";
}

function resetFormMahasiswa() {
    const form = qs("#form-mahasiswa");
    if (!form) return;

    form.reset();
    form.mode.value = "create";
    form.idMahasiswa.value = "";

    form.nim.readOnly = false;
    form.nim.classList.remove("readonly");

    qs("#btn-mhs-text").textContent = "Tambah Mahasiswa";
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
        resetFormMahasiswa();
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
    form.kode_mk.value = kode_mk;
    form.kode_mk.readOnly = true;
    form.kode_mk.classList.add("readonly");
    form.nama_mk.value = mk.nama_mk || mk.namaMk || mk.namaMatakuliah || "";
    form.sks.value = mk.sks ?? 3;
    form.id_kelas.value = mk.id_kelas ?? mk.idKelas ?? "";
    form.tahun_ajaran.value = mk.tahun_ajaran ?? mk.tahunAjaran ?? "";
    form.semester.value = mk.semester ?? mk.semesterMk ?? "";
    document.getElementById("btn-mk-text").textContent = "Simpan Perubahan";
}

function resetFormMk() {
    const form = qs("#form-mk");
    if (!form) return;

    form.reset();
    form.mode.value = "create";
    form.idMk.value = "";

    form.kode_mk.readOnly = false;
    form.kode_mk.classList.remove("readonly");

    qs("#btn-mk-text").textContent = "Tambah Mata Kuliah";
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
        resetFormMk();
        loadMk();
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
    const kode_mk = form.kode_mk.value;
    const nim = form.nim.value.trim();
    const status = form.status.value;
    const pertemuan_ke = form.pertemuan_ke.value;
    const tanggal = form.tanggal.value || null;

    if (!id_kelas || !kode_mk || !nim || !status || !pertemuan_ke) {
        showAlertAuto("input-presensi-error", "Semua field wajib diisi kecuali tanggal.");
        return;
    }

    const payload = {
        idKelas: Number(id_kelas),
        kodeMk: kode_mk,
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

async function loadKelasDosen() {
    const select = qs("#select-kelas");
    select.innerHTML = `<option value="">Pilih kelas...</option>`;

    const data = await apiGet("/dosen/kelas");

    data.forEach(k => {
        select.innerHTML += `
            <option value="${k.idKelas}">
                ${k.namaKelas}
            </option>
        `;
    });
}


function initRekapAbsensiDosen() {
    loadMatakuliahRekap();

    const btn = qs("#btn-rekap-dosen");
    if (!btn) {
        console.warn("Button rekap dosen tidak ditemukan");
        return;
    }

    btn.onclick = () => {
        console.log("CLICK REKAP DOSEN");
        handleRekapDosen();
    };
}

async function loadMatakuliahRekap() {
    const select = qs("#rekap-matakuliah");
    if (!select) return;

    select.innerHTML = `<option value="">Memuat...</option>`;

    try {
        const data = await apiGet("/matakuliah/rekap");

        select.innerHTML = `<option value="">Pilih Mata Kuliah</option>`;

        data.forEach(mk => {
            const opt = document.createElement("option");
            opt.value = mk.kodeMk ?? mk.kode_mk;
            opt.textContent = `${mk.nama ?? mk.nama_mk} (${mk.kodeMk ?? mk.kode_mk})`;
            select.appendChild(opt);
        });

    } catch (err) {
        console.error(err);
        select.innerHTML = `<option value="">Gagal memuat matakuliah</option>`;
    }
}

async function handleRekapDosen() {
    console.log("HANDLE REKAP DOSEN DIPANGGIL");

    const kodeMk = qs("#rekap-matakuliah")?.value;
    const tanggal = qs("#rekap-tanggal")?.value;
    const tbody = qs("#rekap-body");

    if (!kodeMk || !tanggal) {
        tbody.innerHTML = `
            <tr><td colspan="6" class="muted text-center">
                Mata kuliah dan tanggal wajib dipilih
            </td></tr>`;
        return;
    }

    tbody.innerHTML = `
        <tr><td colspan="6" class="muted text-center">
            Memuat data...
        </td></tr>`;

    try {
        const data = await apiGet(
            `/presensi/rekap/matakuliah?kode_mk=${encodeURIComponent(kodeMk)}&tanggal=${tanggal}`
        );

        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `
                <tr><td colspan="6" class="muted text-center">
                    Tidak ada data absensi
                </td></tr>`;
            return;
        }

        tbody.innerHTML = "";
        data.forEach(r => {
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${r.nim}</td>
                <td>${r.mahasiswa}</td>
                <td>${r.namaKelas}</td>
                <td>${r.status}</td>
                <td>${r.pertemuanKe}</td>
                <td>${r.waktuPresensi}</td>
            `;
            tbody.appendChild(tr);
        });

    } catch (err) {
        console.error(err);
        tbody.innerHTML = `
            <tr><td colspan="6" class="muted text-center">
                Gagal memuat rekap
            </td></tr>`;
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

        const data = await apiGet(`/presensi/rekap?${params.toString()}`);

        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `<tr><td colspan="6" class="muted text-center">Tidak ada data absensi yang cocok.</td></tr>`;
            return;
        }
        tbody.innerHTML = "";
        data.forEach(p => {
            const id = p.id_absensi ?? p.idAbsensi;
            const status = (p.status || "").toUpperCase(); // ⬅️ PENTING

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${p.matakuliah ?? "-"}</td>
                <td>${p.nim ?? ""}</td>
                <td>${p.namaKelas ?? "-"}</td>
                <td>${p.tanggal ?? ""}</td>
                <td>
                    <select class="edit-status" data-id="${id}">
                        <option value="HADIR" ${status === "HADIR" ? "selected" : ""}>Hadir</option>
                        <option value="IZIN"  ${status === "IZIN"  ? "selected" : ""}>Izin</option>
                        <option value="ALFA"  ${status === "ALFA"  ? "selected" : ""}>Alfa</option>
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
    const pertemuanKe = Number(form.pertemuan_ke.value);
    const status = form.status.value; // 🔽 ambil dari select
    const kodeMk = form.kode_mk.value;

    if (!kodeMk) {
        showAlertAuto("online-error", "Mata kuliah wajib dipilih.");
        return;
    }

    // hanya MAHASISWA (dan ADMIN kalau mau testing)
    if (!state.user || (state.user.role !== "MAHASISWA" && state.user.role !== "ADMIN")) {
        showAlertAuto("online-error", "Hanya akun mahasiswa (atau admin untuk testing) yang dapat absensi online.");
        return;
    }

    if (!id_kelas || !pertemuanKe || !status) {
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
            idKelas: Number(id_kelas),
            kodeMk,
            nim,
            status,
            pertemuanKe
        });
        showAlertAuto("online-success", "Absensi berhasil direkam.");
        form.reset();
    } catch (err) {
        console.error(err);
        showAlertAuto("online-error", "Gagal melakukan absensi online.");
    }
}


/* ============ MAHASISWA: RIWAYAT ============ */

async function handleRiwayatMahasiswa() {
    const tbody = qs("#riwayat-body");
    const errorBox = qs("#riwayat-error");
    const role = state.user?.role;

    if (errorBox) {
        errorBox.style.display = "none";
        errorBox.textContent = "";
    }

    tbody.innerHTML = `
        <tr>
            <td colspan="5" class="muted text-center">
                Memuat riwayat absensi...
            </td>
        </tr>
    `;

    try {
        let url = "/presensi/riwayat";

        // 🔐 ADMIN boleh kirim NIM
        if (role === "ADMIN") {
            const nim = qs("#riwayat-nim-admin")?.value;
            if (!nim) {
                throw new Error("NIM wajib diisi untuk admin");
            }
            url += `?nim=${encodeURIComponent(nim)}`;
        }

        // 🔐 MAHASISWA → TIDAK kirim NIM
        const data = await apiGet(url);

        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="5" class="muted text-center">
                        Tidak ada riwayat absensi
                    </td>
                </tr>
            `;
            return;
        }

        tbody.innerHTML = "";

        data.forEach(r => {
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${r.matakuliah ?? "-"}</td>
                <td>${r.pertemuanKe ?? "-"}</td>
                <td>${r.status ?? "-"}</td>
                <td>${r.tanggal ?? "-"}</td>
                <td>${r.waktuPresensi ?? "-"}</td>
            `;
            tbody.appendChild(tr);
        });

    } catch (err) {
        console.error(err);

        tbody.innerHTML = `
            <tr>
                <td colspan="5" class="muted text-center">
                    Gagal memuat data
                </td>
            </tr>
        `;

        if (errorBox) {
            errorBox.style.display = "block";
            errorBox.textContent =
                err.message || "Gagal mengambil riwayat absensi.";
        }
    }
}

async function loadPresensiAdmin() {
    const tbody = qs("#presensi-admin-body");
    if (!tbody) return;

    tbody.innerHTML = `
        <tr>
            <td colspan="8" class="muted text-center">
                Memuat data presensi...
            </td>
        </tr>
    `;

    try {
        const data = await apiGet("/presensi");

        if (!Array.isArray(data) || data.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="8" class="muted text-center">
                        Belum ada data presensi
                    </td>
                </tr>
            `;
            return;
        }

        tbody.innerHTML = "";

        data.forEach(p => {
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${p.nim}</td>
                <td>${p.mahasiswa}</td>
                <td>${p.namaKelas}</td>
                <td>${p.matakuliah}</td>
                <td>${p.status}</td>
                <td>${p.pertemuanKe}</td>
                <td>${p.tanggal}</td>
                <td>${p.waktuPresensi}</td>
            `;
            tbody.appendChild(tr);
        });

    } catch (err) {
        console.error(err);
        tbody.innerHTML = `
            <tr>
                <td colspan="8" class="muted text-center">
                    Gagal memuat data presensi
                </td>
            </tr>
        `;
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

qs("#form-laporan").addEventListener("submit", e => {
    e.preventDefault();

    const form = e.target;
    const idKelas = form.id_kelas.value;
    const from = form.from.value;
    const to = form.to.value;

    const url =
        `/laporan/pdf?id_kelas=${idKelas}&from=${from}&to=${to}`;

    window.open(API_BASE + url, "_blank");
});

/* ============ INIT ============ */

document.addEventListener("DOMContentLoaded", () => {
    loadKelas();
    loadMk();
    loadMatakuliahRekap();

    const formLogin = qs("#form-login");
    if (formLogin) formLogin.addEventListener("submit", handleLogin);

    const btnLogout = qs("#btn-logout");
    if (btnLogout) btnLogout.addEventListener("click", handleLogout);

    const btnRiwayat = qs("#btn-riwayat");
    if (btnRiwayat) {
        btnRiwayat.addEventListener("click", handleRiwayatMahasiswa);
    }

    const btnSimpanPresensi = qs("#btn-simpan-presensi");
    if (btnSimpanPresensi) btnSimpanPresensi.addEventListener("click", handleInputPresensi);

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
    
    const kelasSelect = qs("#select-kelas");
    const mkSelect = qs("#select-mk");
    const onlineKelas = qs("#online-kelas");
    const onlineMk = qs("#online-matakuliah");

    if (onlineKelas && onlineMk) {
        onlineKelas.addEventListener("change", async e => {
            const idKelas = e.target.value;

            onlineMk.innerHTML = `<option value="">Memuat mata kuliah...</option>`;
            onlineMk.disabled = true;

            if (!idKelas) {
                onlineMk.innerHTML = `<option value="">Pilih mata kuliah...</option>`;
                return;
            }

            try {
                const data = await apiGet(`/mahasiswa/matakuliah?id_kelas=${idKelas}`);

                onlineMk.innerHTML = `<option value="">Pilih mata kuliah...</option>`;

                data.forEach(mk => {
                    const opt = document.createElement("option");
                    opt.value = mk.kodeMk ?? mk.kode_mk;
                    opt.textContent = mk.nama ?? mk.nama_mk;
                    onlineMk.appendChild(opt);
                });

                onlineMk.disabled = false;

            } catch (err) {
                console.error(err);
                onlineMk.innerHTML = `<option value="">Gagal memuat MK</option>`;
            }
        });
    }

    kelasSelect.addEventListener("change", async () => {
        const idKelas = kelasSelect.value;

        mkSelect.innerHTML = `<option value="">Memuat...</option>`;
        mkSelect.disabled = true;

        if (!idKelas) return;

        try {
            // 🔑 endpoint DOSEN
            const data = await apiGet(`/dosen/matakuliah?id_kelas=${idKelas}`);

            mkSelect.innerHTML = `<option value="">Pilih mata kuliah...</option>`;

            data.forEach(mk => {
                const opt = document.createElement("option");
                opt.value = mk.kodeMk ?? mk.kode_mk;
                opt.textContent = mk.nama ?? mk.nama_mk;
                mkSelect.appendChild(opt);
            });

            mkSelect.disabled = false;

        } catch (e) {
            console.error(e);
            mkSelect.innerHTML = `<option value="">Gagal memuat MK</option>`;
        }
    });

    setupSidebarToggle();
    
    const saved = loadSession();
    if (saved) {
      state.user = saved;

      const displayName =
        saved.name ||
        saved.nama ||
        saved.nama_mahasiswa ||
        saved.nama_dosen ||
        saved.username ||
        "-";

      qs("#user-name").textContent = displayName;
      qs("#user-role").textContent = saved.role || "-";
      qs("#user-pill").style.display = "inline-flex";
    }
    applyRoleVisibility();   // awal: GUEST
    if (state.user) {
      showScreen("dashboard-screen");
      loadDashboard();
    } else {
      showScreen("login-screen");
    }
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
