package sv.edu.ues.dam235.compucel.datos.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Repuesto usado en una orden. Guarda el codigo, el nombre y el precio tal como estaban al agregarlo.
 * Igual que los movimientos, solo se crea: una linea no se edita ni se quita.
 */
@Entity(tableName = "ordenes_repuestos", indices = {@Index("ordenId")})
public class OrdenRepuestoEntity {

    @PrimaryKey
    @NonNull
    public String id = "";
    public String ordenId;
    public String repuestoId;
    public String codigo;
    public String nombre;
    public int cantidad;
    public double precio;
    public long fecha;
    public String estadoSync;
    public long actualizadoEn;

    public static OrdenRepuestoEntity nueva(String ordenId, RepuestoEntity repuesto, int cantidad) {
        OrdenRepuestoEntity l = new OrdenRepuestoEntity();
        l.id = UUID.randomUUID().toString();
        l.ordenId = ordenId;
        l.repuestoId = repuesto.id;
        l.codigo = repuesto.codigo;
        l.nombre = repuesto.nombre;
        l.cantidad = cantidad;
        l.precio = repuesto.precio;
        l.fecha = System.currentTimeMillis();
        l.actualizadoEn = l.fecha;
        l.estadoSync = EstadoSync.PENDIENTE;
        return l;
    }

    public double subtotal() {
        return precio * cantidad;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("ordenId", ordenId);
        datos.put("repuestoId", repuestoId);
        datos.put("codigo", codigo);
        datos.put("nombre", nombre);
        datos.put("cantidad", cantidad);
        datos.put("precio", precio);
        datos.put("fecha", fecha);
        datos.put("actualizadoEn", actualizadoEn);
        return datos;
    }

    public static OrdenRepuestoEntity fromMap(String id, Map<String, Object> datos) {
        OrdenRepuestoEntity l = new OrdenRepuestoEntity();
        l.id = id;
        l.ordenId = (String) datos.get("ordenId");
        l.repuestoId = (String) datos.get("repuestoId");
        l.codigo = (String) datos.get("codigo");
        l.nombre = (String) datos.get("nombre");
        l.cantidad = OrdenEntity.entero(datos.get("cantidad"));
        Object precio = datos.get("precio");
        l.precio = precio instanceof Number ? ((Number) precio).doubleValue() : 0;
        l.fecha = OrdenEntity.largo(datos.get("fecha"));
        l.actualizadoEn = OrdenEntity.largo(datos.get("actualizadoEn"));
        l.estadoSync = EstadoSync.SINCRONIZADO;
        return l;
    }
}
