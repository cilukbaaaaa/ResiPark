// ==================== FITUR RESIPARK ====================
// 1. Manajemen Member Apartemen & Masa Berlaku Kartu (CRUD + Perpanjangan)
// 2. Masa Berlaku, Riwayat Perpanjangan & Riwayat Parkir Member (tanpa saldo member)
// 3. Laporan Pendapatan & Rekap Harian/Bulanan (Parkir + Perpanjangan Member) + Ekspor CSV/PDF/Print

let cachedMembers = [];
let cachedOpsiPengguna = [];
let cachedPerpanjangan = [];
let activeSubTabSaldo = 'mutasi';
let activeMemberForExtend = null;
let activeMemberForMk = null;

function formatKendaraanHtml(m) {
    const list = (m && Array.isArray(m.daftarKendaraan) && m.daftarKendaraan.length > 0)
        ? m.daftarKendaraan
        : (m && m.platNomor && m.platNomor !== '-' ? [{ platNomor: m.platNomor, jenisKendaraan: m.jenisKendaraan }] : []);
    if (list.length === 0) return '<span class="text-muted">Belum ada</span>';
    return list.map(k => `<div><strong>${escapeHtml(k.platNomor)}</strong> <small class="text-muted">(${escapeHtml(k.jenisKendaraan)})</small></div>`).join('');
}

function formatKendaraanTeks(m) {
    const list = (m && Array.isArray(m.daftarKendaraan) && m.daftarKendaraan.length > 0)
        ? m.daftarKendaraan
        : (m && m.platNomor && m.platNomor !== '-' ? [{ platNomor: m.platNomor, jenisKendaraan: m.jenisKendaraan }] : []);
    if (list.length === 0) return '-';
    return list.map(k => `${k.platNomor} (${k.jenisKendaraan})`).join(', ');
}

function jumlahKendaraanMember(m) {
    if (m && Array.isArray(m.daftarKendaraan)) return m.daftarKendaraan.length;
    return (m && m.platNomor && m.platNomor !== '-') ? 1 : 0;
}

function todayIso() {
    const d = new Date();
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
}

function addDaysIso(isoStr, days) {
    const d = isoStr ? new Date(isoStr + 'T00:00:00') : new Date();
    d.setDate(d.getDate() + days);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
}

function addMonthsIso(isoStr, months) {
    const d = isoStr ? new Date(isoStr + 'T00:00:00') : new Date();
    d.setMonth(d.getMonth() + months);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
}

function labelMetodeBayar(m) {
    const u = String(m || '-').toUpperCase();
    if (u === 'GRATIS_MEMBER') return 'GRATIS MEMBER';
    if (u === 'SALDO_MEMBER') return 'RIWAYAT LAMA';
    return u;
}

function bukaModal(id) {
    document.getElementById(id)?.classList.remove('hidden');
}

function tutupModal(id) {
    document.getElementById(id)?.classList.add('hidden');
}

async function inisialisasiFiturStaf() {
    resetFormMember();
    isiDropdownAreaLaporan();
    setPresetLaporan('bulan', false);
    await muatOpsiPenggunaMember();
    await muatMember();
    await muatMasaBerlakuDanPerpanjangan();
    await muatLaporanPendapatan();

    document.getElementById('filterMemberQ')?.addEventListener('input', muatMember);
    document.getElementById('filterMemberStatus')?.addEventListener('change', muatMember);
    document.getElementById('filterMemberJenis')?.addEventListener('change', muatMember);
}

// ==================== 1. MANAJEMEN MEMBER APARTEMEN ====================

async function muatOpsiPenggunaMember() {
    const res = await apiFetch('/api/members/opsi-pengguna');
    if (!res.sukses) return;
    cachedOpsiPengguna = res.data || [];
    const sel = document.getElementById('memberIdPengguna');
    if (!sel) return;
    const prev = sel.value;
    sel.innerHTML = '<option value="">-- Tidak ditautkan --</option>' +
        cachedOpsiPengguna.map(u =>
            `<option value="${u.idPengguna}">${escapeHtml(u.username)} — ${escapeHtml(u.namaLengkap)} (${escapeHtml(u.infoKhusus)})</option>`
        ).join('');
    if (prev) sel.value = prev;
}

async function muatMember() {
    const q = document.getElementById('filterMemberQ')?.value || '';
    const status = document.getElementById('filterMemberStatus')?.value || 'SEMUA';
    const jenis = document.getElementById('filterMemberJenis')?.value || 'SEMUA';
    const qs = new URLSearchParams({ q, status, jenis }).toString();

    const res = await apiFetch('/api/members?' + qs);
    if (!res.sukses) return;
    const r = res.data.ringkasan;
    const items = res.data.items || [];

    if (!q && status === 'SEMUA' && jenis === 'SEMUA') {
        cachedMembers = items;
        isiDropdownMemberSelects();
    } else if (cachedMembers.length === 0) {
        const full = await apiFetch('/api/members');
        if (full.sukses) {
            cachedMembers = full.data.items || [];
            isiDropdownMemberSelects();
        }
    }

    document.getElementById('statMemberTotal').textContent = r.total;
    document.getElementById('statMemberAktif').textContent = r.aktif;
    document.getElementById('statMemberExpired').textContent = r.kedaluwarsa + r.nonaktif;
    const totalExtEl = document.getElementById('statMemberTotalExt');
    if (totalExtEl) totalExtEl.textContent = formatRupiah(r.totalPendapatanPerpanjangan || 0);

    const isAdmin = currentUser && currentUser.role === 'ADMIN';
    const tbody = document.getElementById('tabelMember');
    if (items.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6" class="text-muted">Tidak ada data member sesuai filter.</td></tr>';
        return;
    }

    tbody.innerHTML = items.map(m => {
        const ef = (m.statusEfektif || m.statusAktif || 'AKTIF').toUpperCase();
        const terblokir = ef !== 'AKTIF';
        const sisaText = m.sisaHari < 0
            ? `<small class="text-danger"><strong>DIBLOKIR</strong> — Telat ${Math.abs(m.sisaHari)} hari (Dihitung Tamu)</small>`
            : (ef === 'AKTIF'
                ? `<small class="text-success">Sisa ${m.sisaHari} hari — GRATIS</small>`
                : `<small class="text-danger">Nonaktif — Dihitung Tamu</small>`);
        const toggleTarget = m.statusAktif === 'AKTIF' ? 'NONAKTIF' : 'AKTIF';
        const toggleLabel = m.statusAktif === 'AKTIF' ? 'Nonaktif' : 'Aktifkan';
        const jmlK = jumlahKendaraanMember(m);
        return `
            <tr>
                <td>
                    <strong>${escapeHtml(m.nomorKartu)}</strong><br>
                    <small class="text-muted">${escapeHtml(m.noHp)}</small>
                </td>
                <td>
                    <strong>${escapeHtml(m.namaMember)}</strong><br>
                    <small class="text-muted">${escapeHtml(m.unitApartemen)}</small>
                </td>
                <td>${formatKendaraanHtml(m)}</td>
                <td>
                    ${escapeHtml(m.berlakuMulai)} s/d<br>
                    <strong>${escapeHtml(m.berlakuHingga)}</strong><br>
                    ${sisaText}
                </td>
                <td><span class="badge ${terblokir ? (ef === 'KEDALUWARSA' ? 'badge-DIBLOKIR' : 'badge-NONAKTIF') : 'badge-AKTIF'}">${ef === 'KEDALUWARSA' ? 'DIBLOKIR' : escapeHtml(ef)}</span></td>
                <td class="actions-inline">
                    <button type="button" class="btn btn-sm btn-success" onclick="bukaModalKendaraanMember(${m.idMember})">Kendaraan (${jmlK})</button>
                    <a class="btn btn-sm btn-info" href="/riwayat-member.html?idMember=${m.idMember}">Riwayat</a>
                    <button type="button" class="btn btn-sm" onclick="editMember(${m.idMember})">Edit</button>
                    <button type="button" class="btn btn-sm btn-warning" onclick="ubahStatusMember(${m.idMember}, '${toggleTarget}')">${toggleLabel}</button>
                    ${isAdmin ? `<button type="button" class="btn btn-sm btn-danger" onclick="hapusMember(${m.idMember})">Hapus</button>` : ''}
                </td>
            </tr>
        `;
    }).join('');
}

