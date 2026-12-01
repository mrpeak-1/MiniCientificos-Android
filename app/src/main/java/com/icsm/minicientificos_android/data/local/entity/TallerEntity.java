package com.icsm.minicientificos_android.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.icsm.minicientificos_android.models.Taller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Entity(tableName = "talleres_cientificos")
public class TallerEntity {

    @PrimaryKey
    @NonNull
    public String id;
    public String tituloCorto;
    public String posterLinea1;
    public String posterLinea2;
    public String categoria;
    public String modalidad;
    public String descripcionCorta;
    public String objetivo;
    public List<String> temario;
    public List<String> materialesIncluidos;
    public String horario;
    public String edadRecomendada;
    public String duracion;
    public String vacantes;
    public double precio;
    public String drawableName;
    public String videoRawName;
    public boolean estaEnMiAgenda;

    public TallerEntity() {
        this.id = "";
        this.temario = new ArrayList<>();
        this.materialesIncluidos = new ArrayList<>();
    }

    public Taller toTallerModel() {
        String[] temarioArr = temario != null ? temario.toArray(new String[0]) : new String[0];
        String[] materialesArr = materialesIncluidos != null ? materialesIncluidos.toArray(new String[0]) : new String[0];

        return new Taller(
                id,
                tituloCorto,
                posterLinea1,
                posterLinea2,
                categoria,
                modalidad,
                descripcionCorta,
                objetivo,
                temarioArr,
                materialesArr,
                horario,
                edadRecomendada,
                duracion,
                vacantes,
                precio,
                drawableName,
                videoRawName
        );
    }

    public static TallerEntity fromTallerModel(Taller t, boolean estaEnAgenda) {
        if (t == null) return new TallerEntity();
        TallerEntity entity = new TallerEntity();
        entity.id = t.getId();
        entity.tituloCorto = t.getTituloCorto();
        entity.posterLinea1 = t.getPosterLinea1();
        entity.posterLinea2 = t.getPosterLinea2();
        entity.categoria = t.getCategoria();
        entity.modalidad = t.getModalidad();
        entity.descripcionCorta = t.getDescripcionCorta();
        entity.objetivo = t.getObjetivo();
        entity.temario = t.getTemario() != null ? Arrays.asList(t.getTemario()) : new ArrayList<>();
        entity.materialesIncluidos = t.getMaterialesIncluidos() != null ? Arrays.asList(t.getMaterialesIncluidos()) : new ArrayList<>();
        entity.horario = t.getHorario();
        entity.edadRecomendada = t.getEdadRecomendada();
        entity.duracion = t.getDuracion();
        entity.vacantes = t.getVacantes();
        entity.precio = t.getPrecio();
        entity.drawableName = t.getDrawableName();
        entity.videoRawName = t.getVideoRawName();
        entity.estaEnMiAgenda = estaEnAgenda;
        return entity;
    }
}
