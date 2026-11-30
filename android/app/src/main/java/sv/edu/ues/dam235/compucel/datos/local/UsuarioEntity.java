package sv.edu.ues.dam235.compucel.datos.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import sv.edu.ues.dam235.compucel.datos.Rol;

import java.util.HashMap;
import java.util.Map;

/** Usuario de la app. La contrasena solo se guarda como hash BCrypt. */
@Entity(tableName = "usuarios")
public class UsuarioEntity {

    @PrimaryKey
    @NonNull
    public String correo = "";
    public String nombre;
    public String claveHash;
    /** Rol de la cuenta: ADMIN o TECNICO (ver Rol). Las cuentas anteriores a los roles son ADMIN. */
    @NonNull
    public String rol = "ADMIN";
    /** Solo para cuentas TECNICO: id de la ficha del tecnico. */
    public String tecnicoId;
    /** Datos del negocio y telefono que se piden al registrarse (cuentas anteriores: null). */
    public String negocio;
    public String telefono;
    public String estadoSync;
    public long actualizadoEn;

    public Rol rolActual() {
        return Rol.desde(rol);
    }

    /** Campos que se guardan en Firestore (el estado de sincronizacion es solo local). */
    public Map<String, Object> toMap() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("correo", correo);
        datos.put("nombre", nombre);
        datos.put("claveHash", claveHash);
        datos.put("rol", rol);
        datos.put("tecnicoId", tecnicoId);
        if (negocio != null) {
            datos.put("negocio", negocio);
        }
        if (telefono != null) {
            datos.put("telefono", telefono);
        }
        datos.put("actualizadoEn", actualizadoEn);
        return datos;
    }

    public static UsuarioEntity fromMap(Map<String, Object> datos) {
        UsuarioEntity u = new UsuarioEntity();
        u.correo = String.valueOf(datos.get("correo"));
        u.nombre = (String) datos.get("nombre");
        u.claveHash = (String) datos.get("claveHash");
        u.rol = Rol.desde((String) datos.get("rol")).name();
        u.tecnicoId = (String) datos.get("tecnicoId");
        u.negocio = (String) datos.get("negocio");
        u.telefono = (String) datos.get("telefono");
        Object fecha = datos.get("actualizadoEn");
        u.actualizadoEn = fecha instanceof Number ? ((Number) fecha).longValue() : 0L;
        u.estadoSync = EstadoSync.SINCRONIZADO;
        return u;
    }
}
