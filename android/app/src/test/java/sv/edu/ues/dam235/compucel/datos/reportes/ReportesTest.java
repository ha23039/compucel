package sv.edu.ues.dam235.compucel.datos.reportes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;

public class ReportesTest {

    private static final TimeZone ZONA = TimeZone.getTimeZone("America/El_Salvador");
    private static final long HORA = 3600000L;

    private static long fecha(int anio, int mes, int dia, int hora) {
        Calendar c = Calendar.getInstance(ZONA);
        c.clear();
        c.set(anio, mes - 1, dia, hora, 0, 0);
        return c.getTimeInMillis();
    }

    private static OrdenEntity orden(String folio, OrdenEntity.Estado estado, double cotizacion, String categoria,
                                     String tecnico, long creada, long cerrada) {
        OrdenEntity o = OrdenEntity.nueva("admin");
        o.folio = folio;
        o.clienteNombre = "Ana";
        o.dispositivo = "Equipo";
        o.categoria = categoria;
        o.estado = estado.name();
        o.cotizacion = cotizacion;
        o.creadaEn = creada;
        o.cerradaEn = cerrada;
        if (tecnico != null) {
            o.tecnicoId = "t-" + tecnico;
            o.tecnicoNombre = tecnico;
        }
        return o;
    }

    private static final Rango NOVIEMBRE = new Rango(fecha(2026, 11, 1, 0), fecha(2026, 11, 30, 23));

    @Test
    public void rangoDeHoyCubreElDiaCompleto() {
        long ahora = fecha(2026, 11, 26, 15);
        Rango r = Rango.hoy(ahora, ZONA);
        assertTrue(r.contiene(fecha(2026, 11, 26, 0)));
        assertTrue(r.contiene(fecha(2026, 11, 26, 23)));
        assertTrue(!r.contiene(fecha(2026, 11, 25, 23)));
        assertTrue(!r.contiene(fecha(2026, 11, 27, 0)));
    }

    @Test
    public void sieteDiasYMesIncluyenSusExtremos() {
        long ahora = fecha(2026, 11, 26, 15);
        Rango siete = Rango.ultimosSieteDias(ahora, ZONA);
        assertTrue(siete.contiene(fecha(2026, 11, 20, 0)));
        assertTrue(!siete.contiene(fecha(2026, 11, 19, 23)));
        Rango mes = Rango.mes(ahora, ZONA);
        assertTrue(mes.contiene(fecha(2026, 11, 1, 0)));
        assertTrue(!mes.contiene(fecha(2026, 10, 31, 23)));
    }

    @Test
    public void rangoElegidoEnElSelectorIncluyeElUltimoDia() {
        // El selector de Material entrega medianoche UTC
        long desde = java.time.LocalDate.of(2026, 11, 10).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
        long hasta = java.time.LocalDate.of(2026, 11, 12).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
        Rango r = Rango.entreFechasUtc(desde, hasta, ZONA);
        assertTrue(r.contiene(fecha(2026, 11, 10, 0)));
        assertTrue(r.contiene(fecha(2026, 11, 12, 23)));
        assertTrue(!r.contiene(fecha(2026, 11, 13, 0)));
        assertTrue(!r.contiene(fecha(2026, 11, 9, 23)));
    }

    @Test
    public void porEstadoCuentaSoloLoCreadoEnElRango() {
        List<OrdenEntity> ordenes = Arrays.asList(
                orden("1", OrdenEntity.Estado.PENDIENTE, 0, "Celular", null, fecha(2026, 11, 5, 9), 0),
                orden("2", OrdenEntity.Estado.COMPLETADA, 10, "Celular", "Luis", fecha(2026, 11, 6, 9), fecha(2026, 11, 7, 9)),
                orden("3", OrdenEntity.Estado.COMPLETADA, 10, "Celular", "Luis", fecha(2026, 11, 6, 9), fecha(2026, 11, 7, 9)),
                orden("4", OrdenEntity.Estado.PENDIENTE, 0, "Celular", null, fecha(2026, 10, 5, 9), 0));
        Reporte r = Reportes.porEstado(ordenes, NOVIEMBRE);
        assertEquals("3", r.resumen.get(0).valor);
        assertEquals("1", r.filas.get(0).valor);
        assertEquals("2", r.filas.get(2).valor);
        assertEquals(2.0 / 3, r.filas.get(2).proporcion, 0.0001);
        assertEquals(4, r.filas.size());
    }

    @Test
    public void porEstadoSinOrdenesNoDivideEntreCero() {
        Reporte r = Reportes.porEstado(new ArrayList<>(), NOVIEMBRE);
        assertEquals("0", r.resumen.get(0).valor);
        assertEquals(0.0, r.filas.get(0).proporcion, 0.0);
    }

