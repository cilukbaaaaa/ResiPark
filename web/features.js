// ==================== FITUR BARU RESIPARK ====================
// 1. Manajemen Member Apartemen & Masa Aktif Kartu (CRUD + Perpanjangan)
// 2. Top-Up Saldo, Log Mutasi (SALDO_MUTASI) & Riwayat Parkir Member
// 3. Laporan Pendapatan & Rekap Harian/Bulanan + Filter + Ekspor CSV/PDF/Print

let cachedMembers = [];
let cachedOpsiPengguna = [];
let activeSubTabSaldo = 'mutasi';
let activeMemberForExtend = null;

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

function bukaModal(id) {
    document.getElementById(id)?.classList.remove('hidden');
}

function tutupModal(id) {
    document.getElementById(id)?.classList.add('hidden');
}

function setNominal(inputId, val) {
    const el = document.getElementById(inputId);
    if (el) el.value = val;
}

async function inisialisasiFiturStaf() {
    resetFormMember();
    isiDropdownAreaLaporan();
    setPresetLaporan('bulan', false);
    await muatOpsiPenggunaMember();
    await muatMember();
    await muatLogMutasi();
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

    // Jika tanpa filter, perbarui cache global untuk dropdown modal & filter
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
    document.getElementById('statMemberTotalSaldo').textContent = formatRupiah(r.totalSaldo);

    const isAdmin = currentUser && currentUser.role === 'ADMIN';
    const tbody = document.getElementById('tabelMember');
    if (items.length === 0) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-muted">Tidak ada data member sesuai filter.</td></tr>';
        return;
    }

    tbody.innerHTML = items.map(m => {
        const ef = m.statusEfektif || m.statusAktif;
        const sisaText = m.sisaHari < 0
            ? `<small class="text-danger">Lewat ${Math.abs(m.sisaHari)} hari</small>`
            : `<small class="text-muted">Sisa ${m.sisaHari} hari</small>`;
        const toggleTarget = m.statusAktif === 'AKTIF' ? 'NONAKTIF' : 'AKTIF';
        const toggleLabel = m.statusAktif === 'AKTIF' ? 'Nonaktif' : 'Aktifkan';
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
                <td>
                    ${escapeHtml(m.platNomor)}<br>
                    <small class="text-muted">${escapeHtml(m.jenisKendaraan)}</small>
                </td>
                <td>
                    ${escapeHtml(m.berlakuMulai)} s/d<br>
                    <strong>${escapeHtml(m.berlakuHingga)}</strong><br>
                    ${sisaText}
                </td>
                <td><span class="badge badge-${escapeHtml(ef)}">${escapeHtml(ef)}</span></td>
                <td class="text-right"><strong>${formatRupiah(m.saldo)}</strong></td>
                <td class="actions-inline">
                    <button type="button" class="btn btn-sm btn-purple" onclick="bukaModalPerpanjang(${m.idMember})">Perpanjang</button>
                    <button type="button" class="btn btn-sm btn-success" onclick="bukaModalTopUp(${m.idMember})">Top-Up</button>
                    <button type="button" class="btn btn-sm btn-info" onclick="bukaModalMutasi(${m.idMember})">Mutasi</button>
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
    const optsPick = cachedMembers.map(m =>
        `<option value="${m.idMember}">${escapeHtml(m.nomorKartu)} - ${escapeHtml(m.namaMember)} (Saldo: ${formatRupiah(m.saldo)})</option>`
    ).join('');

    ['mutasiFilterMember', 'riwayatFilterMember'].forEach(id => {
        const el = document.getElementById(id);
        if (!el) return;
        const prev = el.value;
        el.innerHTML = optsAll;
        if (prev) el.value = prev;
    });
    ['topupMemberId', 'mutasiMemberId'].forEach(id => {
        const el = document.getElementById(id);
        if (!el) return;
        const prev = el.value;
        el.innerHTML = optsPick;
        if (prev) el.value = prev;
    });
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
        berlakuHingga: document.getElementById('memberBerlakuHingga').value,
        saldo: document.getElementById('memberSaldoAwal').value
    };
    const url = id ? `/api/members/${id}` : '/api/members';
    const method = id ? 'PUT' : 'POST';
    const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    resetFormMember();
    await refreshMemberDanMutasi();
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
    document.getElementById('wrapMemberSaldoAwal').classList.add('hidden');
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
    document.getElementById('wrapMemberSaldoAwal').classList.remove('hidden');
}

