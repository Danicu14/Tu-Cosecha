package com.danielcarpio.tucosecha.db;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "pedido_producto",
        foreignKeys = @ForeignKey(entity = PedidoEntity.class,
                parentColumns = "id",
                childColumns = "pedidoId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("pedidoId")})
public class PedidoProductoEntity {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private String pedidoId;
    private String nombre;
    private String imagen;
    private String unidad;
    private double cantidad;

    public PedidoProductoEntity() {}

    public PedidoProductoEntity(String pedidoId, String nombre, String imagen, String unidad, double cantidad) {
        this.pedidoId = pedidoId;
        this.nombre = nombre;
        this.imagen = imagen;
        this.unidad = unidad;
        this.cantidad = cantidad;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getPedidoId() { return pedidoId; }
    public void setPedidoId(String pedidoId) { this.pedidoId = pedidoId; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
    public String getUnidad() { return unidad; }
    public void setUnidad(String unidad) { this.unidad = unidad; }
    public double getCantidad() { return cantidad; }
    public void setCantidad(double cantidad) { this.cantidad = cantidad; }
}
