package sv.edu.ues.dam235.compucel.util;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Reglas de validacion de los formularios (enunciado del parcial y PRD de CompuCel).
 */
public final class Validaciones {

    // Equivalente a Patterns.EMAIL_ADDRESS, pero usable tambien en pruebas sin Android
    private static final Pattern CORREO = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    // De 8 a 72 caracteres (72 es el maximo de BCrypt), solo letras y numeros, con al menos una de cada uno
    private static final Pattern CLAVE = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{8,72}$");
    private static final Pattern DUI = Pattern.compile("^\\d{8}-\\d$");
    private static final Pattern TELEFONO = Pattern.compile("^\\d{4}-\\d{4}$");
    // Letras de cualquier idioma (con tildes y la enie) y espacios, nada de simbolos ni numeros
    private static final Pattern LETRAS_Y_ESPACIOS = Pattern.compile("^[\\p{L} ]+$");
    // Igual, pero tambien con numeros (nombre de un negocio: "Celulares 24 Horas")
    private static final Pattern LETRAS_NUMEROS_Y_ESPACIOS = Pattern.compile("^[\\p{L}\\p{N} ]+$");
    private static final int LARGO_MINIMO_NOMBRE = 7;

    private Validaciones() {
    }

    public static String normalizarCorreo(String correo) {
        if (correo == null) {
            return "";
        }
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean correoValido(String correo) {
        return CORREO.matcher(normalizarCorreo(correo)).matches();
    }

    public static boolean claveValida(String clave) {
        return clave != null && CLAVE.matcher(clave).matches();
    }

    public static boolean nombreValido(String nombre) {
        return nombre != null && nombre.trim().length() >= LARGO_MINIMO_NOMBRE;
    }

    /** Nombres y apellidos de persona: solo letras (con tildes) y espacios. */
    public static boolean soloLetrasYEspacios(String texto) {
        return texto != null && !texto.trim().isEmpty() && LETRAS_Y_ESPACIOS.matcher(texto).matches();
    }

    /** Nombre de un negocio: solo letras, numeros y espacios (sin simbolos raros). */
    public static boolean soloLetrasNumerosYEspacios(String texto) {
        return texto != null && !texto.trim().isEmpty() && LETRAS_NUMEROS_Y_ESPACIOS.matcher(texto).matches();
    }

    /** Formato 00000000-0. No se verifica el digito, solo la forma (lo pide el diseno). */
    public static boolean duiValido(String dui) {
        return dui != null && DUI.matcher(dui).matches();
    }

    public static boolean telefonoValido(String telefono) {
        return telefono != null && TELEFONO.matcher(telefono.trim()).matches();
    }
}
