package com.icsm.minicientificos_android.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.icsm.minicientificos_android.data.local.AppDatabase;
import com.icsm.minicientificos_android.data.local.dao.ContactoDao;
import com.icsm.minicientificos_android.data.local.entity.ContactoPendienteEntity;
import com.icsm.minicientificos_android.data.network.ApiResponse;
import com.icsm.minicientificos_android.data.network.RetrofitClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ContactoCloudRepository {

    private static volatile ContactoCloudRepository instance;

    private final ContactoDao contactoDao;
    private final Handler mainHandler;

    public interface OnContactoSyncListener {
        void onResult(boolean exitoso, String mensaje);
    }

    private ContactoCloudRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context.getApplicationContext());
        this.contactoDao = db.contactoDao();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static synchronized ContactoCloudRepository getInstance(Context context) {
        if (instance == null) {
            instance = new ContactoCloudRepository(context);
        }
        return instance;
    }

    public LiveData<List<ContactoPendienteEntity>> observarConsultasLive() {
        return contactoDao.observarConsultasEnviadas();
    }

    public void guardarYEnviarContacto(ContactoPendienteEntity consulta, OnContactoSyncListener listener) {
        if (consulta == null) return;

        AppDatabase.databaseWriteExecutor.execute(() -> {
            consulta.estadoSync = "PENDIENTE";
            long idGenerado = contactoDao.insertarConsulta(consulta);
            final int consultaId = (int) idGenerado;

            // Petición Retrofit POST
            RetrofitClient.getApiService().enviarContactoRemoto(
                    consulta.nombre,
                    consulta.correo,
                    consulta.celular,
                    consulta.motivo,
                    consulta.mensaje
            ).enqueue(new Callback<ApiResponse<Object>>() {
                @Override
                public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().success) {
                        actualizarEstadoConsultaSync(consultaId, "ENVIADO_CLOUD");
                        if (listener != null) {
                            mainHandler.post(() -> listener.onResult(true, "🟢 Consulta enviada a la nube y respaldada en SQLite"));
                        }
                    } else {
                        actualizarEstadoConsultaSync(consultaId, "PENDIENTE_OFFLINE");
                        if (listener != null) {
                            mainHandler.post(() -> listener.onResult(false, "📦 Consulta respaldada localmente en SQLite (Pendiente de sincro)"));
                        }
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                    actualizarEstadoConsultaSync(consultaId, "PENDIENTE_OFFLINE");
                    if (listener != null) {
                        mainHandler.post(() -> listener.onResult(false, "📦 Modo Offline: Consulta guardada localmente en SQLite."));
                    }
                }
            });
        });
    }

    private void actualizarEstadoConsultaSync(int consultaId, String estado) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                contactoDao.actualizarEstadoSync(consultaId, estado);
            } catch (Throwable ignored) {
            }
        });
    }
}
