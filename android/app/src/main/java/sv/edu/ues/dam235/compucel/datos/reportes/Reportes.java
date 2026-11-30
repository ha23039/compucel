package sv.edu.ues.dam235.compucel.datos.reportes;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;

/**
 * Calculo de los reportes REP-02 a REP-07 a partir de los datos locales. No toca la base ni Android:
 * recibe listas y devuelve un {@link Reporte}. El ingreso de una orden completada es su cotizacion (Q-04).
 */
public final class Reportes {

    public enum Agrupar { FECHA, TECNICO, CATEGORIA }

    private Reportes() {
    }

    static String dinero(double valor) {
        return String.format(Locale.US, "$%.2f", valor);
    }

    static String numero(double valor) {
        return String.format(Locale.US, "%.2f", valor);
    }

    private static double proporcion(double parte, double total) {
        return total <= 0 ? 0 : parte / total;
    }

    private static String nombreEstado(OrdenEntity.Estado e) {
        switch (e) {
            case EN_PROGRESO:
                return "En progreso";
            case COMPLETADA:
                return "Completada";
            case CANCELADA:
                return "Cancelada";
            default:
                return "Pendiente";
        }
    }

    private static Reporte.Rol rolEstado(OrdenEntity.Estado e) {
        switch (e) {
            case EN_PROGRESO:
                return Reporte.Rol.INFO;
            case COMPLETADA:
                return Reporte.Rol.EXITO;
            case CANCELADA:
                return Reporte.Rol.NEUTRO;
            default:
                return Reporte.Rol.ADVERTENCIA;
        }
    }

    /** REP-02: ordenes creadas en el rango, por estado. */
    public static Reporte porEstado(List<OrdenEntity> ordenes, Rango rango) {
        int[] conteo = new int[OrdenEntity.Estado.values().length];
        int total = 0;
        for (OrdenEntity o : ordenes) {
            if (rango.contiene(o.creadaEn)) {
                conteo[o.estadoActual().ordinal()]++;
                total++;
            }
        }
        Reporte r = new Reporte();
        r.resumen.add(new Reporte.Dato("Total de órdenes", String.valueOf(total)));
        r.csvEncabezado = new String[]{"Estado", "Órdenes", "Proporción (%)"};
        for (OrdenEntity.Estado e : OrdenEntity.Estado.values()) {
            int n = conteo[e.ordinal()];
            r.resumen.add(new Reporte.Dato(nombreEstado(e), String.valueOf(n)));
            r.filas.add(new Reporte.Fila(nombreEstado(e), null, String.valueOf(n), proporcion(n, total), rolEstado(e), null));
            r.csvFilas.add(new String[]{nombreEstado(e), String.valueOf(n), numero(proporcion(n, total) * 100)});
        }
        return r;
    }

    /** REP-03: ingresos de las ordenes completadas en el rango, agrupados por fecha, tecnico o categoria. */
    public static Reporte ingresos(List<OrdenEntity> ordenes, Rango rango, Agrupar agrupar, TimeZone zona) {
        SimpleDateFormat dia = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        dia.setTimeZone(zona);
        Map<String, double[]> grupos = new LinkedHashMap<>();
        double total = 0;
        List<OrdenEntity> validas = new ArrayList<>();
        for (OrdenEntity o : ordenes) {
            if (o.estadoActual() == OrdenEntity.Estado.COMPLETADA && rango.contiene(o.momentoDeCierre())) {
                validas.add(o);
            }
        }
        Collections.sort(validas, Comparator.comparingLong(OrdenEntity::momentoDeCierre));
        for (OrdenEntity o : validas) {
            String clave;
            switch (agrupar) {
                case TECNICO:
                    clave = o.tieneTecnico() ? o.tecnicoNombre : "Sin técnico";
                    break;
                case CATEGORIA:
                    clave = o.categoria == null ? "Sin categoría" : o.categoria;
                    break;
                default:
                    clave = dia.format(new Date(o.momentoDeCierre()));
                    break;
            }
            double[] g = grupos.get(clave);
            if (g == null) {
                g = new double[2];
                grupos.put(clave, g);
            }
            g[0] += o.cotizacion;
            g[1]++;
            total += o.cotizacion;
        }
        List<Map.Entry<String, double[]>> orden = new ArrayList<>(grupos.entrySet());
        if (agrupar != Agrupar.FECHA) {
            Collections.sort(orden, (a, b) -> Double.compare(b.getValue()[0], a.getValue()[0]));
        }
        Reporte r = new Reporte();
        r.resumen.add(new Reporte.Dato("Ingresos del período", dinero(total)));
        r.resumen.add(new Reporte.Dato("Órdenes completadas", String.valueOf(validas.size())));
        r.csvEncabezado = new String[]{agrupar == Agrupar.FECHA ? "Fecha" : agrupar == Agrupar.TECNICO ? "Técnico" : "Categoría",
                "Órdenes completadas", "Ingresos ($)"};
        for (Map.Entry<String, double[]> e : orden) {
            int n = (int) e.getValue()[1];
            r.filas.add(new Reporte.Fila(e.getKey(), n + (n == 1 ? " orden" : " órdenes"), dinero(e.getValue()[0]),
                    proporcion(e.getValue()[0], total), Reporte.Rol.EXITO, null));
            r.csvFilas.add(new String[]{e.getKey(), String.valueOf(n), numero(e.getValue()[0])});
        }
        return r;
    }

