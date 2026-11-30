package sv.edu.ues.dam235.compucel.datos.reportes;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;

public class EstadisticasTecnicoTest {

    private static final TimeZone ZONA = TimeZone.getTimeZone("America/El_Salvador");
    private static final long HORA = 3600000L;
    private static final Rango NOVIEMBRE = new Rango(fecha(2026, 11, 1, 0), fecha(2026, 11, 30, 23));

    private static long fecha(int anio, int mes, int dia, int hora) {
        Calendar c = Calendar.getInstance(ZONA);
        c.clear();
        c.set(anio, mes - 1, dia, hora, 0, 0);
        return c.getTimeInMillis();
    }

    private static OrdenEntity orden(OrdenEntity.Estado estado, double cotizacion, long creada, long cerrada) {
        OrdenEntity o = OrdenEntity.nueva("admin");
        o.estado = estado.name();
        o.cotizacion = cotizacion;
        o.creadaEn = creada;
        o.cerradaEn = cerrada;
        o.tecnicoId = "t-1";
        return o;
    }

    private static OrdenRepuestoEntity linea(OrdenEntity o, int cantidad, long fecha) {
        OrdenRepuestoEntity l = new OrdenRepuestoEntity();
        l.ordenId = o.id;
        l.cantidad = cantidad;
        l.fecha = fecha;
        return l;
    }

    @Test
    public void cuentaCompletadasDelPeriodoConTiempoPromedioEIngresos() {
        long t = fecha(2026, 11, 10, 8);
        OrdenEntity a = orden(OrdenEntity.Estado.COMPLETADA, 40, t, t + 2 * HORA);
        OrdenEntity b = orden(OrdenEntity.Estado.COMPLETADA, 60, t, t + 4 * HORA);
        OrdenEntity fuera = orden(OrdenEntity.Estado.COMPLETADA, 99, fecha(2026, 10, 2, 8), fecha(2026, 10, 2, 10));
        OrdenEntity abierta = orden(OrdenEntity.Estado.EN_PROGRESO, 30, t, 0);
        EstadisticasTecnico e = EstadisticasTecnico.calcular(Arrays.asList(a, b, fuera, abierta),
                Collections.<OrdenRepuestoEntity>emptyList(), NOVIEMBRE);
        assertEquals(2, e.completadas);
        assertEquals(3.0, e.horasPromedio, 0.0001);
        assertEquals(100.0, e.ingresos, 0.0001);
        assertEquals(1, e.enCurso);
    }

    @Test
    public void sinCompletadasElPromedioEsCero() {
        EstadisticasTecnico e = EstadisticasTecnico.calcular(Collections.<OrdenEntity>emptyList(),
                Collections.<OrdenRepuestoEntity>emptyList(), NOVIEMBRE);
        assertEquals(0, e.completadas);
        assertEquals(0.0, e.horasPromedio, 0.0001);
        assertEquals(0, e.repuestosUsados);
    }

    @Test
    public void sumaRepuestosUsadosEnElPeriodoSinContarOrdenesCanceladas() {
        long t = fecha(2026, 11, 10, 8);
        OrdenEntity activa = orden(OrdenEntity.Estado.EN_PROGRESO, 30, t, 0);
        OrdenEntity cancelada = orden(OrdenEntity.Estado.CANCELADA, 30, t, t + HORA);
        List<OrdenRepuestoEntity> lineas = Arrays.asList(
                linea(activa, 2, t), linea(activa, 3, fecha(2026, 10, 1, 8)), linea(cancelada, 5, t));
        EstadisticasTecnico e = EstadisticasTecnico.calcular(Arrays.asList(activa, cancelada), lineas, NOVIEMBRE);
        assertEquals(2, e.repuestosUsados);
    }
}
