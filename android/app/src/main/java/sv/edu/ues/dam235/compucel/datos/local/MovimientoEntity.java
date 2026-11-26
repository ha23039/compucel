package sv.edu.ues.dam235.compucel.datos.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Movimiento de stock de un repuesto. Es historial de solo lectura: se crea al asignar un repuesto a una orden
 * (salida) o al cancelarla (entrada) y nunca se edita ni se borra.
 */
@Entity(tableName = "movimientos", indices = {@Index("repuestoId")})
public class MovimientoEntity {

    public enum Tipo { SALIDA_ORDEN, ENTRADA_CANCELACION }

    @PrimaryKey
    @NonNull
    public String id = "";
    public String repuestoId;
    public String tipo;
    /** Siempre positiva; el tipo dice si suma o resta. */
    public int cantidad;
    /** Folio de la orden que lo origino (puede faltar). */
    public String folio;
    public long fecha;
    public String creadoPor;
    public String estadoSync;
    public long actualizadoEn;

    public static MovimientoEntity nuevo(String repuestoId, Tipo tipo, int cantidad, String folio, String creadoPor) {
        MovimientoEntity m = new MovimientoEntity();
        m.id = UUID.randomUUID().toString();
        m.repuestoId = repuestoId;
        m.tipo = tipo.name();
        m.cantidad = cantidad;
        m.folio = folio;
        m.creadoPor = creadoPor;
        m.fecha = System.currentTimeMillis();
        m.actualizadoEn = m.fecha;
        m.estadoSync = EstadoSync.PENDIENTE;
        return m;
    }

    public Tipo tipoActual() {
        try {
            return Tipo.valueOf(tipo);
        } catch (IllegalArgumentException | NullPointerException e) {
            return Tipo.SALIDA_ORDEN;
        }
    }

    /** Cambio que produce en el stock: negativo en una salida y positivo en una entrada. */
    public int delta() {
        return tipoActual() == Tipo.ENTRADA_CANCELACION ? cantidad : -cantidad;
    }

    /** Campos que se guardan en Firestore. */
    public Map<String, Object> toMap() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("repuestoId", repuestoId);
        datos.put("tipo", tipo);
        datos.put("cantidad", cantidad);
        datos.put("folio", folio);
        datos.put("fecha", fecha);
        datos.put("creadoPor", creadoPor);
        datos.put("actualizadoEn", actualizadoEn);
        return datos;
    }

    public static MovimientoEntity fromMap(String id, Map<String, Object> datos) {
        MovimientoEntity m = new MovimientoEntity();
        m.id = id;
        m.repuestoId = (String) datos.get("repuestoId");
        m.tipo = (String) datos.get("tipo");
        Object cantidad = datos.get("cantidad");
        m.cantidad = cantidad instanceof Number ? ((Number) cantidad).intValue() : 0;
        m.folio = (String) datos.get("folio");
        Object fecha = datos.get("fecha");
        m.fecha = fecha instanceof Number ? ((Number) fecha).longValue() : 0L;
        m.creadoPor = (String) datos.get("creadoPor");
        Object actualizado = datos.get("actualizadoEn");
        m.actualizadoEn = actualizado instanceof Number ? ((Number) actualizado).longValue() : 0L;
        m.estadoSync = EstadoSync.SINCRONIZADO;
        return m;
    }
}
