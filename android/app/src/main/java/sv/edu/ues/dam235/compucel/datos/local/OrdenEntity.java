package sv.edu.ues.dam235.compucel.datos.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Orden de reparacion. El id se genera en el telefono y se usa igual en Firestore.
 * El nombre del cliente y del tecnico se guardan tal como estaban al crear o asignar, para que la lista
 * no necesite cruzar tablas y para que el historial no cambie si luego se renombra a alguien.
 */
@Entity(tableName = "ordenes", indices = {@Index("estado"), @Index("tecnicoId")})
public class OrdenEntity {

    /** Pendiente -> En progreso -> Completada; Cancelada desde cualquiera de las dos primeras. */
    public enum Estado {
        PENDIENTE, EN_PROGRESO, COMPLETADA, CANCELADA;

        public boolean esFinal() {
            return this == COMPLETADA || this == CANCELADA;
        }

        public boolean puedePasarA(Estado destino) {
            switch (this) {
                case PENDIENTE:
                    return destino == EN_PROGRESO || destino == CANCELADA;
                case EN_PROGRESO:
                    return destino == COMPLETADA || destino == CANCELADA;
                default:
                    return false;
            }
        }

        /** Destinos permitidos desde este estado, en el orden en que se ofrecen. */
        public Estado[] transiciones() {
            switch (this) {
                case PENDIENTE:
                    return new Estado[]{EN_PROGRESO, CANCELADA};
                case EN_PROGRESO:
                    return new Estado[]{COMPLETADA, CANCELADA};
                default:
                    return new Estado[0];
            }
        }
    }

    /** Por que un tecnico no puede recibir una orden. */
    public enum Motivo { INACTIVO, OCUPADO, SIN_ESPECIALIDAD }

    @PrimaryKey
    @NonNull
    public String id = "";
    /** Correlativo legible, por ejemplo OR-0007. */
    public String folio;
    public int numero;
    public String clienteId;
    public String clienteNombre;
    /** Telefono del cliente al crear la orden: el tecnico lo usa para llamar sin ver la lista de clientes. */
    public String clienteTelefono;
    /** Celular, Tablet, Laptop u Otro: la misma lista que las especialidades. */
    public String categoria;
    public String dispositivo;
    public String falla;
    public double cotizacion;
    public String estado = Estado.PENDIENTE.name();
    public String tecnicoId;
    public String tecnicoNombre;
    public String creadoPor;
    public long creadaEn;
    /** Momento en que paso a Completada o Cancelada; 0 mientras la orden sigue abierta. */
    public long cerradaEn;
    public String estadoSync;
    public long actualizadoEn;

    public static OrdenEntity nueva(String creadoPor) {
        OrdenEntity o = new OrdenEntity();
        o.id = UUID.randomUUID().toString();
        o.creadoPor = creadoPor;
        o.creadaEn = System.currentTimeMillis();
        o.actualizadoEn = o.creadaEn;
        o.estadoSync = EstadoSync.PENDIENTE;
        return o;
    }

    public static String formatoFolio(int numero) {
        return String.format(Locale.US, "OR-%04d", numero);
    }

    public Estado estadoActual() {
        try {
            return Estado.valueOf(estado);
        } catch (IllegalArgumentException | NullPointerException e) {
            return Estado.PENDIENTE;
        }
    }

    /** Cuando se cerro la orden; en ordenes cerradas antes de existir el campo se usa la ultima modificacion. */
    public long momentoDeCierre() {
        return cerradaEn > 0 ? cerradaEn : actualizadoEn;
    }

    public boolean tieneTecnico() {
        return tecnicoId != null && !tecnicoId.isEmpty();
    }

    /** null si el tecnico puede recibir esta orden; si no, el motivo por el que se muestra deshabilitado. */
    public Motivo motivoNoElegible(TecnicoEntity tecnico) {
        if (!tecnico.activo()) {
            return Motivo.INACTIVO;
        }
        if (tecnico.estadoActual() == TecnicoEntity.Estado.OCUPADO) {
            return Motivo.OCUPADO;
        }
        if (!tecnico.listaEspecialidades().contains(categoria)) {
            return Motivo.SIN_ESPECIALIDAD;
        }
        return null;
    }

    /** Campos que se guardan en Firestore. */
    public Map<String, Object> toMap() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("folio", folio);
        datos.put("numero", numero);
        datos.put("clienteId", clienteId);
        datos.put("clienteNombre", clienteNombre);
        datos.put("clienteTelefono", clienteTelefono);
        datos.put("categoria", categoria);
        datos.put("dispositivo", dispositivo);
        datos.put("falla", falla);
        datos.put("cotizacion", cotizacion);
        datos.put("estado", estado);
        datos.put("tecnicoId", tecnicoId);
        datos.put("tecnicoNombre", tecnicoNombre);
        datos.put("creadoPor", creadoPor);
        datos.put("creadaEn", creadaEn);
        datos.put("cerradaEn", cerradaEn);
        datos.put("actualizadoEn", actualizadoEn);
        return datos;
    }

    public static OrdenEntity fromMap(String id, Map<String, Object> datos) {
        OrdenEntity o = new OrdenEntity();
        o.id = id;
        o.folio = (String) datos.get("folio");
        o.numero = entero(datos.get("numero"));
        o.clienteId = (String) datos.get("clienteId");
        o.clienteNombre = (String) datos.get("clienteNombre");
        o.clienteTelefono = (String) datos.get("clienteTelefono");
        o.categoria = (String) datos.get("categoria");
        o.dispositivo = (String) datos.get("dispositivo");
        o.falla = (String) datos.get("falla");
        Object cotizacion = datos.get("cotizacion");
        o.cotizacion = cotizacion instanceof Number ? ((Number) cotizacion).doubleValue() : 0;
        o.estado = datos.get("estado") == null ? Estado.PENDIENTE.name() : (String) datos.get("estado");
        o.tecnicoId = (String) datos.get("tecnicoId");
        o.tecnicoNombre = (String) datos.get("tecnicoNombre");
        o.creadoPor = (String) datos.get("creadoPor");
        o.creadaEn = largo(datos.get("creadaEn"));
        o.cerradaEn = largo(datos.get("cerradaEn"));
        o.actualizadoEn = largo(datos.get("actualizadoEn"));
        o.estadoSync = EstadoSync.SINCRONIZADO;
        return o;
    }

    static int entero(Object valor) {
        return valor instanceof Number ? ((Number) valor).intValue() : 0;
    }

    static long largo(Object valor) {
        return valor instanceof Number ? ((Number) valor).longValue() : 0L;
    }
}
