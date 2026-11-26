package sv.edu.ues.dam235.compucel.datos;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

import sv.edu.ues.dam235.compucel.datos.local.AppDatabase;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.datos.local.UsuarioEntity;
import sv.edu.ues.dam235.compucel.util.ClaveSegura;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** TEC-03: alta de un tecnico con su "Acceso a la app". */
@RunWith(AndroidJUnit4.class)
public class AccesoTecnicoTest {

    private AppDatabase db;
    private RemotoFalso remoto;
    private final AtomicBoolean red = new AtomicBoolean(true);
    private AccesoTecnico acceso;
    private UsuarioRepositorio usuarios;

    @Before
    public void crear() {
        Context ctx = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase.class).allowMainThreadQueries().build();
        remoto = new RemotoFalso();
        usuarios = new UsuarioRepositorio(db.usuarioDao(), remoto, red::get, Runnable::run);
        TecnicoRepositorio tecnicos = new TecnicoRepositorio(db.tecnicoDao(), remoto, red::get, Runnable::run);
        acceso = new AccesoTecnico(usuarios, tecnicos);
    }

    @After
    public void cerrar() {
        db.close();
    }

    private TecnicoEntity tecnico(String dui) {
        TecnicoEntity t = TecnicoEntity.nuevo("admin@compucel.test");
        t.nombre = "Luis Mena";
        t.dui = dui;
        t.telefono = "7123-4567";
        t.ponerEspecialidades(Arrays.asList("Celular"));
        return t;
    }

    private Esperar.Respuesta<Boolean> guardar(TecnicoEntity t, String correo) throws Exception {
        return Esperar.respuesta((Resultado<Boolean> r) -> acceso.guardar(t, correo, "temporal1", r));
    }

    @Test
    public void guardaAlTecnicoConSuCorreoDeAccesoYCreaLaCuentaConRolTecnico() throws Exception {
        TecnicoEntity t = tecnico("01234567-8");
        assertEquals(Boolean.TRUE, guardar(t, "luis@compucel.test").valor);
        assertEquals("luis@compucel.test", db.tecnicoDao().buscar(t.id).accesoCorreo);
        assertEquals("luis@compucel.test", remoto.tecnicos.get(t.id).get("accesoCorreo"));
        UsuarioEntity cuenta = db.usuarioDao().buscar("luis@compucel.test");
        assertEquals(Rol.TECNICO, cuenta.rolActual());
        assertEquals(t.id, cuenta.tecnicoId);
        assertEquals("Luis Mena", cuenta.nombre);
        assertTrue(ClaveSegura.verificar("temporal1", cuenta.claveHash));
        assertEquals(EstadoSync.SINCRONIZADO, cuenta.estadoSync);
    }

    @Test
    public void sinCorreoDeAccesoSoloGuardaAlTecnico() throws Exception {
        TecnicoEntity t = tecnico("01234567-8");
        assertEquals(Boolean.TRUE, guardar(t, null).valor);
        assertNull(db.tecnicoDao().buscar(t.id).accesoCorreo);
        assertTrue(remoto.usuarios.isEmpty());
    }

    @Test
    public void correoYaUsadoNoGuardaAlTecnico() throws Exception {
        usuarios.registrar("erick@ues.edu.sv", "Erick Hernandez", "abcd1234", new Resultado<UsuarioEntity>() {
            @Override
            public void exito(UsuarioEntity valor) {
            }

            @Override
            public void error(Exception e) {
            }
        });
        TecnicoEntity t = tecnico("01234567-8");
        assertEquals(ErrorNegocio.Tipo.CORREO_EXISTE, Esperar.tipo(guardar(t, "erick@ues.edu.sv")));
        assertNull(db.tecnicoDao().buscar(t.id));
        assertTrue(remoto.tecnicos.isEmpty());
    }

    @Test
    public void sinInternetNoSePuedeCrearElAcceso() throws Exception {
        red.set(false);
        TecnicoEntity t = tecnico("01234567-8");
        assertEquals(ErrorNegocio.Tipo.SIN_CONEXION, Esperar.tipo(guardar(t, "luis@compucel.test")));
        assertNull(db.tecnicoDao().buscar(t.id));
        assertNull(db.usuarioDao().buscar("luis@compucel.test"));
    }

    @Test
    public void duiRepetidoNoCreaLaCuenta() throws Exception {
        assertEquals(Boolean.TRUE, guardar(tecnico("01234567-8"), null).valor);
        TecnicoEntity otro = tecnico("01234567-8");
        assertEquals(ErrorNegocio.Tipo.DUI_EXISTE, Esperar.tipo(guardar(otro, "luis@compucel.test")));
        assertNull(db.usuarioDao().buscar("luis@compucel.test"));
    }

    @Test
    public void tecnicoExistenteSinAccesoPuedeRecibirlo() throws Exception {
        TecnicoEntity t = tecnico("01234567-8");
        guardar(t, null);
        TecnicoEntity guardado = db.tecnicoDao().buscar(t.id);
        assertEquals(Boolean.TRUE, guardar(guardado, "luis@compucel.test").valor);
        assertNotNull(db.usuarioDao().buscar("luis@compucel.test"));
        assertEquals("luis@compucel.test", db.tecnicoDao().buscar(t.id).accesoCorreo);
    }
}
