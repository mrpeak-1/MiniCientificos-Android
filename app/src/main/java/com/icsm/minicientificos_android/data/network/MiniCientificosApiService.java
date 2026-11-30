package com.icsm.minicientificos_android.data.network;

import com.icsm.minicientificos_android.data.local.entity.PedidoHistorialEntity;
import com.icsm.minicientificos_android.models.Producto;
import com.icsm.minicientificos_android.models.Taller;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface MiniCientificosApiService {

    @GET("backend/talleres/listar.php")
    Call<ApiResponse<List<Taller>>> obtenerTalleresRemotos(@Query("categoria") String categoria);

    @GET("backend/productos/listar.php")
    Call<ApiResponse<List<Producto>>> obtenerProductosRemotos(@Query("categoria") String categoria);

    @POST("backend/pedidos/registrar.php")
    Call<ApiResponse<Object>> registrarPedidoRemoto(@Body PedidoHistorialEntity pedido);

    @FormUrlEncoded
    @POST("backend/contacto/enviar.php")
    Call<ApiResponse<Object>> enviarContactoRemoto(
            @Field("nombre") String nombre,
            @Field("email") String email,
            @Field("celular") String celular,
            @Field("motivo") String motivo,
            @Field("mensaje") String mensaje
    );
}
