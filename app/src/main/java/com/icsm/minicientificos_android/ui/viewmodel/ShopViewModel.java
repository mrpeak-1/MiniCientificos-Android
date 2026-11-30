package com.icsm.minicientificos_android.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.icsm.minicientificos_android.data.local.entity.BusquedaRecienteEntity;
import com.icsm.minicientificos_android.data.local.entity.ProductoEntity;
import com.icsm.minicientificos_android.data.repository.ProductoRepository;

import java.util.List;

public class ShopViewModel extends AndroidViewModel {

    private final ProductoRepository repository;
    private final LiveData<List<ProductoEntity>> todosLosProductos;
    private final LiveData<List<ProductoEntity>> favoritos;
    private final LiveData<List<ProductoEntity>> vistosRecientemente;
    private final LiveData<List<BusquedaRecienteEntity>> busquedasRecientes;

    private final MutableLiveData<Boolean> isSyncing = new MutableLiveData<>(false);
    private final MutableLiveData<String> syncStatusMessage = new MutableLiveData<>();

    public ShopViewModel(@NonNull Application application) {
        super(application);
        repository = new ProductoRepository(application);
        todosLosProductos = repository.observarTodosLosProductos();
        favoritos = repository.observarFavoritos();
        vistosRecientemente = repository.observarVistosRecientemente();
        busquedasRecientes = repository.observarBusquedasRecientes();
    }

    public LiveData<List<ProductoEntity>> getTodosLosProductos() {
        return todosLosProductos;
    }

    public LiveData<List<ProductoEntity>> getFavoritos() {
        return favoritos;
    }

    public LiveData<List<ProductoEntity>> getVistosRecientemente() {
        return vistosRecientemente;
    }

    public LiveData<List<BusquedaRecienteEntity>> getBusquedasRecientes() {
        return busquedasRecientes;
    }

    public LiveData<Boolean> getIsSyncing() {
        return isSyncing;
    }

    public LiveData<String> getSyncStatusMessage() {
        return syncStatusMessage;
    }

    public void toggleFavorito(String productoId, boolean estadoActual) {
        repository.actualizarFavorito(productoId, !estadoActual);
    }

    public void marcarProductoComoVisto(String productoId) {
        repository.registrarVistaReciente(productoId);
    }

    public void guardarBusqueda(String termino) {
        repository.guardarBusqueda(termino);
    }

    public void eliminarBusqueda(String termino) {
        repository.eliminarBusqueda(termino);
    }

    public void limpiarHistorialBusquedas() {
        repository.limpiarHistorialBusquedas();
    }

    public void sincronizarConServidor() {
        sincronizarConServidor(null);
    }

    public void sincronizarConServidor(ProductoRepository.OnSyncCallback callback) {
        if (Boolean.TRUE.equals(isSyncing.getValue())) return;
        isSyncing.setValue(true);

        repository.sincronizarCatalogoConServidor((isRemoteSuccess, mensaje) -> {
            isSyncing.setValue(false);
            syncStatusMessage.setValue(mensaje);
            if (callback != null) {
                callback.onSyncFinished(isRemoteSuccess, mensaje);
            }
        });
    }
}
