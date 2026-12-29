let cachedGateMembers=[], cachedGateTransactions=[], cachedVehicles=[], cachedIncidents=[], tiketTerakhir=null;
// ==================== 2. OPERASIONAL GATE IN & OUT (ANGGOTA 2) ====================

async function muatDataGate() {
    if (!currentUser || !currentUser.bolehKelolaAreaSlot) return;
    await muatAreaDanSlot();
    perbaruiOpsiSlotGateIn();
    await muatTransaksiGate();
}

function perbaruiOpsiSlotGateIn() {
    const jenis = document.getElementById('gateInJenis').value;
    const select = document.getElementById('gateInSlot');
    const prevVal = select.value;

    const tersedia = [];
    cachedAreas.forEach(a => {
        a.daftarSlot.forEach(s => {
            if (s.status === 'TERSEDIA' && s.jenisKendaraan === jenis) {
                tersedia.push({ kodeSlot: s.kodeSlot, namaArea: a.namaArea, lantai: a.lantai });
            }
        });
    });

    // AreaSlotService memilih kode terkecil lintas lantai. Pilihan manual tetap per area.
    const rekomendasi = tersedia.reduce((awal, slot) =>
        !awal || slot.kodeSlot.toUpperCase() < awal.kodeSlot.toUpperCase() ? slot : awal, null);
    const autoLabel = rekomendasi
        ? `Otomatis (Rekomendasi: ${rekomendasi.kodeSlot} - ${rekomendasi.lantai})`
        : `Otomatis (Slot ${jenis} Penuh)`;

    select.innerHTML = `<option value="AUTO">${escapeHtml(autoLabel)}</option>` +
        tersedia.map(s => `<option value="${escapeHtml(s.kodeSlot)}">${escapeHtml(s.kodeSlot)} — ${escapeHtml(s.namaArea)}</option>`).join('');

    if (prevVal && Array.from(select.options).some(o => o.value === prevVal)) {
        select.value = prevVal;
    } else {
        select.value = 'AUTO';
    }
}

function isiContohPlat(plat, jenis) {
    document.getElementById('gateInPlat').value = plat;
    document.getElementById('gateInJenis').value = jenis;
    perbaruiOpsiSlotGateIn();
    simulasiScanGateIn();
}

