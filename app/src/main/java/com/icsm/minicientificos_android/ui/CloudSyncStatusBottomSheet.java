package com.icsm.minicientificos_android.ui;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.ScaleAnimation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.icsm.minicientificos_android.data.local.AppDatabase;
import com.icsm.minicientificos_android.data.local.entity.CartItemEntity;
import com.icsm.minicientificos_android.data.local.entity.PedidoHistorialEntity;
import com.icsm.minicientificos_android.data.network.ApiResponse;
import com.icsm.minicientificos_android.data.network.RetrofitClient;
import com.icsm.minicientificos_android.databinding.BottomSheetCloudSyncStatusBinding;
import com.icsm.minicientificos_android.models.Producto;
import com.icsm.minicientificos_android.utils.NetworkConnectivityObserver;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CloudSyncStatusBottomSheet extends BottomSheetDialogFragment {

    private BottomSheetCloudSyncStatusBinding binding;
    private NetworkConnectivityObserver connectivityObserver;

    public CloudSyncStatusBottomSheet() {
        // Required empty constructor
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetCloudSyncStatusBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        connectivityObserver = new NetworkConnectivityObserver(requireContext());
        binding.tvSyncEndpointUrl.setText("Endpoint REST: " + RetrofitClient.getBaseUrl());
        binding.tvSyncMotorDb.setText("AndroidX Room SQLite v2.6.1 - Activo");

        observarConectividad();
        cargarMetricasSqlite();

        binding.btnCerrarCloudSync.setOnClickListener(v -> dismiss());

        binding.btnSincronizarServidorAhora.setOnClickListener(v -> ejecutarTestYSincronizacionCloud());

        binding.btnVerHistorialDesdeCloud.setOnClickListener(v -> {
            dismiss();
            if (getParentFragmentManager() != null) {
                HistorialPedidosBottomSheet historialSheet = new HistorialPedidosBottomSheet();
                historialSheet.show(getParentFragmentManager(), "HistorialPedidosBottomSheet");
            }
        });
    }

    private void observarConectividad() {
        connectivityObserver.observeConnectivity().observe(getViewLifecycleOwner(), isConnected -> {
            if (binding == null) return;
            boolean online = Boolean.TRUE.equals(isConnected);
            binding.tvSyncEstadoRed.setText(connectivityObserver.getConnectionTypeLabel());
            if (online) {
                binding.tvSyncEstadoRed.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#DCFCE7")));
                binding.tvSyncEstadoRed.setTextColor(Color.parseColor("#15803D"));
            } else {
                binding.tvSyncEstadoRed.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FEF3C7")));
                binding.tvSyncEstadoRed.setTextColor(Color.parseColor("#B45309"));
            }
        });
    }

    private void cargarMetricasSqlite() {
        if (getContext() == null) return;
        final AppDatabase db = AppDatabase.getInstance(requireContext());

        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<CartItemEntity> itemsCarrito = db.cartDao().obtenerTodosSync();
            int itemsDistintos = itemsCarrito != null ? itemsCarrito.size() : 0;
            int totalUnidades = 0;
            if (itemsCarrito != null) {
                for (CartItemEntity entity : itemsCarrito) {
                    totalUnidades += entity.cantidad;
                }
            }
            int totalPedidos = db.pedidoDao().contarPedidos();

            final String carritoTexto = itemsDistintos + (itemsDistintos == 1 ? " ítem" : " ítems")
                    + " (" + totalUnidades + (totalUnidades == 1 ? " unidad)" : " unidades)");
            final String pedidosTexto = totalPedidos + (totalPedidos == 1 ? " orden guardada" : " órdenes guardadas");

            if (isAdded() && getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (binding == null) return;
                    binding.tvSyncCarritoSqlite.setText(carritoTexto);
                    binding.tvSyncTotalPedidos.setText(pedidosTexto);
                });
            }
        });
    }

    private void ejecutarTestYSincronizacionCloud() {
        if (binding == null || getContext() == null) return;

        ScaleAnimation pulse = new ScaleAnimation(
                1f, 0.96f, 1f, 0.96f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f
        );
        pulse.setDuration(120);
        binding.btnSincronizarServidorAhora.startAnimation(pulse);

        binding.progressCloudSync.setVisibility(View.VISIBLE);
        binding.btnSincronizarServidorAhora.setEnabled(false);
        binding.btnSincronizarServidorAhora.setText("⏳ Verificando servidor Cloud...");
        binding.tvSyncUltimaVerificacion.setText("Conectando con Retrofit 2 / OkHttp3...");

        final long startTime = System.currentTimeMillis();

        RetrofitClient.getApiService().obtenerProductosRemotos("Todos").enqueue(new Callback<ApiResponse<List<Producto>>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<List<Producto>>> call,
                                   @NonNull Response<ApiResponse<List<Producto>>> response) {
                long elapsedMs = System.currentTimeMillis() - startTime;
                String hora = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());

                // Intentar sincronizar pedidos locales pendientes en segundo plano
                sincronizarPedidosPendientesLocales();

                if (!isAdded() || binding == null) return;
                binding.progressCloudSync.setVisibility(View.GONE);
                binding.btnSincronizarServidorAhora.setEnabled(true);
                binding.btnSincronizarServidorAhora.setText("🔄 Sincronizar con Servidor Ahora");

                if (response.isSuccessful()) {
                    binding.tvSyncUltimaVerificacion.setText(String.format(
                            Locale.US,
                            "✅ Conectado (HTTP %d) · %d ms · %s",
                            response.code(), elapsedMs, hora
                    ));
                    binding.tvSyncUltimaVerificacion.setBackgroundTintList(
                            ColorStateList.valueOf(Color.parseColor("#DCFCE7")));
                } else {
                    binding.tvSyncUltimaVerificacion.setText(String.format(
                            Locale.US,
                            "☁️ Servidor alcanzó respuesta HTTP %d · %d ms · %s (Respaldo SQLite activo)",
                            response.code(), elapsedMs, hora
                    ));
                    binding.tvSyncUltimaVerificacion.setBackgroundTintList(
                            ColorStateList.valueOf(Color.parseColor("#EAF6FF")));
                }
                cargarMetricasSqlite();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<Producto>>> call, @NonNull Throwable t) {
                long elapsedMs = System.currentTimeMillis() - startTime;
                String hora = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());

                if (!isAdded() || binding == null) return;
                binding.progressCloudSync.setVisibility(View.GONE);
                binding.btnSincronizarServidorAhora.setEnabled(true);
                binding.btnSincronizarServidorAhora.setText("🔄 Sincronizar con Servidor Ahora");

                binding.tvSyncUltimaVerificacion.setText(String.format(
                        Locale.US,
                        "🟠 Modo Offline / Sin respuesta (%d ms · %s) · Datos seguros en Room SQLite",
                        elapsedMs, hora
                ));
                binding.tvSyncUltimaVerificacion.setBackgroundTintList(
                        ColorStateList.valueOf(Color.parseColor("#FEF3C7")));
                cargarMetricasSqlite();
            }
        });
    }

    private void sincronizarPedidosPendientesLocales() {
        if (getContext() == null) return;
        final AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<PedidoHistorialEntity> pedidos = db.pedidoDao().obtenerHistorialSync();
            if (pedidos == null) return;
            for (PedidoHistorialEntity p : pedidos) {
                if (!"SINCRONIZADO_CLOUD".equals(p.estadoSincronizacion)) {
                    RetrofitClient.getApiService().registrarPedidoRemoto(p).enqueue(new Callback<ApiResponse<Object>>() {
                        @Override
                        public void onResponse(@NonNull Call<ApiResponse<Object>> call,
                                               @NonNull Response<ApiResponse<Object>> response) {
                            if (response.isSuccessful()) {
                                AppDatabase.databaseWriteExecutor.execute(() ->
                                        db.pedidoDao().actualizarEstadoSincronizacion(p.id, "SINCRONIZADO_CLOUD")
                                );
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<ApiResponse<Object>> call, @NonNull Throwable t) {
                            // Permanece seguro como GUARDADO_LOCAL_SQLITE
                        }
                    });
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (connectivityObserver != null) {
            connectivityObserver.unregister();
        }
        binding = null;
    }
}
