package sv.edu.ues.dam235.compucel.datos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import sv.edu.ues.dam235.compucel.datos.local.ClienteEntity;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.datos.local.UsuarioEntity;
import sv.edu.ues.dam235.compucel.datos.local.ServicioEntity;
import sv.edu.ues.dam235.compucel.datos.remoto.RemotoDatos;

/** Nube en memoria para las pruebas. Puede fallar o no responder nunca. */
public class RemotoFalso implements RemotoDatos {

    public final Map<String, Map<String, Object>> usuarios = new ConcurrentHashMap<>();
    public final Map<String, Map<String, Object>> clientes = new ConcurrentHashMap<>();
    public final Map<String, Map<String, Object>> repuestos = new ConcurrentHashMap<>();
    public final Map<String, Map<String, Object>> tecnicos = new ConcurrentHashMap<>();
    public final Map<String, Map<String, Object>> movimientos = new ConcurrentHashMap<>();
    public final Map<String, Map<String, Object>> ordenes = new ConcurrentHashMap<>();
    public final Map<String, Map<String, Object>> lineasOrden = new ConcurrentHashMap<>();
    public final Map<String, Map<String, Object>> servicios = new ConcurrentHashMap<>();
    public volatile boolean fallar;
    public volatile boolean noResponder;
    public volatile int escriturasCliente;

    @Override
    public void guardarServicio(ServicioEntity servicio, Resultado<Void> resultado) {
        if (responder(resultado)) {
            servicios.put(servicio.id, servicio.toMap());
            resultado.exito(null);
        }
    }

    @Override
    public void eliminarServicio(String id, Resultado<Void> resultado) {
        if (responder(resultado)) {
            servicios.remove(id);
            resultado.exito(null);
        }
    }

