package com.danielcarpio.tucosecha.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "pedido", indices = {@Index("uid"), @Index("fechaPedido")})
public class PedidoEntity {
    @PrimaryKey
    @NonNull
    private String id;
    private String uid;
    private String idCosecha;
    private String semana;
    private String plan;
    private String metodoEntrega;
    private String direccionResumen; // solo "calle, localidad"
    private String lugarRecogida;
    private String fechaEntrega;
    private String horaEntrega;
    private String estado;
    private long fechaPedido;
    private long actualizadoEn;

    public PedidoEntity() {}

    public PedidoEntity(@NonNull String id, String uid, String idCosecha, String semana, String plan,
                        String metodoEntrega, String direccionResumen, String lugarRecogida,
                        String fechaEntrega, String horaEntrega, String estado, long fechaPedido, long actualizadoEn) {
        this.id = id;
        this.uid = uid;
        this.idCosecha = idCosecha;
        this.semana = semana;
        this.plan = plan;
        this.metodoEntrega = metodoEntrega;
        this.direccionResumen = direccionResumen;
        this.lugarRecogida = lugarRecogida;
        this.fechaEntrega = fechaEntrega;
        this.horaEntrega = horaEntrega;
        this.estado = estado;
        this.fechaPedido = fechaPedido;
        this.actualizadoEn = actualizadoEn;
    }

    @NonNull
    public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getIdCosecha() { return idCosecha; }
    public void setIdCosecha(String idCosecha) { this.idCosecha = idCosecha; }
    public String getSemana() { return semana; }
    public void setSemana(String semana) { this.semana = semana; }
    public String getPlan() { return plan; }
    public void setPlan(String plan) { this.plan = plan; }
    public String getMetodoEntrega() { return metodoEntrega; }
    public void setMetodoEntrega(String metodoEntrega) { this.metodoEntrega = metodoEntrega; }
    public String getDireccionResumen() { return direccionResumen; }
    public void setDireccionResumen(String direccionResumen) { this.direccionResumen = direccionResumen; }
    public String getLugarRecogida() { return lugarRecogida; }
    public void setLugarRecogida(String lugarRecogida) { this.lugarRecogida = lugarRecogida; }
    public String getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(String fechaEntrega) { this.fechaEntrega = fechaEntrega; }
    public String getHoraEntrega() { return horaEntrega; }
    public void setHoraEntrega(String horaEntrega) { this.horaEntrega = horaEntrega; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public long getFechaPedido() { return fechaPedido; }
    public void setFechaPedido(long fechaPedido) { this.fechaPedido = fechaPedido; }
    public long getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(long actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
