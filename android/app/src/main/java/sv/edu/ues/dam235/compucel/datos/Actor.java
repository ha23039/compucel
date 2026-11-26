package sv.edu.ues.dam235.compucel.datos;

/** Quien hace una operacion: su correo (para el historial), su rol y, si es tecnico, su ficha de tecnico. */
public final class Actor {

    public final String correo;
    public final Rol rol;
    /** Solo para Tecnico: id de su ficha en la lista de tecnicos. */
    public final String tecnicoId;

    private Actor(String correo, Rol rol, String tecnicoId) {
        this.correo = correo;
        this.rol = rol;
        this.tecnicoId = tecnicoId;
    }

    public static Actor admin(String correo) {
        return new Actor(correo, Rol.ADMIN, null);
    }

    public static Actor tecnico(String correo, String tecnicoId) {
        return new Actor(correo, Rol.TECNICO, tecnicoId);
    }

    public boolean esAdmin() {
        return rol == Rol.ADMIN;
    }

    public boolean esTecnico() {
        return rol == Rol.TECNICO;
    }
}
