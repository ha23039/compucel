package sv.edu.ues.dam235.compucel.datos.reportes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;

/** TEC-02: numeros de un tecnico en un periodo (completadas, tiempo promedio, repuestos usados). */
public final class EstadisticasTecnico {

    public final int completadas;
    public final double horasPromedio;
    public final double ingresos;
    public final int repuestosUsados;
    /** Ordenes En progreso ahora mismo (no depende del periodo). */
    public final int enCurso;

    private EstadisticasTecnico(int completadas, double horasPromedio, double ingresos, int repuestosUsados, int enCurso) {
        this.completadas = completadas;
        this.horasPromedio = horasPromedio;
        this.ingresos = ingresos;
        this.repuestosUsados = repuestosUsados;
        this.enCurso = enCurso;
    }

    /** Recibe solo las ordenes del tecnico y las lineas de repuestos de esas ordenes. */
    public static EstadisticasTecnico calcular(List<OrdenEntity> ordenes, List<OrdenRepuestoEntity> lineas, Rango rango) {
        int completadas = 0;
        int enCurso = 0;
        double milisegundos = 0;
        double ingresos = 0;
        Set<String> canceladas = new HashSet<>();
        for (OrdenEntity o : ordenes) {
            OrdenEntity.Estado estado = o.estadoActual();
            if (estado == OrdenEntity.Estado.EN_PROGRESO) {
                enCurso++;
            } else if (estado == OrdenEntity.Estado.CANCELADA) {
                canceladas.add(o.id);
            } else if (estado == OrdenEntity.Estado.COMPLETADA && rango.contiene(o.momentoDeCierre())) {
                completadas++;
                milisegundos += Math.max(0, o.momentoDeCierre() - o.creadaEn);
                ingresos += o.cotizacion;
            }
        }
        int repuestos = 0;
        for (OrdenRepuestoEntity l : lineas) {
            // Las unidades de una orden cancelada volvieron al inventario
            if (!canceladas.contains(l.ordenId) && rango.contiene(l.fecha)) {
                repuestos += l.cantidad;
            }
        }
        double horas = completadas == 0 ? 0 : milisegundos / completadas / 3600000.0;
        return new EstadisticasTecnico(completadas, horas, ingresos, repuestos, enCurso);
    }
}
