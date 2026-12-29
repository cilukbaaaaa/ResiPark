const token = localStorage.getItem('resipark_token');
let currentUser = null;
let cachedAreas = [];

if (!token) {
    window.location.href = '/index.html';
}

async function apiFetch(url, options = {}) {
    const headers = Object.assign({
        'Content-Type': 'application/json',
        'X-Auth-Token': token
    }, options.headers || {});

    const resp = await fetch(url, Object.assign({}, options, { headers }));
    const data = await resp.json();
    if (resp.status === 401 && url === '/api/auth/me') {
        localStorage.removeItem('resipark_token');
        window.location.href = '/index.html';
    }
    return data;
}

function tampilkanPesan(pesan, tipe = 'success') {
    const el = document.getElementById('globalAlert');
    el.textContent = pesan;
    el.className = 'alert ' + (tipe === 'error' ? 'alert-error' : 'alert-success');
    setTimeout(() => {
        el.className = 'alert hidden';
    }, 4500);
}

function escapeHtml(str) {
    return String(str ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}

function formatRupiah(nilai) {
    return 'Rp' + Number(nilai || 0).toLocaleString('id-ID');
}

// Panel tetap di desktop, menjadi laci di layar kecil.
const menuSamping = (() => {
    const body = document.body;
    const menu = document.getElementById('sidebar');
    const tombol = document.getElementById('menuToggle');
    const tutupMenu = document.getElementById('menuClose');
    const lapisan = document.getElementById('menuShade');
    const kecil = window.matchMedia('(max-width: 900px)');
    const halaman = [document.querySelector('.rp-header'), document.getElementById('konten')];

    function tampil(buka) {
        const laci = kecil.matches && buka;
        body.classList.toggle('rp-open', laci);
        menu.inert = kecil.matches && !buka;
        lapisan.hidden = !laci;
        halaman.forEach(el => el.inert = laci);
        const lebar = kecil.matches ? laci : !body.classList.contains('rp-compact');
        tombol.setAttribute('aria-expanded', String(lebar));
        tombol.title = kecil.matches ? 'Buka menu' : (lebar ? 'Ringkas menu' : 'Perluas menu');
        tombol.setAttribute('aria-label', tombol.title);
        if (laci) tutupMenu.focus();
    }

    function tutup() {
        if (!body.classList.contains('rp-open')) return;
        tampil(false);
        tombol.focus({preventScroll: true});
    }

    tombol.onclick = () => {
        if (!kecil.matches) body.classList.toggle('rp-compact');
        tampil(true);
    };
    tutupMenu.onclick = lapisan.onclick = tutup;
    document.addEventListener('keydown', e => {
        if (e.key === 'Escape') tutup();
    });
    kecil.addEventListener('change', () => tampil(false));
    tampil(false);
    return {tutup};
})();

function bukaTab(tabId, btnEl) {
    ['tabGate','tabKendaraan','tabTarif', 'tabDashboard', 'tabAreaSlot', 'tabMember', 'tabSaldoMutasi', 'tabLaporan', 'tabMemberSaya', 'tabAkun', 'tabProfil'].forEach(id => {
        const el = document.getElementById(id);
        if (el) el.classList.add('hidden');
    });
    if(tabId==='tabGate') muatDataGate();
    if(tabId==='tabKendaraan') muatDataKendaraanDanInsiden();
    if(tabId==='tabTarif') kasir.muatTarif();
    const target = document.getElementById(tabId);
    if (target) target.classList.remove('hidden');

    document.querySelectorAll('#sidebar .tab-btn').forEach(button => {
        const aktif = button === btnEl;
        button.classList.toggle('active', aktif);
        if (aktif) button.setAttribute('aria-current', 'page');
        else button.removeAttribute('aria-current');
    });
    menuSamping.tutup();
    window.scrollTo(0, 0);
    document.getElementById('konten').focus({preventScroll: true});

    if (tabId === 'tabDashboard') muatDashboard();
    if (tabId === 'tabAreaSlot') muatAreaDanSlot();
    if (tabId === 'tabAkun') muatUsers();
    if (tabId === 'tabMember' && typeof muatMember === 'function') muatMember();
    if (tabId === 'tabSaldoMutasi' && typeof muatTabSaldoMutasi === 'function') muatTabSaldoMutasi();
    if (tabId === 'tabLaporan' && typeof muatLaporanPendapatan === 'function') muatLaporanPendapatan();
    if (tabId === 'tabMemberSaya' && typeof muatMemberSaya === 'function') muatMemberSaya();
}

async function logout() {
    await apiFetch('/api/auth/logout', { method: 'POST' });
    localStorage.removeItem('resipark_token');
    window.location.href = '/index.html';
}

async function inisialisasi() {
    const me = await apiFetch('/api/auth/me');
    if (!me.sukses) return;
    currentUser = me.data;
    if(currentUser.bolehKelolaAreaSlot){
        document.getElementById('btnTabGate').classList.remove('hidden');
        document.getElementById('btnTabKendaraan').classList.remove('hidden');
    }
    if(currentUser.bolehKelolaAkun) document.getElementById('btnTabTarif').classList.remove('hidden');

    document.getElementById('userBadge').innerHTML =
        `<strong>${escapeHtml(currentUser.namaLengkap)}</strong> <span class="badge badge-${currentUser.role}">${currentUser.role}</span>`;

    // Terapkan otorisasi menu berdasarkan role
    if (!currentUser.bolehKelolaAkun) {
        document.getElementById('btnTabAkun').classList.add('hidden');
    }
    if (!currentUser.bolehKelolaAreaSlot) {
        document.getElementById('btnTabAreaSlot').classList.add('hidden');
        document.getElementById('btnTabMember')?.classList.add('hidden');
        document.getElementById('btnTabSaldoMutasi')?.classList.add('hidden');
        document.getElementById('btnTabLaporan')?.classList.add('hidden');
    } else {
        document.getElementById('btnTabMemberSaya')?.classList.add('hidden');
        if (currentUser.role !== 'ADMIN') {
            // Petugas hanya ubah status slot operasional, bukan CRUD master area/slot
            document.getElementById('panelFormAreaSlot').classList.add('hidden');
        }
    }

    document.getElementById("sidebar").classList.add("siap");
    isiFormProfil();
    await muatDashboard();
    if (currentUser.bolehKelolaAreaSlot) {
        await muatAreaDanSlot();
        if (typeof inisialisasiFiturStaf === 'function') {
            await inisialisasiFiturStaf();
        }
    } else if (typeof muatMemberSaya === 'function') {
        await muatMemberSaya();
    }
    if (currentUser.bolehKelolaAkun) {
        await muatUsers();
        toggleExtraUserMember();
    }

    // Auto-refresh dashboard monitoring setiap 5 detik
    setInterval(() => {
        if (!document.getElementById('tabDashboard').classList.contains('hidden')) {
            muatDashboard();
        }
    }, 5000);
}

// ==================== DASHBOARD MONITORING REAL-TIME ====================

async function muatDashboard() {
    const res = await apiFetch('/api/dashboard');
    if (!res.sukses) return;
    const d = res.data;

    document.getElementById('statTotalSlot').textContent = d.ringkasanSlot.total;
    document.getElementById('statTersedia').textContent = d.ringkasanSlot.tersedia;
    document.getElementById('statTerisi').textContent = d.ringkasanSlot.terisi;
    document.getElementById('statMaintenance').textContent = d.ringkasanSlot.maintenance;

    const m = d.okupansi.motor;
    document.getElementById('labelMotor').textContent = `${m.terisi} / ${m.total} terisi (${m.persen}%)`;
    document.getElementById('barMotor').style.width = m.persen + '%';
    document.getElementById('detailMotor').textContent =
        `Tersedia: ${m.tersedia} | Terisi: ${m.terisi} | Maintenance: ${m.maintenance}`;

    const c = d.okupansi.mobil;
    document.getElementById('labelMobil').textContent = `${c.terisi} / ${c.total} terisi (${c.persen}%)`;
    document.getElementById('barMobil').style.width = c.persen + '%';
    document.getElementById('detailMobil').textContent =
        `Tersedia: ${c.tersedia} | Terisi: ${c.terisi} | Maintenance: ${c.maintenance}`;

    document.getElementById('statPendapatan').textContent = formatRupiah(d.pendapatan.totalHariIni);
    const rinciEl = document.getElementById('statPendapatanRinci');
    if (rinciEl) {
        rinciEl.textContent = `Parkir: ${formatRupiah(d.pendapatan.parkirHariIni || 0)} • Perpanjangan Member: ${formatRupiah(d.pendapatan.perpanjanganHariIni || 0)} (${d.pendapatan.jumlahPerpanjanganHariIni || 0} kartu)`;
    }
    document.getElementById('statTxSelesai').textContent = d.pendapatan.jumlahTransaksiSelesai;
    document.getElementById('statTxAktif').textContent = d.pendapatan.jumlahTransaksiAktif;

    const tbody = document.getElementById('tabelTxAktif');
    if (d.transaksiAktif.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6">Tidak ada kendaraan aktif saat ini.</td></tr>';
    } else {
        tbody.innerHTML = d.transaksiAktif.map(tx => `
            <tr>
                <td><strong>${escapeHtml(tx.kodeTiket)}</strong></td>
                <td>${escapeHtml(tx.platNomor)}</td>
                <td>${escapeHtml(tx.jenisKendaraan)}</td>
                <td>${escapeHtml(tx.kodeSlot)}</td>
                <td>${escapeHtml(tx.waktuMasuk)}</td>
                <td><span class="badge badge-TERISI">${escapeHtml(tx.statusTransaksi)}</span></td>
            </tr>
        `).join('');
    }
}

// ==================== MANAJEMEN AREA & SLOT ====================

async function muatAreaDanSlot() {
    const res = await apiFetch('/api/areas');
    if (!res.sukses) return;
    cachedAreas = res.data;

    const selectArea = document.getElementById('slotAreaId');
    const prevVal = selectArea.value;
    selectArea.innerHTML = '';
    cachedAreas.forEach(a => {
        const opt = document.createElement('option');
        opt.value = a.idArea;
        opt.textContent = `${a.kodeArea} - ${a.namaArea} (${a.lantai})`;
        selectArea.appendChild(opt);
    });
    if (prevVal) selectArea.value = prevVal;

    const isAdmin = currentUser && currentUser.role === 'ADMIN';
    const tbodyArea = document.getElementById('tabelArea');
    tbodyArea.innerHTML = cachedAreas.map(a => `
        <tr>
            <td><strong>${escapeHtml(a.kodeArea)}</strong></td>
            <td>${escapeHtml(a.namaArea)}</td>
            <td>${escapeHtml(a.lantai)} / ${escapeHtml(a.zona)}</td>
            <td>${escapeHtml(a.jenisKendaraan)}</td>
            <td>${a.kapasitas}</td>
            <td>
                <span class="badge badge-TERSEDIA">Tersedia: ${a.tersedia}</span>
                <span class="badge badge-TERISI">Terisi: ${a.terisi}</span>
                <span class="badge badge-MAINTENANCE">Maint: ${a.maintenance}</span>
            </td>
            <td>
                ${isAdmin ? `
                    <button class="btn btn-sm" onclick="editArea(${a.idArea})">Edit</button>
                    <button class="btn btn-sm btn-danger" onclick="hapusArea(${a.idArea})">Hapus</button>
                ` : '<small>Hanya Admin</small>'}
            </td>
        </tr>
    `).join('');

    const tbodySlot = document.getElementById('tabelSlot');
    const allSlots = [];
    cachedAreas.forEach(a => {
        a.daftarSlot.forEach(s => {
            allSlots.push(Object.assign({}, s, { namaArea: a.namaArea }));
        });
    });

    tbodySlot.innerHTML = allSlots.map(s => `
        <tr>
            <td><strong>${escapeHtml(s.kodeSlot)}</strong></td>
            <td>${escapeHtml(s.namaArea)}</td>
            <td>${escapeHtml(s.jenisKendaraan)}</td>
            <td><span class="badge badge-${s.status}">${escapeHtml(s.status)}</span></td>
            <td>${escapeHtml(s.catatan)}</td>
            <td class="actions-inline">
                <button class="btn btn-sm btn-success" onclick="ubahStatusSlot(${s.idSlot}, 'TERSEDIA')">Tersedia</button>
                <button class="btn btn-sm btn-danger" onclick="ubahStatusSlot(${s.idSlot}, 'TERISI')">Terisi</button>
                <button class="btn btn-sm btn-warning" onclick="ubahStatusSlot(${s.idSlot}, 'MAINTENANCE')">Maintenance</button>
                ${isAdmin ? `
                    <button class="btn btn-sm" onclick="editSlot(${s.idSlot})">Edit</button>
                    <button class="btn btn-sm btn-secondary" onclick="hapusSlot(${s.idSlot})">Hapus</button>
                ` : ''}
            </td>
        </tr>
    `).join('');
}

document.getElementById('formArea').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('areaId').value;
    const payload = {
        kodeArea: document.getElementById('areaKode').value,
        namaArea: document.getElementById('areaNama').value,
        lantai: document.getElementById('areaLantai').value,
        zona: document.getElementById('areaZona').value,
        jenisKendaraan: document.getElementById('areaJenis').value,
        kapasitas: document.getElementById('areaKapasitas').value,
        keterangan: document.getElementById('areaKeterangan').value
    };
    const url = id ? `/api/areas/${id}` : '/api/areas';
    const method = id ? 'PUT' : 'POST';
    const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    resetFormArea();
    await muatAreaDanSlot();
    await muatDashboard();
});

