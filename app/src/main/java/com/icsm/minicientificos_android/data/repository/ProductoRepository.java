package com.icsm.minicientificos_android.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.icsm.minicientificos_android.data.local.AppDatabase;
import com.icsm.minicientificos_android.data.local.dao.ProductoDao;
import com.icsm.minicientificos_android.data.local.entity.BusquedaRecienteEntity;
import com.icsm.minicientificos_android.data.local.entity.ProductoEntity;
import com.icsm.minicientificos_android.data.network.ApiResponse;
import com.icsm.minicientificos_android.data.network.RetrofitClient;
import com.icsm.minicientificos_android.models.Producto;
import com.icsm.minicientificos_android.models.ProductoCatalogData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProductoRepository {

    public interface OnSyncCallback {
        void onSyncFinished(boolean isRemoteSuccess, String mensaje);
    }

    private final Context appContext;
    private final ProductoDao productoDao;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ProductoRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.productoDao = AppDatabase.getInstance(this.appContext).productoDao();
        asegurarSemillaLocalSiVacio();
    }

    private void asegurarSemillaLocalSiVacio() {
        AppDatabase.databaseWriteExecutor.execute(this::insertarSemillaLocalSync);
    }

    private int insertarSemillaLocalSync() {
        int existentes = productoDao.contarProductos();
        if (existentes == 0) {
            List<Producto> catalogoOficial = ProductoCatalogData.getCatalog();
            List<ProductoEntity> entidades = new ArrayList<>();
            for (Producto p : catalogoOficial) {
                entidades.add(ProductoEntity.fromProductoModel(appContext, p));
            }
            productoDao.insertarTodos(entidades);
            return entidades.size();
        }
        return existentes;
    }

    public LiveData<List<ProductoEntity>> observarTodosLosProductos() {
        return productoDao.observarTodosLosProductos();
    }

    public LiveData<List<ProductoEntity>> observarFavoritos() {
        return productoDao.observarFavoritos();
    }

    public LiveData<List<ProductoEntity>> observarVistosRecientemente() {
        return productoDao.observarVistosRecientemente();
    }

    public LiveData<List<BusquedaRecienteEntity>> observarBusquedasRecientes() {
        return productoDao.observarBusquedasRecientes();
    }

    public void actualizarFavorito(String productoId, boolean esFavorito) {
        if (productoId == null || productoId.trim().isEmpty()) return;
        AppDatabase.databaseWriteExecutor.execute(() ->
                productoDao.actualizarFavorito(productoId, esFavorito)
        );
    }

    public void registrarVistaReciente(String productoId) {
        if (productoId == null || productoId.trim().isEmpty()) return;
        final long now = System.currentTimeMillis();
        AppDatabase.databaseWriteExecutor.execute(() ->
                productoDao.registrarVistaReciente(productoId, now)
        );
    }

    public void guardarBusqueda(String termino) {
        if (termino == null) return;
        final String limpio = termino.trim();
        if (limpio.isEmpty()) return;
        final BusquedaRecienteEntity entity = new BusquedaRecienteEntity(limpio, System.currentTimeMillis());
        AppDatabase.databaseWriteExecutor.execute(() ->
                productoDao.guardarBusqueda(entity)
        );
    }

    public void eliminarBusqueda(String termino) {
        if (termino == null || termino.trim().isEmpty()) return;
        AppDatabase.databaseWriteExecutor.execute(() ->
                productoDao.eliminarBusqueda(termino)
        );
    }

    public void limpiarHistorialBusquedas() {
        AppDatabase.databaseWriteExecutor.execute(productoDao::limpiarHistorialBusquedas);
    }

    public void sincronizarCatalogoConServidor(OnSyncCallback callback) {
        try {
            RetrofitClient.getApiService().obtenerProductosRemotos(null)
                    .enqueue(new Callback<ApiResponse<List<Producto>>>() {
                        @Override
                        public void onResponse(@NonNull Call<ApiResponse<List<Producto>>> call,
                                               @NonNull Response<ApiResponse<List<Producto>>> response) {
                            if (response.isSuccessful()
                                    && response.body() != null
                                    && response.body().data != null
                                    && !response.body().data.isEmpty()) {

                                final List<Producto> remotos = response.body().data;
                                AppDatabase.databaseWriteExecutor.execute(() -> {
                                    List<ProductoEntity> locales = productoDao.obtenerTodosSync();
                                    Map<String, ProductoEntity> mapaLocal = new HashMap<>();
                                    if (locales != null) {
                                        for (ProductoEntity local : locales) {
                                            mapaLocal.put(local.id, local);
                                        }
                                    }

                                    List<ProductoEntity> listaFusionada = new ArrayList<>();
                                    for (Producto remoto : remotos) {
                                        if (remoto == null || remoto.getId() == null || remoto.getId().trim().isEmpty()) {
                                            continue;
                                        }
                                        ProductoEntity entidad = ProductoEntity.fromProductoModel(appContext, remoto);
                                        ProductoEntity previo = mapaLocal.get(entidad.id);
                                        if (previo != null) {
                                            // Merge inteligente: conserva favoritos, vistas recientes e imagen local si remoto no trae drawable
                                            entidad.isFavorite = previo.isFavorite;
                                            entidad.lastViewedTimestamp = previo.lastViewedTimestamp;
                                            if (remoto.getDrawableResId() == 0 && previo.drawableName != null && !previo.drawableName.isEmpty()) {
                                                entidad.drawableName = previo.drawableName;
                                            }
                                            if (entidad.topTagText == null) {
                                                entidad.topTagText = previo.topTagText;
                                            }
                                            if (entidad.badgeChipText == null) {
                                                entidad.badgeChipText = previo.badgeChipText;
                                            }
                                        }
                                        listaFusionada.add(entidad);
                                    }

                                    if (!listaFusionada.isEmpty()) {
                                        productoDao.insertarTodos(listaFusionada);
                                        int totalActual = productoDao.contarProductos();
                                        notificarResultado(callback, true,
                                                "☁️ Catálogo sincronizado con el servidor (" + totalActual + " productos verificados)");
                                    } else {
                                        manejarFallbackLocal(callback);
                                    }
                                });
                            } else {
                                manejarFallbackLocal(callback);
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ApiResponse<List<Producto>>> call, @NonNull Throwable t) {
                            manejarFallbackLocal(callback);
                        }
                    });
        } catch (Exception e) {
            manejarFallbackLocal(callback);
        }
    }

    private void manejarFallbackLocal(OnSyncCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            int totalLocal = insertarSemillaLocalSync();
            notificarResultado(callback, false,
                    "📡 Usando catálogo local verificado en SQLite (" + totalLocal + " productos)");
        });
    }

    private void notificarResultado(OnSyncCallback callback, boolean isRemoteSuccess, String mensaje) {
        if (callback == null) return;
        mainHandler.post(() -> callback.onSyncFinished(isRemoteSuccess, mensaje));
    }
}