function isiDropdownMemberSelects() {
    const optsAll = '<option value="0">Semua Member</option>' +
        cachedMembers.map(m =>
            `<option value="${m.idMember}">${escapeHtml(m.nomorKartu)} - ${escapeHtml(m.namaMember)} (${escapeHtml(m.unitApartemen)})</option>`
        ).join('');

    ['extFilterMember', 'riwayatFilterMember'].forEach(id => {
        const el = document.getElementById(id);
        if (!el) return;
        const prev = el.value;
        el.innerHTML = optsAll;
        if (prev) el.value = prev;
    });

    const extSel = document.getElementById('extMemberId');
    if (extSel) {
        const prev = extSel.value;
        extSel.innerHTML = cachedMembers.map(m => {
            const ef = (m.statusEfektif || m.statusAktif || 'AKTIF').toUpperCase();
            const labelSt = ef === 'KEDALUWARSA' ? 'DIBLOKIR' : ef;
            return `<option value="${m.idMember}">${escapeHtml(m.namaMember)} — ${escapeHtml(m.nomorKartu)} (${escapeHtml(m.unitApartemen)} • ${jumlahKendaraanMember(m)} kend. • ${escapeHtml(labelSt)})</option>`;
        }).join('');
        if (prev && cachedMembers.some(m => String(m.idMember) === String(prev))) {
            extSel.value = prev;
        }
    }
}

document.getElementById('formMember')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('memberId').value;
    const payload = {
        nomorKartu: document.getElementById('memberNoKartu').value,
        namaMember: document.getElementById('memberNama').value,
        unitApartemen: document.getElementById('memberUnit').value,
        noHp: document.getElementById('memberHp').value,
        platNomor: document.getElementById('memberPlat').value,
        jenisKendaraan: document.getElementById('memberJenis').value,
        statusAktif: document.getElementById('memberStatus').value,
        idPengguna: document.getElementById('memberIdPengguna').value,
        berlakuMulai: document.getElementById('memberBerlakuMulai').value,
        berlakuHingga: document.getElementById('memberBerlakuHingga').value
    };
    const url = id ? `/api/members/${id}` : '/api/members';
    const method = id ? 'PUT' : 'POST';
    const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    resetFormMember();
    await refreshMemberDanPerpanjangan();
});