async function simulasiScanGateIn() {
    const plat = document.getElementById('gateInPlat').value.trim();
    const box = document.getElementById('gateInLookupBox');
    const overrideWrap = document.getElementById('gateInOverrideWrap');
    const overrideCheck = document.getElementById('gateInOverride');

    overrideWrap.classList.add('hidden');
    overrideCheck.checked = false;

    if (plat.length < 3) {
        box.className = 'alert alert-warning';
        box.textContent = 'Masukkan minimal 3 karakter plat nomor untuk melakukan simulasi scan.';
        return;
    }

    const res = await apiFetch('/api/gate/lookup?plat=' + encodeURIComponent(plat));
    if (!res.sukses) {
        box.className = 'alert alert-error';
        box.textContent = res.pesan;
        return;
    }

    if(plat!==document.getElementById('gateInPlat').value.trim())return;
    const d = res.data;
    document.getElementById('gateInPlat').value = d.platNomor;

    const msgs = [];
    let alertClass = 'alert-info';

    if (d.sedangParkir && d.transaksiAktif) {
        alertClass = 'alert-error';
        msgs.push(`<strong>Sedang Parkir Aktif:</strong> Plat ${escapeHtml(d.platNomor)} sudah berada di slot <strong>${escapeHtml(d.transaksiAktif.kodeSlot)}</strong> (Tiket: ${escapeHtml(d.transaksiAktif.kodeTiket)}).`);
    }

    if (d.terdaftarPenghuni && d.kendaraanPenghuni) {
        const kp = d.kendaraanPenghuni;
        if (alertClass === 'alert-info') alertClass = 'alert-success';
        msgs.push(`<strong>Penghuni Terdaftar:</strong> ${escapeHtml(kp.namaPemilik)} (${escapeHtml(kp.unitApartemen)}) — ${escapeHtml(kp.merkModel)} ${escapeHtml(kp.warna)} [${escapeHtml(kp.jenisKendaraan)}].`);
        document.getElementById('gateInJenis').value = kp.jenisKendaraan;
        perbaruiOpsiSlotGateIn();
    } else if (!d.sedangParkir && !d.jenisKartuAktif) {
        msgs.push(`<strong>Kendaraan Tamu:</strong> Plat ${escapeHtml(d.platNomor)} belum terdaftar di daftar kendaraan penghuni. Kartu aktif diperiksa saat pembayaran.`);
    }

    if (d.statusKartuMember === 'AKTIF' && d.jenisKartuAktif) {
        if (!d.terdaftarPenghuni) {
            document.getElementById('gateInJenis').value = d.jenisKartuAktif;
            perbaruiOpsiSlotGateIn();
        }
        if (alertClass === 'alert-info') alertClass = 'alert-success';
        msgs.push(`<strong>Kartu Member AKTIF (${escapeHtml(d.nomorKartuMember)}):</strong> Parkir <strong>GRATIS</strong> selama masa berlaku aktif s.d. <strong>${escapeHtml(d.berlakuHinggaMember)}</strong> (${escapeHtml(d.jenisKartuAktif)}).`);
    } else if (d.statusKartuMember === 'DIBLOKIR' || d.statusKartuMember === 'KEDALUWARSA') {
        alertClass = 'alert-error';
        const telat = Number(d.terlambatHari || 0);
        msgs.push(`<strong>KARTU MEMBER DIBLOKIR (${escapeHtml(d.nomorKartuMember)}):</strong> Telat memperpanjang${telat > 0 ? ` <strong>${telat} hari</strong>` : ''} (habis <strong>${escapeHtml(d.berlakuHinggaMember)}</strong>). Kartu tidak dapat digunakan dan kendaraan <strong>DIHITUNG SEBAGAI TAMU (tarif normal)</strong> sampai diperpanjang.`);
    } else if (d.statusKartuMember === 'NONAKTIF') {
        if (alertClass !== 'alert-error') alertClass = 'alert-warning';
        msgs.push(`<strong>KARTU MEMBER NONAKTIF (${escapeHtml(d.nomorKartuMember)}):</strong> Kartu sedang diblokir/nonaktif. Kendaraan <strong>DIHITUNG SEBAGAI TAMU (tarif normal)</strong>.`);
    }
    if (d.catatanAktif && d.catatanAktif.length > 0) {
        d.catatanAktif.forEach(c => {
            if (c.kategori === 'BLACKLIST') {
                alertClass = 'alert-error';
                overrideWrap.classList.remove('hidden');
            } else if (alertClass !== 'alert-error') {
                alertClass = 'alert-warning';
            }
            msgs.push(`<span class="badge badge-${escapeHtml(c.kategori)}">${escapeHtml(c.kategori)}</span> <strong>${escapeHtml(c.judul)}</strong> — ${escapeHtml(c.keterangan)}`);
        });
    }

    box.className = 'alert ' + alertClass;
    box.innerHTML = msgs.map(m => `<div style="margin-bottom:4px;">${m}</div>`).join('');
}

document.getElementById('formGateIn').addEventListener('submit', async (e) => {
    e.preventDefault();
    const payload = {
        platNomor: document.getElementById('gateInPlat').value,
        jenisKendaraan: document.getElementById('gateInJenis').value,
        kodeSlot: document.getElementById('gateInSlot').value,
        catatan: document.getElementById('gateInCatatan').value,
        overrideBlacklist: document.getElementById('gateInOverride').checked ? 'true' : 'false'
    };

    const res = await apiFetch('/api/gate/in', {
        method: 'POST',
        body: JSON.stringify(payload)
    });

    if (!res.sukses) {
        if (res.pesan && res.pesan.includes('BLACKLIST')) {
            document.getElementById('gateInOverrideWrap').classList.remove('hidden');
        }
        return tampilkanPesan(res.pesan, 'error');
    }

    tampilkanPesan(res.pesan, 'success');
    tiketTerakhir=res.data;
    tampilkanKartuETicket(res.data, 'eTicketResult');
    document.getElementById('gateInPlat').value = '';
    document.getElementById('gateInCatatan').value = '';
    document.getElementById('gateInOverride').checked = false;
    document.getElementById('gateInOverrideWrap').classList.add('hidden');
    document.getElementById('gateInLookupBox').classList.add('hidden');

    await muatDataGate();
    await muatDashboard();
});

