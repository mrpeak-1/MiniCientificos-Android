package com.icsm.minicientificos_android.data.network;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    public static final String BASE_URL_PRODUCCION = "https://minicientificos-proces.vercel.app/";
    public static final String BASE_URL_LOCAL_EMULADOR = "http://10.0.2.2/minicientificos_proces/";

    private static String currentBaseUrl = BASE_URL_PRODUCCION;
    private static volatile Retrofit retrofitInstance;
    private static volatile MiniCientificosApiService apiServiceInstance;

    private RetrofitClient() {
    }

    public static synchronized void setBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.trim().isEmpty()) return;
        String normalized = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        if (!normalized.equals(currentBaseUrl)) {
            currentBaseUrl = normalized;
            retrofitInstance = null;
            apiServiceInstance = null;
        }
    }

    public static synchronized String getBaseUrl() {
        return currentBaseUrl;
    }

    public static Retrofit getRetrofit() {
        if (retrofitInstance == null) {
            synchronized (RetrofitClient.class) {
                if (retrofitInstance == null) {
                    HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
                    logging.setLevel(HttpLoggingInterceptor.Level.BODY);

                    OkHttpClient okHttpClient = new OkHttpClient.Builder()
                            .connectTimeout(12, TimeUnit.SECONDS)
                            .readTimeout(12, TimeUnit.SECONDS)
                            .writeTimeout(12, TimeUnit.SECONDS)
                            .addInterceptor(logging)
                            .build();

                    Gson gson = new GsonBuilder()
                            .setLenient()
                            .create();

                    retrofitInstance = new Retrofit.Builder()
                            .baseUrl(currentBaseUrl)
                            .client(okHttpClient)
                            .addConverterFactory(GsonConverterFactory.create(gson))
                            .build();
                }
            }
        }
        return retrofitInstance;
    }

    public static MiniCientificosApiService getApiService() {
        if (apiServiceInstance == null) {
            synchronized (RetrofitClient.class) {
                if (apiServiceInstance == null) {
                    apiServiceInstance = getRetrofit().create(MiniCientificosApiService.class);
                }
            }
        }
        return apiServiceInstance;
    }
}
