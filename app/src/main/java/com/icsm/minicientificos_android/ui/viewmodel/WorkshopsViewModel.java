package com.icsm.minicientificos_android.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.icsm.minicientificos_android.data.local.entity.AgendaTallerEntity;
import com.icsm.minicientificos_android.data.local.entity.TallerEntity;
import com.icsm.minicientificos_android.data.repository.TallerRepository;
import com.icsm.minicientificos_android.models.Taller;

import java.util.ArrayList;
import java.util.List;

public class WorkshopsViewModel extends AndroidViewModel {

    private final TallerRepository repository;
    private final MediatorLiveData<List<Taller>> talleresFiltradosLiveData = new MediatorLiveData<>();

    private String queryActual = "";
    private String categoriaActual = "Todas";
    private String modalidadActual = "Todas";

    private List<TallerEntity> ultimasEntidades = new ArrayList<>();

    public WorkshopsViewModel(@NonNull Application application) {
        super(application);
        this.repository = TallerRepository.getInstance(application);

        LiveData<List<TallerEntity>> liveSource = repository.observarTalleresLive();
        talleresFiltradosLiveData.addSource(liveSource, entidades -> {
            if (entidades != null) {
                this.ultimasEntidades = entidades;
                aplicarFiltrosInterno();
            }
        });
    }

    public LiveData<List<Taller>> getTalleresFiltradosLive() {
        return talleresFiltradosLiveData;
    }

    public LiveData<List<AgendaTallerEntity>> getMiAgendaLive() {
        return repository.observarMiAgendaLive();
    }

    public LiveData<Integer> getTotalAgendaLive() {
        return repository.observarTotalEnAgendaLive();
    }

    public void setFiltros(String query, String categoria, String modalidad) {
        this.queryActual = query != null ? query.trim().toLowerCase() : "";
        this.categoriaActual = categoria != null ? categoria : "Todas";
        this.modalidadActual = modalidad != null ? modalidad : "Todas";
        aplicarFiltrosInterno();
    }

    private void aplicarFiltrosInterno() {
        List<Taller> resultado = new ArrayList<>();
        for (TallerEntity entity : ultimasEntidades) {
            Taller model = entity.toTallerModel();

            // Filtro Categoría
            if (!categoriaActual.equalsIgnoreCase("Todas")) {
                if (model.getCategoria() == null || !model.getCategoria().equalsIgnoreCase(categoriaActual)) {
                    continue;
                }
            }

            // Filtro Modalidad
            if (!modalidadActual.equalsIgnoreCase("Todas")) {
                if (model.getModalidad() == null || !model.getModalidad().toLowerCase().contains(modalidadActual.toLowerCase())) {
                    continue;
                }
            }

            // Filtro Búsqueda
            if (!queryActual.isEmpty()) {
                String fullText = (model.getTituloCorto() + " " + model.getDescripcionCorta() + " " + model.getCategoria()).toLowerCase();
                if (!fullText.contains(queryActual)) {
                    continue;
                }
            }

            resultado.add(model);
        }
        talleresFiltradosLiveData.setValue(resultado);
    }

    public void toggleGuardarAgenda(Taller taller, String modalidad, TallerRepository.OnAgendaToggleListener listener) {
        repository.toggleMiAgenda(taller, modalidad, listener);
    }

    public void recargarDesdeApi(TallerRepository.OnSyncResultListener listener) {
        repository.sincronizarConApiRemota(listener);
    }
}