    /** REP-04: unidades usadas por repuesto en el rango. No cuenta las ordenes canceladas (esas unidades volvieron). */
    public static Reporte repuestosUsados(List<OrdenRepuestoEntity> lineas, List<OrdenEntity> ordenes, Rango rango) {
        Map<String, OrdenEntity> porId = new HashMap<>();
        for (OrdenEntity o : ordenes) {
            porId.put(o.id, o);
        }
        Map<String, Object[]> uso = new LinkedHashMap<>();
        int total = 0;
        for (OrdenRepuestoEntity l : lineas) {
            OrdenEntity o = porId.get(l.ordenId);
            if (o != null && o.estadoActual() == OrdenEntity.Estado.CANCELADA) {
                continue;
            }
            if (!rango.contiene(l.fecha)) {
                continue;
            }
            Object[] fila = uso.get(l.repuestoId);
            if (fila == null) {
                fila = new Object[]{l.nombre, l.codigo, 0};
                uso.put(l.repuestoId, fila);
            }
            fila[2] = (Integer) fila[2] + l.cantidad;
            total += l.cantidad;
        }
        List<Object[]> filas = new ArrayList<>(uso.values());
        Collections.sort(filas, (a, b) -> (Integer) b[2] - (Integer) a[2]);
        Reporte r = new Reporte();
        r.resumen.add(new Reporte.Dato("Unidades usadas", String.valueOf(total)));
        r.csvEncabezado = new String[]{"Posición", "Repuesto", "Código", "Unidades"};
        int posicion = 1;
        for (Object[] f : filas) {
            int n = (Integer) f[2];
            r.filas.add(new Reporte.Fila(posicion + ". " + f[0], String.valueOf(f[1]), String.valueOf(n),
                    proporcion(n, total), Reporte.Rol.INFO, null));
            r.csvFilas.add(new String[]{String.valueOf(posicion), String.valueOf(f[0]), String.valueOf(f[1]), String.valueOf(n)});
            posicion++;
        }
        return r;
    }

