package sv.edu.ues.dam235.compucel.datos;

import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;

/**
 * Matriz de permisos del PRD (seccion 2.2) para lo que el Tecnico si puede tocar. Todo lo demas
 * (clientes, tecnicos, reportes, crear/editar/cancelar/asignar ordenes, editar inventario) es solo del Administrador.
 */
public final class Permisos {

    private Permisos() {
    }

    /** El Administrador ve todas las ordenes; el Tecnico solo las asignadas a el. */
    public static boolean puedeVer(Actor actor, OrdenEntity orden) {
        return actor.esAdmin() || esSuya(actor, orden);
    }

    /**
     * Administrador: cualquier transicion valida. Tecnico: iniciar y completar sus propias ordenes;
     * cancelar solo lo hace el Administrador (Q-11).
     */
    public static boolean puedeCambiarEstado(Actor actor, OrdenEntity orden, OrdenEntity.Estado destino) {
        if (actor.esAdmin()) {
            return true;
        }
        return esSuya(actor, orden)
                && (destino == OrdenEntity.Estado.EN_PROGRESO || destino == OrdenEntity.Estado.COMPLETADA);
    }

    /** Q-05: el Tecnico tambien agrega repuestos, pero solo a sus ordenes. */
    public static boolean puedeAgregarRepuesto(Actor actor, OrdenEntity orden) {
        return actor.esAdmin() || esSuya(actor, orden);
    }

    private static boolean esSuya(Actor actor, OrdenEntity orden) {
        return actor.tecnicoId != null && !actor.tecnicoId.isEmpty() && actor.tecnicoId.equals(orden.tecnicoId);
    }
}
