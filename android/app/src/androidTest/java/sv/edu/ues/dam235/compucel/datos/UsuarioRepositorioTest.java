package sv.edu.ues.dam235.compucel.datos;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicBoolean;

import sv.edu.ues.dam235.compucel.datos.local.AppDatabase;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.UsuarioEntity;
import sv.edu.ues.dam235.compucel.util.ClaveSegura;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class UsuarioRepositorioTest {

    private AppDatabase db;
    private RemotoFalso remoto;
    private final AtomicBoolean red = new AtomicBoolean(true);
    private UsuarioRepositorio repo;

    @Before
    public void crear() {
        Context ctx = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase.class).allowMainThreadQueries().build();
        remoto = new RemotoFalso();
        repo = new UsuarioRepositorio(db.usuarioDao(), remoto, red::get, Runnable::run);
    }

    @After
    public void cerrar() {
        db.close();
    }

    private Esperar.Respuesta<UsuarioEntity> registrar(String correo) throws Exception {
        return Esperar.respuesta(r -> repo.registrar(correo, "Erick Hernandez", "abcd1234", r));
    }

    @Test
    public void registroGuardaNegocioYTelefonoEnLocalYNube() throws Exception {
        assertNull(Esperar.respuesta((Resultado<UsuarioEntity> r) -> repo.registrar("erick@ues.edu.sv",
                "Erick Hernandez", "Taller Santa Ana", "7000-0000", "abcd1234", r)).error);
        UsuarioEntity local = db.usuarioDao().buscar("erick@ues.edu.sv");
        assertEquals("Taller Santa Ana", local.negocio);
        assertEquals("7000-0000", local.telefono);
        assertEquals("Taller Santa Ana", remoto.usuarios.get("erick@ues.edu.sv").get("negocio"));
        assertEquals("7000-0000", remoto.usuarios.get("erick@ues.edu.sv").get("telefono"));
    }

    @Test
    public void registroGuardaHashEnLocalYNube() throws Exception {
        assertNull(registrar("erick@ues.edu.sv").error);
        UsuarioEntity local = db.usuarioDao().buscar("erick@ues.edu.sv");
        assertTrue(local.claveHash.startsWith("$2a$"));
        assertNotEquals("abcd1234", local.claveHash);
        assertEquals(EstadoSync.SINCRONIZADO, local.estadoSync);
        String hashNube = (String) remoto.usuarios.get("erick@ues.edu.sv").get("claveHash");
        assertTrue(hashNube.startsWith("$2a$"));
        assertTrue(ClaveSegura.verificar("abcd1234", hashNube));
    }

    @Test
    public void registroSinRedFallaConSinConexion() throws Exception {
        red.set(false);
        assertEquals(ErrorNegocio.Tipo.SIN_CONEXION, Esperar.tipo(registrar("erick@ues.edu.sv")));
        assertNull(db.usuarioDao().buscar("erick@ues.edu.sv"));
    }

    @Test
    public void registroCorreoRepetidoFallaConCorreoExiste() throws Exception {
        registrar("erick@ues.edu.sv");
        assertEquals(ErrorNegocio.Tipo.CORREO_EXISTE, Esperar.tipo(registrar("erick@ues.edu.sv")));
    }

    @Test
    public void registroCorreoQueYaEstaEnLaNubeFalla() throws Exception {
        UsuarioEntity otro = new UsuarioEntity();
        otro.correo = "erick@ues.edu.sv";
        otro.nombre = "Otra Persona";
        otro.claveHash = ClaveSegura.hash("zzzz9999");
        remoto.usuarios.put(otro.correo, otro.toMap());
        assertEquals(ErrorNegocio.Tipo.CORREO_EXISTE, Esperar.tipo(registrar("erick@ues.edu.sv")));
    }

    @Test
    public void registroNormalizaCorreo() throws Exception {
        assertNull(registrar(" Erick@UES.edu.sv ").error);
        assertNotNull(db.usuarioDao().buscar("erick@ues.edu.sv"));
        assertNotNull(remoto.usuarios.get("erick@ues.edu.sv"));
    }

    @Test
    public void registroConNubeQueFallaQuedaPendiente() throws Exception {
        remoto.usuarios.clear();
        RemotoFalso soloFallaAlGuardar = new RemotoFalso() {
            @Override
            public void guardarUsuario(UsuarioEntity usuario, Resultado<Void> resultado) {
                resultado.error(new Exception("Servidor no disponible"));
            }
        };
        repo = new UsuarioRepositorio(db.usuarioDao(), soloFallaAlGuardar, red::get, Runnable::run);
        assertNull(registrar("erick@ues.edu.sv").error);
        assertEquals(EstadoSync.PENDIENTE, db.usuarioDao().buscar("erick@ues.edu.sv").estadoSync);
    }

    @Test
    public void loginSinRedConCuentaLocalFunciona() throws Exception {
        registrar("erick@ues.edu.sv");
        red.set(false);
        Esperar.Respuesta<UsuarioEntity> r = Esperar.respuesta(c -> repo.iniciarSesion(" ERICK@ues.edu.sv", "abcd1234", c));
        assertNull(r.error);
        assertEquals("Erick Hernandez", r.valor.nombre);
    }

    @Test
    public void loginSinRedSinCuentaLocalFallaSinCuentaLocal() throws Exception {
        red.set(false);
        Esperar.Respuesta<UsuarioEntity> r = Esperar.respuesta(c -> repo.iniciarSesion("erick@ues.edu.sv", "abcd1234", c));
        assertEquals(ErrorNegocio.Tipo.SIN_CUENTA_LOCAL, Esperar.tipo(r));
    }

    @Test
    public void loginConClaveMalaFallaCredenciales() throws Exception {
        registrar("erick@ues.edu.sv");
        Esperar.Respuesta<UsuarioEntity> r = Esperar.respuesta(c -> repo.iniciarSesion("erick@ues.edu.sv", "abcd9999", c));
        assertEquals(ErrorNegocio.Tipo.CREDENCIALES, Esperar.tipo(r));
    }

    @Test
    public void loginConRedEnTelefonoNuevoTraeLaCuentaDeLaNube() throws Exception {
        registrar("erick@ues.edu.sv");
        db.clearAllTables();
        Esperar.Respuesta<UsuarioEntity> r = Esperar.respuesta(c -> repo.iniciarSesion("erick@ues.edu.sv", "abcd1234", c));
        assertNull(r.error);
        assertNotNull(db.usuarioDao().buscar("erick@ues.edu.sv"));
    }

    @Test
    public void cambioDeClaveSinRedQuedaPendienteYLoginOnlineNoLoPisa() throws Exception {
        registrar("erick@ues.edu.sv");
        red.set(false);
        Esperar.Respuesta<Boolean> cambio = Esperar.respuesta(c -> repo.cambiarClave("erick@ues.edu.sv", "abcd1234", "nueva2026", c));
        assertEquals(Boolean.FALSE, cambio.valor);
        assertEquals(EstadoSync.PENDIENTE, db.usuarioDao().buscar("erick@ues.edu.sv").estadoSync);
        red.set(true);
        Esperar.Respuesta<UsuarioEntity> r = Esperar.respuesta(c -> repo.iniciarSesion("erick@ues.edu.sv", "nueva2026", c));
        assertNull(r.error);
        UsuarioEntity local = db.usuarioDao().buscar("erick@ues.edu.sv");
        assertTrue(ClaveSegura.verificar("nueva2026", local.claveHash));
        assertEquals(EstadoSync.PENDIENTE, local.estadoSync);
    }

    @Test
    public void cambiarClaveConClaveActualMalaFalla() throws Exception {
        registrar("erick@ues.edu.sv");
        Esperar.Respuesta<Boolean> r = Esperar.respuesta(c -> repo.cambiarClave("erick@ues.edu.sv", "mala1234", "nueva2026", c));
        assertEquals(ErrorNegocio.Tipo.CREDENCIALES, Esperar.tipo(r));
    }

    @Test
    public void actualizarNombreSinUsuarioLocalDaErrorSinFallar() throws Exception {
        Esperar.Respuesta<Boolean> r = Esperar.respuesta(c -> repo.actualizarNombre("nadie@ues.edu.sv", "Nombre Largo", c));
        assertNotNull(r.error);
    }

    @Test
    public void actualizarNombreConRedSeSincroniza() throws Exception {
        registrar("erick@ues.edu.sv");
        Esperar.Respuesta<Boolean> r = Esperar.respuesta(c -> repo.actualizarNombre("erick@ues.edu.sv", "Erick Enrique Hernandez", c));
        assertEquals(Boolean.TRUE, r.valor);
        assertEquals("Erick Enrique Hernandez", remoto.usuarios.get("erick@ues.edu.sv").get("nombre"));
        assertEquals(EstadoSync.SINCRONIZADO, db.usuarioDao().buscar("erick@ues.edu.sv").estadoSync);
    }

    // ---- Roles ----

    private Esperar.Respuesta<Boolean> crearAcceso(String correo) throws Exception {
        return Esperar.respuesta(r -> repo.crearAccesoTecnico(correo, "Luis Mena", "temporal1", "tec-luis", r));
    }

    @Test
    public void registroPublicoCreaAdministrador() throws Exception {
        registrar("erick@ues.edu.sv");
        assertEquals(Rol.ADMIN, db.usuarioDao().buscar("erick@ues.edu.sv").rolActual());
        assertNull(db.usuarioDao().buscar("erick@ues.edu.sv").tecnicoId);
    }

    @Test
    public void accesoDeTecnicoGuardaRolYFichaEnLocalYNube() throws Exception {
        assertEquals(Boolean.TRUE, crearAcceso("luis@compucel.test").valor);
        UsuarioEntity local = db.usuarioDao().buscar("luis@compucel.test");
        assertEquals(Rol.TECNICO, local.rolActual());
        assertEquals("tec-luis", local.tecnicoId);
        assertEquals("TECNICO", remoto.usuarios.get("luis@compucel.test").get("rol"));
        assertEquals("tec-luis", remoto.usuarios.get("luis@compucel.test").get("tecnicoId"));
    }

    @Test
    public void tecnicoEntraEnOtroTelefonoConSuRolYFicha() throws Exception {
        crearAcceso("luis@compucel.test");
        // Otro telefono: base vacia, la cuenta solo esta en la nube
        db.clearAllTables();
        Esperar.Respuesta<UsuarioEntity> entrada = Esperar.respuesta(r ->
                repo.iniciarSesion("luis@compucel.test", "temporal1", r));
        assertNull(entrada.error);
        assertEquals(Rol.TECNICO, entrada.valor.rolActual());
        assertEquals("tec-luis", entrada.valor.tecnicoId);
    }

    @Test
    public void accesoConCorreoYaUsadoFalla() throws Exception {
        registrar("erick@ues.edu.sv");
        assertEquals(ErrorNegocio.Tipo.CORREO_EXISTE, Esperar.tipo(crearAcceso("erick@ues.edu.sv")));
        assertEquals(Rol.ADMIN, db.usuarioDao().buscar("erick@ues.edu.sv").rolActual());
    }

    @Test
    public void correoLibreMiraLaNubeYLaBaseLocal() throws Exception {
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> r) -> repo.correoLibre("nuevo@compucel.test", r)).valor);
        registrar("erick@ues.edu.sv");
        assertEquals(Boolean.FALSE, Esperar.respuesta((Resultado<Boolean> r) -> repo.correoLibre("ERICK@ues.edu.sv", r)).valor);
        db.clearAllTables();
        assertEquals(Boolean.FALSE, Esperar.respuesta((Resultado<Boolean> r) -> repo.correoLibre("erick@ues.edu.sv", r)).valor);
        red.set(false);
        assertEquals(ErrorNegocio.Tipo.SIN_CONEXION,
                Esperar.tipo(Esperar.respuesta((Resultado<Boolean> r) -> repo.correoLibre("x@compucel.test", r))));
    }

    @Test
    public void restablecerClaveCambiaLaContrasenaDelTecnico() throws Exception {
        crearAcceso("luis@compucel.test");
        db.clearAllTables(); // el administrador restablece desde un telefono que no tiene la cuenta
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> r) ->
                repo.restablecerClave("luis@compucel.test", "nueva12345", r)).valor);
        db.clearAllTables();
        assertEquals(ErrorNegocio.Tipo.CREDENCIALES, Esperar.tipo(Esperar.respuesta((Resultado<UsuarioEntity> r) ->
                repo.iniciarSesion("luis@compucel.test", "temporal1", r))));
        UsuarioEntity entra = Esperar.respuesta((Resultado<UsuarioEntity> r) ->
                repo.iniciarSesion("luis@compucel.test", "nueva12345", r)).valor;
        assertEquals(Rol.TECNICO, entra.rolActual());
    }

    @Test
    public void restablecerClaveNecesitaInternetYUnaCuenta() throws Exception {
        crearAcceso("luis@compucel.test");
        assertEquals(ErrorNegocio.Tipo.SIN_CUENTA_LOCAL, Esperar.tipo(Esperar.respuesta((Resultado<Boolean> r) ->
                repo.restablecerClave("nadie@compucel.test", "nueva12345", r))));
        red.set(false);
        assertEquals(ErrorNegocio.Tipo.SIN_CONEXION, Esperar.tipo(Esperar.respuesta((Resultado<Boolean> r) ->
                repo.restablecerClave("luis@compucel.test", "nueva12345", r))));
    }
}
