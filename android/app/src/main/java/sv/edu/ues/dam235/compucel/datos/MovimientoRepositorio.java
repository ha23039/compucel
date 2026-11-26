package sv.edu.ues.dam235.compucel.datos;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeoutException;

import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoDao;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoDao;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.remoto.RemotoDatos;
import sv.edu.ues.dam235.compucel.util.Red;

/**
 * Movimientos de stock. Los registra el modulo de ordenes (salida al usar un repuesto, entrada al cancelar);
 * la interfaz de inventario solo los muestra. Cada movimiento cambia el stock en la misma transaccion local
 * y despues se envia a la nube junto con el repuesto.
 */
public class MovimientoRepositorio {

    private final MovimientoDao dao;
    private final RepuestoDao repuestoDao;
    private final RepuestoRepositorio repuestos;
    private final RemotoDatos remoto;
    private final Red.ConexionDisponible conexion;
    private final Executor executor;

    public MovimientoRepositorio(MovimientoDao dao, RepuestoDao repuestoDao, RemotoDatos remoto,
                                 Red.ConexionDisponible conexion, Executor executor) {
        this.dao = dao;
        this.repuestoDao = repuestoDao;
        this.remoto = remoto;
        this.conexion = conexion;
        this.executor = executor;
        // Solo se usa para enviar el repuesto; el trabajo ya corre en el executor de este objeto
        this.repuestos = new RepuestoRepositorio(repuestoDao, remoto, conexion, Runnable::run);
    }

    /**
     * Resta stock por una orden. Falla con STOCK_INSUFICIENTE si no alcanza (el stock nunca queda negativo).
     * true en el resultado = movimiento y repuesto ya estan en la nube.
     */
    public void registrarSalida(String repuestoId, int cantidad, String folio, String creadoPor, Resultado<Boolean> resultado) {
        registrar(MovimientoEntity.nuevo(repuestoId, MovimientoEntity.Tipo.SALIDA_ORDEN, cantidad, folio, creadoPor), resultado);
    }

    /** Devuelve stock por una orden cancelada. */
    public void registrarEntrada(String repuestoId, int cantidad, String folio, String creadoPor, Resultado<Boolean> resultado) {
        registrar(MovimientoEntity.nuevo(repuestoId, MovimientoEntity.Tipo.ENTRADA_CANCELACION, cantidad, folio, creadoPor), resultado);
    }

    private void registrar(MovimientoEntity movimiento, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            if (movimiento.cantidad <= 0) {
                resultado.error(new IllegalArgumentException("La cantidad debe ser mayor que cero"));
                return;
            }
            if (!dao.aplicar(movimiento)) {
                RepuestoEntity repuesto = repuestoDao.buscar(movimiento.repuestoId);
                if (repuesto == null || repuesto.eliminado) {
                    resultado.error(new IllegalStateException("El repuesto ya no existe"));
                } else {
                    resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.STOCK_INSUFICIENTE));
                }
                return;
            }
            boolean movimientoEnviado = enviarSinEsperarMas(movimiento);
            RepuestoEntity repuesto = repuestoDao.buscar(movimiento.repuestoId);
            boolean repuestoEnviado = false;
            try {
                repuestoEnviado = repuesto != null && repuestos.enviar(repuesto);
            } catch (TimeoutException e) {
                // sin respuesta de la nube: queda pendiente y se reintenta al sincronizar
            }
            resultado.exito(movimientoEnviado && repuestoEnviado);
        });
    }

    /** Trae los movimientos de la nube. Los que ya existen en el telefono no se tocan. */
    public void refrescarDesdeNube(Resultado<Integer> resultado) {
        trabajo(resultado, () -> {
            if (!conexion.hay()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_CONEXION));
                return;
            }
            try {
                List<MovimientoEntity> nube = Espera.llamar((Resultado<List<MovimientoEntity>> r) -> remoto.listarMovimientos(r));
                int nuevos = 0;
                for (MovimientoEntity deLaNube : nube) {
                    if (dao.buscar(deLaNube.id) == null) {
                        dao.insertar(deLaNube);
                        nuevos++;
                    }
                }
                resultado.exito(nuevos);
            } catch (Exception e) {
                resultado.error(e);
            }
        });
    }

    public LiveData<List<MovimientoEntity>> deRepuesto(String repuestoId) {
        return dao.observarDeRepuesto(repuestoId);
    }

    public LiveData<Integer> pendientes() {
        return dao.observarPendientes();
    }

    private boolean enviarSinEsperarMas(MovimientoEntity movimiento) {
        try {
            return enviar(movimiento);
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Envia un movimiento. Lanza TimeoutException si la nube no respondio, para que el Sincronizador no siga esperando. */
    boolean enviar(MovimientoEntity movimiento) throws TimeoutException {
        if (!conexion.hay()) {
            return false;
        }
        try {
            Espera.llamar((Resultado<Void> r) -> remoto.guardarMovimiento(movimiento, r));
        } catch (TimeoutException e) {
            throw e;
        } catch (Exception e) {
            return false;
        }
        MovimientoEntity actual = dao.buscar(movimiento.id);
        if (actual != null) {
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