function resetFormGateIn() {
    document.getElementById('formGateIn').reset();
    document.getElementById('gateInLookupBox').classList.add('hidden');
    document.getElementById('gateInOverrideWrap').classList.add('hidden');
    document.getElementById('eTicketResult').classList.add('hidden');
    perbaruiOpsiSlotGateIn();
}

function bangunHtmlETicket(tx, isModal = false) {
    const qrSvg = window.ResiParkQR ? window.ResiParkQR.createSvg(tx.qrPayload?.startsWith('RESIPARK|') ? tx.qrPayload : tx.kodeTiket, 148) : '';
    const statusLabel = tx.terdaftarPenghuni
        ? `Penghuni (${escapeHtml(tx.namaPemilik)} - ${escapeHtml(tx.unitApartemen)})`
        : (tx.catatan?.startsWith('Member apartemen') ? 'Member apartemen' : 'Tamu umum');

    return `
        <div class="ticket-layout">
            <div class="ticket-info">
                <div style="display:flex; align-items:center; gap:8px;">
                    <span class="badge badge-${escapeHtml(tx.statusTransaksi)}">${escapeHtml(tx.statusTransaksi)}</span>
                    <span class="muted">E-Ticket ResiPark</span>
                </div>
                <div class="ticket-code">${escapeHtml(tx.kodeTiket)}</div>
                <div class="ticket-kv">
                    <div><small>Plat Nomor</small><strong>${escapeHtml(tx.platNomor)}</strong></div>
                    <div><small>Slot Parkir</small><strong>${escapeHtml(tx.kodeSlot)} (${escapeHtml(tx.jenisKendaraan)})</strong></div>
                    <div><small>Area / Lokasi</small><strong>${escapeHtml(tx.lantai)} &bull; ${escapeHtml(tx.zona)}</strong></div>
                    <div><small>Waktu Masuk</small><strong>${escapeHtml(tx.waktuMasuk)}</strong></div>
                    <div style="grid-column: span 2;"><small>Kategori Kendaraan</small><strong>${statusLabel}</strong></div>
                </div>
            </div>
            <div class="qr-box">
                ${qrSvg}
                <small class="mono">${escapeHtml(tx.kodeTiket)}</small>
            </div>
        </div>
        <div class="actions-inline no-print" style="margin-top: 14px; padding-top: 12px; border-top: 1px solid var(--border);">
            <button type="button" class="btn btn-sm" onclick="cetakTiketModal(this.dataset.kode)" data-kode="${escapeHtml(tx.kodeTiket)}">Cetak E-Ticket</button>
            <button type="button" class="btn btn-sm btn-outline" onclick="salinTeks(this.dataset.kode)" data-kode="${escapeHtml(tx.kodeTiket)}">Salin Kode Tiket</button>
            ${!isModal && tx.statusTransaksi === 'AKTIF' ? `<button type="button" class="btn btn-sm btn-outline" onclick="bukaGateOutCepat(this.dataset.kode)" data-kode="${escapeHtml(tx.kodeTiket)}">Isi ke Gate OUT</button>` : ''}
        </div>
    `;
}

function tampilkanKartuETicket(tx, containerId) {
    const el = document.getElementById(containerId);
    el.innerHTML = bangunHtmlETicket(tx, false);
    el.classList.remove('hidden');
}

