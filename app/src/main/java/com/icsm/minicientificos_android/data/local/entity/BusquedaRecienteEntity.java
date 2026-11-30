package com.icsm.minicientificos_android.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "busquedas_tienda")
public class BusquedaRecienteEntity {

    @PrimaryKey
    @NonNull
    public String terminoBusqueda = "";

    public long timestamp;

    public BusquedaRecienteEntity() {
    }

    @Ignore
    public BusquedaRecienteEntity(@NonNull String terminoBusqueda, long timestamp) {
        this.terminoBusqueda = terminoBusqueda;
        this.timestamp = timestamp;
    }
}
