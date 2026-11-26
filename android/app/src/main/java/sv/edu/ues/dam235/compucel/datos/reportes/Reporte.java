package sv.edu.ues.dam235.compucel.datos.reportes;

import java.util.ArrayList;
import java.util.List;

/** Lo que muestra un reporte: tarjetas de resumen, filas de detalle y el contenido del CSV. */
public final class Reporte {

    /** Color semantico de una fila (los mismos roles de los badges de la app). */
    public enum Rol { NEUTRO, EXITO, ADVERTENCIA, INFO, ERROR }

    public static final class Dato {
        public final String etiqueta;
        public final String valor;

        public Dato(String etiqueta, String valor) {
            this.etiqueta = etiqueta;
            this.valor = valor;
        }
    }

    public static final class Fila {
        public final String titulo;
        public final String detalle;
        public final String valor;
        /** De 0 a 1 para dibujar una barra; -1 si la fila no lleva barra. */
        public final double proporcion;
        public final Rol rol;
        /** Orden a la que lleva la fila al tocarla (REP-05), o null. */
        public final String ordenId;

        public Fila(String titulo, String detalle, String valor, double proporcion, Rol rol, String ordenId) {
            this.titulo = titulo;
            this.detalle = detalle;
            this.valor = valor;
            this.proporcion = proporcion;
            this.rol = rol;
            this.ordenId = ordenId;
        }
    }

    public final List<Dato> resumen = new ArrayList<>();
    public final List<Fila> filas = new ArrayList<>();
    public String[] csvEncabezado = new String[0];
    public final List<String[]> csvFilas = new ArrayList<>();

    public String csv() {
        return Csv.documento(csvEncabezado, csvFilas);
    }
}