function bukaModalTiket(kodeTiket) {
    const tx = cachedGateTransactions.find(t => t.kodeTiket === kodeTiket) || (tiketTerakhir?.kodeTiket===kodeTiket?tiketTerakhir:null);
    if (!tx) return;
    document.getElementById('ticketModalBody').innerHTML = bangunHtmlETicket(tx, true);
    document.getElementById('ticketModal').classList.remove('hidden');
}

function cetakTiketModal(kodeTiket) {
    const modal = document.getElementById('ticketModal');
    if (modal.classList.contains('hidden')) {
        const tx = cachedGateTransactions.find(t => t.kodeTiket === kodeTiket) || (tiketTerakhir?.kodeTiket===kodeTiket?tiketTerakhir:null);
        if (tx) {
            document.getElementById('ticketModalBody').innerHTML = bangunHtmlETicket(tx, true);
            modal.classList.remove('hidden');
        }
    }
    if(!modal.classList.contains('hidden')) setTimeout(() => window.print(), 120);
}

function tutupModalTiket(e) {
    if (!e || e.target === document.getElementById('ticketModal')) {
        document.getElementById('ticketModal').classList.add('hidden');
    }
}

async function salinTeks(teks) {
    try {
        await navigator.clipboard.writeText(teks);
        tampilkanPesan(`Kode tiket ${teks} disalin ke clipboard.`);
    } catch {
        tampilkanPesan(`Kode tiket: ${teks}`);
    }
}

function bukaGateOutCepat(q){ kasir.buka(q); }
let permintaanGate = 0;
async function muatTransaksiGate() {
    const urutan = ++permintaanGate;
    const status = document.getElementById('filterGateStatus').value;
    const q = document.getElementById('filterGateKeyword').value;
    const params = new URLSearchParams({ status, q });
    const res = await apiFetch('/api/gate/transactions?' + params.toString());
    if (urutan !== permintaanGate) return;
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');

    cachedGateTransactions = res.data;
    const tbody = document.getElementById('tabelTransaksiGate');
    if (cachedGateTransactions.length === 0) {
        tbody.innerHTML = '<tr><td colspan="9" class="muted">Tidak ada transaksi yang cocok dengan filter.</td></tr>';
        return;
    }

    tbody.innerHTML = cachedGateTransactions.map(tx => {
        const isAktif = tx.statusTransaksi === 'AKTIF';
        const overstayBadge = (isAktif && tx.durasiMenit >= 24 * 60)
            ? ' <span class="badge badge-MENGINAP_LAMA">&gt;24 Jam</span>' : '';
        const pemilikSub = tx.terdaftarPenghuni
            ? `<div class="muted">${escapeHtml(tx.namaPemilik)} (${escapeHtml(tx.unitApartemen)})</div>`
            : (tx.catatan?.startsWith('Member apartemen') ? '<div class="muted">Member apartemen</div>' : '<div class="muted">Tamu umum</div>');

        return `
            <tr>
                <td class="mono"><strong>${escapeHtml(tx.kodeTiket)}</strong></td>
                <td>
                    <strong>${escapeHtml(tx.platNomor)}</strong>${overstayBadge}
                    ${pemilikSub}
                </td>
                <td>${escapeHtml(tx.jenisKendaraan)}</td>
                <td>
                    <strong>${escapeHtml(tx.kodeSlot)}</strong>
                    <div class="muted">${escapeHtml(tx.lantai)}</div>
                </td>
                <td>${escapeHtml(tx.waktuMasuk)}</td>
                <td>
                    ${isAktif
                        ? `<span class="muted">Berjalan:</span> <strong>${escapeHtml(tx.durasiTeks)}</strong>`
                        : `<div>${escapeHtml(tx.waktuKeluar || '-')}</div><div class="muted">Durasi: ${escapeHtml(tx.durasiTeks)}</div>`}
                </td>
                <td>${(isAktif ? '<span class="muted">-</span>' : formatRupiah(tx.totalBiaya))}</td>
                <td><span class="badge badge-${escapeHtml(tx.statusTransaksi)}">${escapeHtml(tx.statusTransaksi)}</span></td>
                <td>
                    <div class="actions-inline">
                        <button type="button" class="btn btn-sm btn-outline" onclick="bukaModalTiket(this.dataset.kode)" data-kode="${escapeHtml(tx.kodeTiket)}">E-Ticket QR</button>
                        <button type="button" class="btn btn-sm btn-success" onclick="bukaGateOutCepat(this.dataset.kode)" data-kode="${escapeHtml(tx.kodeTiket)}">${isAktif?'Gate OUT':'Struk'}</button>
                        <button type="button" class="btn btn-sm btn-warning" onclick="tandaiInsidenCepat(this.dataset.plat, ${isAktif && tx.durasiMenit >= 24 * 60})" data-plat="${escapeHtml(tx.platNomor)}">Tandai</button>
                    </div>
                </td>
            </tr>
        `;
    }).join('');
}

