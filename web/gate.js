let cachedGateMembers=[], cachedGateTransactions=[], cachedVehicles=[], cachedIncidents=[], tiketTerakhir=null;
// ==================== 2. OPERASIONAL GATE IN & OUT (ANGGOTA 2) ====================

async function muatDataGate() {
    if (!currentUser || !currentUser.bolehKelolaAreaSlot) return;
    await Promise.all([muatAreaDanSlot(), memberGate.muat()]);
    perbaruiOpsiSlotGateIn();
    await muatTransaksiGate();
}

// Pencarian hanya mengisi plat atau tiket. Status kartu dan biaya tetap dari server.
const memberGate = (() => {
    const el = id => document.getElementById(id);
    const dialog = el('pilihMemberGate');
    const cari = el('cariMemberGate');
    const daftar = el('daftarPilihGate');
    const jumlah = el('jumlahPilihGate');
    const rapikan = teks => String(teks ?? '').toUpperCase().replace(/[\s-]/g, '');
    let kartu = [], pilihan = [], urutan = 0, sesi = 0, keluar = false;
    let hariIni;

    async function muat() {
        const id = ++urutan;
        try {
            const res = await apiFetch('/api/members');
            if (id !== urutan) return false;
            if (!res.sukses) throw new Error(res.pesan);
            hariIni = new Date().toLocaleDateString('sv-SE', {timeZone:'Asia/Jakarta'});
            kartu = [];
            res.data.items.forEach(item => {
                const {idPengguna, namaMember, unitApartemen, platNomor, jenisKendaraan, nomorKartu, statusEfektif, berlakuMulai, berlakuHingga, daftarKendaraan} = item;
                const listK = (Array.isArray(daftarKendaraan) && daftarKendaraan.length > 0)
                    ? daftarKendaraan
                    : (platNomor && platNomor !== '-' ? [{platNomor, jenisKendaraan}] : []);
                if (listK.length === 0) {
                    kartu.push({idPengguna, namaMember, unitApartemen, platNomor, jenisKendaraan, nomorKartu, statusEfektif, berlakuMulai, berlakuHingga});
                } else {
                    listK.forEach(k => {
                        kartu.push({idPengguna, namaMember, unitApartemen, platNomor: k.platNomor, jenisKendaraan: k.jenisKendaraan, nomorKartu, statusEfektif, berlakuMulai, berlakuHingga});
                    });
                }
            });
            return true;
        } catch {
            if (id === urutan) kartu = [];
            return false;
        }
    }

    function cocok(plat, jenis) {
        const hasil = kartu.filter(m => rapikan(m.platNomor) === rapikan(plat) && m.jenisKendaraan === jenis);
        if (hasil.length === 1) return hasil[0];
        const aktif = hasil.filter(m => status(m) === 'Aktif');
        return aktif.length === 1 ? aktif[0] : null;
    }

    function identitas(plat, jenis, aktif, penghuni = false) {
        const m = cocok(plat, jenis);
        const label = aktif ? 'Member aktif · GRATIS' : m ? 'Diblokir · Dihitung Tamu' : penghuni ? 'Penghuni' : 'Tamu';
        const info = m ? [m.namaMember, m.unitApartemen, m.nomorKartu].map(escapeHtml).join(' · ') :
            aktif ? 'Kartu sesuai kendaraan' : penghuni ? 'Tanpa kartu aktif' : 'Tarif normal';
        return '<div class="gate-identitas"><span class="badge ' +
            (aktif ? 'badge-TERSEDIA' : m ? 'badge-DIBLOKIR' : penghuni ? 'badge-INSIDEN' : 'badge-IZIN_KHUSUS') +
            '">' + label + '</span><strong>' + info + '</strong></div>';
    }

    function status(m) {
        if (m.berlakuHingga && m.berlakuHingga < hariIni) return 'Diblokir';
        if (m.statusEfektif === 'KEDALUWARSA') return 'Diblokir';
        if (m.statusEfektif !== 'AKTIF') return 'Nonaktif';
        return m.berlakuMulai > hariIni ? 'Belum berlaku' : 'Aktif';
    }

    function tampilkan() {
        const q = rapikan(cari.value);
        const baris = [];
        pilihan.forEach(({m, tx, terkunci}, i) => {
            const kolom = [m.namaMember, m.unitApartemen, m.platNomor, m.nomorKartu, tx?.kodeTiket, tx?.kodeSlot];
            if (q && !kolom.some(nilai => rapikan(nilai).includes(q))) return;
            const detail = [m.unitApartemen, m.platNomor, m.jenisKendaraan].map(escapeHtml).join(' · ');
            const ket = tx ? 'Slot ' + escapeHtml(tx.kodeSlot) : escapeHtml(m.nomorKartu);
            const teks = terkunci ? 'Sedang parkir' : status(m);
            const warna = terkunci ? 'NONAKTIF' : teks === 'Aktif' ? 'TERSEDIA' : teks === 'Diblokir' ? 'DIBLOKIR' : 'INSIDEN';
            baris.push(`<button type="button" class="gate-hasil" data-index="${i}" ${terkunci ? 'disabled' : ''}>
                <span><b>${escapeHtml(m.namaMember)}</b><small>${detail}</small></span>
                <span><span class="badge badge-${warna}">${teks}</span><small>${ket}</small></span>
            </button>`);
        });
        jumlah.textContent = baris.length ? baris.length + ' kendaraan' : q ?
            'Tidak ada yang cocok. Coba nama, unit, atau plat lain.' :
            keluar ? 'Belum ada kendaraan member yang sedang parkir.' : 'Belum ada member dengan plat terdaftar.';
        daftar.innerHTML = baris.join('');
        daftar.scrollTop = 0;
    }

    async function buka(untukKeluar) {
        const id = ++sesi;
        keluar = untukKeluar;
        el('judulPilihGate').textContent = 'Pilih member · Gate ' + (keluar ? 'OUT' : 'IN');
        el('infoPilihGate').textContent = keluar
            ? 'Pilih kendaraan yang sedang parkir untuk menghitung tagihan.'
            : 'Pilih kendaraan untuk mengisi plat dan memeriksa kartu. Tiket belum diterbitkan.';
        cari.value = '';
        pilihan = [];
        daftar.replaceChildren();
        jumlah.textContent = 'Memuat kendaraan…';
        dialog.showModal();
        cari.focus();
        try {
            // Daftar aktif independen dari filter tabel transaksi di bawah form.
            const [berhasil, res] = await Promise.all([muat(), apiFetch('/api/gate/transactions?status=AKTIF')]);
            if (!dialog.open || id !== sesi) return;
            if (!berhasil || !res.sukses) throw new Error();
            const parkir = new Map(res.data.map(tx => [rapikan(tx.platNomor), tx]));
            pilihan = kartu.filter(m => rapikan(m.platNomor)).map(m => {
                const tx = parkir.get(rapikan(m.platNomor));
                return {m, tx, terkunci: !keluar && !!tx};
            }).filter(({m,tx}) => !keluar || tx?.jenisKendaraan === m.jenisKendaraan);
            pilihan.sort((a,b) => Number(a.terkunci) - Number(b.terkunci) ||
                Number(status(b.m) === 'Aktif') - Number(status(a.m) === 'Aktif') ||
                a.m.namaMember.localeCompare(b.m.namaMember, 'id'));
            tampilkan();
        } catch {
            if (id !== sesi) return;
            jumlah.textContent = 'Daftar gagal dimuat. Buka kembali atau masukkan plat secara manual.';
        }
    }

    cari.oninput = tampilkan;
    el('tutupPilihGate').onclick = () => dialog.close();
    daftar.onclick = e => {
        const btn = e.target.closest('button[data-index]');
        if (!btn || btn.disabled) return;
        const {m, tx} = pilihan[btn.dataset.index];
        dialog.close();
        if (keluar) return bukaGateOutCepat(tx.kodeTiket);
        resetFormGateIn();
        isiPlatGate(m.platNomor, m.jenisKendaraan);
    };

    for (const out of [false, true]) {
        const grup = el(out ? 'pilihanKeluar' : 'pilihanMasuk');
        grup.innerHTML = `
            <button type="button" class="gate-tamu">
                <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="7" r="4"/><path d="M4 21v-2a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v2"/></svg>
                <span>Tamu<small>${out ? 'Tiket atau plat' : 'Input plat'}</small></span>
            </button>
            <button type="button" class="gate-member" aria-haspopup="dialog" aria-controls="pilihMemberGate">
                <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="2" y="4" width="20" height="16" rx="3"/><circle cx="8" cy="10" r="2"/><path d="M5 16q3-5 6 0M14 10h5m-5 4h4"/></svg>
                <span>Member<small>Cari nama atau unit</small></span>
            </button>`;
        grup.querySelector('.gate-member').onclick = () => buka(out);
        grup.querySelector('.gate-tamu').onclick = () => {
            if (out) kasir.buka('');
            else {
                resetFormGateIn();
                el('gateInPlat').focus();
            }
        };
    }
    function kartuAkun(id) {
        const hasil = kartu.filter(m => m.idPengguna === id);
        return hasil.length === 1 ? hasil[0] : null;
    }
    return {muat, cocok, identitas, status, kartuAkun};
})();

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

