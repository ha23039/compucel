package sv.edu.ues.dam235.compucel.datos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity.Estado;
import sv.edu.ues.dam235.compucel.datos.local.UsuarioEntity;

/** Matriz de permisos del PRD 2.2 para lo que el Tecnico puede hacer con las ordenes. */
public class PermisosTest {

    private static final Actor ADMIN = Actor.admin("admin@compucel.test");
    private static final Actor LUIS = Actor.tecnico("luis@compucel.test", "tec-luis");

    private static OrdenEntity orden(String tecnicoId) {
        OrdenEntity o = new OrdenEntity();
        o.id = "o1";
        o.tecnicoId = tecnicoId;
        return o;
    }

    @Test
    public void adminHaceCualquierCambioDeEstadoYVeTodo() {
        for (Estado destino : Estado.values()) {
            assertTrue(Permisos.puedeCambiarEstado(ADMIN, orden(null), destino));
        }
        assertTrue(Permisos.puedeVer(ADMIN, orden("otro")));
        assertTrue(Permisos.puedeAgregarRepuesto(ADMIN, orden(null)));
    }

    @Test
    public void tecnicoInicia_y_completa_sus_ordenes() {
        assertTrue(Permisos.puedeCambiarEstado(LUIS, orden("tec-luis"), Estado.EN_PROGRESO));
        assertTrue(Permisos.puedeCambiarEstado(LUIS, orden("tec-luis"), Estado.COMPLETADA));
    }

    @Test
    public void tecnicoNoCancelaAunqueSeaSuya() {
        assertFalse(Permisos.puedeCambiarEstado(LUIS, orden("tec-luis"), Estado.CANCELADA));
        assertFalse(Permisos.puedeCambiarEstado(LUIS, orden("tec-luis"), Estado.PENDIENTE));
    }

    @Test
    public void tecnicoNoTocaOrdenesAjenasNiSinAsignar() {
        assertFalse(Permisos.puedeCambiarEstado(LUIS, orden("otro"), Estado.EN_PROGRESO));
        assertFalse(Permisos.puedeCambiarEstado(LUIS, orden(null), Estado.EN_PROGRESO));
        assertFalse(Permisos.puedeVer(LUIS, orden("otro")));
        assertFalse(Permisos.puedeAgregarRepuesto(LUIS, orden("otro")));
        assertTrue(Permisos.puedeVer(LUIS, orden("tec-luis")));
        assertTrue(Permisos.puedeAgregarRepuesto(LUIS, orden("tec-luis")));
    }

    @Test
    public void tecnicoSinFichaNoPuedeNada() {
        Actor huerfano = Actor.tecnico("x@compucel.test", null);
        assertFalse(Permisos.puedeCambiarEstado(huerfano, orden(null), Estado.EN_PROGRESO));
        assertFalse(Permisos.puedeVer(huerfano, orden(null)));
        Actor vacio = Actor.tecnico("x@compucel.test", "");
        assertFalse(Permisos.puedeVer(vacio, orden("")));
    }

    @Test
    public void rolDesconocidoOFaltanteEsAdministrador() {
        assertEquals(Rol.ADMIN, Rol.desde(null));
        assertEquals(Rol.ADMIN, Rol.desde("SUPERUSUARIO"));
        assertEquals(Rol.TECNICO, Rol.desde("TECNICO"));
    }

    @Test
    public void cuentaAnteriorALosRolesEsAdministrador() {
        UsuarioEntity u = UsuarioEntity.fromMap(java.util.Map.of("correo", "a@b.co", "nombre", "Ana Perez",
                "claveHash", "x", "actualizadoEn", 1L));
        assertEquals(Rol.ADMIN, u.rolActual());
        assertEquals(null, u.tecnicoId);
    }

    @Test
    public void rolYFichaViajanEnElMapa() {
        UsuarioEntity u = new UsuarioEntity();
        u.correo = "luis@compucel.test";
        u.nombre = "Luis Mena";
        u.rol = Rol.TECNICO.name();
        u.tecnicoId = "tec-luis";
        UsuarioEntity vuelta = UsuarioEntity.fromMap(u.toMap());
        assertEquals(Rol.TECNICO, vuelta.rolActual());
        assertEquals("tec-luis", vuelta.tecnicoId);
    }
}
