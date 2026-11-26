package sv.edu.ues.dam235.compucel.datos;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import sv.edu.ues.dam235.compucel.datos.local.AppDatabase;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class MovimientoRepositorioTest {

    private AppDatabase db;
    private RemotoFalso remoto;
    private final AtomicBoolean red = new AtomicBoolean(true);
    private MovimientoRepositorio repo;
    private RepuestoEntity repuesto;

    @Before
    public void crear() {
        Context ctx = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase.class).allowMainThreadQueries().build();
        remoto = new RemotoFalso();
        repo = new MovimientoRepositorio(db.movimientoDao(), db.repuestoDao(), remoto, red::get, Runnable::run);
        repuesto = RepuestoEntity.nuevo("erick@ues.edu.sv");
        repuesto.codigo = "PAN-001";
        repuesto.nombre = "Pantalla OLED";
        repuesto.stock = 10;
        repuesto.estadoSync = EstadoSync.SINCRONIZADO;
        db.repuestoDao().guardar(repuesto);
    }

    @After
    public void cerrar() {
        db.close();
    }

    @Test
    public void salidaRestaStockYAnotaElMovimientoConRed() throws Exception {
        Esperar.Respuesta<Boolean> r = Esperar.respuesta((Resultado<Boolean> x) ->
                repo.registrarSalida(repuesto.id, 3, "OR-0001", "erick@ues.edu.sv", x));
        assertEquals(Boolean.TRUE, r.valor);
        assertEquals(7, db.repuestoDao().buscar(repuesto.id).stock);
        List<MovimientoEntity> historial = db.movimientoDao().deRepuesto(repuesto.id);
        assertEquals(1, historial.size());
        assertEquals(MovimientoEntity.Tipo.SALIDA_ORDEN, historial.get(0).tipoActual());
        assertEquals("OR-0001", historial.get(0).folio);
        assertEquals(EstadoSync.SINCRONIZADO, historial.get(0).estadoSync);
        assertEquals(EstadoSync.SINCRONIZADO, db.repuestoDao().buscar(repuesto.id).estadoSync);
        assertEquals(7, ((Number) remoto.repuestos.get(repuesto.id).get("stock")).intValue());
        assertEquals(1, remoto.movimientos.size());
    }

    @Test
    public void entradaPorCancelacionDevuelveElStock() throws Exception {
        Esperar.respuesta((Resultado<Boolean> x) -> repo.registrarSalida(repuesto.id, 4, "OR-0002", "e", x));
        Esperar.respuesta((Resultado<Boolean> x) -> repo.registrarEntrada(repuesto.id, 4, "OR-0002", "e", x));
        assertEquals(10, db.repuestoDao().buscar(repuesto.id).stock);
        assertEquals(2, db.movimientoDao().deRepuesto(repuesto.id).size());
    }

    @Test
    public void sinRedElStockYElMovimientoQuedanPendientes() throws Exception {
        red.set(false);
        Esperar.Respuesta<Boolean> r = Esperar.respuesta((Resultado<Boolean> x) ->
                repo.registrarSalida(repuesto.id, 2, "OR-0003", "e", x));
        assertEquals(Boolean.FALSE, r.valor);
        assertEquals(8, db.repuestoDao().buscar(repuesto.id).stock);
        assertEquals(EstadoSync.PENDIENTE, db.repuestoDao().buscar(repuesto.id).estadoSync);
        assertEquals(1, db.movimientoDao().pendientes().size());
        assertTrue(remoto.movimientos.isEmpty());
    }

    @Test
    public void elStockNuncaQuedaNegativo() throws Exception {
        Esperar.Respuesta<Boolean> r = Esperar.respuesta((Resultado<Boolean> x) ->
                repo.registrarSalida(repuesto.id, 11, "OR-0004", "e", x));
        assertEquals(ErrorNegocio.Tipo.STOCK_INSUFICIENTE, Esperar.tipo(r));
        assertEquals(10, db.repuestoDao().buscar(repuesto.id).stock);
        assertTrue(db.movimientoDao().deRepuesto(repuesto.id).isEmpty());
        assertTrue(remoto.movimientos.isEmpty());
    }

    @Test
    public void sePuedeSacarTodoElStockPeroNoMas() throws Exception {
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.registrarSalida(repuesto.id, 10, null, "e", x)).valor);
        assertEquals(0, db.repuestoDao().buscar(repuesto.id).stock);
        assertEquals(ErrorNegocio.Tipo.STOCK_INSUFICIENTE,
                Esperar.tipo(Esperar.respuesta((Resultado<Boolean> x) -> repo.registrarSalida(repuesto.id, 1, null, "e", x))));
    }

    @Test
    public void cantidadCeroONegativaSeRechaza() throws Exception {
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.registrarSalida(repuesto.id, 0, null, "e", x)).error
                instanceof IllegalArgumentException);
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.registrarEntrada(repuesto.id, -2, null, "e", x)).error
                instanceof IllegalArgumentException);
        assertEquals(10, db.repuestoDao().buscar(repuesto.id).stock);
    }

    @Test
    public void unRepuestoEliminadoOInexistenteNoRecibeMovimientos() throws Exception {
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.registrarSalida("no-existe", 1, null, "e", x)).error
                instanceof IllegalStateException);
        repuesto.eliminado = true;
        db.repuestoDao().guardar(repuesto);
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.registrarEntrada(repuesto.id, 1, null, "e", x)).error
                instanceof IllegalStateException);
        assertEquals(10, db.repuestoDao().buscar(repuesto.id).stock);
    }

    @Test
    public void refrescarTraeLosMovimientosDeOtroTelefonoSinDuplicar() throws Exception {
        MovimientoEntity deOtro = MovimientoEntity.nuevo(repuesto.id, MovimientoEntity.Tipo.SALIDA_ORDEN, 1, "OR-0009", "otro@ues.edu.sv");
        remoto.movimientos.put(deOtro.id, deOtro.toMap());
        Esperar.Respuesta<Integer> primera = Esperar.respuesta((Resultado<Integer> x) -> repo.refrescarDesdeNube(x));
        assertEquals(Integer.valueOf(1), primera.valor);
        Esperar.Respuesta<Integer> segunda = Esperar.respuesta((Resultado<Integer> x) -> repo.refrescarDesdeNube(x));
        assertEquals(Integer.valueOf(0), segunda.valor);
        assertEquals(1, db.movimientoDao().deRepuesto(repuesto.id).size());
        assertEquals(EstadoSync.SINCRONIZADO, db.movimientoDao().buscar(deOtro.id).estadoSync);
    }
}
