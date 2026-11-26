package sv.edu.ues.dam235.compucel.datos;

import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;

/**
 * Alta de un tecnico con su "Acceso a la app" (TEC-03): comprueba que el correo este libre, guarda al tecnico
 * con ese correo de acceso y crea la cuenta con rol Tecnico. Las respuestas llegan en el hilo de trabajo.
 */
public class AccesoTecnico {

    private final UsuarioRepositorio usuarios;
    private final TecnicoRepositorio tecnicos;

    public AccesoTecnico(UsuarioRepositorio usuarios, TecnicoRepositorio tecnicos) {
        this.usuarios = usuarios;
        this.tecnicos = tecnicos;
    }

    /**
     * Guarda al tecnico y, si correoAcceso no es null, le crea la cuenta con la contrasena temporal.
     * El resultado dice si todo llego a la nube. Crear acceso necesita internet para comprobar el correo.
     */
    public void guardar(TecnicoEntity tecnico, String correoAcceso, String claveTemporal, Resultado<Boolean> resultado) {
        if (correoAcceso == null) {
            tecnicos.guardar(tecnico, resultado);
            return;
        }
        usuarios.correoLibre(correoAcceso, new Resultado<Boolean>() {
            @Override
            public void exito(Boolean libre) {
                if (!libre) {
                    resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.CORREO_EXISTE));
                    return;
                }
                tecnico.accesoCorreo = correoAcceso;
                tecnicos.guardar(tecnico, new Resultado<Boolean>() {
                    @Override
                    public void exito(Boolean tecnicoEnNube) {
                        usuarios.crearAccesoTecnico(correoAcceso, tecnico.nombre, claveTemporal, tecnico.id, new Resultado<Boolean>() {
                            @Override
                            public void exito(Boolean cuentaEnNube) {
                                resultado.exito(tecnicoEnNube && cuentaEnNube);
                            }

                            @Override
                            public void error(Exception e) {
                                resultado.error(e);
                            }
                        });
                    }

                    @Override
                    public void error(Exception e) {
                        resultado.error(e);
                    }
                });
            }

            @Override
            public void error(Exception e) {
                resultado.error(e);
            }
        });
    }
}
