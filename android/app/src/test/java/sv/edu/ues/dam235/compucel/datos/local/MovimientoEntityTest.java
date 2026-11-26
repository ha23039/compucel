package sv.edu.ues.dam235.compucel.datos.local;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class MovimientoEntityTest {

    @Test
    public void unaSalidaRestaYUnaEntradaSuma() {
        MovimientoEntity salida = MovimientoEntity.nuevo("r1", MovimientoEntity.Tipo.SALIDA_ORDEN, 3, "OR-0001", "e");
        MovimientoEntity entrada = MovimientoEntity.nuevo("r1", MovimientoEntity.Tipo.ENTRADA_CANCELACION, 3, "OR-0001", "e");
        assertEquals(-3, salida.delta());
        assertEquals(3, entrada.delta());
    }

    @Test
    public void unTipoDesconocidoSeTrataComoSalida() {
        MovimientoEntity m = MovimientoEntity.nuevo("r1", MovimientoEntity.Tipo.SALIDA_ORDEN, 2, null, "e");
        m.tipo = "OTRO";
        assertEquals(MovimientoEntity.Tipo.SALIDA_ORDEN, m.tipoActual());
        m.tipo = null;
        assertEquals(MovimientoEntity.Tipo.SALIDA_ORDEN, m.tipoActual());
    }

    @Test
    public void nuevoEmpiezaPendienteConIdPropio() {
        MovimientoEntity a = MovimientoEntity.nuevo("r1", MovimientoEntity.Tipo.SALIDA_ORDEN, 1, null, "e");
        MovimientoEntity b = MovimientoEntity.nuevo("r1", MovimientoEntity.Tipo.SALIDA_ORDEN, 1, null, "e");
        assertEquals(EstadoSync.PENDIENTE, a.estadoSync);
        assertFalse(a.id.equals(b.id));
    }

    @Test
    public void ida_y_vuelta_por_el_mapa_de_firestore() {
        MovimientoEntity m = MovimientoEntity.nuevo("r1", MovimientoEntity.Tipo.ENTRADA_CANCELACION, 5, "OR-0007", "erick@ues.edu.sv");
        Map<String, Object> mapa = m.toMap();
        MovimientoEntity vuelta = MovimientoEntity.fromMap(m.id, mapa);
        assertEquals("r1", vuelta.repuestoId);
        assertEquals(MovimientoEntity.Tipo.ENTRADA_CANCELACION, vuelta.tipoActual());
        assertEquals(5, vuelta.cantidad);
        assertEquals("OR-0007", vuelta.folio);
        assertEquals(m.fecha, vuelta.fecha);
        assertEquals(EstadoSync.SINCRONIZADO, vuelta.estadoSync);
    }
}
