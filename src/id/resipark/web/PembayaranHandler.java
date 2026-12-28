package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.exception.*;
import id.resipark.service.*;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public final class PembayaranHandler extends BaseHandler {
    private final PembayaranService service;
    public PembayaranHandler(AuthService auth,PembayaranService service){super(auth);this.service=service;}
    private String json(Object x){
        if(x==null)return "null";
        if(x instanceof Boolean || x instanceof Number)return x.toString();
        if(x instanceof List<?> data)return data.stream().map(this::json).collect(Collectors.joining(",","[","]"));
        if(x instanceof Map<?,?> data)return data.entrySet().stream().map(e->JsonUtil.quote(e.getKey().toString())+":"+json(e.getValue())).collect(Collectors.joining(",","{","}"));
        return JsonUtil.quote(x.toString());
    }
    @Override protected void prosesRequest(HttpExchange ex) throws IOException,AuthException,ValidationException {
        String path=ex.getRequestURI().getPath(),method=ex.getRequestMethod();
        try{
            if(path.equals("/api/public/tiket")&&method.equals("POST")){
                var body=bacaBody(ex);
                body.remove("hilang");
                kirimSukses(ex,200,json(service.lihat(body,true)),"Status tiket");
                return;
            }
            if(path.equals("/api/tarif")){
                wajibRoleAdmin(ex);
                if(method.equals("GET"))kirimSukses(ex,200,json(service.tarif()),"Tarif parkir");
                else if(Set.of("POST","PUT","DELETE").contains(method)){
                    service.simpan(method,bacaBody(ex));
                    kirimSukses(ex,200,"null","Tarif diperbarui.");
                } else kirimError(ex,405,"Metode tidak tersedia.");
                return;
            }
            var petugas=wajibAdminAtauPetugas(ex);
            if(method.equals("POST")&&path.equals("/api/tagihan"))
                kirimSukses(ex,200,json(service.lihat(bacaBody(ex),false)),"Tagihan parkir");
            else if(method.equals("POST")&&path.equals("/api/gate/out"))
                kirimSukses(ex,200,json(service.bayar(bacaBody(ex),petugas.getNamaLengkap())),"Pembayaran berhasil. Slot telah dilepas.");
            else kirimError(ex,404,"Endpoint tidak ditemukan.");
        }catch(SQLException e){
            System.err.println("Operasional: "+e.getMessage());
            kirimError(ex,500,"Transaksi gagal disimpan. Periksa koneksi dan struktur database.");
        }
    }
}
