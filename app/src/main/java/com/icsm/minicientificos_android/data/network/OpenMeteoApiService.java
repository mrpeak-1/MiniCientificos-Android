package com.icsm.minicientificos_android.data.network;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface OpenMeteoApiService {

    @GET("v1/forecast?current=temperature_2m,relative_humidity_2m,wind_speed_10m,is_day,weather_code&timezone=auto")
    Call<OpenMeteoResponse> obtenerClimaCientificoEnVivo(
            @Query("latitude") double lat,
            @Query("longitude") double lon
    );
}
