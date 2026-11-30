package sv.edu.ues.dam235.compucel.datos.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.ArrayList;
import java.util.List;

@Dao
public abstract class OrdenDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract void guardar(OrdenEntity orden);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract void guardarLinea(OrdenRepuestoEntity linea);

    /** Las lineas que llegan de la nube no pisan las locales. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    public abstract void insertarLinea(OrdenRepuestoEntity linea);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract void guardarMovimiento(MovimientoEntity movimiento);

    @Query("SELECT * FROM ordenes WHERE id = :id")
    public abstract OrdenEntity buscar(String id);

    @Query("SELECT * FROM ordenes WHERE id = :id")
    public abstract LiveData<OrdenEntity> observar(String id);

    @Query("SELECT * FROM ordenes_repuestos WHERE id = :id")
    public abstract OrdenRepuestoEntity buscarLinea(String id);

    /**
     * ORD-01: busqueda por folio, cliente o dispositivo. Estado vacio muestra todos;
     * soloSinAsignar deja las ordenes abiertas que todavia no tienen tecnico.
     */
    @Query("SELECT * FROM ordenes WHERE (:estado = '' OR estado = :estado)"
            + " AND (:soloSinAsignar = 0 OR ((tecnicoId IS NULL OR tecnicoId = '') AND estado IN ('PENDIENTE','EN_PROGRESO')))"
            + " AND (folio LIKE '%' || :filtro || '%' OR clienteNombre LIKE '%' || :filtro || '%'"
            + " OR dispositivo LIKE '%' || :filtro || '%')"
            + " ORDER BY creadaEn DESC")
    public abstract LiveData<List<OrdenEntity>> observarLista(String filtro, String estado, boolean soloSinAsignar);

    /** MIS-01: las ordenes asignadas a un tecnico, con la misma busqueda y filtro de estado. */
    @Query("SELECT * FROM ordenes WHERE tecnicoId = :tecnicoId AND (:estado = '' OR estado = :estado)"
            + " AND (folio LIKE '%' || :filtro || '%' OR clienteNombre LIKE '%' || :filtro || '%'"
            + " OR dispositivo LIKE '%' || :filtro || '%')"
            + " ORDER BY creadaEn DESC")
    public abstract LiveData<List<OrdenEntity>> observarListaDeTecnico(String tecnicoId, String filtro, String estado);

    /** TEC-02: repuestos usados en las ordenes de un tecnico. */
    @Query("SELECT l.* FROM ordenes_repuestos l JOIN ordenes o ON o.id = l.ordenId WHERE o.tecnicoId = :tecnicoId")
    public abstract LiveData<List<OrdenRepuestoEntity>> observarLineasDeTecnico(String tecnicoId);

    /** CLI-02: historial de ordenes de un cliente, de la mas nueva a la mas vieja. */
    @Query("SELECT * FROM ordenes WHERE clienteId = :clienteId ORDER BY creadaEn DESC")
    public abstract LiveData<List<OrdenEntity>> observarDeCliente(String clienteId);

    @Query("SELECT * FROM ordenes WHERE tecnicoId = :tecnicoId AND estadoSync = 'SINCRONIZADO'")
    public abstract List<OrdenEntity> sincronizadasDeTecnico(String tecnicoId);

    /** Solo se borra la copia del telefono (cuando la orden ya no es del tecnico); la nube no se toca. */
    @Query("DELETE FROM ordenes WHERE id = :id")
    public abstract void quitar(String id);

    @Query("DELETE FROM ordenes_repuestos WHERE ordenId = :ordenId")
    public abstract void quitarLineas(String ordenId);

    @Query("SELECT COUNT(*) FROM ordenes WHERE tecnicoId = :tecnicoId AND estado = :estado")
    public abstract LiveData<Integer> observarCuantasDeTecnico(String tecnicoId, String estado);

    @Query("SELECT * FROM ordenes_repuestos WHERE ordenId = :ordenId ORDER BY fecha")
    public abstract LiveData<List<OrdenRepuestoEntity>> observarLineas(String ordenId);

    @Query("SELECT * FROM ordenes_repuestos WHERE ordenId = :ordenId ORDER BY fecha")
    public abstract List<OrdenRepuestoEntity> lineasDe(String ordenId);

    /** Para los reportes: todas las ordenes y todos los repuestos usados. */
    @Query("SELECT * FROM ordenes")
    public abstract List<OrdenEntity> todas();

    @Query("SELECT * FROM ordenes_repuestos")
    public abstract List<OrdenRepuestoEntity> todasLineas();

    @Query("SELECT COALESCE(MAX(numero), 0) FROM ordenes")
    public abstract int ultimoNumero();

    @Query("SELECT * FROM ordenes WHERE estadoSync = 'PENDIENTE'")
    public abstract List<OrdenEntity> pendientes();

    @Query("SELECT * FROM ordenes_repuestos WHERE estadoSync = 'PENDIENTE'")
    public abstract List<OrdenRepuestoEntity> lineasPendientes();

    @Query("SELECT (SELECT COUNT(*) FROM ordenes WHERE estadoSync = 'PENDIENTE')"
            + " + (SELECT COUNT(*) FROM ordenes_repuestos WHERE estadoSync = 'PENDIENTE')")
    public abstract LiveData<Integer> observarPendientes();

    @Query("SELECT COUNT(*) FROM ordenes WHERE estado = :estado")
    public abstract LiveData<Integer> observarCuantas(String estado);

    @Query("SELECT COUNT(*) FROM ordenes WHERE (tecnicoId IS NULL OR tecnicoId = '') AND estado IN ('PENDIENTE','EN_PROGRESO')")
    public abstract LiveData<Integer> observarSinAsignar();

    /** Unidades de repuestos reservadas por ordenes que todavia estan abiertas (el "Comprometido" del inventario). */
    @Query("SELECT COALESCE(SUM(l.cantidad), 0) FROM ordenes_repuestos l JOIN ordenes o ON o.id = l.ordenId"
            + " WHERE o.estado IN ('PENDIENTE','EN_PROGRESO')")
    public abstract LiveData<Integer> observarComprometido();

    /** Unidades de un repuesto reservadas por ordenes abiertas. */
    @Query("SELECT COALESCE(SUM(l.cantidad), 0) FROM ordenes_repuestos l JOIN ordenes o ON o.id = l.ordenId"
            + " WHERE l.repuestoId = :repuestoId AND o.estado IN ('PENDIENTE','EN_PROGRESO')")
    public abstract LiveData<Integer> observarComprometidoDe(String repuestoId);

    /** Ordenes abiertas que usan un repuesto (aviso INV-04 antes de eliminarlo). */
    @Query("SELECT COUNT(DISTINCT o.id) FROM ordenes_repuestos l JOIN ordenes o ON o.id = l.ordenId"
            + " WHERE l.repuestoId = :repuestoId AND o.estado IN ('PENDIENTE','EN_PROGRESO')")
    public abstract int contarAbiertasConRepuesto(String repuestoId);

    /** Ordenes en progreso de un tecnico (aviso TEC-04 antes de inactivarlo). */
    @Query("SELECT COUNT(*) FROM ordenes WHERE tecnicoId = :tecnicoId AND estado = 'EN_PROGRESO'")
    public abstract int contarEnProgresoDeTecnico(String tecnicoId);

    @Query("UPDATE repuestos SET stock = stock + :delta, estadoSync = 'PENDIENTE', actualizadoEn = :ahora"
            + " WHERE id = :repuestoId AND eliminado = 0 AND stock + :delta >= 0")
    protected abstract int ajustarStock(String repuestoId, int delta, long ahora);

    /**
     * Usa un repuesto en una orden: baja el stock, anota la salida y agrega la linea, todo o nada.
     * Devuelve false si el stock no alcanza o el repuesto ya no existe.
     */
    @Transaction
    public boolean agregarRepuesto(OrdenRepuestoEntity linea, MovimientoEntity salida) {
        if (ajustarStock(linea.repuestoId, salida.delta(), salida.fecha) == 0) {
            return false;
        }
        guardarMovimiento(salida);
        guardarLinea(linea);
        return true;
    }

    /**
     * Cancela la orden y devuelve al inventario cada repuesto usado. Devuelve las entradas anotadas
     * (un repuesto eliminado entretanto no se puede reponer y no genera entrada).
     */
    @Transaction
    public List<MovimientoEntity> cancelar(OrdenEntity orden, String creadoPor) {
        List<MovimientoEntity> entradas = new ArrayList<>();
        for (OrdenRepuestoEntity linea : lineasDe(orden.id)) {
            MovimientoEntity entrada = MovimientoEntity.nuevo(linea.repuestoId,
                    MovimientoEntity.Tipo.ENTRADA_CANCELACION, linea.cantidad, orden.folio, creadoPor);
            if (ajustarStock(linea.repuestoId, entrada.delta(), entrada.fecha) > 0) {
                guardarMovimiento(entrada);
                entradas.add(entrada);
            }
        }
        guardar(orden);
        return entradas;
    }
}
