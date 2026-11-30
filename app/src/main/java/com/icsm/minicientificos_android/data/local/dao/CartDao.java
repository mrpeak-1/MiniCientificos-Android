package com.icsm.minicientificos_android.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.icsm.minicientificos_android.data.local.entity.CartItemEntity;

import java.util.List;

@Dao
public interface CartDao {

    @Query("SELECT * FROM carrito_items")
    List<CartItemEntity> obtenerTodosSync();

    @Query("SELECT * FROM carrito_items")
    LiveData<List<CartItemEntity>> observarCarritoLive();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertarOActualizar(CartItemEntity item);

    @Query("DELETE FROM carrito_items WHERE productoId = :prodId")
    void eliminarPorId(String prodId);

    @Query("DELETE FROM carrito_items")
    void vaciarTablaCarrito();
}
