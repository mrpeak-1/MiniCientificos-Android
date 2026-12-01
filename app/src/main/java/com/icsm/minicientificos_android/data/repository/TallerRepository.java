package com.icsm.minicientificos_android.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.icsm.minicientificos_android.data.local.AppDatabase;
import com.icsm.minicientificos_android.data.local.dao.TallerDao;
import com.icsm.minicientificos_android.data.local.entity.AgendaTallerEntity;
import com.icsm.minicientificos_android.data.local.entity.TallerEntity;
import com.icsm.minicientificos_android.data.network.ApiResponse;
import com.icsm.minicientificos_android.data.network.RetrofitClient;
import com.icsm.minicientificos_android.models.Taller;
import com.icsm.minicientificos_android.models.TalleresCatalogData;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Response;

public class TallerRepository {

    private static volatile TallerRepository instance;

    private final TallerDao tallerDao;
    private final Handler mainHandler;

    public interface OnSyncResultListener {
        void onResult(boolean exitoso, String mensaje);
    }

    public interface OnAgendaToggleListener {
        void onToggle(boolean ahoraGuardado);
    }

    private TallerRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context.getApplicationContext());
        this.tallerDao = db.tallerDao();
        this.mainHandler = new Handler(Looper.getMainLooper());
        inicializarCatalogoBaseSiEstaVacio();
    }

    public static synchronized TallerRepository getInstance(Context context) {
        if (instance == null) {
            instance = new TallerRepository(context);
        }
        return instance;
    }

    private void inicializarCatalogoBaseSiEstaVacio() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                int count = tallerDao.contarTalleresSync();
                if (count == 0) {
                    List<Taller> catalog = TalleresCatalogData.getTalleres();
                    List<TallerEntity> entities = new ArrayList<>();
                    for (Taller t : catalog) {
                        entities.add(TallerEntity.fromTallerModel(t, false));
                    }
                    tallerDao.insertarTalleres(entities);
                }
            } catch (Throwable ignored) {
            }
        });
    }

    public LiveData<List<TallerEntity>> observarTalleresLive() {
        return tallerDao.observarTalleresLive();
    }

    public LiveData<List<AgendaTallerEntity>> observarMiAgendaLive() {
        return tallerDao.observarMiAgendaLive();
    }

    public LiveData<Integer> observarTotalEnAgendaLive() {
        return tallerDao.observarTotalEnAgenda();
    }

    public void toggleMiAgenda(Taller taller, String modalidadElegida, OnAgendaToggleListener listener) {
        if (taller == null) return;
        AppDatabase.databaseWriteExecutor.execute(() -> {
            boolean estaGuardado;
            int count = tallerDao.contarEnMiAgenda(taller.getId());
            if (count > 0) {
                tallerDao.eliminarDeMiAgenda(taller.getId());
                tallerDao.actualizarEstadoAgendaTaller(taller.getId(), false);
                estaGuardado = false;
            } else {
                String mod = (modalidadElegida != null && !modalidadElegida.isEmpty()) ? modalidadElegida : taller.getModalidad();
                String materialesResumen = (taller.getMaterialesIncluidos() != null && taller.getMaterialesIncluidos().length > 0)
                        ? taller.getMaterialesIncluidos()[0] : "Materiales incluidos";

                AgendaTallerEntity agendaItem = new AgendaTallerEntity(
                        taller.getId(),
                        taller.getTituloCorto(),
                        mod,
                        taller.getHorario(),
                        materialesResumen,
                        "Guardado desde el catálogo de talleres"
                );
                tallerDao.guardarEnMiAgenda(agendaItem);
                tallerDao.actualizarEstadoAgendaTaller(taller.getId(), true);
                estaGuardado = true;
            }

            if (listener != null) {
                mainHandler.post(() -> listener.onToggle(estaGuardado));
            }
        });
    }

    public void eliminarDeMiAgenda(String tallerId) {
        if (tallerId == null) return;
        AppDatabase.databaseWriteExecutor.execute(() -> {
            tallerDao.eliminarDeMiAgenda(tallerId);
            tallerDao.actualizarEstadoAgendaTaller(tallerId, false);
        });
    }

    public void sincronizarConApiRemota(OnSyncResultListener listener) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                Response<ApiResponse<List<Taller>>> response = RetrofitClient.getApiService()
                        .obtenerTalleresRemotos(null).execute();

                if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                    List<Taller> remotos = response.body().data;
                    List<AgendaTallerEntity> agendaActual = tallerDao.obtenerMiAgendaSync();
                    List<String> idsEnAgenda = new ArrayList<>();
                    for (AgendaTallerEntity a : agendaActual) {
                        idsEnAgenda.add(a.tallerId);
                    }

                    List<TallerEntity> entidades = new ArrayList<>();
                    for (Taller t : remotos) {
                        boolean enAgenda = idsEnAgenda.contains(t.getId());
                        entidades.add(TallerEntity.fromTallerModel(t, enAgenda));
                    }
                    tallerDao.insertarTalleres(entidades);

                    if (listener != null) {
                        mainHandler.post(() -> listener.onResult(true, "🟢 Talleres sincronizados desde la nube (" + remotos.size() + " cargados)"));
                    }
                } else {
                    inicializarCatalogoBaseSiEstaVacio();
                    if (listener != null) {
                        mainHandler.post(() -> listener.onResult(false, "📦 Servidor no respondió. Usando catálogo local pre-poblado."));
                    }
                }
            } catch (Throwable e) {
                inicializarCatalogoBaseSiEstaVacio();
                if (listener != null) {
                    mainHandler.post(() -> listener.onResult(false, "📦 Modo Offline: Mostrando catálogo local preservado."));
                }
            }
        });
    }
}
