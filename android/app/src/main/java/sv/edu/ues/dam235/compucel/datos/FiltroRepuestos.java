package sv.edu.ues.dam235.compucel.datos;

import java.util.ArrayList;
import java.util.List;

import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;

/** Filtros de la lista de repuestos (hoja INV-05). Sin nada marcado no se filtra. */
public class FiltroRepuestos {

    public static final double SIN_LIMITE = Double.MAX_VALUE;

    public final List<String> categorias = new ArrayList<>();
    public double precioMin = 0;
    public double precioMax = SIN_LIMITE;
    public boolean disponible;
    public boolean bajo;
    public boolean agotado;

    /** Cuantos criterios hay activos, para el contador de los chips. */
    public int activos() {
        int n = 0;
        if (!categorias.isEmpty()) {
            n++;
        }
        if (precioMin > 0 || precioMax != SIN_LIMITE) {
            n++;
        }
        if (disponible || bajo || agotado) {
            n++;
        }
        return n;
    }

    public void limpiar() {
        categorias.clear();
        precioMin = 0;
        precioMax = SIN_LIMITE;
        disponible = bajo = agotado = false;
    }

    /** Solo se pide stock bajo y agotado: es lo que abre el banner de Inicio y de la lista. */
    public static FiltroRepuestos soloStockBajo() {
        FiltroRepuestos f = new FiltroRepuestos();
        f.bajo = true;
        f.agotado = true;
        return f;
    }

    public boolean acepta(RepuestoEntity r) {
        if (!categorias.isEmpty() && !categorias.contains(r.categoria)) {
            return false;
        }
        if (r.precio < precioMin || r.precio > precioMax) {
            return false;
        }
        if (!(disponible || bajo || agotado)) {
            return true;
        }
        RepuestoEntity.Stock s = r.estadoStock();
        return (disponible && s == RepuestoEntity.Stock.DISPONIBLE) || (bajo && s == RepuestoEntity.Stock.BAJO)
                || (agotado && s == RepuestoEntity.Stock.AGOTADO);
    }
}