async function ubahStatusMember(idMember, statusAktif) {
    const res = await apiFetch(`/api/members/${idMember}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ statusAktif })
    });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await refreshMemberDanMutasi();
}

async function hapusMember(idMember) {
    if (!confirm('Hapus data kartu member ini beserta seluruh riwayat mutasinya?')) return;
    const res = await apiFetch(`/api/members/${idMember}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await refreshMemberDanMutasi();
}

// ==================== MODAL PERPANJANGAN MEMBERSHIP ====================

function bukaModalPerpanjang(idMember) {
    const m = cachedMembers.find(x => x.idMember === idMember);
    if (!m) return;
    activeMemberForExtend = m;
    document.getElementById('extMemberId').value = m.idMember;
    document.getElementById('extBulan').value = '1';
    document.getElementById('extBiayaPerBulan').value = m.jenisKendaraan === 'MOBIL' ? 150000 : 75000;
    document.getElementById('extMetode').value = 'TUNAI';
    document.getElementById('perpanjangInfoMember').innerHTML =
        `Kartu: <strong>${escapeHtml(m.nomorKartu)}</strong> — ${escapeHtml(m.namaMember)} (${escapeHtml(m.unitApartemen)})<br>` +
        `Berlaku saat ini s/d <strong>${escapeHtml(m.berlakuHingga)}</strong> | Saldo: <strong>${formatRupiah(m.saldo)}</strong>`;
    updatePreviewPerpanjang();
    bukaModal('modalPerpanjang');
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
    const catatanSaldo = metode === 'SALDO_MEMBER'
        ? `<br>Potong saldo member: <strong>${formatRupiah(total)}</strong> (sisa estimasi: ${formatRupiah(activeMemberForExtend.saldo - total)})`
        : '<br>Pembayaran langsung di loket (saldo kartu tidak berubah).';

    document.getElementById('extPreviewBox').innerHTML =
        `Total Biaya: <strong>${formatRupiah(total)}</strong><br>` +
        `Masa berlaku baru s/d: <strong>${hinggaBaru}</strong>` + catatanSaldo;
}

document.getElementById('formPerpanjang')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('extMemberId').value;
    const metode = document.getElementById('extMetode').value;
    const payload = {
        jumlahBulan: document.getElementById('extBulan').value,
        biayaPerBulan: document.getElementById('extBiayaPerBulan').value,
        metodeBayar: metode,
        potongSaldo: metode === 'SALDO_MEMBER' ? 'true' : 'false'
    };
    const res = await apiFetch(`/api/members/${id}/perpanjang`, { method: 'POST', body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tutupModal('modalPerpanjang');
    tampilkanPesan(res.pesan);
    await refreshMemberDanMutasi();
});

// ==================== 2. TOP-UP, SALDO_MUTASI & RIWAYAT MEMBER ====================

function bukaModalTopUp(idMember) {
    isiDropdownMemberSelects();
    document.getElementById('topupMemberId').value = idMember;
    document.getElementById('topupNominal').value = 100000;
    document.getElementById('topupMetode').value = 'TUNAI';
    document.getElementById('topupKet').value = 'Top-up saldo kartu member';
    bukaModal('modalTopUp');
}

function bukaModalTopUpCepat() {
    if (cachedMembers.length === 0) return tampilkanPesan('Belum ada data member.', 'error');
    bukaModalTopUp(cachedMembers[0].idMember);
}

document.getElementById('formTopUp')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('topupMemberId').value;
    const payload = {
        nominal: document.getElementById('topupNominal').value,
        metodeBayar: document.getElementById('topupMetode').value,
        keterangan: document.getElementById('topupKet').value
    };
    const res = await apiFetch(`/api/members/${id}/topup`, { method: 'POST', body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tutupModal('modalTopUp');
    tampilkanPesan(res.pesan);
    await refreshMemberDanMutasi();
});

function bukaModalMutasi(idMember) {
    isiDropdownMemberSelects();
    document.getElementById('mutasiMemberId').value = idMember;
    document.getElementById('mutasiTipe').value = 'KELUAR';
    document.getElementById('mutasiKategori').value = 'PARKIR';
    document.getElementById('mutasiNominal').value = '';
    document.getElementById('mutasiMetode').value = 'SALDO_MEMBER';
    document.getElementById('mutasiRef').value = '';
    document.getElementById('mutasiKet').value = '';
    bukaModal('modalMutasi');
}

function bukaModalMutasiCepat() {
    if (cachedMembers.length === 0) return tampilkanPesan('Belum ada data member.', 'error');
    bukaModalMutasi(cachedMembers[0].idMember);
}

document.getElementById('formMutasi')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('mutasiMemberId').value;
    const payload = {
        tipeMutasi: document.getElementById('mutasiTipe').value,
        kategori: document.getElementById('mutasiKategori').value,
        nominal: document.getElementById('mutasiNominal').value,
        metodeBayar: document.getElementById('mutasiMetode').value,
        referensi: document.getElementById('mutasiRef').value,
        keterangan: document.getElementById('mutasiKet').value
    };
    const res = await apiFetch(`/api/members/${id}/mutasi`, { method: 'POST', body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tutupModal('modalMutasi');
    tampilkanPesan(res.pesan);
    await refreshMemberDanMutasi();
});

async function refreshMemberDanMutasi() {
    await muatMember();
    await muatLogMutasi();
    if (activeSubTabSaldo === 'riwayat') {
        await muatRiwayatParkirMemberAdmin();
    }
}

function gantiSubTabSaldo(mode) {
    activeSubTabSaldo = mode;
    document.getElementById('subPanelMutasi').classList.toggle('hidden', mode !== 'mutasi');
    document.getElementById('subPanelRiwayat').classList.toggle('hidden', mode !== 'riwayat');
    document.getElementById('btnSubMutasi').classList.toggle('active', mode === 'mutasi');
    document.getElementById('btnSubRiwayat').classList.toggle('active', mode === 'riwayat');
    if (mode === 'mutasi') muatLogMutasi();
    else muatRiwayatParkirMemberAdmin();
}

async function muatTabSaldoMutasi() {
    if (cachedMembers.length === 0) await muatMember();
    if (activeSubTabSaldo === 'mutasi') await muatLogMutasi();
    else await muatRiwayatParkirMemberAdmin();
}

async function muatLogMutasi() {
    const qs = new URLSearchParams({
        idMember: document.getElementById('mutasiFilterMember')?.value || '0',
        tipe: document.getElementById('mutasiFilterTipe')?.value || 'SEMUA',
        kategori: document.getElementById('mutasiFilterKategori')?.value || 'SEMUA',
        tanggalMulai: document.getElementById('mutasiFilterMulai')?.value || '',
        tanggalSelesai: document.getElementById('mutasiFilterSelesai')?.value || ''
    }).toString();

    const res = await apiFetch('/api/mutasi?' + qs);
    if (!res.sukses) return;
    const r = res.data.ringkasan;
    const items = res.data.items || [];

    document.getElementById('statMutasiJumlah').textContent = r.jumlah;
    document.getElementById('statMutasiMasuk').textContent = formatRupiah(r.totalMasuk);
    document.getElementById('statMutasiKeluar').textContent = formatRupiah(r.totalKeluar);
    document.getElementById('statMutasiSelisih').textContent = formatRupiah(r.selisih);

    const tbody = document.getElementById('tabelLogMutasi');
    if (items.length === 0) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-muted">Belum ada log mutasi saldo untuk filter ini.</td></tr>';
        return;
    }
    tbody.innerHTML = items.map(sm => {
        const isMasuk = sm.tipeMutasi === 'MASUK';
        return `
            <tr>
                <td><small>${escapeHtml(sm.waktuMutasi)}</small></td>
                <td><strong>${escapeHtml(sm.namaMember)}</strong><br><small class="text-muted">${escapeHtml(sm.nomorKartu)} (${escapeHtml(sm.unitApartemen)})</small></td>
                <td><span class="badge badge-${escapeHtml(sm.tipeMutasi)}">${escapeHtml(sm.tipeMutasi)}</span></td>
                <td><span class="badge badge-${escapeHtml(sm.kategori)}">${escapeHtml(sm.kategori)}</span></td>
                <td><span class="badge badge-${escapeHtml(sm.metodeBayar)}">${escapeHtml(sm.metodeBayar)}</span></td>
                <td><small><strong>${escapeHtml(sm.referensi)}</strong><br>${escapeHtml(sm.keterangan)}</small></td>
                <td class="text-right ${isMasuk ? 'text-success' : 'text-danger'}">${isMasuk ? '+' : '-'}${formatRupiah(sm.nominal)}</td>
                <td class="text-right">${formatRupiah(sm.saldoSebelum)}</td>
                <td class="text-right"><strong>${formatRupiah(sm.saldoSesudah)}</strong></td>
            </tr>
        `;
    }).join('');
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
    tbody.innerHTML = items.map(tx => `
        <tr>
            <td><strong>${escapeHtml(tx.kodeTiket)}</strong></td>
            <td><strong>${escapeHtml(tx.namaMember)}</strong><br><small class="text-muted">${escapeHtml(tx.nomorKartu)} • ${escapeHtml(tx.unitApartemen)}</small></td>
            <td>${escapeHtml(tx.platNomor)}<br><small class="text-muted">${escapeHtml(tx.jenisKendaraan)}</small></td>
            <td>${escapeHtml(tx.kodeArea)} / <strong>${escapeHtml(tx.kodeSlot)}</strong></td>
            <td><small>${escapeHtml(tx.waktuMasuk)}</small></td>
            <td><small>${escapeHtml(tx.waktuKeluar || '-')}</small></td>
            <td><span class="badge badge-${tx.statusTransaksi === 'AKTIF' ? 'MENUNGGU' : escapeHtml(tx.metodeBayar)}">${tx.statusTransaksi === 'AKTIF' ? 'Belum dibayar' : escapeHtml(tx.metodeBayar)}</span></td>
            <td><span class="badge badge-${tx.statusTransaksi === 'AKTIF' ? 'TERISI' : 'SELESAI'}">${escapeHtml(tx.statusTransaksi)}</span></td>
            <td class="text-right"><strong>${tx.statusTransaksi === 'AKTIF' ? 'Menunggu Gate OUT' : formatRupiah(tx.totalBiaya)}</strong></td>
        </tr>
    `).join('');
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

    document.getElementById('lapPrintFilter').textContent =
        `Rekap: ${d.modeRekap} | ${d.infoFilter} | Dicetak: ${new Date().toLocaleString('id-ID')}`;
    document.getElementById('judulTabelRekap').textContent =
        `Tabel Rekap ${d.modeRekap === 'BULANAN' ? 'Bulanan' : 'Harian'}`;

    document.getElementById('lapTotalPendapatan').textContent = formatRupiah(r.totalPendapatan);
    document.getElementById('lapTotalTx').textContent = r.jumlahTransaksi;
    document.getElementById('lapMotorMobil').textContent = `${formatRupiah(r.pendapatanMotor)} / ${formatRupiah(r.pendapatanMobil)}`;
    document.getElementById('lapRataRata').textContent = formatRupiah(r.rataRata);

    document.getElementById('lapTunai').textContent = formatRupiah(r.pendapatanTunai);
    document.getElementById('lapQris').textContent = formatRupiah(r.pendapatanQris);
    document.getElementById('lapTransfer').textContent = formatRupiah(r.pendapatanTransfer);
    document.getElementById('lapDebit').textContent = formatRupiah(r.pendapatanDebit);
    document.getElementById('lapSaldoMember').textContent = formatRupiah(r.pendapatanSaldoMember);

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
        tbodyRekap.innerHTML = '<tr><td colspan="10" class="text-muted">Tidak ada data rekap.</td></tr>';
    } else {
        tbodyRekap.innerHTML = rekap.map(x => `
            <tr>
                <td><strong>${escapeHtml(x.periode)}</strong></td>
                <td class="text-right">${x.jumlahTransaksi}</td>
                <td class="text-right">${formatRupiah(x.pendapatanMotor)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanMobil)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanTunai)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanQris)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanTransfer)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanDebit)}</td>
                <td class="text-right">${formatRupiah(x.pendapatanSaldoMember)}</td>
                <td class="text-right"><strong>${formatRupiah(x.totalPendapatan)}</strong></td>
            </tr>
        `).join('');
    }

    // Tabel detail
    const tbodyDetail = document.getElementById('tabelLapDetail');
    if (tx.length === 0) {
        tbodyDetail.innerHTML = '<tr><td colspan="9" class="text-muted">Tidak ada transaksi untuk filter ini.</td></tr>';
    } else {
        tbodyDetail.innerHTML = tx.map(t => `
            <tr>
                <td><strong>${escapeHtml(t.kodeTiket)}</strong></td>
                <td>${escapeHtml(t.platNomor)}<br><small class="text-muted">${escapeHtml(t.jenisKendaraan)}</small></td>
                <td>${escapeHtml(t.kodeArea)} / <strong>${escapeHtml(t.kodeSlot)}</strong></td>
                <td>${escapeHtml(t.namaMember)}${t.nomorKartu !== '-' ? `<br><small class="text-muted">${escapeHtml(t.nomorKartu)}</small>` : ''}</td>
                <td><span class="badge badge-${escapeHtml(t.metodeBayar)}">${escapeHtml(t.metodeBayar)}</span></td>
                <td><small>${escapeHtml(t.waktuMasuk)}</small></td>
                <td><small>${escapeHtml(t.waktuKeluar || '-')}</small></td>
                <td><span class="badge badge-${t.statusTransaksi === 'AKTIF' ? 'TERISI' : 'SELESAI'}">${escapeHtml(t.statusTransaksi)}</span></td>
                <td class="text-right"><strong>${formatRupiah(t.totalBiaya)}</strong></td>
            </tr>
        `).join('');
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
    const stateClass = ef === 'KEDALUWARSA' ? 'expired' : (ef === 'NONAKTIF' ? 'inactive' : '');
    const sisa = m.sisaHari < 0 ? `Lewat ${Math.abs(m.sisaHari)} hari` : `${m.sisaHari} hari lagi`;

    cardEl.className = 'member-card-visual ' + stateClass;
    cardEl.innerHTML = `
        <div class="member-card-top">
            <strong>RESIPARK MEMBER CARD</strong>
            <span class="badge badge-${escapeHtml(ef)}">${escapeHtml(ef)}</span>
        </div>
        <div class="member-card-number">${escapeHtml(m.nomorKartu)}</div>
        <div style="font-size:17px; font-weight:700; margin-bottom:12px;">${escapeHtml(m.namaMember)}</div>
        <div class="member-card-meta">
            <div><small>Unit</small><strong>${escapeHtml(m.unitApartemen)}</strong></div>
            <div><small>Kendaraan</small><strong>${escapeHtml(m.platNomor)} (${escapeHtml(m.jenisKendaraan)})</strong></div>
            <div><small>Berlaku s/d</small><strong>${escapeHtml(m.berlakuHingga)}</strong></div>
            <div><small>Sisa Aktif</small><strong>${escapeHtml(sisa)}</strong></div>
        </div>
    `;

    document.getElementById('selfStatSaldo').textContent = formatRupiah(m.saldo);
    document.getElementById('selfStatMasuk').textContent = formatRupiah(r.totalMasuk);
    document.getElementById('selfStatKeluar').textContent = formatRupiah(r.totalKeluar);
    document.getElementById('selfStatParkir').textContent = r.jumlahParkir;

    const [resRiwayat, resMutasi] = await Promise.all([
        apiFetch('/api/member/riwayat-parkir'),
        apiFetch('/api/member/mutasi')
    ]);

    const rwItems = resRiwayat.sukses ? (resRiwayat.data.items || []) : [];
    document.getElementById('tabelSelfRiwayat').innerHTML = rwItems.length === 0
        ? '<tr><td colspan="8" class="text-muted">Belum ada riwayat parkir.</td></tr>'
        : rwItems.map(tx => `
            <tr>
                <td><strong>${escapeHtml(tx.kodeTiket)}</strong><br>
                    <button type="button" class="btn btn-sm btn-outline" data-tiket="${escapeHtml(tx.kodeTiket)}" data-plat="${escapeHtml(tx.platNomor)}">${tx.statusTransaksi==='AKTIF'?'Cek tagihan':'Struk'}</button></td>
                <td>${escapeHtml(tx.platNomor)}</td>
                <td>${escapeHtml(tx.kodeArea)} / <strong>${escapeHtml(tx.kodeSlot)}</strong></td>
                <td><small>${escapeHtml(tx.waktuMasuk)}</small></td>
                <td><small>${escapeHtml(tx.waktuKeluar || '-')}</small></td>
                <td><span class="badge badge-${tx.statusTransaksi === 'AKTIF' ? 'MENUNGGU' : escapeHtml(tx.metodeBayar)}">${tx.statusTransaksi === 'AKTIF' ? 'Belum dibayar' : escapeHtml(tx.metodeBayar)}</span></td>
                <td><span class="badge badge-${tx.statusTransaksi === 'AKTIF' ? 'TERISI' : 'SELESAI'}">${escapeHtml(tx.statusTransaksi)}</span></td>
                <td class="text-right"><strong>${tx.statusTransaksi === 'AKTIF' ? 'Menunggu Gate OUT' : formatRupiah(tx.totalBiaya)}</strong></td>
            </tr>
        `).join('');

    const mtItems = resMutasi.sukses ? (resMutasi.data.items || []) : [];
    document.getElementById('tabelSelfMutasi').innerHTML = mtItems.length === 0
        ? '<tr><td colspan="7" class="text-muted">Belum ada log mutasi saldo.</td></tr>'
        : mtItems.map(sm => {
            const isMasuk = sm.tipeMutasi === 'MASUK';
            return `
                <tr>
                    <td><small>${escapeHtml(sm.waktuMutasi)}</small></td>
                    <td><span class="badge badge-${escapeHtml(sm.tipeMutasi)}">${escapeHtml(sm.tipeMutasi)}</span></td>
                    <td><span class="badge badge-${escapeHtml(sm.kategori)}">${escapeHtml(sm.kategori)}</span></td>
                    <td><span class="badge badge-${escapeHtml(sm.metodeBayar)}">${escapeHtml(sm.metodeBayar)}</span></td>
                    <td>${escapeHtml(sm.keterangan)}</td>
                    <td class="text-right ${isMasuk ? 'text-success' : 'text-danger'}">${isMasuk ? '+' : '-'}${formatRupiah(sm.nominal)}</td>
                    <td class="text-right"><strong>${formatRupiah(sm.saldoSesudah)}</strong></td>
                </tr>
            `;
        }).join('');
}
