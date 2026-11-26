package sv.edu.ues.dam235.compucel.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import sv.edu.ues.dam235.compucel.datos.Actor;
import sv.edu.ues.dam235.compucel.datos.Rol;

/**
 * Datos de sesion guardados con SharedPreferences.
 * - "Recordarme": correo y contrasena (cifrada con CifradoLocal) para rellenar el inicio de sesion.
 * - Sesion activa: quien esta dentro de la app. Cerrar sesion no borra lo recordado.
 */
public class Sesion {

    private static final String ARCHIVO = "compucel_sesion";
    private static final String RECORDAR_CORREO = "recordar_correo";
    private static final String RECORDAR_CLAVE = "recordar_clave";
    private static final String ACTIVA_CORREO = "activa_correo";
    private static final String ACTIVA_NOMBRE = "activa_nombre";
    private static final String ACTIVA_ROL = "activa_rol";
    private static final String ACTIVA_TECNICO = "activa_tecnico";
    private static final String ULTIMA_SINCRONIZACION = "ultima_sincronizacion";
    private static final String TEMA = "tema";

    private final SharedPreferences preferencias;
    private final CifradoLocal cifrado = new CifradoLocal();

    public Sesion(Context context) {
        preferencias = context.getApplicationContext().getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    public void recordar(String correo, String clave) {
        preferencias.edit()
                .putString(RECORDAR_CORREO, correo)
                .putString(RECORDAR_CLAVE, cifrado.cifrar(clave))
                .apply();
    }

    public boolean hayRecordado() {
        return preferencias.contains(RECORDAR_CORREO) && preferencias.contains(RECORDAR_CLAVE);
    }

    public String correoRecordado() {
        return preferencias.getString(RECORDAR_CORREO, null);
    }

    public String claveRecordada() {
        return cifrado.descifrar(preferencias.getString(RECORDAR_CLAVE, null));
    }

    public void olvidar() {
        preferencias.edit().remove(RECORDAR_CORREO).remove(RECORDAR_CLAVE).apply();
    }

    /** Abre la sesion de un Administrador. */
    public void abrir(String correo, String nombre) {
        abrir(correo, nombre, Rol.ADMIN, null);
    }

    public void abrir(String correo, String nombre, Rol rol, String tecnicoId) {
        preferencias.edit().putString(ACTIVA_CORREO, correo).putString(ACTIVA_NOMBRE, nombre)
                .putString(ACTIVA_ROL, rol.name()).putString(ACTIVA_TECNICO, tecnicoId).apply();
    }

    /** Las sesiones abiertas antes de los roles no guardan rol: son Administrador. */
    public Rol rolActual() {
        return Rol.desde(preferencias.getString(ACTIVA_ROL, null));
    }

    public boolean esTecnico() {
        return rolActual() == Rol.TECNICO;
    }

    public String tecnicoIdActual() {
        return preferencias.getString(ACTIVA_TECNICO, null);
    }

    /** Quien esta dentro de la app, con su rol, para las operaciones que dependen de permisos. */
    public Actor actor() {
        return esTecnico() ? Actor.tecnico(correoActual(), tecnicoIdActual()) : Actor.admin(correoActual());
    }

    public boolean abierta() {
        return preferencias.contains(ACTIVA_CORREO);
    }

    public String correoActual() {
        return preferencias.getString(ACTIVA_CORREO, null);
    }

    public String nombreActual() {
        return preferencias.getString(ACTIVA_NOMBRE, null);
    }

    public void actualizarNombre(String nombre) {
        preferencias.edit().putString(ACTIVA_NOMBRE, nombre).apply();
    }

    public void cerrar() {
        preferencias.edit().remove(ACTIVA_CORREO).remove(ACTIVA_NOMBRE).remove(ACTIVA_ROL).remove(ACTIVA_TECNICO).apply();
    }

    public void guardarUltimaSincronizacion(long momento) {
        preferencias.edit().putLong(ULTIMA_SINCRONIZACION, momento).apply();
    }

    /** 0 si nunca se ha sincronizado desde este telefono. */
    public long ultimaSincronizacion() {
        return preferencias.getLong(ULTIMA_SINCRONIZACION, 0L);
    }

    /** Apariencia elegida en Perfil (claro, oscuro o la del sistema). */
    public void guardarTema(int modo) {
        preferencias.edit().putInt(TEMA, modo).apply();
    }

    public int tema() {
        return preferencias.getInt(TEMA, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }
}