    @Override
    public void listarServicios(Resultado<List<ServicioEntity>> resultado) {
        if (responder(resultado)) {
            List<ServicioEntity> lista = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> e : servicios.entrySet()) {
                lista.add(ServicioEntity.fromMap(e.getKey(), e.getValue()));
            }
            resultado.exito(lista);
        }
    }

    private boolean responder(Resultado<?> resultado) {
        if (noResponder) {
            return false;
        }
        if (fallar) {
            resultado.error(new Exception("Servidor no disponible"));
            return false;
        }
        return true;
    }

    @Override
    public void guardarUsuario(UsuarioEntity usuario, Resultado<Void> resultado) {
        if (responder(resultado)) {
            usuarios.put(usuario.correo, usuario.toMap());
            resultado.exito(null);
        }
    }

    @Override
    public void buscarUsuario(String correo, Resultado<UsuarioEntity> resultado) {
        if (responder(resultado)) {
            Map<String, Object> datos = usuarios.get(correo);
            resultado.exito(datos == null ? null : UsuarioEntity.fromMap(datos));
        }
    }

    @Override
    public void guardarCliente(ClienteEntity cliente, Resultado<Void> resultado) {
        if (responder(resultado)) {
            clientes.put(cliente.id, cliente.toMap());
            escriturasCliente++;
            resultado.exito(null);
        }
    }

    @Override
    public void eliminarCliente(String id, Resultado<Void> resultado) {
        if (responder(resultado)) {
            clientes.remove(id);
            resultado.exito(null);
        }
    }

    @Override
    public void listarClientes(Resultado<List<ClienteEntity>> resultado) {
        if (responder(resultado)) {
            List<ClienteEntity> lista = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> e : clientes.entrySet()) {
                lista.add(ClienteEntity.fromMap(e.getKey(), e.getValue()));
            }
            resultado.exito(lista);
        }
    }

    @Override
    public void guardarRepuesto(RepuestoEntity repuesto, Resultado<Void> resultado) {
        if (responder(resultado)) {
            repuestos.put(repuesto.id, repuesto.toMap());
            resultado.exito(null);
        }
    }

    @Override
    public void eliminarRepuesto(String id, Resultado<Void> resultado) {
        if (responder(resultado)) {
            repuestos.remove(id);
            resultado.exito(null);
        }
    }

    @Override
    public void listarRepuestos(Resultado<List<RepuestoEntity>> resultado) {
        if (responder(resultado)) {
            List<RepuestoEntity> lista = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> e : repuestos.entrySet()) {
                lista.add(RepuestoEntity.fromMap(e.getKey(), e.getValue()));
            }
            resultado.exito(lista);
        }
    }

    @Override
    public void guardarTecnico(TecnicoEntity tecnico, Resultado<Void> resultado) {
        if (responder(resultado)) {
            tecnicos.put(tecnico.id, tecnico.toMap());
            resultado.exito(null);
        }
    }

    @Override
    public void listarTecnicos(Resultado<List<TecnicoEntity>> resultado) {
        if (responder(resultado)) {
            List<TecnicoEntity> lista = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> e : tecnicos.entrySet()) {
                lista.add(TecnicoEntity.fromMap(e.getKey(), e.getValue()));
            }
            resultado.exito(lista);
        }
    }

    @Override
    public void buscarTecnico(String id, Resultado<TecnicoEntity> resultado) {
        if (responder(resultado)) {
            Map<String, Object> datos = tecnicos.get(id);
            resultado.exito(datos == null ? null : TecnicoEntity.fromMap(id, datos));
        }
    }

    @Override
    public void guardarMovimiento(MovimientoEntity movimiento, Resultado<Void> resultado) {
        if (responder(resultado)) {
            movimientos.put(movimiento.id, movimiento.toMap());
            resultado.exito(null);
        }
    }

    @Override
    public void listarMovimientos(Resultado<List<MovimientoEntity>> resultado) {
        if (responder(resultado)) {
            List<MovimientoEntity> lista = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> e : movimientos.entrySet()) {
                lista.add(MovimientoEntity.fromMap(e.getKey(), e.getValue()));
            }
            resultado.exito(lista);
        }
    }

    @Override
    public void guardarOrden(OrdenEntity orden, Resultado<Void> resultado) {
        if (responder(resultado)) {
            ordenes.put(orden.id, orden.toMap());
            resultado.exito(null);
        }
    }

    @Override
    public void listarOrdenes(Resultado<List<OrdenEntity>> resultado) {
        if (responder(resultado)) {
            List<OrdenEntity> lista = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> e : ordenes.entrySet()) {
                lista.add(OrdenEntity.fromMap(e.getKey(), e.getValue()));
            }
            resultado.exito(lista);
        }
    }

    @Override
    public void listarOrdenesDeTecnico(String tecnicoId, Resultado<List<OrdenEntity>> resultado) {
        if (responder(resultado)) {
            List<OrdenEntity> lista = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> e : ordenes.entrySet()) {
                if (tecnicoId.equals(e.getValue().get("tecnicoId"))) {
                    lista.add(OrdenEntity.fromMap(e.getKey(), e.getValue()));
                }
            }
            resultado.exito(lista);
        }
    }

    @Override
    public void listarLineasDeOrdenes(List<String> ordenIds, Resultado<List<OrdenRepuestoEntity>> resultado) {
        if (responder(resultado)) {
            List<OrdenRepuestoEntity> lista = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> e : lineasOrden.entrySet()) {
                if (ordenIds.contains(e.getValue().get("ordenId"))) {
                    lista.add(OrdenRepuestoEntity.fromMap(e.getKey(), e.getValue()));
                }
            }
            resultado.exito(lista);
        }
    }

    @Override
    public void guardarLineaOrden(OrdenRepuestoEntity linea, Resultado<Void> resultado) {
        if (responder(resultado)) {
            lineasOrden.put(linea.id, linea.toMap());
            resultado.exito(null);
        }
    }

    @Override
    public void listarLineasOrden(Resultado<List<OrdenRepuestoEntity>> resultado) {
        if (responder(resultado)) {
            List<OrdenRepuestoEntity> lista = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> e : lineasOrden.entrySet()) {
                lista.add(OrdenRepuestoEntity.fromMap(e.getKey(), e.getValue()));
            }
            resultado.exito(lista);
        }
    }
}
