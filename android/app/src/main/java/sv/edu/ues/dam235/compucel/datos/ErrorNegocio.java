package sv.edu.ues.dam235.compucel.datos;

/** Errores esperados que la interfaz muestra al usuario. */
public class ErrorNegocio extends Exception {

    public enum Tipo { SIN_CONEXION, CORREO_EXISTE, CREDENCIALES, SIN_CUENTA_LOCAL, CODIGO_EXISTE, DUI_EXISTE, STOCK_INSUFICIENTE,
        ORDEN_FINAL, TRANSICION_INVALIDA, SIN_TECNICO, TECNICO_NO_ELEGIBLE, SIN_PERMISO }

    private final Tipo tipo;

    public ErrorNegocio(Tipo tipo) {
        super(tipo.name());
        this.tipo = tipo;
    }

    public Tipo getTipo() {
        return tipo;
    }
}
