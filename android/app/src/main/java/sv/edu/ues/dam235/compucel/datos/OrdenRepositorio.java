package sv.edu.ues.dam235.compucel.datos;

import androidx.lifecycle.LiveData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeoutException;

import sv.edu.ues.dam235.compucel.datos.local.ClienteDao;
import sv.edu.ues.dam235.compucel.datos.local.ClienteEntity;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoDao;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenDao;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoDao;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoDao;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.datos.remoto.RemotoDatos;
import sv.edu.ues.dam235.compucel.util.Red;

/**
 * Ordenes de reparacion. Igual que el resto: primero se escribe en Room y despues se envia a la nube.
 * Aqui viven las reglas del negocio: transiciones de estado, tecnico elegible y uso de repuestos
 * (que descuenta stock y se devuelve al cancelar).
 */
public class OrdenRepositorio {

    private final OrdenDao dao;
    private final ClienteDao clienteDao;
    private final TecnicoDao tecnicoDao;
    private final RepuestoDao repuestoDao;
    private final RemotoDatos remoto;
    private final Red.ConexionDisponible conexion;
    private final Executor executor;
    private final RepuestoRepositorio repuestos;
    private final MovimientoRepositorio movimientos;

    public OrdenRepositorio(OrdenDao dao, ClienteDao clienteDao, TecnicoDao tecnicoDao, RepuestoDao repuestoDao,
                            MovimientoDao movimientoDao, RemotoDatos remoto, Red.ConexionDisponible conexion, Executor executor) {
        this.dao = dao;
        this.clienteDao = clienteDao;
        this.tecnicoDao = tecnicoDao;
        this.repuestoDao = repuestoDao;
        this.remoto = remoto;
        this.conexion = conexion;
        this.executor = executor;
        // Solo se usan para enviar; el trabajo ya corre en el executor de este objeto
        this.repuestos = new RepuestoRepositorio(repuestoDao, remoto, conexion, Runnable::run);
        this.movimientos = new MovimientoRepositorio(movimientoDao, repuestoDao, remoto, conexion, Runnable::run);
    }

