package sv.edu.ues.dam235.compucel.datos;

/** Rol de una cuenta. Las cuentas anteriores a los roles y el registro publico son Administrador (Q-01). */
public enum Rol {
    ADMIN, TECNICO;

    /** Texto guardado en Room y Firestore; si falta o no se reconoce, Administrador. */
    public static Rol desde(String texto) {
        if (texto != null) {
            for (Rol r : values()) {
                if (r.name().equals(texto)) {
                    return r;
                }
            }
        }
        return ADMIN;
    }
}