    /** REP-05: ordenes abiertas sin tecnico, de la mas antigua a la mas reciente. Siempre el estado actual. */
    public static Reporte sinAsignar(List<OrdenEntity> ordenes, TimeZone zona) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
        f.setTimeZone(zona);
        List<OrdenEntity> abiertas = new ArrayList<>();
        for (OrdenEntity o : ordenes) {
            if (!o.estadoActual().esFinal() && !o.tieneTecnico()) {
                abiertas.add(o);
            }
        }
        Collections.sort(abiertas, Comparator.comparingLong(o -> o.creadaEn));
        Reporte r = new Reporte();
        r.resumen.add(new Reporte.Dato("Órdenes sin asignar", String.valueOf(abiertas.size())));
        r.csvEncabezado = new String[]{"Folio", "Cliente", "Dispositivo", "Categoría", "Estado", "Fecha"};
        for (OrdenEntity o : abiertas) {
            r.filas.add(new Reporte.Fila(o.folio + " · " + o.clienteNombre, o.dispositivo + " · " + o.categoria,
                    f.format(new Date(o.creadaEn)), -1, rolEstado(o.estadoActual()), o.id));
            r.csvFilas.add(new String[]{o.folio, o.clienteNombre, o.dispositivo, o.categoria,
                    nombreEstado(o.estadoActual()), f.format(new Date(o.creadaEn))});
        }
        return r;
    }

    /** REP-06: por tecnico, ordenes completadas en el rango, tiempo promedio de reparacion e ingresos. */
    public static Reporte productividad(List<OrdenEntity> ordenes, List<TecnicoEntity> tecnicos, Rango rango) {
        Map<String, double[]> datos = new LinkedHashMap<>();
        Map<String, String> nombres = new HashMap<>();
        for (TecnicoEntity t : tecnicos) {
            nombres.put(t.id, t.nombre);
        }
        for (OrdenEntity o : ordenes) {
            if (o.estadoActual() != OrdenEntity.Estado.COMPLETADA || !o.tieneTecnico() || !rango.contiene(o.momentoDeCierre())) {
                continue;
            }
            double[] d = datos.get(o.tecnicoId);
            if (d == null) {
                d = new double[3];
                datos.put(o.tecnicoId, d);
            }
            d[0]++;
            d[1] += Math.max(0, o.momentoDeCierre() - o.creadaEn);
            d[2] += o.cotizacion;
            if (!nombres.containsKey(o.tecnicoId)) {
                nombres.put(o.tecnicoId, o.tecnicoNombre);
            }
        }
        List<Map.Entry<String, double[]>> filas = new ArrayList<>(datos.entrySet());
        Collections.sort(filas, (a, b) -> Double.compare(b.getValue()[0], a.getValue()[0]));
        Reporte r = new Reporte();
        String mejor = filas.isEmpty() ? "—" : nombres.get(filas.get(0).getKey());
        r.resumen.add(new Reporte.Dato("Más reparaciones", mejor));
        r.csvEncabezado = new String[]{"Técnico", "Completadas", "Tiempo promedio (horas)", "Ingresos ($)"};
        double maximo = filas.isEmpty() ? 0 : filas.get(0).getValue()[0];
        for (Map.Entry<String, double[]> e : filas) {
            double[] d = e.getValue();
            double horas = d[1] / d[0] / 3600000.0;
            r.filas.add(new Reporte.Fila(nombres.get(e.getKey()),
                    (int) d[0] + (d[0] == 1 ? " completada" : " completadas") + " · promedio " + duracion(horas),
                    dinero(d[2]), proporcion(d[0], maximo), Reporte.Rol.EXITO, null));
            r.csvFilas.add(new String[]{nombres.get(e.getKey()), String.valueOf((int) d[0]), numero(horas), numero(d[2])});
        }
        return r;
    }

    public static String duracion(double horas) {
        if (horas < 1) {
            return Math.round(horas * 60) + " min";
        }
        if (horas < 48) {
            return String.format(Locale.US, "%.1f h", horas);
        }
        return String.format(Locale.US, "%.1f días", horas / 24);
    }

    /** REP-07: estado actual del inventario; filtro null muestra todos. */
    public static Reporte inventario(List<RepuestoEntity> repuestos, RepuestoEntity.Stock filtro) {
        int[] conteo = new int[RepuestoEntity.Stock.values().length];
        for (RepuestoEntity r : repuestos) {
            conteo[r.estadoStock().ordinal()]++;
        }
        Reporte rep = new Reporte();
        rep.resumen.add(new Reporte.Dato("Disponibles", String.valueOf(conteo[RepuestoEntity.Stock.DISPONIBLE.ordinal()])));
        rep.resumen.add(new Reporte.Dato("Stock bajo", String.valueOf(conteo[RepuestoEntity.Stock.BAJO.ordinal()])));
        rep.resumen.add(new Reporte.Dato("Agotados", String.valueOf(conteo[RepuestoEntity.Stock.AGOTADO.ordinal()])));
        rep.csvEncabezado = new String[]{"Código", "Repuesto", "Categoría", "Precio ($)", "Stock", "Estado"};
        List<RepuestoEntity> orden = new ArrayList<>(repuestos);
        Collections.sort(orden, Comparator.comparingInt((RepuestoEntity x) -> x.stock));
        for (RepuestoEntity r : orden) {
            if (filtro != null && r.estadoStock() != filtro) {
                continue;
            }
            String estado = r.estadoStock() == RepuestoEntity.Stock.AGOTADO ? "Agotado"
                    : r.estadoStock() == RepuestoEntity.Stock.BAJO ? "Stock bajo" : "Disponible";
            Reporte.Rol rol = r.estadoStock() == RepuestoEntity.Stock.AGOTADO ? Reporte.Rol.ERROR
                    : r.estadoStock() == RepuestoEntity.Stock.BAJO ? Reporte.Rol.ADVERTENCIA : Reporte.Rol.EXITO;
            rep.filas.add(new Reporte.Fila(r.nombre, r.codigo + " · " + dinero(r.precio), r.stock + " u. · " + estado, -1, rol, null));
            rep.csvFilas.add(new String[]{r.codigo, r.nombre, r.categoria, numero(r.precio), String.valueOf(r.stock), estado});
        }
        return rep;
    }
}