function tandaiInsidenCepat(platNomor, isOverstay) {
    bukaTab('tabKendaraan', document.getElementById('btnTabKendaraan'));
    resetFormCatatan();
    document.getElementById('catatanPlat').value = platNomor;
    if (isOverstay) {
        document.getElementById('catatanKategori').value = 'MENGINAP_LAMA';
        document.getElementById('catatanJudul').value = 'Kendaraan Parkir Menginap Terlalu Lama';
    }
    document.getElementById('formCatatan').scrollIntoView({ behavior: 'smooth', block: 'center' });
}

// ==================== 3. KENDARAAN PENGHUNI & CATATAN INSIDEN (ANGGOTA 2) ====================

async function muatDataKendaraanDanInsiden() {
    await muatKendaraan();
    if (currentUser && currentUser.bolehKelolaAreaSlot) {
        await muatMemberDropdown();
        await muatCatatan();
    }
}

async function muatMemberDropdown() {
    const res = await apiFetch('/api/users/members');
    if (!res.sukses) return;
    cachedGateMembers = res.data;
    const select = document.getElementById('kendaraanPengguna');
    if (!select) return;
    const prev = select.value;
    select.innerHTML = '<option value="">-- Tidak ditautkan / Isi manual --</option>' +
        cachedGateMembers.map(m => `<option value="${m.idPengguna}">${escapeHtml(m.namaLengkap)} (${escapeHtml(m.infoKhusus)})</option>`).join('');
    if (prev) select.value = prev;
}

function pilihMemberKendaraan() {
    const id = Number(document.getElementById('kendaraanPengguna').value);
    const found = cachedGateMembers.find(m => m.idPengguna === id);
    if (found) {
        document.getElementById('kendaraanPemilik').value = found.namaLengkap;
        document.getElementById('kendaraanUnit').value = found.infoKhusus;
    }
}

async function muatKendaraan() {
    const q = document.getElementById('filterKendaraanQ') ? document.getElementById('filterKendaraanQ').value : '';
    const jenis = document.getElementById('filterKendaraanJenis') ? document.getElementById('filterKendaraanJenis').value : '';
    const params = new URLSearchParams({ q, jenis });
    const res = await apiFetch('/api/vehicles?' + params.toString());
    if (!res.sukses) return;

    cachedVehicles = res.data;
    const isOps = currentUser && currentUser.bolehKelolaAreaSlot;
    const tbody = document.getElementById('tabelKendaraan');

    if (cachedVehicles.length === 0) {
        tbody.innerHTML = `<tr><td colspan="${isOps ? 8 : 7}" class="muted">Belum ada data kendaraan terdaftar.</td></tr>`;
        return;
    }

    tbody.innerHTML = cachedVehicles.map(k => `
        <tr>
            <td><strong class="mono">${escapeHtml(k.platNomor)}</strong></td>
            <td>
                <strong>${escapeHtml(k.namaPemilik)}</strong>
                <div class="muted">${escapeHtml(k.unitApartemen)}</div>
            </td>
            <td>${escapeHtml(k.jenisKendaraan)}</td>
            <td>${escapeHtml(k.merkModel)}</td>
            <td>${escapeHtml(k.warna)}</td>
            <td><span class="badge ${k.statusAktif ? 'badge-TERSEDIA' : 'badge-NONAKTIF'}">${k.statusAktif ? 'Aktif' : 'Nonaktif'}</span></td>
            <td>${escapeHtml(k.keterangan)}</td>
            ${isOps ? `
                <td>
                    <div class="actions-inline">
                        <button type="button" class="btn btn-sm btn-outline" onclick="editKendaraan(${k.idKendaraan})">Edit</button>
                        <button type="button" class="btn btn-sm btn-danger" onclick="hapusKendaraan(${k.idKendaraan})">Hapus</button>
                    </div>
                </td>
            ` : ''}
        </tr>
    `).join('');
}

