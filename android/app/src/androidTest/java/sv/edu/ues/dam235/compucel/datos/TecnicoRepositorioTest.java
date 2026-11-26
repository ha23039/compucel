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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class TecnicoRepositorioTest {

    private AppDatabase db;
    private RemotoFalso remoto;
    private final AtomicBoolean red = new AtomicBoolean(true);
    private TecnicoRepositorio repo;

    @Before
    public void crear() {
        Context ctx = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase.class).allowMainThreadQueries().build();
        remoto = new RemotoFalso();
        repo = new TecnicoRepositorio(db.tecnicoDao(), remoto, red::get, Runnable::run);
    }

    @After
    public void cerrar() {
        db.close();
    }

    private TecnicoEntity tecnico(String dui) {
        TecnicoEntity t = TecnicoEntity.nuevo("erick@ues.edu.sv");
        t.nombre = "Carlos Mejia";
        t.dui = dui;
        t.telefono = "7123-4567";
        t.ponerEspecialidades(Arrays.asList("Celular", "Laptop"));
        return t;
    }

    @Test
    public void tecnicoSinRedQuedaPendienteYDisponible() throws Exception {
        red.set(false);
        TecnicoEntity t = tecnico("01234567-8");
        assertEquals(Boolean.FALSE, Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(t, x)).valor);
        assertEquals(EstadoSync.PENDIENTE, db.tecnicoDao().buscar(t.id).estadoSync);
        assertEquals(TecnicoEntity.Estado.DISPONIBLE, db.tecnicoDao().buscar(t.id).estadoActual());
        assertTrue(remoto.tecnicos.isEmpty());
    }

    @Test
    public void tecnicoConRedQuedaSincronizadoConSusCampos() throws Exception {
        TecnicoEntity t = tecnico("01234567-8");
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(t, x)).valor);
        assertEquals(EstadoSync.SINCRONIZADO, db.tecnicoDao().buscar(t.id).estadoSync);
        assertEquals("01234567-8", remoto.tecnicos.get(t.id).get("dui"));
        assertEquals("Celular,Laptop", remoto.tecnicos.get(t.id).get("especialidades"));
    }

    @Test
    public void duiDuplicadoSeRechazaAunqueElOtroEsteInactivo() throws Exception {
        TecnicoEntity primero = tecnico("01234567-8");
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(primero, x));
        Esperar.respuesta((Resultado<Boolean> x) -> repo.cambiarEstado(primero.id, TecnicoEntity.Estado.INACTIVO, x));
        Esperar.Respuesta<Boolean> segundo = Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(tecnico("01234567-8"), x));
        assertEquals(ErrorNegocio.Tipo.DUI_EXISTE, Esperar.tipo(segundo));
        assertEquals(1, remoto.tecnicos.size());
    }

    @Test
    public void editarUnTecnicoConSuMismoDuiEsValido() throws Exception {
        TecnicoEntity t = tecnico("01234567-8");
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(t, x));
        t.telefono = "7999-0000";
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(t, x)).valor);
        assertEquals("7999-0000", remoto.tecnicos.get(t.id).get("telefono"));
    }

    @Test
    public void alternarDisponibleYOcupadoSeEnviaALaNube() throws Exception {
        TecnicoEntity t = tecnico("01234567-8");
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(t, x));
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.cambiarEstado(t.id, TecnicoEntity.Estado.OCUPADO, x)).valor);
        assertEquals("OCUPADO", remoto.tecnicos.get(t.id).get("estado"));
        assertEquals(TecnicoEntity.Estado.OCUPADO, db.tecnicoDao().buscar(t.id).estadoActual());
    }

    @Test
    public void inactivarSinRedConservaElTecnicoYQuedaPendiente() throws Exception {
        TecnicoEntity t = tecnico("01234567-8");
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(t, x));
        red.set(false);
        assertEquals(Boolean.FALSE, Esperar.respuesta((Resultado<Boolean> x) -> repo.cambiarEstado(t.id, TecnicoEntity.Estado.INACTIVO, x)).valor);
        TecnicoEntity local = db.tecnicoDao().buscar(t.id);
        assertEquals(TecnicoEntity.Estado.INACTIVO, local.estadoActual());
        assertEquals(EstadoSync.PENDIENTE, local.estadoSync);
        assertEquals("DISPONIBLE", remoto.tecnicos.get(t.id).get("estado"));
    }

    @Test
    public void cambiarEstadoDeUnTecnicoInexistenteDaErrorSinFallar() throws Exception {
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.cambiarEstado("no-existe", TecnicoEntity.Estado.OCUPADO, x)).error
                instanceof IllegalStateException);
    }

    @Test
    public void refrescarNoPisaCambioPendienteYTraeLosDeOtroTelefono() throws Exception {
        TecnicoEntity pendiente = tecnico("01234567-8");
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(pendiente, x));
        red.set(false);
        Esperar.respuesta((Resultado<Boolean> x) -> repo.cambiarEstado(pendiente.id, TecnicoEntity.Estado.OCUPADO, x));
        TecnicoEntity deOtroTelefono = tecnico("98765432-1");
        deOtroTelefono.nombre = "Ana Lopez";
        remoto.tecnicos.put(deOtroTelefono.id, deOtroTelefono.toMap());
        red.set(true);
        Esperar.respuesta((Resultado<Integer> x) -> repo.refrescarDesdeNube(x));
        assertEquals(TecnicoEntity.Estado.OCUPADO, db.tecnicoDao().buscar(pendiente.id).estadoActual());
        assertEquals("Ana Lopez", db.tecnicoDao().buscar(deOtroTelefono.id).nombre);
        assertEquals(EstadoSync.SINCRONIZADO, db.tecnicoDao().buscar(deOtroTelefono.id).estadoSync);
    }

    @Test
    public void antiguedadYEspecialidadesSeCalculanBien() {
        TecnicoEntity t = tecnico("01234567-8");
        t.ingresoEn = 1_000_000_000_000L;
        long dia = 24L * 60 * 60 * 1000;
        assertEquals(0, t.mesesDeAntiguedad(t.ingresoEn + 29 * dia));
        assertEquals(1, t.mesesDeAntiguedad(t.ingresoEn + 30 * dia));
        assertEquals(14, t.mesesDeAntiguedad(t.ingresoEn + 430 * dia));
        assertEquals(Arrays.asList("Celular", "Laptop"), t.listaEspecialidades());
        t.especialidades = null;
        assertTrue(t.listaEspecialidades().isEmpty());
    }

    @Test
    public void refrescarPropioTraeSoloEsaFichaYNoPisaLoPendiente() throws Exception {
        TecnicoEntity propia = tecnico("01234567-8");
        propia.estado = TecnicoEntity.Estado.INACTIVO.name();
        propia.estadoSync = EstadoSync.SINCRONIZADO;
        remoto.tecnicos.put(propia.id, propia.toMap());
        TecnicoEntity otra = tecnico("98765432-1");
        remoto.tecnicos.put(otra.id, otra.toMap());

        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.refrescarPropio(propia.id, x)).valor);
        assertEquals(TecnicoEntity.Estado.INACTIVO, db.tecnicoDao().buscar(propia.id).estadoActual());
        assertNull(db.tecnicoDao().buscar(otra.id));

        // Con un cambio sin enviar en este telefono la copia local manda
        TecnicoEntity local = db.tecnicoDao().buscar(propia.id);
        local.estado = TecnicoEntity.Estado.DISPONIBLE.name();
        local.estadoSync = EstadoSync.PENDIENTE;
        db.tecnicoDao().guardar(local);
        assertEquals(Boolean.FALSE, Esperar.respuesta((Resultado<Boolean> x) -> repo.refrescarPropio(propia.id, x)).valor);
        assertEquals(TecnicoEntity.Estado.DISPONIBLE, db.tecnicoDao().buscar(propia.id).estadoActual());
    }

    @Test
    public void refrescarPropioSinRedFalla() throws Exception {
        red.set(false);
        assertEquals(ErrorNegocio.Tipo.SIN_CONEXION,
                Esperar.tipo(Esperar.respuesta((Resultado<Boolean> x) -> repo.refrescarPropio("x", x))));
    }
}
