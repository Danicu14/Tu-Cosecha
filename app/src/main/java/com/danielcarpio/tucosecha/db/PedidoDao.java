package com.danielcarpio.tucosecha.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public abstract class PedidoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract long insertPedido(PedidoEntity pedido);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract void insertProductos(List<PedidoProductoEntity> productos);

    @Query("DELETE FROM pedido_producto WHERE pedidoId = :pedidoId")
    public abstract void eliminarProductosDePedido(String pedidoId);

    @Transaction
    public void upsert(PedidoEntity pedido, List<PedidoProductoEntity> productos) {
        insertPedido(pedido);
        eliminarProductosDePedido(pedido.getId());
        if (productos != null && !productos.isEmpty()) {
            for (PedidoProductoEntity p : productos) {
                p.setPedidoId(pedido.getId());
            }
            insertProductos(productos);
        }
    }

    @Transaction
    @Query("SELECT * FROM pedido WHERE uid = :uid ORDER BY fechaPedido DESC")
    public abstract LiveData<List<PedidoConProductos>> obtenerPedidosPorUid(String uid);

    @Transaction
    @Query("SELECT * FROM pedido WHERE id = :id")
    public abstract PedidoConProductos obtenerPorId(String id);

    @Query("DELETE FROM pedido WHERE id = :id")
    public abstract void eliminar(String id);

    @Query("SELECT COUNT(*) FROM pedido WHERE uid = :uid")
    public abstract int contar(String uid);

    @Query("DELETE FROM pedido WHERE uid = :uid")
    public abstract void eliminarPorUid(String uid);

    @Query("SELECT id FROM pedido WHERE uid = :uid")
    public abstract List<String> obtenerIdsPorUid(String uid);
}
