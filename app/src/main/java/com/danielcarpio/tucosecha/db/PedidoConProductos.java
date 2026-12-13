package com.danielcarpio.tucosecha.db;

import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.List;

public class PedidoConProductos {
    @Embedded
    public PedidoEntity pedido;

    @Relation(
            parentColumn = "id",
            entityColumn = "pedidoId"
    )
    public List<PedidoProductoEntity> productos;
}
