package sv.edu.ues.dam235.compucel.datos.reportes;

import java.util.Calendar;
import java.util.TimeZone;

/** Rango de fechas de un reporte, en milisegundos (inclusive en ambos extremos). */
public final class Rango {

    public final long desde;
    public final long hasta;

    public Rango(long desde, long hasta) {
        this.desde = desde;
        this.hasta = hasta;
    }

    public boolean contiene(long momento) {
        return momento >= desde && momento <= hasta;
    }

    private static Calendar inicioDelDia(long momento, TimeZone zona) {
        Calendar c = Calendar.getInstance(zona);
        c.setTimeInMillis(momento);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    private static long finDelDia(long momento, TimeZone zona) {
        Calendar c = inicioDelDia(momento, zona);
        c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis() - 1;
    }

    public static Rango hoy(long ahora, TimeZone zona) {
        return new Rango(inicioDelDia(ahora, zona).getTimeInMillis(), finDelDia(ahora, zona));
    }

    /** Hoy y los 6 dias anteriores. */
    public static Rango ultimosSieteDias(long ahora, TimeZone zona) {
        Calendar c = inicioDelDia(ahora, zona);
        c.add(Calendar.DAY_OF_MONTH, -6);
        return new Rango(c.getTimeInMillis(), finDelDia(ahora, zona));
    }

    /** Del dia 1 del mes en curso hasta hoy. */
    public static Rango mes(long ahora, TimeZone zona) {
        Calendar c = inicioDelDia(ahora, zona);
        c.set(Calendar.DAY_OF_MONTH, 1);
        return new Rango(c.getTimeInMillis(), finDelDia(ahora, zona));
    }

    /** Del primer al ultimo dia elegidos (el selector de Material entrega fechas a medianoche UTC). */
    public static Rango entreFechasUtc(long desdeUtc, long hastaUtc, TimeZone zona) {
        Calendar a = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        a.setTimeInMillis(desdeUtc);
        Calendar b = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        b.setTimeInMillis(hastaUtc);
        Calendar inicio = Calendar.getInstance(zona);
        inicio.clear();
        inicio.set(a.get(Calendar.YEAR), a.get(Calendar.MONTH), a.get(Calendar.DAY_OF_MONTH), 0, 0, 0);
        Calendar fin = Calendar.getInstance(zona);
        fin.clear();
        fin.set(b.get(Calendar.YEAR), b.get(Calendar.MONTH), b.get(Calendar.DAY_OF_MONTH), 0, 0, 0);
        return new Rango(inicio.getTimeInMillis(), finDelDia(fin.getTimeInMillis(), zona));
    }
}
