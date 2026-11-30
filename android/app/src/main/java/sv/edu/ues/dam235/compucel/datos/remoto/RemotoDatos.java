package sv.edu.ues.dam235.compucel.datos.remoto;

import java.util.List;

import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.local.ClienteEntity;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.datos.local.UsuarioEntity;
import sv.edu.ues.dam235.compucel.datos.local.ServicioEntity;

/**
 * Operaciones con la base de datos remota. Hoy la implementa Firestore;
 * en el proyecto final la implementara el cliente de la API REST de CompuCel.
 */
public interface RemotoDatos {

    void guardarUsuario(UsuarioEntity usuario, Resultado<Void> resultado);

    /** Devuelve null en exito si el usuario no existe. */
    void buscarUsuario(String correo, Resultado<UsuarioEntity> resultado);

    void guardarCliente(ClienteEntity cliente, Resultado<Void> resultado);

    void eliminarCliente(String id, Resultado<Void> resultado);

    void listarClientes(Resultado<List<ClienteEntity>> resultado);

    void guardarRepuesto(RepuestoEntity repuesto, Resultado<Void> resultado);

    void eliminarRepuesto(String id, Resultado<Void> resultado);

    void listarRepuestos(Resultado<List<RepuestoEntity>> resultado);

    /** Los tecnicos no se borran: se inactivan para conservar el historial. */
    void guardarTecnico(TecnicoEntity tecnico, Resultado<Void> resultado);

    void listarTecnicos(Resultado<List<TecnicoEntity>> resultado);

    /** Devuelve null en exito si el tecnico no existe. Un tecnico solo consulta su propia ficha. */
    void buscarTecnico(String id, Resultado<TecnicoEntity> resultado);

    /** El historial de movimientos solo se crea: un reenvio del mismo movimiento no lo cambia. */
    void guardarMovimiento(MovimientoEntity movimiento, Resultado<Void> resultado);

    void listarMovimientos(Resultado<List<MovimientoEntity>> resultado);

    /** Las ordenes no se borran: se cancelan. */
    void guardarOrden(OrdenEntity orden, Resultado<Void> resultado);

    void listarOrdenes(Resultado<List<OrdenEntity>> resultado);

    /** Solo las ordenes asignadas a un tecnico: su telefono no necesita bajar las de los demas. */
    void listarOrdenesDeTecnico(String tecnicoId, Resultado<List<OrdenEntity>> resultado);

    /** Los repuestos usados en una orden solo se crean, como los movimientos. */
    void guardarLineaOrden(OrdenRepuestoEntity linea, Resultado<Void> resultado);

    void listarLineasOrden(Resultado<List<OrdenRepuestoEntity>> resultado);

    /** Los repuestos usados solo de las ordenes indicadas. */
    void listarLineasDeOrdenes(List<String> ordenIds, Resultado<List<OrdenRepuestoEntity>> resultado);
    void guardarServicio(ServicioEntity servicio, Resultado<Void> resultado);

    void eliminarServicio(String id, Resultado<Void> resultado);

    void listarServicios(Resultado<List<ServicioEntity>> resultado);
}
