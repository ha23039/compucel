package sv.edu.ues.dam235.compucel.datos.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface TecnicoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardar(TecnicoEntity tecnico);

    @Query("SELECT * FROM tecnicos WHERE id = :id")
    TecnicoEntity buscar(String id);

    @Query("SELECT * FROM tecnicos WHERE id = :id")
    LiveData<TecnicoEntity> observar(String id);

    /** TEC-01: busqueda por nombre, DUI o telefono. Estado vacio muestra todos; los inactivos van al final. */
    @Query("SELECT * FROM tecnicos WHERE (:estado = '' OR estado = :estado)"
            + " AND (nombre LIKE '%' || :filtro || '%' OR dui LIKE '%' || :filtro || '%'"
            + " OR telefono LIKE '%' || :filtro || '%')"
            + " ORDER BY CASE estado WHEN 'INACTIVO' THEN 1 ELSE 0 END, nombre COLLATE NOCASE")
    LiveData<List<TecnicoEntity>> observarLista(String filtro, String estado);

    /** Cuantos tecnicos (activos o no) usan ese DUI, sin contar el propio. */
    @Query("SELECT COUNT(*) FROM tecnicos WHERE dui = :dui AND id <> :id")
    int contarDui(String dui, String id);

    @Query("SELECT * FROM tecnicos")
    List<TecnicoEntity> todos();

    @Query("SELECT * FROM tecnicos WHERE estadoSync = 'PENDIENTE'")
    List<TecnicoEntity> pendientes();

    @Query("SELECT COUNT(*) FROM tecnicos WHERE estadoSync = 'PENDIENTE'")
    LiveData<Integer> observarPendientes();

    @Query("SELECT COUNT(*) FROM tecnicos")
    LiveData<Integer> observarTotal();

    @Query("SELECT COUNT(*) FROM tecnicos WHERE estado = 'DISPONIBLE'")
    LiveData<Integer> observarDisponibles();
}
