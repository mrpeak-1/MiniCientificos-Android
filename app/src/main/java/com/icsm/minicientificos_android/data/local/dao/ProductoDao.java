package com.icsm.minicientificos_android.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.icsm.minicientificos_android.data.local.entity.BusquedaRecienteEntity;
import com.icsm.minicientificos_android.data.local.entity.ProductoEntity;

import java.util.List;

@Dao
public interface ProductoDao {

    @Query("SELECT * FROM productos_tienda")
    List<ProductoEntity> obtenerTodosSync();

    @Query("SELECT * FROM productos_tienda")
    LiveData<List<ProductoEntity>> observarTodosLosProductos();

    @Query("SELECT * FROM productos_tienda WHERE isFavorite = 1")
    LiveData<List<ProductoEntity>> observarFavoritos();

    @Query("SELECT * FROM productos_tienda WHERE lastViewedTimestamp > 0 ORDER BY lastViewedTimestamp DESC LIMIT 8")
    LiveData<List<ProductoEntity>> observarVistosRecientemente();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertarTodos(List<ProductoEntity> productos);

    @Query("UPDATE productos_tienda SET isFavorite = :esFavorito WHERE id = :productoId")
    void actualizarFavorito(String productoId, boolean esFavorito);

    @Query("UPDATE productos_tienda SET lastViewedTimestamp = :timestamp WHERE id = :productoId")
    void registrarVistaReciente(String productoId, long timestamp);

    @Query("SELECT COUNT(*) FROM productos_tienda")
    int contarProductos();

    // Consultas para historial de búsquedas en SQLite (busquedas_tienda)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardarBusqueda(BusquedaRecienteEntity busqueda);

    @Query("SELECT * FROM busquedas_tienda ORDER BY timestamp DESC LIMIT 6")
    LiveData<List<BusquedaRecienteEntity>> observarBusquedasRecientes();

    @Query("DELETE FROM busquedas_tienda WHERE terminoBusqueda = :termino")
    void eliminarBusqueda(String termino);

    @Query("DELETE FROM busquedas_tienda")
    void limpiarHistorialBusquedas();
}
