package sv.edu.ues.dam235.compucel.datos.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public abstract class MovimientoDao {

    /** Si el movimiento ya existe (llego de la nube) no se pisa: el historial no se edita. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    public abstract void insertar(MovimientoEntity movimiento);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract void guardar(MovimientoEntity movimiento);

    @Query("SELECT * FROM movimientos WHERE id = :id")
    public abstract MovimientoEntity buscar(String id);

    @Query("SELECT * FROM movimientos WHERE repuestoId = :repuestoId ORDER BY fecha DESC")
    public abstract LiveData<List<MovimientoEntity>> observarDeRepuesto(String repuestoId);

    @Query("SELECT * FROM movimientos WHERE repuestoId = :repuestoId ORDER BY fecha DESC")
    public abstract List<MovimientoEntity> deRepuesto(String repuestoId);

    @Query("SELECT * FROM movimientos WHERE estadoSync = 'PENDIENTE'")
    public abstract List<MovimientoEntity> pendientes();

    @Query("SELECT COUNT(*) FROM movimientos WHERE estadoSync = 'PENDIENTE'")
    public abstract LiveData<Integer> observarPendientes();

    /**
     * Suma o resta al stock solo si el repuesto sigue vivo y el resultado no queda negativo.
     * Devuelve cuantas filas cambio: 0 significa que no se pudo aplicar.
     */
    @Query("UPDATE repuestos SET stock = stock + :delta, estadoSync = 'PENDIENTE', actualizadoEn = :ahora"
            + " WHERE id = :repuestoId AND eliminado = 0 AND stock + :delta >= 0")
    protected abstract int ajustarStock(String repuestoId, int delta, long ahora);

    /** Cambia el stock y anota el movimiento en una sola transaccion: o pasan los dos o ninguno. */
    @Transaction
    public boolean aplicar(MovimientoEntity movimiento) {
        if (ajustarStock(movimiento.repuestoId, movimiento.delta(), movimiento.fecha) == 0) {
            return false;
        }
        guardar(movimiento);
        return true;
    }
}