    @Test
    public void ingresosSoloCuentaCompletadasPorFechaDeCierre() {
        List<OrdenEntity> ordenes = Arrays.asList(
                orden("1", OrdenEntity.Estado.COMPLETADA, 40, "Celular", "Luis", fecha(2026, 10, 30, 9), fecha(2026, 11, 2, 10)),
                orden("2", OrdenEntity.Estado.COMPLETADA, 60, "Laptop", "Rosa", fecha(2026, 11, 1, 9), fecha(2026, 11, 2, 15)),
                orden("3", OrdenEntity.Estado.CANCELADA, 99, "Laptop", "Rosa", fecha(2026, 11, 1, 9), fecha(2026, 11, 3, 15)),
                orden("4", OrdenEntity.Estado.EN_PROGRESO, 99, "Laptop", "Rosa", fecha(2026, 11, 1, 9), 0),
                orden("5", OrdenEntity.Estado.COMPLETADA, 500, "Laptop", "Rosa", fecha(2026, 9, 1, 9), fecha(2026, 10, 3, 15)));
        Reporte porFecha = Reportes.ingresos(ordenes, NOVIEMBRE, Reportes.Agrupar.FECHA, ZONA);
        assertEquals("$100.00", porFecha.resumen.get(0).valor);
        assertEquals(1, porFecha.filas.size());
        assertEquals("2026-11-02", porFecha.filas.get(0).titulo);
        Reporte porTecnico = Reportes.ingresos(ordenes, NOVIEMBRE, Reportes.Agrupar.TECNICO, ZONA);
        assertEquals("Rosa", porTecnico.filas.get(0).titulo);
        assertEquals("$60.00", porTecnico.filas.get(0).valor);
        Reporte porCategoria = Reportes.ingresos(ordenes, NOVIEMBRE, Reportes.Agrupar.CATEGORIA, ZONA);
        assertEquals("Laptop", porCategoria.filas.get(0).titulo);
        assertEquals("60.00", porCategoria.csvFilas.get(0)[2]);
    }

    @Test
    public void ordenCompletadaAntiguaSinFechaDeCierreUsaLaUltimaModificacion() {
        OrdenEntity o = orden("1", OrdenEntity.Estado.COMPLETADA, 30, "Celular", "Luis", fecha(2026, 11, 1, 9), 0);
        o.actualizadoEn = fecha(2026, 11, 4, 9);
        Reporte r = Reportes.ingresos(Arrays.asList(o), NOVIEMBRE, Reportes.Agrupar.FECHA, ZONA);
        assertEquals("$30.00", r.resumen.get(0).valor);
    }

    private static OrdenRepuestoEntity linea(String ordenId, String repuestoId, String nombre, int cantidad, long fecha) {
        RepuestoEntity rep = RepuestoEntity.nuevo("admin");
        rep.id = repuestoId;
        rep.codigo = "C-" + repuestoId;
        rep.nombre = nombre;
        OrdenRepuestoEntity l = OrdenRepuestoEntity.nueva(ordenId, rep, cantidad);
        l.fecha = fecha;
        return l;
    }

    @Test
    public void repuestosUsadosSumaYOrdenaIgnorandoCanceladas() {
        OrdenEntity abierta = orden("1", OrdenEntity.Estado.PENDIENTE, 0, "Celular", null, fecha(2026, 11, 5, 9), 0);
        OrdenEntity cancelada = orden("2", OrdenEntity.Estado.CANCELADA, 0, "Celular", null, fecha(2026, 11, 5, 9), fecha(2026, 11, 6, 9));
        List<OrdenRepuestoEntity> lineas = Arrays.asList(
                linea(abierta.id, "a", "Pantalla", 2, fecha(2026, 11, 5, 10)),
                linea(abierta.id, "b", "Bateria", 5, fecha(2026, 11, 5, 10)),
                linea(abierta.id, "a", "Pantalla", 1, fecha(2026, 11, 8, 10)),
                linea(cancelada.id, "b", "Bateria", 50, fecha(2026, 11, 5, 11)),
                linea(abierta.id, "c", "Cable", 9, fecha(2026, 10, 5, 10)));
        Reporte r = Reportes.repuestosUsados(lineas, Arrays.asList(abierta, cancelada), NOVIEMBRE);
        assertEquals("8", r.resumen.get(0).valor);
        assertEquals(2, r.filas.size());
        assertEquals("1. Bateria", r.filas.get(0).titulo);
        assertEquals("5", r.filas.get(0).valor);
        assertEquals("2. Pantalla", r.filas.get(1).titulo);
        assertEquals("3", r.filas.get(1).valor);
    }

