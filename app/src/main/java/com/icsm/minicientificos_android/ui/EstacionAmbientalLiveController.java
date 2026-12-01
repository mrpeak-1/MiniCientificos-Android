package com.icsm.minicientificos_android.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.Toast;

import com.google.gson.Gson;
import com.icsm.minicientificos_android.R;
import com.icsm.minicientificos_android.data.network.OpenMeteoApiService;
import com.icsm.minicientificos_android.data.network.OpenMeteoResponse;
import com.icsm.minicientificos_android.databinding.LayoutEstacionAmbientalLiveBinding;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class EstacionAmbientalLiveController {

    private static final String TAG = "EstacionAmbientalLive";
    private static final String BASE_URL_OPEN_METEO = "https://api.open-meteo.com/";
    private static final String PREF_CLIMA_CACHE = "open_meteo_clima_cache";
    private static final String KEY_ULTIMO_JSON = "ultimo_json_clima";

    private final Context context;
    private final LayoutEstacionAmbientalLiveBinding binding;
    private final OpenMeteoApiService apiService;
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    private String tallerRecomendadoId = "1";
    private final OnTallerRecomendadoClickListener listener;

    public interface OnTallerRecomendadoClickListener {
        void onTallerRecomendadoClick(String tallerId);
    }

    public EstacionAmbientalLiveController(Context context, LayoutEstacionAmbientalLiveBinding binding, OnTallerRecomendadoClickListener listener) {
        this.context = context;
        this.binding = binding;
        this.listener = listener;
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_CLIMA_CACHE, Context.MODE_PRIVATE);

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL_OPEN_METEO)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        this.apiService = retrofit.create(OpenMeteoApiService.class);
    }

    public void setup() {
        if (binding == null) return;

        binding.chipGroupCiudades.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_ciudad_lima) {
                consultarClimaEnVivo(-12.0464, -77.0428, "Lima");
            } else if (id == R.id.chip_ciudad_cusco) {
                consultarClimaEnVivo(-13.5319, -71.9675, "Cusco");
            } else if (id == R.id.chip_ciudad_iquitos) {
                consultarClimaEnVivo(-3.7491, -73.2538, "Amazonía");
            }
        });

        binding.btnRefrescarClima.setOnClickListener(v -> consultarClimaLimaDefecto());

        binding.btnRecomendacionTallerAction.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTallerRecomendadoClick(tallerRecomendadoId);
            }
        });

        cargarClimaDesdeCacheOFetch();
    }

    public void consultarClimaLimaDefecto() {
        consultarClimaEnVivo(-12.0464, -77.0428, "Lima");
    }

    private void cargarClimaDesdeCacheOFetch() {
        String cacheJson = prefs.getString(KEY_ULTIMO_JSON, null);
        if (cacheJson != null) {
            try {
                OpenMeteoResponse cached = gson.fromJson(cacheJson, OpenMeteoResponse.class);
                if (cached != null) {
                    actualizarUiClima(cached, "📦 Datos en caché local");
                }
            } catch (Throwable ignored) {
            }
        }
        consultarClimaLimaDefecto();
    }

    private void consultarClimaEnVivo(double lat, double lon, String ciudadNombre) {
        if (binding == null) return;
        binding.tvClimaCacheStatus.setText("📡 Consultando API REST (" + ciudadNombre + ")...");

        apiService.obtenerClimaCientificoEnVivo(lat, lon).enqueue(new Callback<OpenMeteoResponse>() {
            @Override
            public void onResponse(Call<OpenMeteoResponse> call, Response<OpenMeteoResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().current != null) {
                    OpenMeteoResponse data = response.body();
                    prefs.edit().putString(KEY_ULTIMO_JSON, gson.toJson(data)).apply();
                    actualizarUiClima(data, "📡 Transmisión HTTP GET en vivo (" + ciudadNombre + ")");
                } else {
                    binding.tvClimaCacheStatus.setText("📦 Error servidor. Usando datos locales.");
                }
            }

            @Override
            public void onFailure(Call<OpenMeteoResponse> call, Throwable t) {
                Log.e(TAG, "Error en API Open-Meteo: " + t.getMessage());
                binding.tvClimaCacheStatus.setText("📦 Modo Offline. Usando caché local.");
            }
        });
    }

    private void actualizarUiClima(OpenMeteoResponse response, String statusText) {
        if (binding == null || response == null || response.current == null) return;

        double temp = response.current.temperature_2m;
        double viento = response.current.wind_speed_10m;
        int humedad = response.current.relative_humidity_2m;
        int esDia = response.current.is_day;

        binding.tvClimaTemp.setText(String.format("%.1f °C", temp));
        binding.tvClimaViento.setText(String.format("%.1f km/h", viento));
        binding.tvClimaHumedad.setText(humedad + " %");
        binding.tvClimaCacheStatus.setText(statusText);

        // Lógica de recomendación de talleres en vivo
        if (temp >= 22.0) {
            this.tallerRecomendadoId = "12"; // Energías Renovables
            binding.tvRecomendacionClimaTaller.setText("☀️ ¡Alta radiación térmica detectada! Tesla recomienda explorar el taller de ENERGÍAS RENOVABLES o HIDROPONÍA.");
        } else if (viento >= 12.0) {
            this.tallerRecomendadoId = "5"; // Física Loca
            binding.tvRecomendacionClimaTaller.setText("💨 ¡Gran flujo de viento en el ambiente! Ideal para experimentos de propulsión y FÍSICA LOCA.");
        } else if (esDia == 0) {
            this.tallerRecomendadoId = "1"; // Astronomía
            binding.tvRecomendacionClimaTaller.setText("🌙 ¡Cielo nocturno activo! Titan recomienda preparar el telescopio en el taller de ASTRONOMÍA.");
        } else {
            this.tallerRecomendadoId = "10"; // Mini Huerto
            binding.tvRecomendacionClimaTaller.setText("🌱 ¡Humedad ideal para la biodiversidad! Recomendamos el laboratorio de COMPOSTAJE Y MINI HUERTO.");
        }
    }
}
