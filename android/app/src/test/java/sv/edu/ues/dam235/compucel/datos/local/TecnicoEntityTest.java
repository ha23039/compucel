package sv.edu.ues.dam235.compucel.datos.local;

import org.junit.Test;

import java.util.Arrays;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TecnicoEntityTest {

    private TecnicoEntity ejemplo() {
        TecnicoEntity t = TecnicoEntity.nuevo("erick@ues.edu.sv");
        t.nombre = "Carlos Mejia";
        t.dui = "01234567-8";
        t.telefono = "7123-4567";
        t.correo = "carlos@taller.com";
        t.ponerEspecialidades(Arrays.asList("Celular", "Laptop"));
        return t;
    }

    @Test
    public void unTecnicoNuevoEmpiezaDisponibleYPendiente() {
        TecnicoEntity t = TecnicoEntity.nuevo("erick@ues.edu.sv");
        assertEquals(TecnicoEntity.Estado.DISPONIBLE, t.estadoActual());
        assertEquals(EstadoSync.PENDIENTE, t.estadoSync);
        assertTrue(t.activo());
        assertFalse(t.id.isEmpty());
    }

    @Test
    public void unEstadoDesconocidoSeTratoComoDisponible() {
        TecnicoEntity t = ejemplo();
        t.estado = "OTRA_COSA";
        assertEquals(TecnicoEntity.Estado.DISPONIBLE, t.estadoActual());
        t.estado = null;
        assertEquals(TecnicoEntity.Estado.DISPONIBLE, t.estadoActual());
    }

    @Test
    public void inactivoNoEstaActivo() {
        TecnicoEntity t = ejemplo();
        t.estado = TecnicoEntity.Estado.INACTIVO.name();
        assertFalse(t.activo());
    }

    @Test
    public void ida_y_vuelta_por_el_mapa_de_firestore() {
        TecnicoEntity t = ejemplo();
        t.estado = TecnicoEntity.Estado.OCUPADO.name();
        Map<String, Object> mapa = t.toMap();
        TecnicoEntity vuelta = TecnicoEntity.fromMap(t.id, mapa);
        assertEquals(t.nombre, vuelta.nombre);
        assertEquals(t.dui, vuelta.dui);
        assertEquals(t.especialidades, vuelta.especialidades);
        assertEquals("OCUPADO", vuelta.estado);
        assertEquals(t.ingresoEn, vuelta.ingresoEn);
        assertEquals(EstadoSync.SINCRONIZADO, vuelta.estadoSync);
    }

    @Test
    public void lasEspecialidadesSeGuardanSeparadasPorComaYSeLeenLimpias() {
        TecnicoEntity t = ejemplo();
        assertEquals("Celular,Laptop", t.especialidades);
        t.especialidades = " Celular , ,Tablet ";
        assertEquals(Arrays.asList("Celular", "Tablet"), t.listaEspecialidades());
        t.especialidades = null;
        assertTrue(t.listaEspecialidades().isEmpty());
    }

    @Test
    public void laAntiguedadSeCuentaEnMesesDeTreintaDias() {
        TecnicoEntity t = ejemplo();
        t.ingresoEn = 1_000_000_000_000L;
        long dia = 24L * 60 * 60 * 1000;
        assertEquals(0, t.mesesDeAntiguedad(t.ingresoEn + 29 * dia));
        assertEquals(1, t.mesesDeAntiguedad(t.ingresoEn + 30 * dia));
        assertEquals(0, t.mesesDeAntiguedad(t.ingresoEn - dia));
    }
}
