package sv.edu.ues.dam235.compucel.datos;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeoutException;

import sv.edu.ues.dam235.compucel.datos.local.ClienteDao;
import sv.edu.ues.dam235.compucel.datos.local.ClienteEntity;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoDao;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenDao;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoDao;
import sv.edu.ues.dam235.compucel.datos.local.ServicioDao;
import sv.edu.ues.dam235.compucel.datos.local.ServicioEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoDao;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.datos.local.UsuarioDao;
import sv.edu.ues.dam235.compucel.datos.local.UsuarioEntity;
import sv.edu.ues.dam235.compucel.datos.remoto.RemotoDatos;
import sv.edu.ues.dam235.compucel.util.Red;

/** Reenvia a la nube todo lo que quedo PENDIENTE (se usa desde Perfil y Sincronizacion). */
public class Sincronizador {

    private final UsuarioDao usuarioDao;
    private final ClienteDao clienteDao;
    private final RepuestoDao repuestoDao;
    private final TecnicoDao tecnicoDao;
    private final MovimientoDao movimientoDao;
    private final OrdenDao ordenDao;
    private final ServicioDao servicioDao;
    private final UsuarioRepositorio usuarios;
    private final ClienteRepositorio clientes;
    private final RepuestoRepositorio repuestos;
    private final TecnicoRepositorio tecnicos;
    private final MovimientoRepositorio movimientos;
    private final OrdenRepositorio ordenes;
    private final ServicioRepositorio servicios;
    private final Red.ConexionDisponible conexion;
    private final Executor executor;

    public Sincronizador(UsuarioDao usuarioDao, ClienteDao clienteDao, RepuestoDao repuestoDao, TecnicoDao tecnicoDao,
                         MovimientoDao movimientoDao, OrdenDao ordenDao, ServicioDao servicioDao, RemotoDatos remoto, Red.ConexionDisponible conexion, Executor executor) {
        this.usuarioDao = usuarioDao;
        this.clienteDao = clienteDao;
        this.repuestoDao = repuestoDao;
        this.tecnicoDao = tecnicoDao;
        this.movimientoDao = movimientoDao;
        this.ordenDao = ordenDao;
        this.servicioDao = servicioDao;
        this.conexion = conexion;
        this.executor = executor;
        // Se usan solo para enviar; el trabajo ya corre en el executor de este objeto
        this.usuarios = new UsuarioRepositorio(usuarioDao, remoto, conexion, Runnable::run);
        this.clientes = new ClienteRepositorio(clienteDao, remoto, conexion, Runnable::run);
        this.repuestos = new RepuestoRepositorio(repuestoDao, remoto, conexion, Runnable::run);
        this.tecnicos = new TecnicoRepositorio(tecnicoDao, remoto, conexion, Runnable::run);
        this.movimientos = new MovimientoRepositorio(movimientoDao, repuestoDao, remoto, conexion, Runnable::run);
        this.ordenes = new OrdenRepositorio(ordenDao, clienteDao, tecnicoDao, repuestoDao, movimientoDao, remoto, conexion, Runnable::run);
        this.servicios = new ServicioRepositorio(servicioDao, remoto, conexion, Runnable::run);
    }

    public void sincronizarTodo(Resultado<ResumenSync> resultado) {
        executor.execute(() -> {
            if (!conexion.hay()) {
                resultado.error(new ErrorNegocio(ErrorNegocio.Tipo.SIN_CONEXION));
                return;
            }
            ResumenSync resumen = new ResumenSync();
            List<UsuarioEntity> usuariosPendientes = usuarioDao.pendientes();
            List<ClienteEntity> clientesPendientes = clienteDao.pendientes();
            List<RepuestoEntity> repuestosPendientes = repuestoDao.pendientes();
            List<TecnicoEntity> tecnicosPendientes = tecnicoDao.pendientes();
            List<MovimientoEntity> movimientosPendientes = movimientoDao.pendientes();
            List<OrdenEntity> ordenesPendientes = ordenDao.pendientes();
            List<OrdenRepuestoEntity> lineasPendientes = ordenDao.lineasPendientes();
            List<ServicioEntity> serviciosPendientes = servicioDao.pendientes();
            int total = usuariosPendientes.size() + clientesPendientes.size() + repuestosPendientes.size()
                    + tecnicosPendientes.size() + movimientosPendientes.size() + ordenesPendientes.size()
                    + lineasPendientes.size() + serviciosPendientes.size();
            try {
                for (UsuarioEntity usuario : usuariosPendientes) {
                    if (usuarios.enviar(usuario)) {
                        resumen.enviados++;
                    } else {
                        fallo(resumen, "Perfil de " + usuario.correo);
                    }
                }
                for (ClienteEntity cliente : clientesPendientes) {
                    if (clientes.enviar(cliente)) {
                        resumen.enviados++;
                    } else {
                        fallo(resumen, "Cliente " + cliente.nombre);
                    }
                }
                for (RepuestoEntity repuesto : repuestosPendientes) {
                    if (repuestos.enviar(repuesto)) {
                        resumen.enviados++;
                    } else {
                        fallo(resumen, "Repuesto " + repuesto.codigo);
                    }
                }
                for (TecnicoEntity tecnico : tecnicosPendientes) {
                    if (tecnicos.enviar(tecnico)) {
                        resumen.enviados++;
                    } else {
                        fallo(resumen, "Tecnico " + tecnico.nombre);
                    }
                }
                for (MovimientoEntity movimiento : movimientosPendientes) {
                    if (movimientos.enviar(movimiento)) {
                        resumen.enviados++;
                    } else {
                        fallo(resumen, "Movimiento de stock");
                    }
                }
                for (OrdenEntity orden : ordenesPendientes) {
                    if (ordenes.enviar(orden)) {
                        resumen.enviados++;
                    } else {
                        fallo(resumen, "Orden " + orden.folio);
                    }
                }
                for (OrdenRepuestoEntity linea : lineasPendientes) {
                    if (ordenes.enviar(linea)) {
                        resumen.enviados++;
                    } else {
                        fallo(resumen, "Repuesto de la orden");
                    }
                }
                for (ServicioEntity servicio : serviciosPendientes) {
                    if (servicios.enviar(servicio)) {
                        resumen.enviados++;
                    } else {
                        fallo(resumen, "Servicio " + servicio.nombre);
                    }
                }
            } catch (TimeoutException e) {
                // La nube no responde: no tiene sentido esperar 15 s por cada pendiente que falta
                resumen.fallidos = total - resumen.enviados;
                resumen.errores.add("Sin respuesta del servidor: no se pudo enviar");
            }
            resultado.exito(resumen);
        });
    }

    private static void fallo(ResumenSync resumen, String que) {
        resumen.fallidos++;
        resumen.errores.add(que + ": no se pudo enviar");
    }
}
