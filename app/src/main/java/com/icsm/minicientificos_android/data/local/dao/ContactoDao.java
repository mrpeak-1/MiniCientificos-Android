package com.icsm.minicientificos_android.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.icsm.minicientificos_android.data.local.entity.ContactoPendienteEntity;

import java.util.List;

@Dao
public interface ContactoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertarConsulta(ContactoPendienteEntity consulta);

    @Query("SELECT * FROM consultas_contacto ORDER BY id DESC")
    LiveData<List<ContactoPendienteEntity>> observarConsultasEnviadas();

    @Query("SELECT * FROM consultas_contacto ORDER BY id DESC")
    List<ContactoPendienteEntity> obtenerConsultasSync();

    @Query("UPDATE consultas_contacto SET estadoSync = :nuevoEstado WHERE id = :id")
    void actualizarEstadoSync(int id, String nuevoEstado);

    @Query("SELECT * FROM consultas_contacto WHERE estadoSync = 'PENDIENTE'")
    List<ContactoPendienteEntity> obtenerConsultasPendientesSync();
}
