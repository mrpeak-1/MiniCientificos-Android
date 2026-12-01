package com.icsm.minicientificos_android.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "mi_agenda_talleres")
public class AgendaTallerEntity {

    @PrimaryKey
    @NonNull
    public String tallerId;
    public String tituloTaller;
    public String modalidadElegida;
    public String horario;
    public String materialesResumen;
    public String notaPersonal;
    public long fechaGuardadoTimestamp;
    public boolean recordatorioCalendarioCreado;

    public AgendaTallerEntity() {
        this.tallerId = "";
        this.fechaGuardadoTimestamp = System.currentTimeMillis();
    }

    public AgendaTallerEntity(@NonNull String tallerId, String tituloTaller, String modalidadElegida,
                              String horario, String materialesResumen, String notaPersonal) {
        this.tallerId = tallerId;
        this.tituloTaller = tituloTaller;
        this.modalidadElegida = modalidadElegida;
        this.horario = horario;
        this.materialesResumen = materialesResumen;
        this.notaPersonal = notaPersonal;
        this.fechaGuardadoTimestamp = System.currentTimeMillis();
        this.recordatorioCalendarioCreado = false;
    }
}
