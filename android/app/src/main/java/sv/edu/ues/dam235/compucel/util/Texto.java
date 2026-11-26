package sv.edu.ues.dam235.compucel.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Formatos de texto de la interfaz (avatares de iniciales y telefono 0000-0000). */
public final class Texto {

    private Texto() {
    }

    /** Iniciales del primer y ultimo nombre, como en los avatares del diseno. */
    public static String iniciales(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return "?";
        }
        String[] partes = nombre.trim().split("\\s+");
        String primera = partes[0].substring(0, 1);
        String ultima = partes.length > 1 ? partes[partes.length - 1].substring(0, 1) : "";
        return (primera + ultima).toUpperCase(Locale.ROOT);
    }

    /** Deja solo 8 digitos y agrega el guion despues del cuarto. */
    public static String formatoTelefono(String texto) {
        if (texto == null) {
            return "";
        }
        String digitos = texto.replaceAll("\\D", "");
        if (digitos.length() > 8) {
            digitos = digitos.substring(0, 8);
        }
        return digitos.length() > 4 ? digitos.substring(0, 4) + "-" + digitos.substring(4) : digitos;
    }

    /** Deja solo 9 digitos y agrega el guion despues del octavo (00000000-0). */
    public static String formatoDui(String texto) {
        if (texto == null) {
            return "";
        }
        String digitos = texto.replaceAll("\\D", "");
        if (digitos.length() > 9) {
            digitos = digitos.substring(0, 9);
        }
        return digitos.length() > 8 ? digitos.substring(0, 8) + "-" + digitos.substring(8) : digitos;
    }

    /** dd/MM/aaaa HH:mm, hora de 24 h, en la zona dada. */
    public static String fechaHora(long momento, TimeZone zona) {
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US);
        formato.setTimeZone(zona);
        return formato.format(new Date(momento));
    }

    public static String fechaHora(long momento) {
        return fechaHora(momento, TimeZone.getDefault());
    }
}
