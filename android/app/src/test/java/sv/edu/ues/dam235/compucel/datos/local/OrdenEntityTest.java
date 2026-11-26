package sv.edu.ues.dam235.compucel.datos.local;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Map;

public class OrdenEntityTest {

    private static TecnicoEntity tecnico(String especialidades, TecnicoEntity.Estado estado) {
        TecnicoEntity t = TecnicoEntity.nuevo("admin");
        t.nombre = "Luis";
        t.especialidades = especialidades;
        t.estado = estado.name();
        return t;
    }

    @Test
    public void transicionesPermitidas() {
        assertTrue(OrdenEntity.Estado.PENDIENTE.puedePasarA(OrdenEntity.Estado.EN_PROGRESO));
        assertTrue(OrdenEntity.Estado.PENDIENTE.puedePasarA(OrdenEntity.Estado.CANCELADA));
        assertTrue(OrdenEntity.Estado.EN_PROGRESO.puedePasarA(OrdenEntity.Estado.COMPLETADA));
        assertTrue(OrdenEntity.Estado.EN_PROGRESO.puedePasarA(OrdenEntity.Estado.CANCELADA));
    }

    @Test
    public void transicionesProhibidas() {
        assertFalse(OrdenEntity.Estado.PENDIENTE.puedePasarA(OrdenEntity.Estado.COMPLETADA));
        assertFalse(OrdenEntity.Estado.EN_PROGRESO.puedePasarA(OrdenEntity.Estado.PENDIENTE));
        for (OrdenEntity.Estado destino : OrdenEntity.Estado.values()) {
            assertFalse(OrdenEntity.Estado.COMPLETADA.puedePasarA(destino));
            assertFalse(OrdenEntity.Estado.CANCELADA.puedePasarA(destino));
        }
        assertTrue(OrdenEntity.Estado.COMPLETADA.esFinal());
        assertTrue(OrdenEntity.Estado.CANCELADA.esFinal());
        assertFalse(OrdenEntity.Estado.EN_PROGRESO.esFinal());
    }

    @Test
    public void transicionesSeOfrecenEnOrden() {
        assertArrayEquals(new OrdenEntity.Estado[]{OrdenEntity.Estado.EN_PROGRESO, OrdenEntity.Estado.CANCELADA},
                OrdenEntity.Estado.PENDIENTE.transiciones());
        assertEquals(0, OrdenEntity.Estado.CANCELADA.transiciones().length);
    }

    @Test
    public void folioTieneCuatroDigitos() {
        assertEquals("OR-0001", OrdenEntity.formatoFolio(1));
        assertEquals("OR-0123", OrdenEntity.formatoFolio(123));
        assertEquals("OR-12345", OrdenEntity.formatoFolio(12345));
    }

    @Test
    public void tecnicoElegibleSoloSiEstaDisponibleYTieneLaEspecialidad() {
        OrdenEntity orden = OrdenEntity.nueva("admin");
        orden.categoria = "Laptop";
        assertNull(orden.motivoNoElegible(tecnico("Celular,Laptop", TecnicoEntity.Estado.DISPONIBLE)));
        assertEquals(OrdenEntity.Motivo.OCUPADO,
                orden.motivoNoElegible(tecnico("Laptop", TecnicoEntity.Estado.OCUPADO)));
        assertEquals(OrdenEntity.Motivo.SIN_ESPECIALIDAD,
                orden.motivoNoElegible(tecnico("Celular", TecnicoEntity.Estado.DISPONIBLE)));
        assertEquals(OrdenEntity.Motivo.INACTIVO,
                orden.motivoNoElegible(tecnico("Laptop", TecnicoEntity.Estado.INACTIVO)));
    }

    @Test
    public void mapaDeLaNubeRecuperaLaOrden() {
        OrdenEntity o = OrdenEntity.nueva("admin");
        o.folio = "OR-0007";
        o.numero = 7;
        o.clienteId = "c1";
        o.clienteNombre = "Ana";
        o.categoria = "Celular";
        o.dispositivo = "Samsung A21";
        o.falla = "No carga";
        o.cotizacion = 25.5;
        o.estado = OrdenEntity.Estado.EN_PROGRESO.name();
        o.tecnicoId = "t1";
        o.tecnicoNombre = "Luis";
        Map<String, Object> mapa = o.toMap();
        OrdenEntity vuelta = OrdenEntity.fromMap(o.id, mapa);
        assertEquals("OR-0007", vuelta.folio);
        assertEquals(7, vuelta.numero);
        assertEquals(25.5, vuelta.cotizacion, 0.0001);
        assertEquals(OrdenEntity.Estado.EN_PROGRESO, vuelta.estadoActual());
        assertEquals("Luis", vuelta.tecnicoNombre);
        assertEquals(EstadoSync.SINCRONIZADO, vuelta.estadoSync);
    }

    @Test
    public void lineaConservaPrecioYNombreDelMomento() {
        RepuestoEntity r = RepuestoEntity.nuevo("admin");
        r.codigo = "PAN-001";
        r.nombre = "Pantalla";
        r.precio = 30;
        OrdenRepuestoEntity l = OrdenRepuestoEntity.nueva("o1", r, 2);
        r.precio = 99;
        assertEquals(60, l.subtotal(), 0.0001);
        OrdenRepuestoEntity vuelta = OrdenRepuestoEntity.fromMap(l.id, l.toMap());
        assertEquals("Pantalla", vuelta.nombre);
        assertEquals(2, vuelta.cantidad);
    }
}
