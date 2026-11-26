package sv.edu.ues.dam235.compucel.datos.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Tecnico del taller. El id se genera en el telefono y se usa igual en Firestore. */
@Entity(tableName = "tecnicos")
public class TecnicoEntity {

    public enum Estado { DISPONIBLE, OCUPADO, INACTIVO }

    /** Categorias de dispositivo del taller; una especialidad es una de ellas. */
    public static final String[] ESPECIALIDADES = {"Celular", "Tablet", "Laptop", "Otro"};

    @PrimaryKey
    @NonNull
    public String id = "";
    public String nombre;
    /** Formato 00000000-0. No se puede cambiar despues del alta. */
    public String dui;
    public String telefono;
    public String correo;
    /** Especialidades separadas por coma, por ejemplo "Celular,Laptop". */
    public String especialidades;
    public String estado = Estado.DISPONIBLE.name();
    public long ingresoEn;
    public String creadoPor;
    /** Correo de la cuenta con la que el tecnico entra a la app; null si todavia no tiene acceso. */
    public String accesoCorreo;
    public String estadoSync;
    public long actualizadoEn;

    public static TecnicoEntity nuevo(String creadoPor) {
        TecnicoEntity t = new TecnicoEntity();
        t.id = UUID.randomUUID().toString();
        t.creadoPor = creadoPor;
        t.estadoSync = EstadoSync.PENDIENTE;
        t.ingresoEn = System.currentTimeMillis();
        t.actualizadoEn = t.ingresoEn;
        return t;
    }

    public Estado estadoActual() {
        try {
            return Estado.valueOf(estado);
        } catch (IllegalArgumentException | NullPointerException e) {
            return Estado.DISPONIBLE;
        }
    }

    public boolean activo() {
        return estadoActual() != Estado.INACTIVO;
    }

    public List<String> listaEspecialidades() {
        List<String> lista = new ArrayList<>();
        if (especialidades != null) {
            for (String e : especialidades.split(",")) {
                if (!e.trim().isEmpty()) {
                    lista.add(e.trim());
                }
            }
        }
        return lista;
    }

    public void ponerEspecialidades(List<String> lista) {
        especialidades = String.join(",", lista);
    }

    /** Meses completos entre el ingreso y la fecha dada (aproximado a 30 dias por mes). */
    public int mesesDeAntiguedad(long ahora) {
        long dias = Math.max(0, ahora - ingresoEn) / (24L * 60 * 60 * 1000);
        return (int) (dias / 30);
    }

    /** Campos que se guardan en Firestore. */
    public Map<String, Object> toMap() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);
        datos.put("dui", dui);
        datos.put("telefono", telefono);
        datos.put("correo", correo);
        datos.put("especialidades", especialidades);
        datos.put("estado", estado);
        datos.put("ingresoEn", ingresoEn);
        datos.put("creadoPor", creadoPor);
        datos.put("accesoCorreo", accesoCorreo);
        datos.put("actualizadoEn", actualizadoEn);
        return datos;
    }

    public static TecnicoEntity fromMap(String id, Map<String, Object> datos) {
        TecnicoEntity t = new TecnicoEntity();
        t.id = id;
        t.nombre = (String) datos.get("nombre");
        t.dui = (String) datos.get("dui");
        t.telefono = (String) datos.get("telefono");
        t.correo = (String) datos.get("correo");
        t.especialidades = (String) datos.get("especialidades");
        Object estado = datos.get("estado");
        t.estado = estado instanceof String ? (String) estado : Estado.DISPONIBLE.name();
        Object ingreso = datos.get("ingresoEn");
        t.ingresoEn = ingreso instanceof Number ? ((Number) ingreso).longValue() : 0L;
        t.creadoPor = (String) datos.get("creadoPor");
        t.accesoCorreo = (String) datos.get("accesoCorreo");
        Object fecha = datos.get("actualizadoEn");
        t.actualizadoEn = fecha instanceof Number ? ((Number) fecha).longValue() : 0L;
        t.estadoSync = EstadoSync.SINCRONIZADO;
        return t;
    }
}
