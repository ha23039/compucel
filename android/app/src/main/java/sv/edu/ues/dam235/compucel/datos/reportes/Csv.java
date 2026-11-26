package sv.edu.ues.dam235.compucel.datos.reportes;

import java.util.List;

/** Arma texto CSV (UTF-8 con BOM para que Excel respete los acentos). */
public final class Csv {

    public static final String BOM = "﻿";

    private Csv() {
    }

    /**
     * Una celda lista para el archivo. Si el texto empieza como una formula (=, +, -, @) se le antepone
     * una comilla simple para que Excel no lo ejecute: los nombres y las fallas los escribe el usuario.
     */
    public static String celda(String valor) {
        String v = valor == null ? "" : valor;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        boolean comillas = v.indexOf(',') >= 0 || v.indexOf('"') >= 0 || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0;
        if (v.indexOf('"') >= 0) {
            v = v.replace("\"", "\"\"");
        }
        return comillas ? "\"" + v + "\"" : v;
    }

    public static String linea(String... celdas) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < celdas.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(celda(celdas[i]));
        }
        return sb.toString();
    }

    public static String documento(String[] encabezado, List<String[]> filas) {
        StringBuilder sb = new StringBuilder(BOM);
        sb.append(linea(encabezado)).append("\r\n");
        for (String[] fila : filas) {
            sb.append(linea(fila)).append("\r\n");
        }
        return sb.toString();
    }
}