    @Test
    public void sinAsignarSoloAbiertasSinTecnicoLasMasViejasPrimero() {
        List<OrdenEntity> ordenes = Arrays.asList(
                orden("OR-2", OrdenEntity.Estado.PENDIENTE, 0, "Celular", null, fecha(2026, 11, 9, 9), 0),
                orden("OR-1", OrdenEntity.Estado.EN_PROGRESO, 0, "Celular", null, fecha(2026, 11, 3, 9), 0),
                orden("OR-3", OrdenEntity.Estado.PENDIENTE, 0, "Celular", "Luis", fecha(2026, 11, 4, 9), 0),
                orden("OR-4", OrdenEntity.Estado.CANCELADA, 0, "Celular", null, fecha(2026, 11, 2, 9), fecha(2026, 11, 3, 9)));
        Reporte r = Reportes.sinAsignar(ordenes, ZONA);
        assertEquals("2", r.resumen.get(0).valor);
        assertTrue(r.filas.get(0).titulo.startsWith("OR-1"));
        assertTrue(r.filas.get(0).ordenId != null);
    }

    @Test
    public void productividadPromediaElTiempoDeReparacion() {
        List<OrdenEntity> ordenes = Arrays.asList(
                orden("1", OrdenEntity.Estado.COMPLETADA, 20, "Celular", "Luis", fecha(2026, 11, 5, 8), fecha(2026, 11, 5, 10)),
                orden("2", OrdenEntity.Estado.COMPLETADA, 30, "Celular", "Luis", fecha(2026, 11, 6, 8), fecha(2026, 11, 6, 12)),
                orden("3", OrdenEntity.Estado.COMPLETADA, 100, "Laptop", "Rosa", fecha(2026, 11, 6, 8), fecha(2026, 11, 6, 9)),
                orden("4", OrdenEntity.Estado.EN_PROGRESO, 100, "Laptop", "Rosa", fecha(2026, 11, 6, 8), 0));
        TecnicoEntity luis = TecnicoEntity.nuevo("admin");
        luis.id = "t-Luis";
        luis.nombre = "Luis";
        Reporte r = Reportes.productividad(ordenes, Arrays.asList(luis), NOVIEMBRE);
        assertEquals("Luis", r.resumen.get(0).valor);
        assertEquals("3.00", r.csvFilas.get(0)[2]);
        assertEquals("50.00", r.csvFilas.get(0)[3]);
        assertEquals("Rosa", r.csvFilas.get(1)[0]);
        assertEquals(1.0, r.filas.get(0).proporcion, 0.0001);
        assertEquals(0.5, r.filas.get(1).proporcion, 0.0001);
    }

    @Test
    public void productividadSinOrdenesDiceNadie() {
        Reporte r = Reportes.productividad(new ArrayList<>(), new ArrayList<>(), NOVIEMBRE);
        assertEquals("—", r.resumen.get(0).valor);
        assertTrue(r.filas.isEmpty());
    }

    private static RepuestoEntity repuesto(String nombre, int stock) {
        RepuestoEntity r = RepuestoEntity.nuevo("admin");
        r.codigo = nombre.substring(0, 3).toUpperCase();
        r.nombre = nombre;
        r.categoria = "Cat";
        r.precio = 10;
        r.stock = stock;
        return r;
    }

    @Test
    public void inventarioClasificaYFiltraPorEstado() {
        List<RepuestoEntity> todos = Arrays.asList(repuesto("Pantalla", 12), repuesto("Bateria", 3), repuesto("Cable", 0),
                repuesto("Cargador", 4));
        Reporte r = Reportes.inventario(todos, null);
        assertEquals("1", r.resumen.get(0).valor);
        assertEquals("2", r.resumen.get(1).valor);
        assertEquals("1", r.resumen.get(2).valor);
        assertEquals(4, r.filas.size());
        assertEquals("Cable", r.filas.get(0).titulo);
        Reporte bajos = Reportes.inventario(todos, RepuestoEntity.Stock.BAJO);
        assertEquals(2, bajos.filas.size());
        assertEquals("Stock bajo", bajos.csvFilas.get(0)[5]);
    }

    @Test
    public void csvEscapaComasComillasYFormulas() {
        assertEquals("simple", Csv.celda("simple"));
        assertEquals("\"a,b\"", Csv.celda("a,b"));
        assertEquals("\"di \"\"hola\"\"\"", Csv.celda("di \"hola\""));
        assertEquals("'=SUMA(A1)", Csv.celda("=SUMA(A1)"));
        assertEquals("'@cmd", Csv.celda("@cmd"));
        assertEquals("", Csv.celda(null));
        String doc = Csv.documento(new String[]{"A", "B"}, Arrays.<String[]>asList(new String[]{"1", "x,y"}));
        assertEquals("﻿A,B\r\n1,\"x,y\"\r\n", doc);
    }
}