document.getElementById('formKendaraan').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('kendaraanId').value;
    const payload = {
        idPengguna: document.getElementById('kendaraanPengguna').value,
        namaPemilik: document.getElementById('kendaraanPemilik').value,
        unitApartemen: document.getElementById('kendaraanUnit').value,
        platNomor: document.getElementById('kendaraanPlat').value,
        jenisKendaraan: document.getElementById('kendaraanJenis').value,
        merkModel: document.getElementById('kendaraanMerk').value,
        warna: document.getElementById('kendaraanWarna').value,
        statusAktif: document.getElementById('kendaraanStatus').value,
        keterangan: document.getElementById('kendaraanKet').value
    };
    const url = id ? `/api/vehicles/${id}` : '/api/vehicles';
    const method = id ? 'PUT' : 'POST';
    const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');

    tampilkanPesan(res.pesan);
    resetFormKendaraan();
    await muatKendaraan();
});

function editKendaraan(id) {
    const k = cachedVehicles.find(x => x.idKendaraan === id);
    if (!k) return;
    document.getElementById('judulFormKendaraan').textContent = 'Ubah Kendaraan Penghuni: ' + k.platNomor;
    document.getElementById('kendaraanId').value = k.idKendaraan;
    document.getElementById('kendaraanPengguna').value = k.idPengguna || '';
    document.getElementById('kendaraanPemilik').value = k.namaPemilik;
    document.getElementById('kendaraanUnit').value = k.unitApartemen;
    document.getElementById('kendaraanPlat').value = k.platNomor;
    document.getElementById('kendaraanJenis').value = k.jenisKendaraan;
    document.getElementById('kendaraanMerk').value = k.merkModel;
    document.getElementById('kendaraanWarna').value = k.warna;
    document.getElementById('kendaraanStatus').value = k.statusAktif ? 'true' : 'false';
    document.getElementById('kendaraanKet').value = k.keterangan;
    document.getElementById('cardFormKendaraan').scrollIntoView({ behavior: 'smooth', block: 'start' });
}

function resetFormKendaraan() {
    document.getElementById('judulFormKendaraan').textContent = 'Daftarkan Kendaraan Penghuni';
    document.getElementById('formKendaraan').reset();
    document.getElementById('kendaraanId').value = '';
}