function isiPlatGate(plat, jenis) {
    document.getElementById('gateInPlat').value = plat;
    document.getElementById('gateInJenis').value = jenis;
    perbaruiOpsiSlotGateIn();
    simulasiScanGateIn();
}

let urutanScanGate = 0;
async function simulasiScanGateIn() {
    const urutan = ++urutanScanGate;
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

    box.className = 'alert alert-info';
    box.textContent = 'Memeriksa kendaraan dan kartu…';
    const res = await apiFetch('/api/gate/lookup?plat=' + encodeURIComponent(plat))
        .catch(() => ({sukses:false, pesan:'Gagal memeriksa plat. Silakan coba lagi.'}));
    if (urutan !== urutanScanGate || plat !== document.getElementById('gateInPlat').value.trim()) return;
    if (!res.sukses) {
        box.className = 'alert alert-error';
        box.textContent = res.pesan;
        return;
    }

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
        const pemilik = memberGate.cocok(d.platNomor, kp.jenisKendaraan)?.namaMember === kp.namaPemilik
            ? '' : escapeHtml(kp.namaPemilik) + ' (' + escapeHtml(kp.unitApartemen) + ') · ';
        msgs.push(`${pemilik}${escapeHtml(kp.merkModel)} ${escapeHtml(kp.warna)} [${escapeHtml(kp.jenisKendaraan)}]`);
    }

    const jenis = document.getElementById('gateInJenis');
    const jenisTerdaftar = d.terdaftarPenghuni && d.kendaraanPenghuni?.jenisKendaraan;
    if (d.jenisKartuAktif || jenisTerdaftar) {
        jenis.value = d.jenisKartuAktif || jenisTerdaftar;
        perbaruiOpsiSlotGateIn();
    }
    msgs.unshift(memberGate.identitas(d.platNomor, jenis.value, d.statusKartuMember === 'AKTIF' && !!d.jenisKartuAktif, d.terdaftarPenghuni));
    if (d.statusKartuMember === 'AKTIF' && d.jenisKartuAktif) {
        if (alertClass === 'alert-info') alertClass = 'alert-success';
        msgs.push(`<strong>Kartu Member AKTIF (${escapeHtml(d.nomorKartuMember)}):</strong> Parkir <strong>GRATIS</strong> selama masa berlaku aktif s.d. <strong>${escapeHtml(d.berlakuHinggaMember)}</strong> (${escapeHtml(d.jenisKartuAktif)}).`);
    } else if (d.statusKartuMember === 'DIBLOKIR' || d.statusKartuMember === 'KEDALUWARSA') {
        alertClass = 'alert-error';
        const telat = Number(d.terlambatHari || 0);
        msgs.push(`<strong>KARTU MEMBER DIBLOKIR (${escapeHtml(d.nomorKartuMember)}):</strong> Telat memperpanjang${telat > 0 ? ` <strong>${telat} hari</strong>` : ''} (habis <strong>${escapeHtml(d.berlakuHinggaMember)}</strong>). Kartu tidak dapat digunakan dan kendaraan <strong>DIHITUNG SEBAGAI TAMU (tarif normal)</strong> sampai diperpanjang.`);
    } else if (d.statusKartuMember === 'NONAKTIF') {
        if (alertClass !== 'alert-error') alertClass = 'alert-warning';
        msgs.push(`<strong>KARTU MEMBER NONAKTIF (${escapeHtml(d.nomorKartuMember)}):</strong> Kartu sedang diblokir/nonaktif. Kendaraan <strong>DIHITUNG SEBAGAI TAMU (tarif normal)</strong>.`);
    } else if (memberGate.cocok(d.platNomor, jenis.value)) {
        if (alertClass !== 'alert-error') alertClass = 'alert-warning';
        msgs.push('Kartu aktif belum terverifikasi. Periksa data di Member &amp; Kartu.');
    }
    if (d.catatanAktif && d.catatanAktif.length > 0) {
        d.catatanAktif.forEach(c => {
            if (c.kategori === 'BLACKLIST') {
                alertClass = 'alert-error';
                if (currentUser.role === 'ADMIN') overrideWrap.classList.remove('hidden');
                else msgs.push('Masuk diblokir. Hubungi Admin untuk izin khusus.');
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

    if (payload.overrideBlacklist === 'true' && (currentUser.role !== 'ADMIN' || payload.catatan.trim().length < 5)) {
        return tampilkanPesan('Izin Admin memerlukan alasan minimal 5 karakter di Catatan Tambahan.', 'error');
    }
    const res = await apiFetch('/api/gate/in', {
        method: 'POST',
        body: JSON.stringify(payload)
    });

    if (!res.sukses) {
        if (res.pesan && res.pesan.includes('BLACKLIST')) {
            if (currentUser.role !== 'ADMIN') return tampilkanPesan('Kendaraan diblokir. Hubungi Admin untuk izin masuk.', 'error');
            document.getElementById('gateInOverrideWrap').classList.remove('hidden');
        }
        return tampilkanPesan(res.pesan, 'error');
    }

    tampilkanPesan(res.pesan, 'success');
    urutanScanGate++;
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
    urutanScanGate++;
    document.getElementById('formGateIn').reset();
    document.getElementById('gateInLookupBox').classList.add('hidden');
    document.getElementById('gateInOverrideWrap').classList.add('hidden');
    document.getElementById('eTicketResult').classList.add('hidden');
    perbaruiOpsiSlotGateIn();
}

function bangunHtmlETicket(tx, isModal = false) {
    const qrSvg = window.ResiParkQR ? window.ResiParkQR.createSvg(tx.qrPayload?.startsWith('RESIPARK|') ? tx.qrPayload : tx.kodeTiket, 148) : '';
    const member = tx.statusTransaksi === 'AKTIF' && memberGate.cocok(tx.platNomor, tx.jenisKendaraan);
    const statusLabel = member ? 'Kendaraan member (' + escapeHtml(member.namaMember) + ' · ' + escapeHtml(member.unitApartemen) + ')' : tx.terdaftarPenghuni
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
        const member = isAktif && memberGate.cocok(tx.platNomor, tx.jenisKendaraan);
        const statusKartu = member && memberGate.status(member);
        const perluDitinjau = isAktif && tx.durasiMenit > 1440 && statusKartu !== 'Aktif';
        const overstayBadge = perluDitinjau
            ? ' <span class="badge badge-MENGINAP_LAMA">&gt;24 jam</span>' : '';
        const pemilikSub = member
            ? `<div class="muted"><span class="badge ${statusKartu === 'Aktif' ? 'badge-TERSEDIA' : 'badge-INSIDEN'}">Member · ${statusKartu}</span> ${escapeHtml(member.namaMember)} · ${escapeHtml(member.unitApartemen)}</div>`
            : tx.terdaftarPenghuni
            ? `<div class="muted">${escapeHtml(tx.namaPemilik)} (${escapeHtml(tx.unitApartemen)})</div>`
            : (tx.catatan?.startsWith('Member apartemen') ? '<div class="muted">Member apartemen</div>' : '<div class="muted"><span class="badge badge-IZIN_KHUSUS">Tamu</span></div>');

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
                        <button type="button" class="btn btn-sm btn-warning" onclick="tandaiInsidenCepat(this.dataset.plat, ${perluDitinjau})" data-plat="${escapeHtml(tx.platNomor)}">Tandai</button>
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
        await Promise.all([muatMemberDropdown(), memberGate.muat()]);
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
        const kartu = memberGate.kartuAkun(id);
        document.getElementById('kendaraanPemilik').value = kartu?.namaMember || found.namaLengkap;
        document.getElementById('kendaraanUnit').value = kartu?.unitApartemen || found.infoKhusus;
        if (!document.getElementById('kendaraanId').value && kartu && kartu.platNomor && kartu.platNomor !== '-') {
            document.getElementById('kendaraanPlat').value = kartu.platNomor;
            document.getElementById('kendaraanJenis').value = kartu.jenisKendaraan;
        }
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
    await Promise.all([muatKendaraan(), memberGate.muat()]);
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
        const khususAdmin = c.kategori === 'BLACKLIST' && currentUser.role !== 'ADMIN';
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
                        ${khususAdmin ? '<span class="muted">Khusus Admin</span>' : `<button type="button" class="btn btn-sm ${isAktif ? 'btn-success' : 'btn-warning'}"
                                onclick="ubahStatusCatatan(${c.idCatatan}, '${isAktif ? 'SELESAI' : 'AKTIF'}')">
                            ${isAktif ? 'Tandai Selesai' : 'Aktifkan'}
                        </button>
                        <button type="button" class="btn btn-sm btn-outline" onclick="editCatatan(${c.idCatatan})">Edit</button>`}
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
    if (payload.kategori === 'BLACKLIST' && currentUser.role !== 'ADMIN' && payload.statusCatatan !== 'AKTIF')
        return tampilkanPesan('Hanya Admin yang dapat menutup blacklist.', 'error');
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

function hapusHasilScan() {
    urutanScanGate++;
    document.getElementById('gateInOverride').checked=false;
    document.getElementById('gateInOverrideWrap').classList.add('hidden');
    document.getElementById('gateInLookupBox').classList.add('hidden');
}
document.getElementById('gateInPlat').oninput = hapusHasilScan;
document.getElementById('gateInJenis').addEventListener('change', hapusHasilScan);
