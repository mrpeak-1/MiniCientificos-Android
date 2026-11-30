package com.icsm.minicientificos_android.data.local.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "pedidos_historial")
public class PedidoHistorialEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String codigoOrden;
    public String fechaHora;
    public String nombreCliente;
    public String celularCliente;
    public String direccionCompleta;
    public String resumenItemsJson;
    public String resumenTextoLegible;
    public int totalUnidades;
    public double subtotal;
    public String cuponAplicado;
    public double descuento;
    public double totalFinal;
    public String estadoSincronizacion;

    public PedidoHistorialEntity() {
    }

    @Ignore
    public PedidoHistorialEntity(String codigoOrden, String fechaHora, String nombreCliente,
                                 String celularCliente, String direccionCompleta,
                                 String resumenItemsJson, String resumenTextoLegible,
                                 int totalUnidades, double subtotal, String cuponAplicado,
                                 double descuento, double totalFinal, String estadoSincronizacion) {
        this.codigoOrden = codigoOrden;
        this.fechaHora = fechaHora;
        this.nombreCliente = nombreCliente;
        this.celularCliente = celularCliente;
        this.direccionCompleta = direccionCompleta;
        this.resumenItemsJson = resumenItemsJson;
        this.resumenTextoLegible = resumenTextoLegible;
        this.totalUnidades = totalUnidades;
        this.subtotal = subtotal;
        this.cuponAplicado = cuponAplicado;
        this.descuento = descuento;
        this.totalFinal = totalFinal;
        this.estadoSincronizacion = estadoSincronizacion;
    }
}