function editArea(idArea) {
    const a = cachedAreas.find(x => x.idArea === idArea);
    if (!a) return;
    document.getElementById('judulFormArea').textContent = 'Ubah Area Parkir: ' + a.kodeArea;
    document.getElementById('areaId').value = a.idArea;
    document.getElementById('areaKode').value = a.kodeArea;
    document.getElementById('areaNama').value = a.namaArea;
    document.getElementById('areaLantai').value = a.lantai;
    document.getElementById('areaZona').value = a.zona;
    document.getElementById('areaJenis').value = a.jenisKendaraan;
    document.getElementById('areaKapasitas').value = a.kapasitas;
    document.getElementById('areaKeterangan').value = a.keterangan;
}

function resetFormArea() {
    document.getElementById('judulFormArea').textContent = 'Tambah Area Parkir (PARKING_AREA)';
    document.getElementById('formArea').reset();
    document.getElementById('areaId').value = '';
}

async function hapusArea(idArea) {
    if (!confirm('Hapus area parkir ini beserta seluruh slotnya?')) return;
    const res = await apiFetch(`/api/areas/${idArea}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatAreaDanSlot();
    await muatDashboard();
}

document.getElementById('formSlot').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('slotId').value;
    const payload = {
        idArea: document.getElementById('slotAreaId').value,
        kodeSlot: document.getElementById('slotKode').value,
        jenisKendaraan: document.getElementById('slotJenis').value,
        status: document.getElementById('slotStatus').value,
        catatan: document.getElementById('slotCatatan').value
    };
    const url = id ? `/api/slots/${id}` : '/api/slots';
    const method = id ? 'PUT' : 'POST';
    const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    resetFormSlot();
    await muatAreaDanSlot();
    await muatDashboard();
});

function editSlot(idSlot) {
    let found = null;
    cachedAreas.forEach(a => a.daftarSlot.forEach(s => { if (s.idSlot === idSlot) found = s; }));
    if (!found) return;
    document.getElementById('judulFormSlot').textContent = 'Ubah Slot Parkir: ' + found.kodeSlot;
    document.getElementById('slotId').value = found.idSlot;
    document.getElementById('slotAreaId').value = found.idArea;
    document.getElementById('slotKode').value = found.kodeSlot;
    document.getElementById('slotJenis').value = found.jenisKendaraan;
    document.getElementById('slotStatus').value = found.status;
    document.getElementById('slotCatatan').value = found.catatan;
}

function resetFormSlot() {
    document.getElementById('judulFormSlot').textContent = 'Tambah Slot Parkir (SLOT_PARKIR)';
    document.getElementById('formSlot').reset();
    document.getElementById('slotId').value = '';
}

async function ubahStatusSlot(idSlot, status) {
    let catatan = '';
    if (status === 'MAINTENANCE') {
        catatan = prompt('Catatan perbaikan / maintenance (opsional):', 'Sedang dalam perbaikan') || 'Maintenance';
    } else if (status === 'TERSEDIA') {
        catatan = '-';
    }
    const res = await apiFetch(`/api/slots/${idSlot}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status, catatan })
    });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatAreaDanSlot();
    await muatDashboard();
}

