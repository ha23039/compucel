package sv.edu.ues.dam235.compucel.datos;

import androidx.lifecycle.LiveData;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeoutException;

import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoDao;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.remoto.RemotoDatos;
import sv.edu.ues.dam235.compucel.util.Red;

/**
 * Inventario de repuestos. Igual que los clientes: primero se escribe en Room y despues se envia a la nube.
 * Las respuestas (true = ya esta en la nube) llegan en el hilo de trabajo.
 */
public class RepuestoRepositorio {

    private final RepuestoDao dao;
    private final RemotoDatos remoto;
    private final Red.ConexionDisponible conexion;
    private final Executor executor;

    public RepuestoRepositorio(RepuestoDao dao, RemotoDatos remoto, Red.ConexionDisponible conexion, Executor executor) {
        this.dao = dao;
        this.remoto = remoto;
        this.conexion = conexion;
        this.executor = executor;
    }

    /** Guarda un alta o una edicion. El codigo no se puede repetir entre repuestos que siguen vivos. */
    public void guardar(RepuestoEntity repuesto, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            repuesto.codigo = repuesto.codigo == null ? null : repuesto.codigo.trim();
            if (dao.contarCodigo(repuesto.codigo, repuesto.id) > 0) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.CODIGO_EXISTE));
                return;
            }
            repuesto.estadoSync = EstadoSync.PENDIENTE;
            repuesto.actualizadoEn = System.currentTimeMillis();
            dao.guardar(repuesto);
            resultado.exito(enviarSinEsperarMas(repuesto));
        });
    }

    public void eliminar(String id, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            RepuestoEntity repuesto = dao.buscar(id);
            if (repuesto == null) {
                resultado.error(new IllegalStateException("El repuesto ya no existe"));
                return;
            }
            // Se marca como borrado hasta que la nube confirme
            repuesto.eliminado = true;
            repuesto.estadoSync = EstadoSync.PENDIENTE;
            repuesto.actualizadoEn = System.currentTimeMillis();
            dao.guardar(repuesto);
            resultado.exito(enviarSinEsperarMas(repuesto));
        });
    }

    /** Trae los repuestos de la nube sin tocar los que tienen cambios pendientes en el telefono. */
    public void refrescarDesdeNube(Resultado<Integer> resultado) {
        trabajo(resultado, () -> {
            if (!conexion.hay()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_CONEXION));
                return;
            }
            try {
                List<RepuestoEntity> nube = Espera.llamar((Resultado<List<RepuestoEntity>> r) -> remoto.listarRepuestos(r));
                Set<String> idsNube = new HashSet<>();
                int actualizados = 0;
                for (RepuestoEntity deLaNube : nube) {
                    idsNube.add(deLaNube.id);
                    RepuestoEntity local = dao.buscar(deLaNube.id);
                    if (local == null || EstadoSync.SINCRONIZADO.equals(local.estadoSync)) {
                        dao.guardar(deLaNube);
                        actualizados++;
                    }
                }
                // Los que estaban sincronizados y ya no existen en la nube se borraron desde otro telefono
                for (RepuestoEntity local : dao.sincronizados()) {
                    if (!idsNube.contains(local.id)) {
                        dao.borrar(local.id);
                    }
                }
                resultado.exito(actualizados);
            } catch (Exception e) {
                resultado.error(e);
            }
        });
    }

    public LiveData<List<RepuestoEntity>> lista(String texto, FiltroRepuestos filtro) {
        boolean sinEstado = !(filtro.disponible || filtro.bajo || filtro.agotado);
        return dao.observarLista(texto == null ? "" : texto.trim(), filtro.categorias.isEmpty(),
                filtro.categorias.isEmpty() ? java.util.Collections.singletonList("") : filtro.categorias,
                filtro.precioMin, filtro.precioMax,
                sinEstado || filtro.disponible, sinEstado || filtro.bajo, sinEstado || filtro.agotado);
    }

    public LiveData<RepuestoEntity> observar(String id) {
        return dao.observar(id);
    }

    public LiveData<List<String>> categorias() {
        return dao.observarCategorias();
    }

    public LiveData<Integer> pendientes() {
        return dao.observarPendientes();
    }

    public LiveData<Integer> stockBajo() {
        return dao.observarStockBajo();
    }

    public LiveData<Integer> total() {
        return dao.observarTotal();
    }

    private boolean enviarSinEsperarMas(RepuestoEntity repuesto) {
        try {
            return enviar(repuesto);
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * Envia un cambio (o un borrado) y solo lo marca sincronizado si no cambio entretanto.
     * Lanza TimeoutException si la nube no respondio, para que el Sincronizador no siga esperando.
     */
    boolean enviar(RepuestoEntity repuesto) throws TimeoutException {
        if (!conexion.hay()) {
            return false;
        }
        try {
            if (repuesto.eliminado) {
                Espera.llamar((Resultado<Void> r) -> remoto.eliminarRepuesto(repuesto.id, r));
            } else {
                Espera.llamar((Resultado<Void> r) -> remoto.guardarRepuesto(repuesto, r));
            }
        } catch (TimeoutException e) {
            throw e;
        } catch (Exception e) {
            return false;
        }
        RepuestoEntity actual = dao.buscar(repuesto.id);
        if (actual != null && actual.actualizadoEn == repuesto.actualizadoEn) {
            if (actual.eliminado) {
                dao.borrar(actual.id);
            } else {
                actual.estadoSync = EstadoSync.SINCRONIZADO;
                dao.guardar(actual);
            }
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