function editMember(idMember) {
    const m = cachedMembers.find(x => x.idMember === idMember);
    if (!m) return;
    document.getElementById('judulFormMember').textContent = 'Ubah Member: ' + m.nomorKartu;
    document.getElementById('memberId').value = m.idMember;
    document.getElementById('memberNoKartu').value = m.nomorKartu;
    document.getElementById('memberNama').value = m.namaMember;
    document.getElementById('memberUnit').value = m.unitApartemen;
    document.getElementById('memberHp').value = m.noHp;
    document.getElementById('memberPlat').value = m.platNomor;
    document.getElementById('memberJenis').value = m.jenisKendaraan;
    document.getElementById('memberStatus').value = m.statusAktif;
    document.getElementById('memberIdPengguna').value = m.idPengguna || '';
    document.getElementById('memberBerlakuMulai').value = m.berlakuMulai;
    document.getElementById('memberBerlakuHingga').value = m.berlakuHingga;
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function resetFormMember() {
    const form = document.getElementById('formMember');
    if (!form) return;
    form.reset();
    document.getElementById('judulFormMember').textContent = 'Tambah Member Apartemen (MEMBER)';
    document.getElementById('memberId').value = '';
    document.getElementById('memberBerlakuMulai').value = todayIso();
    document.getElementById('memberBerlakuHingga').value = addMonthsIso(todayIso(), 1);
}

async function ubahStatusMember(idMember, statusAktif) {
    const res = await apiFetch(`/api/members/${idMember}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ statusAktif })
    });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await refreshMemberDanPerpanjangan();
}

async function hapusMember(idMember) {
    if (!confirm('Hapus data kartu member ini beserta seluruh riwayat perpanjangannya?')) return;
    const res = await apiFetch(`/api/members/${idMember}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await refreshMemberDanPerpanjangan();
}

// ==================== MODAL PERPANJANGAN MEMBERSHIP ====================

function pilihMemberPerpanjang() {
    const sel = document.getElementById('extMemberId');
    const infoEl = document.getElementById('perpanjangInfoMember');
    const previewEl = document.getElementById('extPreviewBox');
    if (!sel) return;
    const idMember = sel.value;
    const m = cachedMembers.find(x => String(x.idMember) === String(idMember));
    if (!m) {
        activeMemberForExtend = null;
        if (infoEl) infoEl.textContent = 'Pilih member dari daftar di atas.';
        if (previewEl) previewEl.textContent = '';
        return;
    }
    activeMemberForExtend = m;
    const ef = (m.statusEfektif || m.statusAktif || 'AKTIF').toUpperCase();
    const statusTeks = ef === 'AKTIF'
        ? `<span class="badge badge-AKTIF">AKTIF (GRATIS)</span>`
        : `<span class="badge badge-DIBLOKIR">${ef === 'KEDALUWARSA' ? 'DIBLOKIR — DIHITUNG TAMU' : 'NONAKTIF — DIHITUNG TAMU'}</span>`;
    document.getElementById('extBiayaPerBulan').value = m.jenisKendaraan === 'MOBIL' ? 150000 : 75000;
    if (infoEl) {
        infoEl.innerHTML =
            `Kartu: <strong>${escapeHtml(m.nomorKartu)}</strong> — ${escapeHtml(m.namaMember)} (${escapeHtml(m.unitApartemen)}) ${statusTeks}<br>` +
            `Kendaraan (${jumlahKendaraanMember(m)}): <strong>${escapeHtml(formatKendaraanTeks(m))}</strong><br>` +
            `Berlaku saat ini s/d <strong>${escapeHtml(m.berlakuHingga)}</strong>${m.sisaHari < 0 ? ` <span class="text-danger">(Telat ${Math.abs(m.sisaHari)} hari)</span>` : ''}`;
    }
    updatePreviewPerpanjang();
}

async function bukaModalPerpanjang(idMember) {
    const full = await apiFetch('/api/members');
    if (full.sukses) {
        cachedMembers = full.data.items || [];
        isiDropdownMemberSelects();
    }
    if (cachedMembers.length === 0) {
        return tampilkanPesan('Belum ada data member yang terdaftar.', 'error');
    }
    const sel = document.getElementById('extMemberId');
    const targetId = (idMember != null && cachedMembers.some(x => String(x.idMember) === String(idMember)))
        ? idMember
        : cachedMembers[0].idMember;
    sel.value = String(targetId);
    document.getElementById('extBulan').value = '1';
    document.getElementById('extMetode').value = 'TUNAI';
    document.getElementById('extKet').value = '';
    pilihMemberPerpanjang();
    bukaModal('modalPerpanjang');
}

async function bukaModalPerpanjangCepat() {
    await bukaModalPerpanjang(null);
}

function updatePreviewPerpanjang() {
    if (!activeMemberForExtend) return;
    const bulan = parseInt(document.getElementById('extBulan').value || '1', 10);
    const tarif = Number(document.getElementById('extBiayaPerBulan').value || 0);
    const metode = document.getElementById('extMetode').value;
    const total = bulan * tarif;

    const today = todayIso();
    const baseDate = activeMemberForExtend.berlakuHingga >= today ? activeMemberForExtend.berlakuHingga : today;
    const hinggaBaru = addMonthsIso(baseDate, bulan);

    document.getElementById('extPreviewBox').innerHTML =
        `Total Biaya: <strong>${formatRupiah(total)}</strong> (${escapeHtml(metode)})<br>` +
        `Masa berlaku baru s/d: <strong>${hinggaBaru}</strong><br>` +
        `Selama aktif, kendaraan bebas keluar-masuk <strong>GRATIS</strong>. Pembayaran ini otomatis masuk ke <strong>Total Pendapatan &amp; Laporan Pendapatan</strong>.`;
}

document.getElementById('formPerpanjang')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('extMemberId').value;
    const payload = {
        jumlahBulan: document.getElementById('extBulan').value,
        biayaPerBulan: document.getElementById('extBiayaPerBulan').value,
        metodeBayar: document.getElementById('extMetode').value,
        keterangan: document.getElementById('extKet').value
    };
    const res = await apiFetch(`/api/members/${id}/perpanjang`, { method: 'POST', body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tutupModal('modalPerpanjang');
    tampilkanPesan(res.pesan);
    await refreshMemberDanPerpanjangan();
});

async function refreshMemberDanPerpanjangan() {
    await muatMember();
    await muatMasaBerlakuDanPerpanjangan();
    await muatDashboard();
    await muatLaporanPendapatan();
    if (activeSubTabSaldo === 'riwayat') {
        await muatRiwayatParkirMemberAdmin();
    }
}

// ==================== KELOLA MULTI-KENDARAAN MEMBER ====================

async function bukaModalKendaraanMember(idMember) {
    const res = await apiFetch(`/api/members/${idMember}`);
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    const m = res.data;
    activeMemberForMk = m;
    document.getElementById('mkIdMember').value = m.idMember;
    document.getElementById('mkPlat').value = '';
    document.getElementById('mkJenis').value = 'MOTOR';
    document.getElementById('mkKet').value = '';
    const ef = (m.statusEfektif || m.statusAktif || 'AKTIF').toUpperCase();
    document.getElementById('mkInfoMember').innerHTML =
        `Kartu: <strong>${escapeHtml(m.nomorKartu)}</strong> — ${escapeHtml(m.namaMember)} (${escapeHtml(m.unitApartemen)}) ` +
        `<span class="badge ${ef === 'AKTIF' ? 'badge-AKTIF' : 'badge-DIBLOKIR'}">${ef === 'KEDALUWARSA' ? 'DIBLOKIR' : escapeHtml(ef)}</span>`;
    renderTabelMkModal(m.daftarKendaraan || []);
    bukaModal('modalKendaraanMember');
}

function renderTabelMkModal(list) {
    const tbody = document.getElementById('tabelMkModal');
    if (!tbody) return;
    if (!list || list.length === 0) {
        tbody.innerHTML = '<tr><td colspan="4" class="text-muted">Belum ada kendaraan terdaftar pada kartu ini.</td></tr>';
        return;
    }
    tbody.innerHTML = list.map(k => `
        <tr>
            <td><strong class="mono">${escapeHtml(k.platNomor)}</strong></td>
            <td>${escapeHtml(k.jenisKendaraan)}</td>
            <td>${escapeHtml(k.keterangan)}</td>
            <td>
                <button type="button" class="btn btn-sm btn-danger" onclick="hapusKendaraanMemberModal(${k.idMember}, ${k.idMemberKendaraan})">Hapus</button>
            </td>
        </tr>
    `).join('');
}

document.getElementById('formTambahMk')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const idMember = document.getElementById('mkIdMember').value;
    const payload = {
        platNomor: document.getElementById('mkPlat').value,
        jenisKendaraan: document.getElementById('mkJenis').value,
        keterangan: document.getElementById('mkKet').value
    };
    const res = await apiFetch(`/api/members/${idMember}/kendaraan`, { method: 'POST', body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await bukaModalKendaraanMember(idMember);
    await muatMember();
    await muatMasaBerlakuDanPerpanjangan();
});

async function hapusKendaraanMemberModal(idMember, idMk) {
    if (!confirm('Hapus kendaraan ini dari kartu member?')) return;
    const res = await apiFetch(`/api/members/${idMember}/kendaraan/${idMk}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await bukaModalKendaraanMember(idMember);
    await muatMember();
    await muatMasaBerlakuDanPerpanjangan();
}

// ==================== EDIT / HAPUS RIWAYAT PERPANJANGAN ====================

function bukaModalEditPerpanjang(idPerpanjangan) {
    const ext = cachedPerpanjangan.find(x => Number(x.idPerpanjangan) === Number(idPerpanjangan));
    if (!ext) return tampilkanPesan('Data perpanjangan tidak ditemukan. Muat ulang halaman.', 'error');
    document.getElementById('editExtId').value = ext.idPerpanjangan;
    document.getElementById('editExtBulan').value = ext.jumlahBulan;
    document.getElementById('editExtTarif').value = ext.tarifPerBulan;
    document.getElementById('editExtMetode').value = ext.metodeBayar;
    document.getElementById('editExtHinggaBaru').value = ext.berlakuHinggaBaru || todayIso();
    const w = String(ext.waktuPerpanjangan || '').replace(' ', 'T').slice(0, 16);
    document.getElementById('editExtWaktu').value = w;
    document.getElementById('editExtKet').value = ext.keterangan === '-' ? '' : (ext.keterangan || '');
    document.getElementById('editExtInfoMember').innerHTML =
        `Ref: <strong>${escapeHtml(ext.referensi)}</strong> | Kartu: <strong>${escapeHtml(ext.nomorKartu)}</strong> — ${escapeHtml(ext.namaMember)} (${escapeHtml(ext.unitApartemen)})`;
    updatePreviewEditPerpanjang();
    bukaModal('modalEditPerpanjang');
}

function updatePreviewEditPerpanjang() {
    const bulan = parseInt(document.getElementById('editExtBulan').value || '1', 10);
    const tarif = Number(document.getElementById('editExtTarif').value || 0);
    const metode = document.getElementById('editExtMetode').value;
    const hingga = document.getElementById('editExtHinggaBaru').value;
    const total = bulan * tarif;
    const lewat = hingga && hingga < todayIso();
    document.getElementById('editExtPreviewBox').innerHTML =
        `Total Baru: <strong>${formatRupiah(total)}</strong> (${escapeHtml(metode)})<br>` +
        `Berlaku hingga baru: <strong>${escapeHtml(hingga || '-')}</strong>` +
        (lewat ? '<br><span class="text-danger"><strong>Perhatian:</strong> Tanggal berada di masa lalu, jika ini perpanjangan terbaru maka kartu otomatis menjadi <strong>DIBLOKIR (Tamu)</strong>.</span>' : '') +
        `<br>Perubahan otomatis menyesuaikan <strong>Total Pendapatan &amp; Laporan Pendapatan</strong>.`;
}

document.getElementById('formEditPerpanjang')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('editExtId').value;
    const payload = {
        jumlahBulan: document.getElementById('editExtBulan').value,
        tarifPerBulan: document.getElementById('editExtTarif').value,
        metodeBayar: document.getElementById('editExtMetode').value,
        berlakuHinggaBaru: document.getElementById('editExtHinggaBaru').value,
        waktuPerpanjangan: document.getElementById('editExtWaktu').value,
        keterangan: document.getElementById('editExtKet').value
    };
    const res = await apiFetch(`/api/perpanjangan/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tutupModal('modalEditPerpanjang');
    tampilkanPesan(res.pesan);
    await refreshMemberDanPerpanjangan();
});

async function hapusPerpanjangan(idPerpanjangan) {
    if (!confirm('Hapus data perpanjangan ini? Masa berlaku member (jika ini transaksi terbaru) dan Total Pendapatan akan disesuaikan.')) return;
    const res = await apiFetch(`/api/perpanjangan/${idPerpanjangan}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await refreshMemberDanPerpanjangan();
}

// ==================== 2. MASA BERLAKU & RIWAYAT MEMBER ====================

function gantiSubTabSaldo(mode) {
    activeSubTabSaldo = mode;
    document.getElementById('subPanelMutasi').classList.toggle('hidden', mode !== 'mutasi');
    document.getElementById('subPanelRiwayat').classList.toggle('hidden', mode !== 'riwayat');
    document.getElementById('btnSubMutasi').classList.toggle('active', mode === 'mutasi');
    document.getElementById('btnSubRiwayat').classList.toggle('active', mode === 'riwayat');
    if (mode === 'mutasi') muatMasaBerlakuDanPerpanjangan();
    else muatRiwayatParkirMemberAdmin();
}

async function muatTabSaldoMutasi() {
    if (cachedMembers.length === 0) await muatMember();
    if (activeSubTabSaldo === 'mutasi') await muatMasaBerlakuDanPerpanjangan();
    else await muatRiwayatParkirMemberAdmin();
}

async function muatMasaBerlakuDanPerpanjangan() {
    // 1. Render status masa berlaku semua kartu member
    const aktifCount = cachedMembers.filter(m => (m.statusEfektif || m.statusAktif) === 'AKTIF').length;
    const expCount = cachedMembers.length - aktifCount;
    const elAktif = document.getElementById('statExtAktif');
    const elExp = document.getElementById('statExtExpired');
    if (elAktif) elAktif.textContent = aktifCount;
    if (elExp) elExp.textContent = expCount;

    const tbodyStatus = document.getElementById('tabelStatusMasaBerlaku');
    if (tbodyStatus) {
        if (cachedMembers.length === 0) {
            tbodyStatus.innerHTML = '<tr><td colspan="7" class="text-muted">Belum ada kartu member terdaftar.</td></tr>';
        } else {
            tbodyStatus.innerHTML = cachedMembers.map(m => {
                const ef = (m.statusEfektif || m.statusAktif || 'AKTIF').toUpperCase();
                const gratis = ef === 'AKTIF';
                const sisa = m.sisaHari < 0
                    ? `<span class="text-danger"><strong>Telat ${Math.abs(m.sisaHari)} hari</strong></span>`
                    : `<span class="${m.sisaHari <= 7 ? 'text-danger' : 'text-success'}">${m.sisaHari} hari lagi</span>`;
                return `
                    <tr>
                        <td><strong>${escapeHtml(m.nomorKartu)}</strong></td>
                        <td><strong>${escapeHtml(m.namaMember)}</strong><br><small class="text-muted">${escapeHtml(m.unitApartemen)}</small></td>
                        <td>${formatKendaraanHtml(m)}</td>
                        <td>${escapeHtml(m.berlakuMulai)} s/d <strong>${escapeHtml(m.berlakuHingga)}</strong></td>
                        <td>${sisa}</td>
                        <td><span class="badge ${gratis ? 'badge-GRATIS_MEMBER' : 'badge-DIBLOKIR'}">${gratis ? 'GRATIS' : (ef === 'KEDALUWARSA' ? 'DIBLOKIR (TAMU)' : 'NONAKTIF (TAMU)')}</span></td>
                        <td>
                            <button type="button" class="btn btn-sm btn-purple" onclick="bukaModalPerpanjang(${m.idMember})">Perpanjang</button>
                        </td>
                    </tr>
                `;
            }).join('');
        }
    }

    // 2. Muat log pembayaran perpanjangan kartu member
    const qs = new URLSearchParams({
        idMember: document.getElementById('extFilterMember')?.value || '0',
        metode: document.getElementById('extFilterMetode')?.value || 'SEMUA',
        jenis: document.getElementById('extFilterJenis')?.value || 'SEMUA',
        tanggalMulai: document.getElementById('extFilterMulai')?.value || '',
        tanggalSelesai: document.getElementById('extFilterSelesai')?.value || ''
    }).toString();

    const res = await apiFetch('/api/perpanjangan?' + qs);
    if (!res.sukses) return;
    const r = res.data.ringkasan || {};
    const items = res.data.items || [];
    cachedPerpanjangan = items;

    const elJml = document.getElementById('statExtJumlah');
    const elTotal = document.getElementById('statExtTotal');
    if (elJml) elJml.textContent = r.jumlah || 0;
    if (elTotal) elTotal.textContent = formatRupiah(r.totalBiaya || 0);

    const isAdmin = currentUser && currentUser.role === 'ADMIN';
    const tbody = document.getElementById('tabelRiwayatPerpanjangan');
    if (!tbody) return;
    if (items.length === 0) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-muted">Belum ada riwayat perpanjangan kartu untuk filter ini.</td></tr>';
        return;
    }
    tbody.innerHTML = items.map(ext => `
        <tr>
            <td><small>${escapeHtml(ext.waktuPerpanjangan)}</small></td>
            <td><strong>${escapeHtml(ext.namaMember)}</strong><br><small class="text-muted">${escapeHtml(ext.nomorKartu)} (${escapeHtml(ext.unitApartemen)})</small></td>
            <td>${ext.jumlahBulan} bulan<br><small class="text-muted">${escapeHtml(ext.jenisKendaraan)}</small></td>
            <td><small>${escapeHtml(ext.berlakuHinggaLama || '-')} &rarr; <strong>${escapeHtml(ext.berlakuHinggaBaru)}</strong></small></td>
            <td><span class="badge badge-${escapeHtml(ext.metodeBayar)}">${escapeHtml(ext.metodeBayar)}</span></td>
            <td><small><strong>${escapeHtml(ext.referensi)}</strong><br>${escapeHtml(ext.keterangan)}</small></td>
            <td><small>${escapeHtml(ext.dicatatOleh)}</small></td>
            <td class="text-right"><strong>${formatRupiah(ext.totalBiaya)}</strong></td>
            <td class="actions-inline">
                <button type="button" class="btn btn-sm" onclick="bukaModalEditPerpanjang(${ext.idPerpanjangan})">Edit</button>
                ${isAdmin ? `<button type="button" class="btn btn-sm btn-danger" onclick="hapusPerpanjangan(${ext.idPerpanjangan})">Hapus</button>` : ''}
            </td>
        </tr>
    `).join('');
}

async function muatRiwayatParkirMemberAdmin() {
    const qs = new URLSearchParams({
        idMember: document.getElementById('riwayatFilterMember')?.value || '0',
        tanggalMulai: document.getElementById('riwayatFilterMulai')?.value || '',
        tanggalSelesai: document.getElementById('riwayatFilterSelesai')?.value || '',
        q: document.getElementById('riwayatFilterQ')?.value || ''
    }).toString();

    const res = await apiFetch('/api/riwayat-parkir-member?' + qs);
    if (!res.sukses) return;
    const items = res.data.items || [];
    const tbody = document.getElementById('tabelRiwayatMemberAdmin');
    if (items.length === 0) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-muted">Belum ada riwayat parkir member untuk filter ini.</td></tr>';
        return;
    }
    tbody.innerHTML = items.map(tx => {
        const gratis = tx.statusTransaksi === 'SELESAI' && (tx.metodeBayar === 'GRATIS_MEMBER' || Number(tx.totalBiaya) === 0);
        return `
            <tr>
                <td><strong>${escapeHtml(tx.kodeTiket)}</strong></td>
                <td><strong>${escapeHtml(tx.namaMember)}</strong><br><small class="text-muted">${escapeHtml(tx.nomorKartu)} • ${escapeHtml(tx.unitApartemen)}</small></td>
                <td>${escapeHtml(tx.platNomor)}<br><small class="text-muted">${escapeHtml(tx.jenisKendaraan)}</small></td>
                <td>${escapeHtml(tx.kodeArea)} / <strong>${escapeHtml(tx.kodeSlot)}</strong></td>
                <td><small>${escapeHtml(tx.waktuMasuk)}</small></td>
                <td><small>${escapeHtml(tx.waktuKeluar || '-')}</small></td>
                <td><span class="badge badge-${tx.statusTransaksi === 'AKTIF' ? 'MENUNGGU' : escapeHtml(tx.metodeBayar)}">${tx.statusTransaksi === 'AKTIF' ? 'Belum keluar' : escapeHtml(labelMetodeBayar(tx.metodeBayar))}</span></td>
                <td><span class="badge badge-${tx.statusTransaksi === 'AKTIF' ? 'TERISI' : 'SELESAI'}">${escapeHtml(tx.statusTransaksi)}</span></td>
                <td class="text-right"><strong>${tx.statusTransaksi === 'AKTIF' ? 'Menunggu Gate OUT' : (gratis ? '<span class="text-success">GRATIS (Rp0)</span>' : formatRupiah(tx.totalBiaya))}</strong></td>
            </tr>
        `;
    }).join('');
}

// ==================== 3. LAPORAN PENDAPATAN & REKAP HARIAN/BULANAN ====================

function isiDropdownAreaLaporan() {
    const sel = document.getElementById('lapArea');
    if (!sel) return;
    sel.innerHTML = '<option value="0">Semua Area</option>' +
        cachedAreas.map(a =>
            `<option value="${a.idArea}">${escapeHtml(a.kodeArea)} — ${escapeHtml(a.namaArea)}</option>`
        ).join('');
}

function setPresetLaporan(preset, reload = true) {
    const today = todayIso();
    const mulaiEl = document.getElementById('lapTglMulai');
    const selesaiEl = document.getElementById('lapTglSelesai');
    const rekapEl = document.getElementById('lapRekap');
    if (!mulaiEl || !selesaiEl) return;

    if (preset === 'hari') {
        mulaiEl.value = today;
        selesaiEl.value = today;
        rekapEl.value = 'HARIAN';
    } else if (preset === '7hari') {
        mulaiEl.value = addDaysIso(today, -6);
        selesaiEl.value = today;
        rekapEl.value = 'HARIAN';
    } else if (preset === 'bulan') {
        mulaiEl.value = today.substring(0, 7) + '-01';
        selesaiEl.value = today;
        rekapEl.value = 'HARIAN';
    } else {
        mulaiEl.value = '';
        selesaiEl.value = '';
        rekapEl.value = 'BULANAN';
    }
    if (reload) muatLaporanPendapatan();
}

function getLaporanQueryString() {
    return new URLSearchParams({
        tanggalMulai: document.getElementById('lapTglMulai')?.value || '',
        tanggalSelesai: document.getElementById('lapTglSelesai')?.value || '',
        idArea: document.getElementById('lapArea')?.value || '0',
        sumber: document.getElementById('lapSumber')?.value || 'SEMUA',
        jenis: document.getElementById('lapJenis')?.value || 'SEMUA',
        metode: document.getElementById('lapMetode')?.value || 'SEMUA',
        status: document.getElementById('lapStatus')?.value || 'SELESAI',
        rekap: document.getElementById('lapRekap')?.value || 'HARIAN',
        q: document.getElementById('lapKeyword')?.value || ''
    }).toString();
}

async function muatLaporanPendapatan() {
    isiDropdownAreaLaporan();
    const qs = getLaporanQueryString();
    const res = await apiFetch('/api/laporan/pendapatan?' + qs);
    if (!res.sukses) return;

    const d = res.data;
    const r = d.ringkasan;
    const rekap = d.rekap || [];
    const tx = d.transaksi || [];
    const ext = d.perpanjangan || [];

    document.getElementById('lapPrintFilter').textContent =
        `Rekap: ${d.modeRekap} | ${d.infoFilter} | Dicetak: ${new Date().toLocaleString('id-ID')}`;
    document.getElementById('judulTabelRekap').textContent =
        `Tabel Rekap ${d.modeRekap === 'BULANAN' ? 'Bulanan' : 'Harian'} (Parkir + Perpanjangan Member)`;

    document.getElementById('lapTotalPendapatan').textContent = formatRupiah(r.totalPendapatan);
    document.getElementById('lapTotalParkir').textContent = formatRupiah(r.pendapatanParkir || 0);
    document.getElementById('lapSubParkir').textContent = `${r.jumlahTransaksi || 0} tx (${r.jumlahGratisMember || 0} gratis member)`;
    document.getElementById('lapTotalPerpanjangan').textContent = formatRupiah(r.pendapatanPerpanjangan || 0);
    document.getElementById('lapSubPerpanjangan').textContent = `${r.jumlahPerpanjangan || 0} perpanjangan kartu`;
    document.getElementById('lapMotorMobil').textContent = `${formatRupiah(r.pendapatanMotor)} / ${formatRupiah(r.pendapatanMobil)}`;

    document.getElementById('lapTunai').textContent = formatRupiah(r.pendapatanTunai);
    document.getElementById('lapQris').textContent = formatRupiah(r.pendapatanQris);
    document.getElementById('lapTransfer').textContent = formatRupiah(r.pendapatanTransfer);
    document.getElementById('lapDebit').textContent = formatRupiah(r.pendapatanDebit);
    const gratisEl = document.getElementById('lapGratisCount');
    if (gratisEl) gratisEl.textContent = `${r.jumlahGratisMember || 0} sesi`;
    const legacyEl = document.getElementById('lapLegacyNote');
    if (legacyEl) {
        if ((r.pendapatanSaldoLama || 0) > 0) {
            legacyEl.textContent = `Termasuk ${formatRupiah(r.pendapatanSaldoLama)} dari riwayat arsip lama sebelum penghapusan saldo member.`;
            legacyEl.classList.remove('hidden');
        } else {
            legacyEl.classList.add('hidden');
        }
    }

    // Chart bar pendapatan per periode
    const chartEl = document.getElementById('lapChartContainer');
    if (rekap.length === 0) {
        chartEl.innerHTML = '<small class="text-muted">Tidak ada data pendapatan pada filter ini.</small>';
    } else {
        const maxVal = Math.max(...rekap.map(x => x.totalPendapatan), 1);
        chartEl.innerHTML = rekap.map(x => {
            const pct = Math.round((x.totalPendapatan / maxVal) * 100);
            return `
                <div class="chart-row">
                    <strong>${escapeHtml(x.periode)}</strong>
                    <div class="chart-track"><div class="chart-bar" style="width:${pct}%"></div></div>
                    <span class="text-right">${formatRupiah(x.totalPendapatan)}</span>
                </div>
            `;
        }).join('');
    }

    // Tabel rekap
    const tbodyRekap = document.getElementById('tabelLapRekap');
    if (rekap.length === 0) {
        tbodyRekap.innerHTML = '<tr><td colspan="11" class="text-muted">Tidak ada data rekap.</td></tr>';
    } else {
        tbodyRekap.innerHTML = rekap.map(x => `
            <tr>
                <td><strong>${escapeHtml(x.periode)}</strong></td>
                <td class="text-right">${x.jumlahTransaksi}</td>
                <td class="text-right">${x.jumlahGratisMember || 0}</td>
                <td class="text-right">${x.jumlahPerpanjangan || 0}</td>
                <td class="text-right">${formatRupiah(x.pendapatanParkir || 0)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanPerpanjangan || 0)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanTunai)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanQris)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanTransfer)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanDebit)}</td>
                <td class="text-right"><strong>${formatRupiah(x.totalPendapatan)}</strong></td>
            </tr>
        `).join('');
    }

    // Tabel detail parkir
    const tbodyDetail = document.getElementById('tabelLapDetail');
    if (tx.length === 0) {
        tbodyDetail.innerHTML = '<tr><td colspan="9" class="text-muted">Tidak ada transaksi parkir untuk filter ini.</td></tr>';
    } else {
        tbodyDetail.innerHTML = tx.map(t => {
            const gratis = t.metodeBayar === 'GRATIS_MEMBER';
            return `
                <tr>
                    <td><strong>${escapeHtml(t.kodeTiket)}</strong></td>
                    <td>${escapeHtml(t.platNomor)}<br><small class="text-muted">${escapeHtml(t.jenisKendaraan)}</small></td>
                    <td>${escapeHtml(t.kodeArea)} / <strong>${escapeHtml(t.kodeSlot)}</strong></td>
                    <td>${escapeHtml(t.namaMember)}${t.nomorKartu !== '-' ? `<br><small class="text-muted">${escapeHtml(t.nomorKartu)}</small>` : ''}</td>
                    <td><span class="badge badge-${escapeHtml(t.metodeBayar)}">${escapeHtml(labelMetodeBayar(t.metodeBayar))}</span></td>
                    <td><small>${escapeHtml(t.waktuMasuk)}</small></td>
                    <td><small>${escapeHtml(t.waktuKeluar || '-')}</small></td>
                    <td><span class="badge badge-${t.statusTransaksi === 'AKTIF' ? 'TERISI' : 'SELESAI'}">${escapeHtml(t.statusTransaksi)}</span></td>
                    <td class="text-right"><strong>${gratis ? '<span class="text-success">GRATIS</span>' : formatRupiah(t.totalBiaya)}</strong></td>
                </tr>
            `;
        }).join('');
    }

    // Tabel detail perpanjangan member
    const tbodyExt = document.getElementById('tabelLapPerpanjangan');
    if (tbodyExt) {
        // Gabungkan ke cache agar tombol Edit dari Laporan bisa membuka modal.
        ext.forEach(p => {
            const idx = cachedPerpanjangan.findIndex(x => Number(x.idPerpanjangan) === Number(p.idPerpanjangan));
            if (idx >= 0) cachedPerpanjangan[idx] = p;
            else cachedPerpanjangan.push(p);
        });
        const isAdmin = currentUser && currentUser.role === 'ADMIN';
        if (ext.length === 0) {
            tbodyExt.innerHTML = '<tr><td colspan="10" class="text-muted">Tidak ada transaksi perpanjangan kartu member pada filter ini.</td></tr>';
        } else {
            tbodyExt.innerHTML = ext.map(p => `
                <tr>
                    <td><small><strong>${escapeHtml(p.referensi)}</strong></small></td>
                    <td><strong>${escapeHtml(p.namaMember)}</strong><br><small class="text-muted">${escapeHtml(p.nomorKartu)} • ${escapeHtml(p.unitApartemen)}</small></td>
                    <td>${escapeHtml(p.platNomor)}<br><small class="text-muted">${escapeHtml(p.jenisKendaraan)}</small></td>
                    <td>${p.jumlahBulan} bulan</td>
                    <td><small>${escapeHtml(p.berlakuHinggaLama || '-')} &rarr; <strong>${escapeHtml(p.berlakuHinggaBaru)}</strong></small></td>
                    <td><span class="badge badge-${escapeHtml(p.metodeBayar)}">${escapeHtml(p.metodeBayar)}</span></td>
                    <td><small>${escapeHtml(p.waktuPerpanjangan)}</small></td>
                    <td><small>${escapeHtml(p.dicatatOleh)}</small></td>
                    <td class="text-right"><strong>${formatRupiah(p.totalBiaya)}</strong></td>
                    <td class="actions-inline no-print">
                        <button type="button" class="btn btn-sm" onclick="bukaModalEditPerpanjang(${p.idPerpanjangan})">Edit</button>
                        ${isAdmin ? `<button type="button" class="btn btn-sm btn-danger" onclick="hapusPerpanjangan(${p.idPerpanjangan})">Hapus</button>` : ''}
                    </td>
                </tr>
            `).join('');
        }
    }
}

async function eksporLaporan(format) {
    const qs = getLaporanQueryString();
    const url = `/api/laporan/pendapatan/${format}?${qs}`;
    try {
        const resp = await fetch(url, { headers: { 'X-Auth-Token': token } });
        if (!resp.ok) {
            const err = await resp.json().catch(() => ({ pesan: 'Gagal mengekspor laporan.' }));
            return tampilkanPesan(err.pesan || 'Gagal mengekspor laporan.', 'error');
        }
        const blob = await resp.blob();
        const a = document.createElement('a');
        const ext = format === 'pdf' ? 'pdf' : 'csv';
        const mode = (document.getElementById('lapRekap')?.value || 'harian').toLowerCase();
        a.href = URL.createObjectURL(blob);
        a.download = `resipark-laporan-${mode}-${todayIso()}.${ext}`;
        document.body.appendChild(a);
        a.click();
        setTimeout(() => {
            URL.revokeObjectURL(a.href);
            a.remove();
        }, 500);
        tampilkanPesan(`Laporan ${ext.toUpperCase()} berhasil diunduh.`);
    } catch (err) {
        tampilkanPesan('Gagal mengunduh laporan: ' + err.message, 'error');
    }
}

// ==================== 4. SELF-SERVICE MEMBER (ROLE MEMBER) ====================

async function muatMemberSaya() {
    const resMe = await apiFetch('/api/member/me');
    const cardEl = document.getElementById('selfMemberCard');
    if (!resMe.sukses || !resMe.data) {
        if (cardEl) {
            cardEl.className = 'card';
            cardEl.innerHTML = '<p class="text-muted">Akun ini belum terhubung ke kartu member apartemen. Silakan hubungi pengelola.</p>';
        }
        return;
    }

    const m = resMe.data.member;
    const r = resMe.data.ringkasan;
    const ef = (m.statusEfektif || m.statusAktif || 'AKTIF').toUpperCase();
    const isGratis = ef === 'AKTIF';
    const stateClass = ef === 'KEDALUWARSA' ? 'expired' : (ef === 'NONAKTIF' ? 'inactive' : '');
    const sisa = m.sisaHari < 0 ? `Telat ${Math.abs(m.sisaHari)} hari` : `${m.sisaHari} hari lagi`;

    const alertBlokir = document.getElementById('selfAlertBlokir');
    if (alertBlokir) {
        if (!isGratis) {
            alertBlokir.innerHTML = ef === 'KEDALUWARSA'
                ? `<strong>KARTU MEMBER DIBLOKIR:</strong> Anda telat memperpanjang membership selama <strong>${Math.abs(m.sisaHari)} hari</strong> (habis pada <strong>${escapeHtml(m.berlakuHingga)}</strong>). Kartu tidak dapat digunakan dan seluruh kendaraan Anda sementara <strong>dihitung sebagai TAMU (tarif normal)</strong>. Hubungi admin untuk memperpanjang kartu.`
                : `<strong>KARTU MEMBER NONAKTIF / DIBLOKIR:</strong> Kartu sementara tidak dapat digunakan dan kendaraan Anda <strong>dihitung sebagai TAMU (tarif normal)</strong>.`;
            alertBlokir.classList.remove('hidden');
        } else {
            alertBlokir.classList.add('hidden');
        }
    }

    cardEl.className = 'member-card-visual ' + stateClass;
    cardEl.innerHTML = `
        <div class="member-card-top">
            <strong>RESIPARK MEMBER CARD</strong>
            <span class="badge ${isGratis ? 'badge-AKTIF' : 'badge-DIBLOKIR'}">${isGratis ? 'AKTIF' : (ef === 'KEDALUWARSA' ? 'DIBLOKIR' : 'NONAKTIF')}</span>
        </div>
        <div class="member-card-number">${escapeHtml(m.nomorKartu)}</div>
        <div style="font-size:17px; font-weight:700; margin-bottom:12px;">${escapeHtml(m.namaMember)}</div>
        <div class="member-card-meta">
            <div><small>Unit</small><strong>${escapeHtml(m.unitApartemen)}</strong></div>
            <div><small>Kendaraan (${jumlahKendaraanMember(m)})</small><strong>${escapeHtml(formatKendaraanTeks(m))}</strong></div>
            <div><small>Berlaku s/d</small><strong>${escapeHtml(m.berlakuHingga)}</strong></div>
            <div><small>Hak Parkir</small><strong>${isGratis ? 'GRATIS Keluar-Masuk' : 'Diblokir — Tamu'}</strong></div>
        </div>
    `;

    document.getElementById('selfStatAkses').textContent = isGratis ? 'GRATIS' : 'DIBLOKIR (TAMU)';
    document.getElementById('selfStatSisa').textContent = sisa;
    document.getElementById('selfStatParkir').textContent = `${r.jumlahParkir || 0} (${r.jumlahParkirGratis || 0} gratis)`;
    document.getElementById('selfStatPerpanjangan').textContent = formatRupiah(r.totalBiayaPerpanjangan || 0);

    // Render daftar kendaraan milik member (multi-kendaraan)
    const tbodySelfMk = document.getElementById('tabelSelfKendaraan');
    if (tbodySelfMk) {
        const listK = m.daftarKendaraan || [];
        tbodySelfMk.innerHTML = listK.length === 0
            ? '<tr><td colspan="4" class="text-muted">Belum ada kendaraan terdaftar.</td></tr>'
            : listK.map(k => `
                <tr>
                    <td><strong class="mono">${escapeHtml(k.platNomor)}</strong></td>
                    <td>${escapeHtml(k.jenisKendaraan)}</td>
                    <td>${escapeHtml(k.keterangan)}</td>
                    <td><button type="button" class="btn btn-sm btn-danger" onclick="hapusKendaraanSaya(${k.idMemberKendaraan})">Hapus</button></td>
                </tr>
            `).join('');
    }

    const [resRiwayat, resExt] = await Promise.all([
        apiFetch('/api/member/riwayat-parkir'),
        apiFetch('/api/member/perpanjangan')
    ]);

    const rwItems = resRiwayat.sukses ? (resRiwayat.data.items || []) : [];
    document.getElementById('tabelSelfRiwayat').innerHTML = rwItems.length === 0
        ? '<tr><td colspan="8" class="text-muted">Belum ada riwayat parkir.</td></tr>'
        : rwItems.map(tx => {
            const gratis = tx.statusTransaksi === 'SELESAI' && (tx.metodeBayar === 'GRATIS_MEMBER' || Number(tx.totalBiaya) === 0);
            return `
                <tr>
                    <td><strong>${escapeHtml(tx.kodeTiket)}</strong><br>
                        <button type="button" class="btn btn-sm btn-outline" data-tiket="${escapeHtml(tx.kodeTiket)}" data-plat="${escapeHtml(tx.platNomor)}">${tx.statusTransaksi==='AKTIF'?'Cek status':'Struk'}</button></td>
                    <td>${escapeHtml(tx.platNomor)}</td>
                    <td>${escapeHtml(tx.kodeArea)} / <strong>${escapeHtml(tx.kodeSlot)}</strong></td>
                    <td><small>${escapeHtml(tx.waktuMasuk)}</small></td>
                    <td><small>${escapeHtml(tx.waktuKeluar || '-')}</small></td>
                    <td><span class="badge badge-${tx.statusTransaksi === 'AKTIF' ? 'MENUNGGU' : escapeHtml(tx.metodeBayar)}">${tx.statusTransaksi === 'AKTIF' ? 'Belum keluar' : escapeHtml(labelMetodeBayar(tx.metodeBayar))}</span></td>
                    <td><span class="badge badge-${tx.statusTransaksi === 'AKTIF' ? 'TERISI' : 'SELESAI'}">${escapeHtml(tx.statusTransaksi)}</span></td>
                    <td class="text-right"><strong>${tx.statusTransaksi === 'AKTIF' ? 'Menunggu Gate OUT' : (gratis ? '<span class="text-success">GRATIS (Rp0)</span>' : formatRupiah(tx.totalBiaya))}</strong></td>
                </tr>
            `;
        }).join('');

    const extItems = resExt.sukses ? (resExt.data.items || []) : [];
    document.getElementById('tabelSelfPerpanjangan').innerHTML = extItems.length === 0
        ? '<tr><td colspan="7" class="text-muted">Belum ada riwayat perpanjangan kartu member.</td></tr>'
        : extItems.map(ext => `
            <tr>
                <td><small>${escapeHtml(ext.waktuPerpanjangan)}</small></td>
                <td><small><strong>${escapeHtml(ext.referensi)}</strong></small></td>
                <td>${ext.jumlahBulan} bulan</td>
                <td><small>${escapeHtml(ext.berlakuHinggaLama || '-')} &rarr; <strong>${escapeHtml(ext.berlakuHinggaBaru)}</strong></small></td>
                <td><span class="badge badge-${escapeHtml(ext.metodeBayar)}">${escapeHtml(ext.metodeBayar)}</span></td>
                <td>${escapeHtml(ext.keterangan)}</td>
                <td class="text-right"><strong>${formatRupiah(ext.totalBiaya)}</strong></td>
            </tr>
        `).join('');
}

document.getElementById('formSelfKendaraan')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const payload = {
        platNomor: document.getElementById('selfMkPlat').value,
        jenisKendaraan: document.getElementById('selfMkJenis').value,
        keterangan: document.getElementById('selfMkKet').value
    };
    const res = await apiFetch('/api/member/kendaraan', { method: 'POST', body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    document.getElementById('formSelfKendaraan').reset();
    await muatMemberSaya();
});

async function hapusKendaraanSaya(idMk) {
    if (!confirm('Hapus kendaraan ini dari kartu member Anda?')) return;
    const res = await apiFetch(`/api/member/kendaraan/${idMk}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatMemberSaya();
}
