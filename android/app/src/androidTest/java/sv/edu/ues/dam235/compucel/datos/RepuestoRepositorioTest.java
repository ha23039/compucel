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
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class RepuestoRepositorioTest {

    private AppDatabase db;
    private RemotoFalso remoto;
    private final AtomicBoolean red = new AtomicBoolean(true);
    private RepuestoRepositorio repo;

    @Before
    public void crear() {
        Context ctx = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase.class).allowMainThreadQueries().build();
        remoto = new RemotoFalso();
        repo = new RepuestoRepositorio(db.repuestoDao(), remoto, red::get, Runnable::run);
    }

    @After
    public void cerrar() {
        db.close();
    }

    private RepuestoEntity repuesto(String codigo, int stock) {
        RepuestoEntity r = RepuestoEntity.nuevo("erick@ues.edu.sv");
        r.codigo = codigo;
        r.nombre = "Pantalla OLED";
        r.categoria = "Pantallas";
        r.precio = 85.5;
        r.stock = stock;
        return r;
    }

    @Test
    public void repuestoSinRedQuedaPendiente() throws Exception {
        red.set(false);
        RepuestoEntity r = repuesto("PAN-001", 8);
        assertEquals(Boolean.FALSE, Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(r, x)).valor);
        assertEquals(EstadoSync.PENDIENTE, db.repuestoDao().buscar(r.id).estadoSync);
        assertTrue(remoto.repuestos.isEmpty());
    }

    @Test
    public void repuestoConRedQuedaSincronizadoConSusCampos() throws Exception {
        RepuestoEntity r = repuesto("PAN-001", 8);
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(r, x)).valor);
        assertEquals(EstadoSync.SINCRONIZADO, db.repuestoDao().buscar(r.id).estadoSync);
        assertEquals("PAN-001", remoto.repuestos.get(r.id).get("codigo"));
        assertEquals(85.5, (double) remoto.repuestos.get(r.id).get("precio"), 0.001);
        assertEquals(8, ((Number) remoto.repuestos.get(r.id).get("stock")).intValue());
    }

    @Test
    public void codigoDuplicadoSeRechazaSinGuardar() throws Exception {
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(repuesto("PAN-001", 8), x));
        Esperar.Respuesta<Boolean> segundo = Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(repuesto("pan-001", 3), x));
        assertEquals(ErrorNegocio.Tipo.CODIGO_EXISTE, Esperar.tipo(segundo));
        assertEquals(1, remoto.repuestos.size());
    }

    @Test
    public void editarUnRepuestoConSuMismoCodigoEsValido() throws Exception {
        RepuestoEntity r = repuesto("PAN-001", 8);
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(r, x));
        r.precio = 90;
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(r, x)).valor);
        assertEquals(90, (double) remoto.repuestos.get(r.id).get("precio"), 0.001);
    }

    @Test
    public void codigoDeUnRepuestoEliminadoSePuedeReutilizar() throws Exception {
        RepuestoEntity r = repuesto("PAN-001", 8);
        red.set(false);
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(r, x));
        Esperar.respuesta((Resultado<Boolean> x) -> repo.eliminar(r.id, x));
        Esperar.Respuesta<Boolean> nuevo = Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(repuesto("PAN-001", 2), x));
        assertEquals(Boolean.FALSE, nuevo.valor);
    }

    @Test
    public void eliminarSinRedQuedaMarcadoYPendiente() throws Exception {
        RepuestoEntity r = repuesto("PAN-001", 8);
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(r, x));
        red.set(false);
        assertEquals(Boolean.FALSE, Esperar.respuesta((Resultado<Boolean> x) -> repo.eliminar(r.id, x)).valor);
        assertTrue(db.repuestoDao().buscar(r.id).eliminado);
        assertEquals(EstadoSync.PENDIENTE, db.repuestoDao().buscar(r.id).estadoSync);
        assertTrue(remoto.repuestos.containsKey(r.id));
    }

    @Test
    public void eliminarConRedBorraEnAmbos() throws Exception {
        RepuestoEntity r = repuesto("PAN-001", 8);
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(r, x));
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.eliminar(r.id, x)).valor);
        assertNull(db.repuestoDao().buscar(r.id));
        assertTrue(remoto.repuestos.isEmpty());
    }

    @Test
    public void eliminarRepuestoInexistenteDaErrorSinFallar() throws Exception {
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.eliminar("no-existe", x)).error
                instanceof IllegalStateException);
    }

    @Test
    public void refrescarNoPisaCambioPendienteNiResucitaEliminado() throws Exception {
        RepuestoEntity pendiente = repuesto("PAN-001", 8);
        RepuestoEntity borrado = repuesto("BAT-001", 4);
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(pendiente, x));
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(borrado, x));
        red.set(false);
        pendiente.stock = 20;
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(pendiente, x));
        Esperar.respuesta((Resultado<Boolean> x) -> repo.eliminar(borrado.id, x));
        red.set(true);
        Esperar.respuesta((Resultado<Integer> x) -> repo.refrescarDesdeNube(x));
        assertEquals(20, db.repuestoDao().buscar(pendiente.id).stock);
        assertTrue(db.repuestoDao().buscar(borrado.id).eliminado);
    }

    @Test
    public void refrescarTraeLosNuevosYQuitaLosBorradosEnLaNube() throws Exception {
        RepuestoEntity local = repuesto("PAN-001", 8);
        Esperar.respuesta((Resultado<Boolean> x) -> repo.guardar(local, x));
        RepuestoEntity deOtroTelefono = repuesto("BAT-001", 4);
        remoto.repuestos.put(deOtroTelefono.id, deOtroTelefono.toMap());
        remoto.repuestos.remove(local.id);
        Esperar.respuesta((Resultado<Integer> x) -> repo.refrescarDesdeNube(x));
        assertNull(db.repuestoDao().buscar(local.id));
        assertEquals("BAT-001", db.repuestoDao().buscar(deOtroTelefono.id).codigo);
        assertEquals(EstadoSync.SINCRONIZADO, db.repuestoDao().buscar(deOtroTelefono.id).estadoSync);
    }

    @Test
    public void estadoDeStockSegunLasCantidades() {
        assertEquals(RepuestoEntity.Stock.DISPONIBLE, repuesto("A", 5).estadoStock());
        assertEquals(RepuestoEntity.Stock.BAJO, repuesto("A", 4).estadoStock());
        assertEquals(RepuestoEntity.Stock.BAJO, repuesto("A", 1).estadoStock());
        assertEquals(RepuestoEntity.Stock.AGOTADO, repuesto("A", 0).estadoStock());
    }
}
