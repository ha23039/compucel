package sv.edu.ues.dam235.compucel.datos;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeoutException;

import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoDao;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.datos.remoto.RemotoDatos;
import sv.edu.ues.dam235.compucel.util.Red;

/**
 * Tecnicos del taller. Igual que clientes y repuestos: primero se escribe en Room y despues se envia a la nube.
 * Un tecnico no se borra: se inactiva, para conservar su historial de reparaciones.
 * Las respuestas (true = ya esta en la nube) llegan en el hilo de trabajo.
 */
public class TecnicoRepositorio {

    private final TecnicoDao dao;
    private final RemotoDatos remoto;
    private final Red.ConexionDisponible conexion;
    private final Executor executor;

    public TecnicoRepositorio(TecnicoDao dao, RemotoDatos remoto, Red.ConexionDisponible conexion, Executor executor) {
        this.dao = dao;
        this.remoto = remoto;
        this.conexion = conexion;
        this.executor = executor;
    }

    /** Guarda un alta o una edicion. El DUI no se puede repetir, ni siquiera con un tecnico inactivo. */
    public void guardar(TecnicoEntity tecnico, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            tecnico.dui = tecnico.dui == null ? null : tecnico.dui.trim();
            if (dao.contarDui(tecnico.dui, tecnico.id) > 0) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.DUI_EXISTE));
                return;
            }
            tecnico.estadoSync = EstadoSync.PENDIENTE;
            tecnico.actualizadoEn = System.currentTimeMillis();
            dao.guardar(tecnico);
            resultado.exito(enviarSinEsperarMas(tecnico));
        });
    }

    /** Alterna Disponible / Ocupado o inactiva (TEC-04) y reactiva un tecnico. */
    public void cambiarEstado(String id, TecnicoEntity.Estado estado, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            TecnicoEntity tecnico = dao.buscar(id);
            if (tecnico == null) {
                resultado.error(new IllegalStateException("El tecnico ya no existe"));
                return;
            }
            tecnico.estado = estado.name();
            tecnico.estadoSync = EstadoSync.PENDIENTE;
            tecnico.actualizadoEn = System.currentTimeMillis();
            dao.guardar(tecnico);
            resultado.exito(enviarSinEsperarMas(tecnico));
        });
    }

    /** Trae los tecnicos de la nube sin tocar los que tienen cambios pendientes en el telefono. */
    public void refrescarDesdeNube(Resultado<Integer> resultado) {
        trabajo(resultado, () -> {
            if (!conexion.hay()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_CONEXION));
                return;
            }
            try {
                List<TecnicoEntity> nube = Espera.llamar((Resultado<List<TecnicoEntity>> r) -> remoto.listarTecnicos(r));
                int actualizados = 0;
                for (TecnicoEntity deLaNube : nube) {
                    TecnicoEntity local = dao.buscar(deLaNube.id);
                    if (local == null || EstadoSync.SINCRONIZADO.equals(local.estadoSync)) {
                        dao.guardar(deLaNube);
                        actualizados++;
                    }
                }
                resultado.exito(actualizados);
            } catch (Exception e) {
                resultado.error(e);
            }
        });
    }

    /**
     * El tecnico trae solo su propia ficha (para enterarse de que lo inactivaron) sin bajar la lista del resto.
     * Una ficha con cambios pendientes en este telefono no se pisa.
     */
    public void refrescarPropio(String id, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            if (!conexion.hay()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_CONEXION));
                return;
            }
            try {
                TecnicoEntity nube = Espera.llamar((Resultado<TecnicoEntity> r) -> remoto.buscarTecnico(id, r));
                TecnicoEntity local = dao.buscar(id);
                boolean cambio = nube != null && (local == null || EstadoSync.SINCRONIZADO.equals(local.estadoSync));
                if (cambio) {
                    dao.guardar(nube);
                }
                resultado.exito(cambio);
            } catch (Exception e) {
                resultado.error(e);
            }
        });
    }

    /** estado null muestra todos los tecnicos. */
    public LiveData<List<TecnicoEntity>> lista(String texto, TecnicoEntity.Estado estado) {
        return dao.observarLista(texto == null ? "" : texto.trim(), estado == null ? "" : estado.name());
    }

    public LiveData<TecnicoEntity> observar(String id) {
        return dao.observar(id);
    }

    public LiveData<Integer> pendientes() {
        return dao.observarPendientes();
    }

    public LiveData<Integer> total() {
        return dao.observarTotal();
    }

    public LiveData<Integer> disponibles() {
        return dao.observarDisponibles();
    }

    private boolean enviarSinEsperarMas(TecnicoEntity tecnico) {
        try {
            return enviar(tecnico);
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * Envia un cambio y solo lo marca sincronizado si no cambio entretanto.
     * Lanza TimeoutException si la nube no respondio, para que el Sincronizador no siga esperando.
     */
    boolean enviar(TecnicoEntity tecnico) throws TimeoutException {
        if (!conexion.hay()) {
            return false;
        }
        try {
            Espera.llamar((Resultado<Void> r) -> remoto.guardarTecnico(tecnico, r));
        } catch (TimeoutException e) {
            throw e;
        } catch (Exception e) {
            return false;
        }
        TecnicoEntity actual = dao.buscar(tecnico.id);
        if (actual != null && actual.actualizadoEn == tecnico.actualizadoEn) {
            actual.estadoSync = EstadoSync.SINCRONIZADO;
            dao.guardar(actual);
        }
        return true;
    }

    // Un error inesperado se informa a la pantalla en lugar de cerrar la app
    private void trabajo(Resultado<?> resultado, Runnable tarea) {
        executor.execute(() -> {
            try {
                tarea.run();
            } catch (RuntimeException e) {
                resultado.error(e);
            }
        });
    }
}