async function hapusKendaraan(id) {
    if (!confirm('Hapus data kendaraan penghuni ini dari database?')) return;
    const res = await apiFetch(`/api/vehicles/${id}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatKendaraan();
}

// --- Catatan Insiden / Blacklist / Izin Khusus ---

async function muatCatatan() {
    const kategori = document.getElementById('filterCatatanKat').value;
    const status = document.getElementById('filterCatatanStatus').value;
    const q = document.getElementById('filterCatatanQ').value;
    const params = new URLSearchParams({ kategori, status, q });

    const res = await apiFetch('/api/incidents?' + params.toString());
    if (!res.sukses) return;
    cachedIncidents = res.data;

    const tbody = document.getElementById('tabelCatatan');
    if (cachedIncidents.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6" class="muted">Belum ada catatan kendaraan yang sesuai filter.</td></tr>';
        return;
    }

    tbody.innerHTML = cachedIncidents.map(c => {
        const isAktif = c.statusCatatan === 'AKTIF';
        return `
            <tr>
                <td><strong class="mono">${escapeHtml(c.platNomor)}</strong></td>
                <td><span class="badge badge-${escapeHtml(c.kategori)}">${escapeHtml(c.kategori.replace('_', ' '))}</span></td>
                <td>
                    <strong>${escapeHtml(c.judul)}</strong>
                    <div class="muted">${escapeHtml(c.keterangan)}</div>
                </td>
                <td><span class="badge badge-${escapeHtml(c.statusCatatan)}">${escapeHtml(c.statusCatatan)}</span></td>
                <td>
                    <div>${escapeHtml(c.dibuatOleh)}</div>
                    <div class="muted">${escapeHtml(c.dibuatPada || '')}</div>
                </td>
                <td>
                    <div class="actions-inline">
                        <button type="button" class="btn btn-sm ${isAktif ? 'btn-success' : 'btn-warning'}"
                                onclick="ubahStatusCatatan(${c.idCatatan}, '${isAktif ? 'SELESAI' : 'AKTIF'}')">
                            ${isAktif ? 'Tandai Selesai' : 'Aktifkan'}
                        </button>
                        <button type="button" class="btn btn-sm btn-outline" onclick="editCatatan(${c.idCatatan})">Edit</button>
                        <button type="button" class="btn btn-sm btn-danger" onclick="hapusCatatan(${c.idCatatan})">Hapus</button>
                    </div>
                </td>
            </tr>
        `;
    }).join('');
}

document.getElementById('formCatatan').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('catatanId').value;
    const payload = {
        platNomor: document.getElementById('catatanPlat').value,
        kategori: document.getElementById('catatanKategori').value,
        statusCatatan: document.getElementById('catatanStatus').value,
        judul: document.getElementById('catatanJudul').value,
        keterangan: document.getElementById('catatanKet').value
    };
    const url = id ? `/api/incidents/${id}` : '/api/incidents';
    const method = id ? 'PUT' : 'POST';
    const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');

    tampilkanPesan(res.pesan);
    resetFormCatatan();
    await muatCatatan();
});

function editCatatan(id) {
    const c = cachedIncidents.find(x => x.idCatatan === id);
    if (!c) return;
    document.getElementById('judulFormCatatan').textContent = 'Ubah Catatan Kendaraan: ' + c.platNomor;
    document.getElementById('catatanId').value = c.idCatatan;
    document.getElementById('catatanPlat').value = c.platNomor;
    document.getElementById('catatanKategori').value = c.kategori;
    document.getElementById('catatanStatus').value = c.statusCatatan;
    document.getElementById('catatanJudul').value = c.judul;
    document.getElementById('catatanKet').value = c.keterangan;
    document.getElementById('formCatatan').scrollIntoView({ behavior: 'smooth', block: 'center' });
}

function resetFormCatatan() {
    document.getElementById('judulFormCatatan').textContent = 'Tambah Penandaan Kendaraan (Insiden / Blacklist / Izin Khusus)';
    document.getElementById('formCatatan').reset();
    document.getElementById('catatanId').value = '';
}

async function ubahStatusCatatan(id, statusBaru) {
    const res = await apiFetch(`/api/incidents/${id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ statusCatatan: statusBaru })
    });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatCatatan();
}

async function hapusCatatan(id) {
    if (!confirm('Hapus catatan kendaraan ini secara permanen?')) return;
    const res = await apiFetch(`/api/incidents/${id}`, { method: 'DELETE' });
    if (!res.sukses) return tampilkanPesan(res.pesan, 'error');
    tampilkanPesan(res.pesan);
    await muatCatatan();
}
document.getElementById('gateInPlat').oninput=()=>{
    document.getElementById('gateInOverride').checked=false;
    document.getElementById('gateInOverrideWrap').classList.add('hidden');
    document.getElementById('gateInLookupBox').classList.add('hidden');
};
