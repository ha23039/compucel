package sv.edu.ues.dam235.compucel.datos.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Repuesto del inventario. El id se genera en el telefono y se usa igual en Firestore. */
@Entity(tableName = "repuestos")
public class RepuestoEntity {

    /** Menos de 5 unidades es stock bajo y 0 es agotado. */
    public static final int STOCK_BAJO = 5;

    public enum Stock { DISPONIBLE, BAJO, AGOTADO }

    @PrimaryKey
    @NonNull
    public String id = "";
    public String codigo;
    public String nombre;
    public String descripcion;
    public String categoria;
    public double precio;
    public int stock;
    public String ubicacion;
    public String creadoPor;
    public String estadoSync;
    /** Borrado local que todavia no se confirma en la nube. */
    public boolean eliminado;
    public long actualizadoEn;

    public static RepuestoEntity nuevo(String creadoPor) {
        RepuestoEntity r = new RepuestoEntity();
        r.id = UUID.randomUUID().toString();
        r.creadoPor = creadoPor;
        r.estadoSync = EstadoSync.PENDIENTE;
        r.actualizadoEn = System.currentTimeMillis();
        return r;
    }

    public Stock estadoStock() {
        if (stock <= 0) {
            return Stock.AGOTADO;
        }
        return stock < STOCK_BAJO ? Stock.BAJO : Stock.DISPONIBLE;
    }

    /** Campos que se guardan en Firestore. */
    public Map<String, Object> toMap() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("codigo", codigo);
        datos.put("nombre", nombre);
        datos.put("descripcion", descripcion);
        datos.put("categoria", categoria);
        datos.put("precio", precio);
        datos.put("stock", stock);
        datos.put("ubicacion", ubicacion);
        datos.put("creadoPor", creadoPor);
        datos.put("actualizadoEn", actualizadoEn);
        return datos;
    }

    public static RepuestoEntity fromMap(String id, Map<String, Object> datos) {
        RepuestoEntity r = new RepuestoEntity();
        r.id = id;
        r.codigo = (String) datos.get("codigo");
        r.nombre = (String) datos.get("nombre");
        r.descripcion = (String) datos.get("descripcion");
        r.categoria = (String) datos.get("categoria");
        Object precio = datos.get("precio");
        r.precio = precio instanceof Number ? ((Number) precio).doubleValue() : 0;
        Object stock = datos.get("stock");
        r.stock = stock instanceof Number ? ((Number) stock).intValue() : 0;
        r.ubicacion = (String) datos.get("ubicacion");
        r.creadoPor = (String) datos.get("creadoPor");
        Object fecha = datos.get("actualizadoEn");
        r.actualizadoEn = fecha instanceof Number ? ((Number) fecha).longValue() : 0L;
        r.estadoSync = EstadoSync.SINCRONIZADO;
        return r;
    }
}