async function hapusSlot(idSlot) {
    if (!confirm('Hapus slot parkir ini?')) return;
    const res = await apiFetch(`/api/slots/${idSlot}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatAreaDanSlot();
    await muatDashboard();
}

// ==================== MANAJEMEN AKUN (ADMIN) ====================

let cachedUsers = [];

function toggleExtraUserMember() {
    const roleEl = document.getElementById('userRole');
    const wrap = document.getElementById('wrapUserMemberExtra');
    const isEdit = Boolean(document.getElementById('userId').value);
    if (!roleEl || !wrap) return;
    wrap.classList.toggle('hidden', isEdit || roleEl.value !== 'MEMBER');
}

async function muatUsers() {
    if (!currentUser || !currentUser.bolehKelolaAkun) return;
    const res = await apiFetch('/api/users');
    if (!res.sukses) return;
    cachedUsers = res.data;

    // Render daftar pendaftaran PETUGAS yang menunggu persetujuan
    const pendingList = cachedUsers.filter(u => u.statusPersetujuan === 'MENUNGGU');
    const badgePending = document.getElementById('badgePendingCount');
    if (badgePending) badgePending.textContent = `${pendingList.length} menunggu`;

    const tbodyPending = document.getElementById('tabelPendingPetugas');
    if (tbodyPending) {
        if (pendingList.length === 0) {
            tbodyPending.innerHTML = '<tr><td colspan="6" class="text-muted">Tidak ada pendaftaran petugas yang menunggu persetujuan.</td></tr>';
        } else {
            tbodyPending.innerHTML = pendingList.map(u => `
                <tr>
                    <td><strong>${escapeHtml(u.username)}</strong></td>
                    <td>${escapeHtml(u.namaLengkap)}</td>
                    <td>${escapeHtml(u.noHp)}</td>
                    <td>${escapeHtml(u.infoKhusus)}</td>
                    <td><span class="badge badge-MENUNGGU">${escapeHtml(u.statusPersetujuan)}</span></td>
                    <td class="actions-inline">
                        <button type="button" class="btn btn-sm btn-success" onclick="setujuiPetugas(${u.idPengguna})">Setujui</button>
                        <button type="button" class="btn btn-sm btn-danger" onclick="tolakPetugas(${u.idPengguna})">Tolak</button>
                    </td>
                </tr>
            `).join('');
        }
    }

    document.getElementById('tabelUsers').innerHTML = cachedUsers.map(u => {
        const isAdminUtama = u.role === 'ADMIN';
        const stPersetujuan = u.statusPersetujuan || 'DISETUJUI';
        return `
            <tr>
                <td>${u.idPengguna}</td>
                <td><strong>${escapeHtml(u.username)}</strong></td>
                <td>${escapeHtml(u.namaLengkap)}</td>
                <td><span class="badge badge-${escapeHtml(u.role)}">${escapeHtml(u.role)}</span></td>
                <td>${escapeHtml(u.noHp)}</td>
                <td>${escapeHtml(u.infoKhusus)}</td>
                <td><span class="badge badge-${escapeHtml(stPersetujuan)}">${escapeHtml(stPersetujuan)}</span></td>
                <td>${u.aktif ? 'Aktif' : 'Nonaktif'}</td>
                <td class="actions-inline">
                    ${stPersetujuan === 'MENUNGGU' ? `
                        <button type="button" class="btn btn-sm btn-success" onclick="setujuiPetugas(${u.idPengguna})">Setujui</button>
                        <button type="button" class="btn btn-sm btn-warning" onclick="tolakPetugas(${u.idPengguna})">Tolak</button>
                    ` : ''}
                    ${isAdminUtama ? '<small class="text-muted">Admin Utama</small>' : `
                        <button type="button" class="btn btn-sm" onclick="editUser(${u.idPengguna})">Edit</button>
                        <button type="button" class="btn btn-sm btn-danger" onclick="hapusUser(${u.idPengguna})">Hapus</button>
                    `}
                </td>
            </tr>
        `;
    }).join('');
}

async function setujuiPetugas(id) {
    const res = await apiFetch(`/api/users/${id}/approve`, { method: 'POST' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatUsers();
}

async function tolakPetugas(id) {
    if (!confirm('Tolak pendaftaran petugas ini?')) return;
    const res = await apiFetch(`/api/users/${id}/reject`, { method: 'POST' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatUsers();
}

document.getElementById('formUser').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('userId').value;
    const payload = {
        username: document.getElementById('userUsername').value.trim(),
        password: document.getElementById('userPassword').value,
        namaLengkap: document.getElementById('userNama').value.trim(),
        role: document.getElementById('userRole').value,
        noHp: document.getElementById('userHp').value.trim(),
        infoKhusus: document.getElementById('userInfo').value.trim(),
        aktif: document.getElementById('userAktif').value,
        platNomor: document.getElementById('userPlat')?.value.trim() || '-',
        jenisKendaraan: document.getElementById('userJenisKendaraan')?.value || 'MOTOR'
    };
    const url = id ? `/api/users/${id}` : '/api/users';
    const method = id ? 'PUT' : 'POST';
    const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    resetFormUser();
    await muatUsers();
    if (typeof muatMember === 'function') await muatMember();
    if (typeof muatOpsiPenggunaMember === 'function') await muatOpsiPenggunaMember();
});

function editUser(id) {
    const u = cachedUsers.find(x => x.idPengguna === id);
    if (!u || u.role === 'ADMIN') return;
    document.getElementById('judulFormUser').textContent = 'Ubah Akun: ' + u.username;
    document.getElementById('userId').value = u.idPengguna;
    document.getElementById('userUsername').value = u.username;
    document.getElementById('userPassword').value = '';
    document.getElementById('userNama').value = u.namaLengkap;
    document.getElementById('userRole').value = u.role;
    document.getElementById('userHp').value = u.noHp;
    document.getElementById('userInfo').value = u.infoKhusus;
    document.getElementById('userAktif').value = u.aktif ? 'true' : 'false';
    toggleExtraUserMember();
}

function resetFormUser() {
    document.getElementById('judulFormUser').textContent = 'Daftarkan Akun Baru (Petugas / Member)';
    document.getElementById('formUser').reset();
    document.getElementById('userId').value = '';
    toggleExtraUserMember();
}

async function hapusUser(id) {
    if (!confirm('Hapus akun pengguna ini?')) return;
    const res = await apiFetch(`/api/users/${id}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatUsers();
}

// ==================== PROFIL & UBAH PASSWORD ====================

function isiFormProfil() {
    if (!currentUser) return;
    document.getElementById('profilUsername').value = currentUser.username;
    document.getElementById('profilRole').value = currentUser.role;
    document.getElementById('profilNama').value = currentUser.namaLengkap;
    document.getElementById('profilHp').value = currentUser.noHp;
    document.getElementById('profilInfo').value = currentUser.infoKhusus;
}

document.getElementById('formProfil').addEventListener('submit', async (e) => {
    e.preventDefault();
    const payload = {
        namaLengkap: document.getElementById('profilNama').value,
        noHp: document.getElementById('profilHp').value,
        infoKhusus: document.getElementById('profilInfo').value
    };
    const res = await apiFetch('/api/auth/profile', { method: 'PUT', body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    currentUser = res.data;
    document.getElementById('userBadge').innerHTML =
        `<strong>${escapeHtml(currentUser.namaLengkap)}</strong> <span class="badge badge-${currentUser.role}">${currentUser.role}</span>`;
    tampilkanPesan(res.pesan);
});

document.getElementById('formPassword').addEventListener('submit', async (e) => {
    e.preventDefault();
    const payload = {
        passwordLama: document.getElementById('passLama').value,
        passwordBaru: document.getElementById('passBaru').value
    };
    const res = await apiFetch('/api/auth/password', { method: 'PUT', body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    document.getElementById('formPassword').reset();
    tampilkanPesan(res.pesan);
});

document.addEventListener("DOMContentLoaded", inisialisasi);
