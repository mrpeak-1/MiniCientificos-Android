package com.icsm.minicientificos_android.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "carrito_items")
public class CartItemEntity {

    @PrimaryKey
    @NonNull
    public String productoId = "";

    public String nombre;
    public double precioUnitario;
    public int cantidad;
    public String categoria;
    public String drawableName;
    public String badgeChip;

    public CartItemEntity() {
    }

    @Ignore
    public CartItemEntity(@NonNull String productoId, String nombre, double precioUnitario,
                          int cantidad, String categoria, String drawableName, String badgeChip) {
        this.productoId = productoId;
        this.nombre = nombre;
        this.precioUnitario = precioUnitario;
        this.cantidad = cantidad;
        this.categoria = categoria;
        this.drawableName = drawableName;
        this.badgeChip = badgeChip;
    }
}
