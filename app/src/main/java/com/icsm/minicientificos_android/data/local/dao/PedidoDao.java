package com.icsm.minicientificos_android.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.icsm.minicientificos_android.data.local.entity.PedidoHistorialEntity;

import java.util.List;

@Dao
public interface PedidoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertarPedido(PedidoHistorialEntity pedido);

    @Query("SELECT * FROM pedidos_historial ORDER BY id DESC")
    LiveData<List<PedidoHistorialEntity>> observarHistorialPedidos();

    @Query("SELECT * FROM pedidos_historial ORDER BY id DESC")
    List<PedidoHistorialEntity> obtenerHistorialSync();

    @Query("SELECT COUNT(*) FROM pedidos_historial")
    int contarPedidos();

    @Query("UPDATE pedidos_historial SET estadoSincronizacion = :estado WHERE id = :pedidoId")
    void actualizarEstadoSincronizacion(int pedidoId, String estado);
}