    /**
     * ORD-03: crea la orden en estado Pendiente con el siguiente folio. Se leen del argumento el cliente,
     * la categoria, el dispositivo, la falla y la cotizacion; el resto lo pone el repositorio.
     */
    public void crear(OrdenEntity datos, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            ClienteEntity cliente = datos.clienteId == null ? null : clienteDao.buscar(datos.clienteId);
            if (cliente == null || cliente.eliminado || !cliente.activo) {
                resultado.error(new IllegalStateException("El cliente no existe o esta inactivo"));
                return;
            }
            String invalido = validar(datos);
            if (invalido != null) {
                resultado.error(new IllegalArgumentException(invalido));
                return;
            }
            datos.clienteNombre = cliente.nombre;
            datos.clienteTelefono = cliente.telefono;
            datos.numero = dao.ultimoNumero() + 1;
            datos.folio = OrdenEntity.formatoFolio(datos.numero);
            datos.estado = OrdenEntity.Estado.PENDIENTE.name();
            datos.tecnicoId = null;
            datos.tecnicoNombre = null;
            marcarPendiente(datos);
            dao.guardar(datos);
            resultado.exito(enviarSinEsperarMas(datos));
        });
    }

    /** ORD-04: edita cliente, dispositivo, falla y cotizacion de una orden que sigue abierta. */
    public void editar(OrdenEntity cambios, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            OrdenEntity orden = dao.buscar(cambios.id);
            if (orden == null) {
                resultado.error(new IllegalStateException("La orden ya no existe"));
                return;
            }
            if (orden.estadoActual().esFinal()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.ORDEN_FINAL));
                return;
            }
            String invalido = validar(cambios);
            if (invalido != null) {
                resultado.error(new IllegalArgumentException(invalido));
                return;
            }
            if (!cambios.clienteId.equals(orden.clienteId)) {
                ClienteEntity cliente = clienteDao.buscar(cambios.clienteId);
                if (cliente == null || cliente.eliminado || !cliente.activo) {
                    resultado.error(new IllegalStateException("El cliente no existe o esta inactivo"));
                    return;
                }
                orden.clienteId = cliente.id;
                orden.clienteNombre = cliente.nombre;
                orden.clienteTelefono = cliente.telefono;
            } else if (orden.clienteTelefono == null) {
                // Ordenes creadas antes de guardar el telefono: se completa al editarlas
                ClienteEntity cliente = clienteDao.buscar(orden.clienteId);
                orden.clienteTelefono = cliente == null ? null : cliente.telefono;
            }
            orden.categoria = cambios.categoria;
            orden.dispositivo = cambios.dispositivo;
            orden.falla = cambios.falla;
            orden.cotizacion = cambios.cotizacion;
            // Si la categoria cambio, el tecnico asignado puede ya no ser adecuado: se quita para reasignar
            if (orden.tieneTecnico()) {
                TecnicoEntity actual = tecnicoDao.buscar(orden.tecnicoId);
                if (actual == null || !actual.listaEspecialidades().contains(orden.categoria)) {
                    orden.tecnicoId = null;
                    orden.tecnicoNombre = null;
                }
            }
            marcarPendiente(orden);
            dao.guardar(orden);
            resultado.exito(enviarSinEsperarMas(orden));
        });
    }

    /** ORD-06: asigna (o reasigna) un tecnico disponible con la especialidad de la categoria de la orden. */
    public void asignarTecnico(String ordenId, String tecnicoId, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            OrdenEntity orden = dao.buscar(ordenId);
            TecnicoEntity tecnico = tecnicoDao.buscar(tecnicoId);
            if (orden == null || tecnico == null) {
                resultado.error(new IllegalStateException("La orden o el tecnico ya no existen"));
                return;
            }
            if (orden.estadoActual().esFinal()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.ORDEN_FINAL));
                return;
            }
            if (orden.motivoNoElegible(tecnico) != null) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.TECNICO_NO_ELEGIBLE));
                return;
            }
            orden.tecnicoId = tecnico.id;
            orden.tecnicoNombre = tecnico.nombre;
            marcarPendiente(orden);
            dao.guardar(orden);
            resultado.exito(enviarSinEsperarMas(orden));
        });
    }

    /**
     * ORD-05: cambia el estado respetando las transiciones. Para pasar a En progreso la orden necesita tecnico.
     * Al cancelar, los repuestos usados vuelven al inventario. El resultado dice si todo llego a la nube.
     * El Tecnico solo inicia y completa sus propias ordenes (SIN_PERMISO en cualquier otro caso).
     */
    public void cambiarEstado(String ordenId, OrdenEntity.Estado destino, Actor actor, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            OrdenEntity orden = dao.buscar(ordenId);
            if (orden == null) {
                resultado.error(new IllegalStateException("La orden ya no existe"));
                return;
            }
            if (!Permisos.puedeCambiarEstado(actor, orden, destino)) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_PERMISO));
                return;
            }
            OrdenEntity.Estado actual = orden.estadoActual();
            if (actual.esFinal()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.ORDEN_FINAL));
                return;
            }
            if (!actual.puedePasarA(destino)) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.TRANSICION_INVALIDA));
                return;
            }
            if (destino == OrdenEntity.Estado.EN_PROGRESO && !orden.tieneTecnico()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_TECNICO));
                return;
            }
            orden.estado = destino.name();
            marcarPendiente(orden);
            if (destino.esFinal()) {
                orden.cerradaEn = orden.actualizadoEn;
            }
            if (destino != OrdenEntity.Estado.CANCELADA) {
                dao.guardar(orden);
                resultado.exito(enviarSinEsperarMas(orden));
                return;
            }
            List<MovimientoEntity> entradas = dao.cancelar(orden, actor.correo);
            boolean todo = enviarSinEsperarMas(orden);
            for (MovimientoEntity entrada : entradas) {
                todo &= enviarMovimientoYRepuesto(entrada);
            }
            resultado.exito(todo);
        });
    }

    /**
     * ORD-07: usa un repuesto en la orden y descuenta el stock. Falla con STOCK_INSUFICIENTE si no alcanza.
     * El Tecnico solo lo hace en sus propias ordenes (Q-05).
     */
    public void agregarRepuesto(String ordenId, String repuestoId, int cantidad, Actor actor, Resultado<Boolean> resultado) {
        trabajo(resultado, () -> {
            if (cantidad <= 0) {
                resultado.error(new IllegalArgumentException("La cantidad debe ser mayor que cero"));
                return;
            }
            OrdenEntity orden = dao.buscar(ordenId);
            RepuestoEntity repuesto = repuestoDao.buscar(repuestoId);
            if (orden == null || repuesto == null || repuesto.eliminado) {
                resultado.error(new IllegalStateException("La orden o el repuesto ya no existen"));
                return;
            }
            if (!Permisos.puedeAgregarRepuesto(actor, orden)) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_PERMISO));
                return;
            }
            if (orden.estadoActual().esFinal()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.ORDEN_FINAL));
                return;
            }
            OrdenRepuestoEntity linea = OrdenRepuestoEntity.nueva(orden.id, repuesto, cantidad);
            MovimientoEntity salida = MovimientoEntity.nuevo(repuesto.id, MovimientoEntity.Tipo.SALIDA_ORDEN,
                    cantidad, orden.folio, actor.correo);
            if (!dao.agregarRepuesto(linea, salida)) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.STOCK_INSUFICIENTE));
                return;
            }
            boolean todo = enviarSinEsperarMas(linea);
            todo &= enviarMovimientoYRepuesto(salida);
            resultado.exito(todo);
        });
    }

    /** Trae ordenes y repuestos usados de la nube sin pisar lo que tiene cambios pendientes en el telefono. */
    public void refrescarDesdeNube(Resultado<Integer> resultado) {
        trabajo(resultado, () -> {
            if (!conexion.hay()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_CONEXION));
                return;
            }
            try {
                List<OrdenEntity> nube = Espera.llamar((Resultado<List<OrdenEntity>> r) -> remoto.listarOrdenes(r));
                int nuevos = integrar(nube);
                List<OrdenRepuestoEntity> lineas = Espera.llamar((Resultado<List<OrdenRepuestoEntity>> r) -> remoto.listarLineasOrden(r));
                integrarLineas(lineas);
                resultado.exito(nuevos);
            } catch (Exception e) {
                resultado.error(e);
            }
        });
    }

    /**
     * MIS-01: igual que refrescarDesdeNube pero solo con las ordenes asignadas al tecnico y sus repuestos,
     * para que su telefono no baje las ordenes de los demas.
     */
    public void refrescarDeTecnico(String tecnicoId, Resultado<Integer> resultado) {
        trabajo(resultado, () -> {
            if (!conexion.hay()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_CONEXION));
                return;
            }
            try {
                List<OrdenEntity> nube = Espera.llamar((Resultado<List<OrdenEntity>> r) -> remoto.listarOrdenesDeTecnico(tecnicoId, r));
                int nuevos = integrar(nube);
                List<String> ids = new ArrayList<>();
                for (OrdenEntity o : nube) {
                    ids.add(o.id);
                }
                List<OrdenRepuestoEntity> lineas = Espera.llamar((Resultado<List<OrdenRepuestoEntity>> r) -> remoto.listarLineasDeOrdenes(ids, r));
                integrarLineas(lineas);
                soltarReasignadas(tecnicoId, new HashSet<>(ids));
                resultado.exito(nuevos);
            } catch (Exception e) {
                resultado.error(e);
            }
        });
    }

    // Guarda las ordenes nuevas y las mas recientes sin pisar lo que tiene cambios pendientes; devuelve cuantas son nuevas
    private int integrar(List<OrdenEntity> nube) {
        int nuevos = 0;
        for (OrdenEntity deLaNube : nube) {
            OrdenEntity local = dao.buscar(deLaNube.id);
            if (local == null) {
                dao.guardar(deLaNube);
                nuevos++;
            } else if (!EstadoSync.PENDIENTE.equals(local.estadoSync) && deLaNube.actualizadoEn > local.actualizadoEn) {
                dao.guardar(deLaNube);
            }
        }
        return nuevos;
    }

    // Una orden que el administrador quito o reasigno deja de ser del tecnico: sale de su telefono (la nube la conserva)
    private void soltarReasignadas(String tecnicoId, Set<String> enLaNube) {
        for (OrdenEntity local : dao.sincronizadasDeTecnico(tecnicoId)) {
            if (enLaNube.contains(local.id)) {
                continue;
            }
            boolean lineasPendientes = false;
            for (OrdenRepuestoEntity linea : dao.lineasDe(local.id)) {
                lineasPendientes |= EstadoSync.PENDIENTE.equals(linea.estadoSync);
            }
            if (!lineasPendientes) {
                dao.quitarLineas(local.id);
                dao.quitar(local.id);
            }
        }
    }

    private void integrarLineas(List<OrdenRepuestoEntity> lineas) {
        for (OrdenRepuestoEntity linea : lineas) {
            if (dao.buscarLinea(linea.id) == null) {
                dao.insertarLinea(linea);
            }
        }
    }

    /** estado null muestra todas; sinAsignar deja solo las abiertas sin tecnico (ORD-01). */
    public LiveData<List<OrdenEntity>> lista(String texto, OrdenEntity.Estado estado, boolean sinAsignar) {
        return dao.observarLista(texto == null ? "" : texto.trim(), estado == null ? "" : estado.name(), sinAsignar);
    }

    /** MIS-01: ordenes asignadas a un tecnico; estado null muestra todas. */
    public LiveData<List<OrdenEntity>> listaDeTecnico(String tecnicoId, String texto, OrdenEntity.Estado estado) {
        return dao.observarListaDeTecnico(tecnicoId, texto == null ? "" : texto.trim(), estado == null ? "" : estado.name());
    }

    /** TEC-02: repuestos usados en las ordenes del tecnico. */
    public LiveData<List<OrdenRepuestoEntity>> lineasDeTecnico(String tecnicoId) {
        return dao.observarLineasDeTecnico(tecnicoId);
    }

    /** CLI-02: historial de ordenes del cliente (de la mas nueva a la mas vieja). */
    public LiveData<List<OrdenEntity>> deCliente(String clienteId) {
        return dao.observarDeCliente(clienteId);
    }

    public LiveData<Integer> cuantasDeTecnico(String tecnicoId, OrdenEntity.Estado estado) {
        return dao.observarCuantasDeTecnico(tecnicoId, estado.name());
    }

    public LiveData<OrdenEntity> observar(String id) {
        return dao.observar(id);
    }

    public LiveData<List<OrdenRepuestoEntity>> repuestosDe(String ordenId) {
        return dao.observarLineas(ordenId);
    }

    public LiveData<Integer> pendientes() {
        return dao.observarPendientes();
    }

    public LiveData<Integer> comprometido() {
        return dao.observarComprometido();
    }

    public LiveData<Integer> comprometidoDe(String repuestoId) {
        return dao.observarComprometidoDe(repuestoId);
    }

    /** INV-04: cuantas ordenes abiertas usan el repuesto, para avisar antes de eliminarlo. */
    public void abiertasConRepuesto(String repuestoId, Resultado<Integer> resultado) {
        trabajo(resultado, () -> resultado.exito(dao.contarAbiertasConRepuesto(repuestoId)));
    }

    /** TEC-04: cuantas ordenes en progreso tiene el tecnico, para avisar antes de inactivarlo. */
    public void enProgresoDeTecnico(String tecnicoId, Resultado<Integer> resultado) {
        trabajo(resultado, () -> resultado.exito(dao.contarEnProgresoDeTecnico(tecnicoId)));
    }

    public LiveData<Integer> sinAsignar() {
        return dao.observarSinAsignar();
    }

    public LiveData<Integer> cuantas(OrdenEntity.Estado estado) {
        return dao.observarCuantas(estado.name());
    }

    private static String validar(OrdenEntity o) {
        if (o.dispositivo == null || o.dispositivo.trim().isEmpty()) {
            return "Falta el dispositivo";
        }
        if (o.falla == null || o.falla.trim().isEmpty()) {
            return "Falta la falla reportada";
        }
        if (o.categoria == null || !java.util.Arrays.asList(TecnicoEntity.ESPECIALIDADES).contains(o.categoria)) {
            return "Categoria no valida";
        }
        if (o.cotizacion < 0 || Double.isNaN(o.cotizacion)) {
            return "La cotizacion no puede ser negativa";
        }
        o.dispositivo = o.dispositivo.trim();
        o.falla = o.falla.trim();
        return null;
    }

    private static void marcarPendiente(OrdenEntity orden) {
        orden.estadoSync = EstadoSync.PENDIENTE;
        orden.actualizadoEn = System.currentTimeMillis();
    }

    private boolean enviarSinEsperarMas(OrdenEntity orden) {
        try {
            return enviar(orden);
        } catch (TimeoutException e) {
            return false;
        }
    }

    private boolean enviarSinEsperarMas(OrdenRepuestoEntity linea) {
        try {
            return enviar(linea);
        } catch (TimeoutException e) {
            return false;
        }
    }

    private boolean enviarMovimientoYRepuesto(MovimientoEntity movimiento) {
        boolean enviado;
        try {
            enviado = movimientos.enviar(movimiento);
            RepuestoEntity repuesto = repuestoDao.buscar(movimiento.repuestoId);
            enviado &= repuesto != null && repuestos.enviar(repuesto);
        } catch (TimeoutException e) {
            return false;
        }
        return enviado;
    }

    /** Envia una orden. Lanza TimeoutException si la nube no respondio, para que el Sincronizador no siga esperando. */
    boolean enviar(OrdenEntity orden) throws TimeoutException {
        if (!conexion.hay()) {
            return false;
        }
        try {
            Espera.llamar((Resultado<Void> r) -> remoto.guardarOrden(orden, r));
        } catch (TimeoutException e) {
            throw e;
        } catch (Exception e) {
            return false;
        }
        OrdenEntity actual = dao.buscar(orden.id);
        // Si cambio mientras se enviaba, sigue pendiente y se reenvia despues
        if (actual != null && actual.actualizadoEn == orden.actualizadoEn) {
            actual.estadoSync = EstadoSync.SINCRONIZADO;
            dao.guardar(actual);
        }
        return true;
    }

    boolean enviar(OrdenRepuestoEntity linea) throws TimeoutException {
        if (!conexion.hay()) {
            return false;
        }
        try {
            Espera.llamar((Resultado<Void> r) -> remoto.guardarLineaOrden(linea, r));
        } catch (TimeoutException e) {
            throw e;
        } catch (Exception e) {
            return false;
        }
        OrdenRepuestoEntity actual = dao.buscarLinea(linea.id);
        if (actual != null) {
            actual.estadoSync = EstadoSync.SINCRONIZADO;
            dao.guardarLinea(actual);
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
