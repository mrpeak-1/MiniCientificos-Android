package com.icsm.minicientificos_android.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "consultas_contacto")
public class ContactoPendienteEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String nombre;
    public String celular;
    public String correo;
    public String motivo;
    public String mensaje;
    public String fechaHora;
    public String estadoSync; // "PENDIENTE", "ENVIADO_CLOUD"

    public ContactoPendienteEntity() {
    }

    public ContactoPendienteEntity(String nombre, String celular, String correo,
                                   String motivo, String mensaje, String fechaHora, String estadoSync) {
        this.nombre = nombre;
        this.celular = celular;
        this.correo = correo;
        this.motivo = motivo;
        this.mensaje = mensaje;
        this.fechaHora = fechaHora;
        this.estadoSync = estadoSync;
    }
}
