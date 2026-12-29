// Tampilan pembayaran hanya menerima hasil hitung server.
// Konsep ResiPark: kartu member aktif bebas keluar-masuk GRATIS selama masa berlaku aktif.
// Kartu kedaluwarsa / tidak diperpanjang / nonaktif dikenakan tarif normal.
const kasir = (() => {
    const el = id => document.getElementById(id);
    const esc = value => String(value ?? '').replace(/[&<>"']/g, c =>
        ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'})[c]);
    const rp = n => 'Rp' + Number(n || 0).toLocaleString('id-ID');
    const waktu = s => String(s || '').replace('T',' ').slice(0,19);
    const baris = (nama,isi) => '<div class="kas-baris"><span>'+esc(nama)+'</span><b>'+esc(isi)+'</b></div>';
    const data = form => Object.fromEntries(new FormData(form));
    const publik = !!el('formPublik');
    let daftar=[], tagihan=null, urut=0, sibuk=false;

    async function api(path,body,method='POST'){
        const opsi={method,headers:{'Content-Type':'application/json'}};
        if(body) opsi.body=JSON.stringify(body);
        const res=publik ? await (await fetch(path,opsi)).json() : await apiFetch(path,opsi);
        if(!res.sukses)throw new Error(res.pesan);
        return res.data;
    }

    function labelStatusKartu(t){
        if(t.memberAktif) return 'Aktif — GRATIS'+(t.berlakuHinggaKartu?' s.d. '+t.berlakuHinggaKartu:'');
        if(t.statusKartuMember==='DIBLOKIR'||t.statusKartuMember==='KEDALUWARSA'){
            const telat=Number(t.terlambatHari||0);
            return 'DIBLOKIR — Telat perpanjang'+(telat>0?' '+telat+' hari':'')+' (Dihitung TAMU)';
        }
        if(t.statusKartuMember==='NONAKTIF') return 'Nonaktif / Diblokir (Dihitung TAMU)';
        return 'Tamu / Non-Member (Tarif normal)';
    }

    function labelMetode(m){
        const u=String(m||'-').toUpperCase();
        if(u==='GRATIS_MEMBER') return 'GRATIS MEMBER';
        if(u==='SALDO_MEMBER') return 'RIWAYAT LAMA (SALDO)';
        return u.replace('_',' ');
    }

    function rincian(t){
        const selesai=t.status_transaksi==='SELESAI';
        const menit=Number(t.durasi_menit);
        const hari=Math.floor(menit/1440);
        const durasi=(hari?hari+' hari ':'')+Math.floor(menit%1440/60)+' jam '+menit%60+' menit';
        const gratis=Number(t.total_biaya)===0 && (t.memberAktif || String(t.metode_bayar).toUpperCase()==='GRATIS_MEMBER');
        return '<article class="kas-slip"><div class="kas-cap"><strong>ResiPark</strong><span>'+
            (selesai?(gratis?'GRATIS MEMBER':'LUNAS'):(gratis?'GRATIS':'ESTIMASI'))+'</span></div><h3>'+esc(t.kode_tiket)+'</h3>'+
            baris('Kendaraan',t.plat_nomor+' · '+t.jenis_kendaraan)+baris('Slot',t.kode_slot)+
            baris('Masuk',waktu(t.waktu_masuk))+baris(selesai?'Keluar':'Dihitung',waktu(selesai?t.waktu_keluar:t.dihitung))+
            baris('Durasi',durasi)+
            (selesai?'':baris('Jam setelah pembulatan',Math.max(1,Math.ceil(menit/60))+' jam'))+
            (t.memberAktif!=null||t.statusKartuMember?baris('Kartu member',labelStatusKartu(t)):'')+'<hr>'+
            (t.dasar!=null?baris('Biaya parkir normal',rp(t.dasar))+
            baris('Bebas biaya member aktif',Number(t.potongan)>0?'− '+rp(t.potongan):'Rp0')+
            baris('Tiket hilang',rp(t.hilang))+baris('Inap'+(t.malam!=null?' ('+t.malam+' malam)':''),rp(t.inap)):'')+
            '<div class="kas-total">'+baris(selesai?'Total dibayar':'Total saat ini',gratis?'GRATIS (Rp0)':rp(t.total_biaya))+'</div>'+
            (selesai?baris('Metode',labelMetode(t.metode_bayar))+
              (t.diterima!=null && t.metode_bayar==='TUNAI'?baris('Diterima',rp(t.diterima))+baris('Kembali',rp(t.diterima-t.total_biaya)):'')+
              (t.referensi?baris('Referensi',t.referensi):'')+
              (t.petugas_keluar?baris('Petugas',t.petugas_keluar):'')+
              (t.referensi?.startsWith('SIM-')?'<p>Simulasi pembayaran. Tidak ada transfer uang.</p>':''):
              (t.memberAktif
                ? '<p style="color:#166534;"><strong>Kartu member AKTIF.</strong> Bebas keluar-masuk GRATIS selama masa berlaku kartu aktif.'+(Number(t.hilang)>0?' Denda tiket hilang tetap berlaku.':'')+'</p>'
                : (t.statusKartuMember==='DIBLOKIR'||t.statusKartuMember==='KEDALUWARSA'||t.statusKartuMember==='NONAKTIF'
                    ? '<p style="color:#991b1b;"><strong>Kartu member '+esc(t.statusKartuMember)+'.</strong> Kartu tidak dapat digunakan karena telat perpanjang/nonaktif. Kendaraan <strong>dihitung sebagai TAMU</strong> dengan tarif normal.</p>'
                    : (menit>1440?'<p>Parkir sudah melewati 24 jam. Durasi dihitung sejak kendaraan masuk. Batas biaya berlaku jika diaktifkan admin.</p>':'')))+
              '<p>Status akhir dikonfirmasi ketika petugas memvalidasi keluar kendaraan.</p>')+'</article>';
    }

    function cetak(t){
        const box=el('kasCetak');
        box.innerHTML=rincian(t);
        document.body.classList.add('cetak-kasir');
        try{window.print()}finally{document.body.classList.remove('cetak-kasir');box.replaceChildren()}
    }
    function tombolCetak(t){
        const btn=document.createElement('button');
        btn.className='btn kas-lebar';
        btn.textContent='Cetak struk / Simpan PDF';
        btn.onclick=()=>cetak(t);
        return btn;
    }

    function modeGratisAktif(t){
        return !!(t && t.memberAktif && Number(t.total_biaya)===0);
    }

    function hasil(t){
        tagihan=t;
        const selesai=t.status_transaksi==='SELESAI';
        // Identitas hanya untuk petugas, tidak ikut tercetak atau tampil di cek tiket publik.
        let identitas = '';
        if (!publik && !selesai) {
            const tx = cachedGateTransactions.find(item => item.kodeTiket === t.kode_tiket);
            identitas = memberGate.identitas(t.plat_nomor, t.jenis_kendaraan, t.memberAktif, tx?.terdaftarPenghuni);
        }
        el('kasHasil').innerHTML=identitas + rincian(t);
        if(selesai) el('kasHasil').append(tombolCetak(t));
        if(!publik){
            el('kasBayar').hidden=selesai;
            if(!selesai){
                el('kasBayar').reset();
                const gratis=modeGratisAktif(t);
                const wrapMetode=el('kasWrapMetode');
                const infoGratis=el('kasInfoGratis');
                if(wrapMetode) wrapMetode.hidden=gratis;
                if(infoGratis) infoGratis.hidden=!gratis;
                if(gratis){
                    el('kasBagTunai').hidden=true;
                    el('kasTunai').required=false;
                    el('kasTunai').disabled=true;
                    el('kasSim').hidden=true;
                    el('kasSimOK').required=false;
                    el('kasKirim').textContent='Validasi keluar (Gratis Member)';
                    el('kasKirim').disabled=false;
                    el('kasError').textContent='';
                } else {
                    el('kasKirim').textContent='Validasi pembayaran & keluarkan kendaraan';
                    el('kasTunai').value=t.total_biaya;
                    metodeGanti();
                }
            }
        }
    }

    function reset(){
        if(sibuk)return;
        urut++;tagihan=null;el('kasHasil').replaceChildren();el('kasPesan').textContent='';
        if(!publik) el('kasBayar').hidden=true;
    }
    async function cari(q){
        if(sibuk)return;
        reset();
        const id=urut;
        const body=data(el(publik?'formPublik':'formGateOutLookup'));
        if(q)body.q=q;
        if(!body.q.trim())return;
        if(!publik)body.hilang=el('kasHilang').checked;
        el('kasPesan').textContent='Memeriksa tiket…';
        try{
            const t=await api(publik?'/api/public/tiket':'/api/tagihan',body);
            if(id!==urut)return;
            el('kasPesan').textContent='';
            hasil(t);
        }catch(e){if(id===urut)el('kasPesan').textContent=e.message}
    }
    function metodeGanti(){
        if(!tagihan || modeGratisAktif(tagihan)) return;
        const m=el('kasMetode').value;
        el('kasValid').checked=false;
        el('kasSimOK').checked=false;
        el('kasBagTunai').hidden=m!=='TUNAI';
        el('kasTunai').required=m==='TUNAI';
        el('kasTunai').disabled=m!=='TUNAI';
        el('kasSim').hidden=!['QRIS','DEBIT'].includes(m);
        el('kasSimOK').required=!el('kasSim').hidden;
        el('kasQR').innerHTML=m==='QRIS'?ResiParkQR.createSvg('SIMULASI|RESIPARK|'+tagihan.kode_tiket+'|'+tagihan.total_biaya,144):'';
        el('kasSimTeks').textContent=m==='QRIS'?'Simulasi QRIS berhasil':'Simulasi persetujuan debit berhasil';
        el('kasError').textContent='';
        kembali();
    }
    function kembali(){
        if(!tagihan || modeGratisAktif(tagihan)) return;
        const sisa=Number(el('kasTunai').value)-tagihan.total_biaya;
        if(el('kasMetode').value==='TUNAI') el('kasKirim').disabled=sisa<0;
        else el('kasKirim').disabled=false;
        el('kasKembali').className=sisa<0?'text-danger':'text-success';
        el('kasKembali').textContent=(sisa>=0?'Kembalian ':'Kurang ')+rp(Math.abs(sisa));
    }
    async function bayar(e){
        e.preventDefault();
        if(sibuk||!tagihan||el('kasKirim').disabled)return;
        const form=e.currentTarget;
        const gratis=modeGratisAktif(tagihan);
        const body={
            ...data(form),
            metode: gratis ? 'GRATIS_MEMBER' : el('kasMetode').value,
            q:tagihan.kode_tiket,
            total:tagihan.total_biaya,
            hilang:el('kasHilang').checked,
            validasi:el('kasValid').checked,
            simulasi:gratis ? true : el('kasSimOK').checked
        };
        sibuk=true;
        el('kasKirim').disabled=true;
        el('formGateOutLookup').inert=true;
        el('pilihanKeluar').inert=true;
        el('kasError').textContent='';
        try{
            const t=await api('/api/gate/out',body);
            hasil(t);
            document.getElementById('eTicketResult')?.classList.add('hidden');
            el('kasPesan').textContent=gratis
                ? 'Akses keluar GRATIS member tervalidasi. Slot '+t.kode_slot+' tersedia kembali.'
                : 'Pembayaran berhasil. Slot '+t.kode_slot+' tersedia kembali.';
            el('kasHasil').scrollIntoView({block:'nearest'});
            Promise.all([muatDashboard(),muatAreaDanSlot(),muatTransaksiGate()]).then(perbaruiOpsiSlotGateIn)
                .catch(()=>tampilkanPesan('Transaksi tersimpan. Muat ulang untuk menyegarkan daftar.','error'));
        }catch(err){el('kasError').textContent=err.message}
        finally{sibuk=false;el('kasKirim').disabled=false;el('formGateOutLookup').inert=false;el('pilihanKeluar').inert=false}
    }

    const label={per_jam:'Per jam',harian:'Maks. 24 jam',bulanan:'Maks. 30 hari',tiket_hilang:'Tiket hilang',inap:'Per malam'};
    function edit(t){
        const f=el('formTarif');
        f.reset();
        f.dataset.ubah=!!t;
        el('judulTarif').textContent=t?'Ubah tarif '+t.jenis_kendaraan.toLowerCase():'Tambah tarif';
        f.elements.jenis_kendaraan.disabled=!!t;
        if(t)for(const [k,v] of Object.entries(t)){if(f.elements[k])f.elements[k].value=v;}
        else f.elements.jenis_kendaraan.value=['MOTOR','MOBIL'].find(j=>!daftar.some(x=>x.jenis_kendaraan===j))||'MOTOR';
        el('tarifEditor').hidden=!t&&daftar.length===2;
    }
    async function muatTarif(){
        try{
            daftar=await api('/api/tarif',null,'GET');
            el('tarifDaftar').innerHTML=daftar.map((t,i)=>'<div class="card"><h3>'+esc(t.jenis_kendaraan)+'</h3>'+
                Object.keys(label).map(k=>baris(label[k],t[k]===0?'Nonaktif':rp(t[k]))).join('')+
                baris('Member kartu aktif','GRATIS (100%)')+
                baris('Member kedaluwarsa/nonaktif','Tarif normal')+
                '<div class="kas-aksi"><button class="btn" data-ubah="'+i+'">Ubah</button><button class="btn btn-danger" data-hapus="'+i+'">Hapus</button></div></div>').join('');
            edit(null);
        }catch(e){el('tarifPesan').textContent=e.message}
    }
    if(!publik){
        const modal=el('tiketSaya'), isi=el('isiTiketSaya');
        let pemicu=null;
        function tutup(){
            modal.classList.add('hidden');
            isi.replaceChildren();
            pemicu?.focus();
            pemicu=null;
        }
        el('tutupTiketSaya').onclick=tutup;
        modal.onclick=e=>{if(e.target===modal)tutup()};
        modal.onkeydown=e=>{if(e.key==='Escape')tutup()};
        el('tabelSelfRiwayat').onclick=async e=>{
            const btn=e.target.closest('button[data-tiket]');
            if(!btn)return;
            pemicu=btn;
            modal.classList.remove('hidden');
            isi.textContent='Memeriksa tiket...';
            el('tutupTiketSaya').focus();
            try{
                const t=await api('/api/public/tiket',{q:btn.dataset.tiket,plat:btn.dataset.plat});
                if(pemicu!==btn)return;
                isi.innerHTML=rincian(t);
                if(t.status_transaksi==='SELESAI')isi.append(tombolCetak(t));
            }catch(err){if(pemicu===btn)isi.textContent=err.message}
        };
        el('tarifInputs').innerHTML=Object.keys(label).map(k=>'<label>'+label[k]+' (Rp)'+
            '<input type="number" required step="1" min="'+(k==='per_jam'?1:0)+'" max="100000000" name="'+k+'" value="0"></label>').join('');
        el('tarifDaftar').onclick=async e=>{
            const {ubah,hapus}=e.target.dataset;
            if(ubah!=null){edit(daftar[ubah]);el('tarifEditor').scrollIntoView({block:'nearest'})}
            if(hapus!=null&&confirm('Hapus tarif ini? Gate IN untuk jenis ini akan berhenti sampai tarif ditambahkan lagi.')){
                try{await api('/api/tarif',daftar[hapus],'DELETE');el('tarifPesan').textContent='Tarif dihapus.';await muatTarif()}
                catch(err){el('tarifPesan').textContent=err.message}
            }
        };
        el('formTarif').onsubmit=async e=>{
            e.preventDefault();
            const f=e.currentTarget;
            try{
                await api('/api/tarif',{...data(f),jenis_kendaraan:f.elements.jenis_kendaraan.value},f.dataset.ubah==='true'?'PUT':'POST');
                el('tarifPesan').textContent='Tarif dan aturan denda disimpan.';
                await muatTarif();
            }catch(err){el('tarifPesan').textContent=err.message}
        };
        el('tarifBatal').onclick=()=>edit(null);
        el('kasMetode').onchange=metodeGanti;
        el('kasTunai').oninput=kembali;
        el('kasBayar').onsubmit=bayar;
        el('kasHilang').onchange=()=>cari();
    }
    const f=el(publik?'formPublik':'formGateOutLookup');
    f.onsubmit=e=>{e.preventDefault();cari()};
    f.oninput=e=>{if(e.target.type!=='checkbox')reset()};
    return {muatTarif,buka(q){if(sibuk)return;el('gateOutQuery').value=q;el('kasHilang').checked=false;cari(q);el('gateOutQuery').focus()}};
})();
