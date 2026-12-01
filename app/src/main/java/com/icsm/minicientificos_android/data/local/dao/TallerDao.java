package com.icsm.minicientificos_android.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.icsm.minicientificos_android.data.local.entity.AgendaTallerEntity;
import com.icsm.minicientificos_android.data.local.entity.TallerEntity;

import java.util.List;

@Dao
public interface TallerDao {

    // ==========================================
    // TALLERES CIENTÍFICOS
    // ==========================================

    @Query("SELECT * FROM talleres_cientificos")
    LiveData<List<TallerEntity>> observarTalleresLive();

    @Query("SELECT * FROM talleres_cientificos")
    List<TallerEntity> obtenerTalleresSync();

    @Query("SELECT * FROM talleres_cientificos WHERE id = :id LIMIT 1")
    TallerEntity obtenerTallerPorIdSync(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertarTalleres(List<TallerEntity> talleres);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertarTaller(TallerEntity taller);

    @Query("UPDATE talleres_cientificos SET estaEnMiAgenda = :estaEnAgenda WHERE id = :tallerId")
    void actualizarEstadoAgendaTaller(String tallerId, boolean estaEnAgenda);

    @Query("SELECT COUNT(*) FROM talleres_cientificos")
    int contarTalleresSync();

    // ==========================================
    // MI AGENDA CIENTÍFICA
    // ==========================================

    @Query("SELECT * FROM mi_agenda_talleres ORDER BY fechaGuardadoTimestamp DESC")
    LiveData<List<AgendaTallerEntity>> observarMiAgendaLive();

    @Query("SELECT * FROM mi_agenda_talleres ORDER BY fechaGuardadoTimestamp DESC")
    List<AgendaTallerEntity> obtenerMiAgendaSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardarEnMiAgenda(AgendaTallerEntity item);

    @Query("DELETE FROM mi_agenda_talleres WHERE tallerId = :tallerId")
    void eliminarDeMiAgenda(String tallerId);

    @Query("SELECT COUNT(*) FROM mi_agenda_talleres WHERE tallerId = :tallerId")
    int contarEnMiAgenda(String tallerId);

    @Query("SELECT COUNT(*) FROM mi_agenda_talleres")
    LiveData<Integer> observarTotalEnAgenda();

    @Query("UPDATE mi_agenda_talleres SET recordatorioCalendarioCreado = :creado WHERE tallerId = :tallerId")
    void actualizarEstadoCalendarioAgenda(String tallerId, boolean creado);
}
