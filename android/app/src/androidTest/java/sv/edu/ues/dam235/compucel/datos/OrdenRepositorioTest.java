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
import sv.edu.ues.dam235.compucel.datos.local.ClienteEntity;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class OrdenRepositorioTest {

    private AppDatabase db;
    private RemotoFalso remoto;
    private final AtomicBoolean red = new AtomicBoolean(true);
    private OrdenRepositorio repo;
    private ClienteEntity cliente;
    private TecnicoEntity tecnico;
    private RepuestoEntity repuesto;

    @Before
    public void crear() {
        Context ctx = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase.class).allowMainThreadQueries().build();
        remoto = new RemotoFalso();
        repo = new OrdenRepositorio(db.ordenDao(), db.clienteDao(), db.tecnicoDao(), db.repuestoDao(),
                db.movimientoDao(), remoto, red::get, Runnable::run);
        cliente = ClienteEntity.nuevo("admin");
        cliente.nombre = "Ana Perez";
        cliente.telefono = "7000-0000";
        cliente.estadoSync = EstadoSync.SINCRONIZADO;
        db.clienteDao().guardar(cliente);
        tecnico = TecnicoEntity.nuevo("admin");
        tecnico.nombre = "Luis Mena";
        tecnico.especialidades = "Celular,Laptop";
        tecnico.estadoSync = EstadoSync.SINCRONIZADO;
        db.tecnicoDao().guardar(tecnico);
        repuesto = RepuestoEntity.nuevo("admin");
        repuesto.codigo = "PAN-001";
        repuesto.nombre = "Pantalla OLED";
        repuesto.precio = 30;
        repuesto.stock = 10;
        repuesto.estadoSync = EstadoSync.SINCRONIZADO;
        db.repuestoDao().guardar(repuesto);
    }

    @After
    public void cerrar() {
        db.close();
    }

    private OrdenEntity datos(String categoria) {
        OrdenEntity o = OrdenEntity.nueva("admin");
        o.clienteId = cliente.id;
        o.categoria = categoria;
        o.dispositivo = "Samsung A21";
        o.falla = "No enciende";
        o.cotizacion = 40;
        return o;
    }

    private OrdenEntity crearOrden(String categoria) throws Exception {
        OrdenEntity o = datos(categoria);
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.crear(o, x)).valor);
        return db.ordenDao().buscar(o.id);
    }

    private Esperar.Respuesta<Boolean> estado(OrdenEntity o, OrdenEntity.Estado destino) throws Exception {
        return Esperar.respuesta((Resultado<Boolean> x) -> repo.cambiarEstado(o.id, destino, Actor.admin("admin"), x));
    }

    @Test
    public void crearAsignaFolioCorrelativoYEstadoPendiente() throws Exception {
        OrdenEntity a = crearOrden("Celular");
        OrdenEntity b = crearOrden("Laptop");
        assertEquals("OR-0001", a.folio);
        assertEquals("OR-0002", b.folio);
        assertEquals(OrdenEntity.Estado.PENDIENTE, a.estadoActual());
        assertEquals("Ana Perez", a.clienteNombre);
        assertEquals(EstadoSync.SINCRONIZADO, a.estadoSync);
        assertEquals(2, remoto.ordenes.size());
    }

    @Test
    public void sinRedLaOrdenQuedaPendiente() throws Exception {
        red.set(false);
        OrdenEntity o = datos("Celular");
        assertEquals(Boolean.FALSE, Esperar.respuesta((Resultado<Boolean> x) -> repo.crear(o, x)).valor);
        assertEquals(EstadoSync.PENDIENTE, db.ordenDao().buscar(o.id).estadoSync);
        assertTrue(remoto.ordenes.isEmpty());
    }

    @Test
    public void crearRechazaDatosInvalidosOClienteInactivo() throws Exception {
        OrdenEntity sinFalla = datos("Celular");
        sinFalla.falla = "  ";
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.crear(sinFalla, x)).error instanceof IllegalArgumentException);
        OrdenEntity categoriaRara = datos("Nevera");
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.crear(categoriaRara, x)).error instanceof IllegalArgumentException);
        OrdenEntity negativa = datos("Celular");
        negativa.cotizacion = -1;
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.crear(negativa, x)).error instanceof IllegalArgumentException);
        cliente.activo = false;
        db.clienteDao().guardar(cliente);
        OrdenEntity deInactivo = datos("Celular");
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.crear(deInactivo, x)).error instanceof IllegalStateException);
        assertEquals(0, db.ordenDao().ultimoNumero());
    }

    @Test
    public void asignarSoloTecnicoDisponibleConLaEspecialidad() throws Exception {
        OrdenEntity o = crearOrden("Celular");
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.asignarTecnico(o.id, tecnico.id, x)).valor);
        assertEquals(tecnico.id, db.ordenDao().buscar(o.id).tecnicoId);
        assertEquals("Luis Mena", db.ordenDao().buscar(o.id).tecnicoNombre);

        OrdenEntity tablet = crearOrden("Tablet");
        assertEquals(ErrorNegocio.Tipo.TECNICO_NO_ELEGIBLE,
                Esperar.tipo(Esperar.respuesta((Resultado<Boolean> x) -> repo.asignarTecnico(tablet.id, tecnico.id, x))));
        tecnico.estado = TecnicoEntity.Estado.OCUPADO.name();
        db.tecnicoDao().guardar(tecnico);
        assertEquals(ErrorNegocio.Tipo.TECNICO_NO_ELEGIBLE,
                Esperar.tipo(Esperar.respuesta((Resultado<Boolean> x) -> repo.asignarTecnico(o.id, tecnico.id, x))));
        assertNull(db.ordenDao().buscar(tablet.id).tecnicoId);
    }

    @Test
    public void ciclosDeEstadoValidosEInvalidos() throws Exception {
        OrdenEntity o = crearOrden("Celular");
        assertEquals(ErrorNegocio.Tipo.TRANSICION_INVALIDA, Esperar.tipo(estado(o, OrdenEntity.Estado.COMPLETADA)));
        assertEquals(ErrorNegocio.Tipo.SIN_TECNICO, Esperar.tipo(estado(o, OrdenEntity.Estado.EN_PROGRESO)));
        Esperar.respuesta((Resultado<Boolean> x) -> repo.asignarTecnico(o.id, tecnico.id, x));
        assertEquals(Boolean.TRUE, estado(o, OrdenEntity.Estado.EN_PROGRESO).valor);
        assertEquals(Boolean.TRUE, estado(o, OrdenEntity.Estado.COMPLETADA).valor);
        assertEquals(OrdenEntity.Estado.COMPLETADA, db.ordenDao().buscar(o.id).estadoActual());
        // Completada es final: ni se cambia, ni se edita, ni se reasigna, ni recibe repuestos
        assertEquals(ErrorNegocio.Tipo.ORDEN_FINAL, Esperar.tipo(estado(o, OrdenEntity.Estado.CANCELADA)));
        assertEquals(ErrorNegocio.Tipo.ORDEN_FINAL,
                Esperar.tipo(Esperar.respuesta((Resultado<Boolean> x) -> repo.asignarTecnico(o.id, tecnico.id, x))));
        assertEquals(ErrorNegocio.Tipo.ORDEN_FINAL,
                Esperar.tipo(Esperar.respuesta((Resultado<Boolean> x) -> repo.agregarRepuesto(o.id, repuesto.id, 1, Actor.admin("admin"), x))));
        OrdenEntity edicion = db.ordenDao().buscar(o.id);
        edicion.falla = "otra";
        assertEquals(ErrorNegocio.Tipo.ORDEN_FINAL,
                Esperar.tipo(Esperar.respuesta((Resultado<Boolean> x) -> repo.editar(edicion, x))));
    }

    @Test
    public void alCerrarLaOrdenSeAnotaCuandoSeCerro() throws Exception {
        OrdenEntity abierta = crearOrden("Celular");
        assertEquals(0, db.ordenDao().buscar(abierta.id).cerradaEn);
        Esperar.respuesta((Resultado<Boolean> x) -> repo.asignarTecnico(abierta.id, tecnico.id, x));
        estado(abierta, OrdenEntity.Estado.EN_PROGRESO);
        assertEquals(0, db.ordenDao().buscar(abierta.id).cerradaEn);
        estado(abierta, OrdenEntity.Estado.COMPLETADA);
        OrdenEntity completada = db.ordenDao().buscar(abierta.id);
        assertTrue(completada.cerradaEn > 0);
        assertEquals(completada.actualizadoEn, completada.cerradaEn);
        OrdenEntity cancelada = crearOrden("Celular");
        estado(cancelada, OrdenEntity.Estado.CANCELADA);
        assertTrue(db.ordenDao().buscar(cancelada.id).cerradaEn > 0);
        assertEquals(2, db.ordenDao().todas().size());
    }

    @Test
    public void agregarRepuestoDescuentaStockYAnotaMovimientoConElFolio() throws Exception {
        OrdenEntity o = crearOrden("Celular");
        assertEquals(Boolean.TRUE,
                Esperar.respuesta((Resultado<Boolean> x) -> repo.agregarRepuesto(o.id, repuesto.id, 3, Actor.admin("admin"), x)).valor);
        assertEquals(7, db.repuestoDao().buscar(repuesto.id).stock);
        assertEquals(1, db.ordenDao().lineasDe(o.id).size());
        assertEquals(30, db.ordenDao().lineasDe(o.id).get(0).precio, 0.0001);
        List<MovimientoEntity> historial = db.movimientoDao().deRepuesto(repuesto.id);
        assertEquals(1, historial.size());
        assertEquals("OR-0001", historial.get(0).folio);
        assertEquals(MovimientoEntity.Tipo.SALIDA_ORDEN, historial.get(0).tipoActual());
        assertEquals(1, remoto.lineasOrden.size());
        assertEquals(1, remoto.movimientos.size());
        assertEquals(7, ((Number) remoto.repuestos.get(repuesto.id).get("stock")).intValue());
        assertEquals(0, db.ordenDao().pendientes().size() + db.ordenDao().lineasPendientes().size());
    }

    @Test
    public void noSePuedeUsarMasStockDelQueHay() throws Exception {
        OrdenEntity o = crearOrden("Celular");
        assertEquals(ErrorNegocio.Tipo.STOCK_INSUFICIENTE,
                Esperar.tipo(Esperar.respuesta((Resultado<Boolean> x) -> repo.agregarRepuesto(o.id, repuesto.id, 11, Actor.admin("admin"), x))));
        assertEquals(10, db.repuestoDao().buscar(repuesto.id).stock);
        assertTrue(db.ordenDao().lineasDe(o.id).isEmpty());
        assertTrue(db.movimientoDao().deRepuesto(repuesto.id).isEmpty());
        assertTrue(Esperar.respuesta((Resultado<Boolean> x) -> repo.agregarRepuesto(o.id, repuesto.id, 0, Actor.admin("admin"), x)).error
                instanceof IllegalArgumentException);
    }

    @Test
    public void cancelarDevuelveTodosLosRepuestosAlInventario() throws Exception {
        OrdenEntity o = crearOrden("Celular");
        RepuestoEntity bateria = RepuestoEntity.nuevo("admin");
        bateria.codigo = "BAT-001";
        bateria.nombre = "Bateria";
        bateria.stock = 4;
        bateria.estadoSync = EstadoSync.SINCRONIZADO;
        db.repuestoDao().guardar(bateria);
        Esperar.respuesta((Resultado<Boolean> x) -> repo.agregarRepuesto(o.id, repuesto.id, 3, Actor.admin("admin"), x));
        Esperar.respuesta((Resultado<Boolean> x) -> repo.agregarRepuesto(o.id, repuesto.id, 2, Actor.admin("admin"), x));
        Esperar.respuesta((Resultado<Boolean> x) -> repo.agregarRepuesto(o.id, bateria.id, 1, Actor.admin("admin"), x));
        assertEquals(5, db.repuestoDao().buscar(repuesto.id).stock);
        assertEquals(3, db.repuestoDao().buscar(bateria.id).stock);

        assertEquals(Boolean.TRUE, estado(o, OrdenEntity.Estado.CANCELADA).valor);
        assertEquals(OrdenEntity.Estado.CANCELADA, db.ordenDao().buscar(o.id).estadoActual());
        assertEquals(10, db.repuestoDao().buscar(repuesto.id).stock);
        assertEquals(4, db.repuestoDao().buscar(bateria.id).stock);
        assertEquals(4, db.movimientoDao().deRepuesto(repuesto.id).size());
        assertEquals(10, ((Number) remoto.repuestos.get(repuesto.id).get("stock")).intValue());
        assertEquals(OrdenEntity.Estado.CANCELADA.name(), remoto.ordenes.get(o.id).get("estado"));
    }

    @Test
    public void cancelarSinRepuestosNoTocaElInventario() throws Exception {
        OrdenEntity o = crearOrden("Celular");
        assertEquals(Boolean.TRUE, estado(o, OrdenEntity.Estado.CANCELADA).valor);
        assertEquals(10, db.repuestoDao().buscar(repuesto.id).stock);
        assertTrue(db.movimientoDao().deRepuesto(repuesto.id).isEmpty());
    }

    @Test
    public void cancelarSinRedDejaTodoPendienteYCoherente() throws Exception {
        OrdenEntity o = crearOrden("Celular");
        Esperar.respuesta((Resultado<Boolean> x) -> repo.agregarRepuesto(o.id, repuesto.id, 4, Actor.admin("admin"), x));
        red.set(false);
        assertEquals(Boolean.FALSE, estado(o, OrdenEntity.Estado.CANCELADA).valor);
        assertEquals(10, db.repuestoDao().buscar(repuesto.id).stock);
        assertEquals(EstadoSync.PENDIENTE, db.ordenDao().buscar(o.id).estadoSync);
        assertEquals(EstadoSync.PENDIENTE, db.repuestoDao().buscar(repuesto.id).estadoSync);
        assertEquals(1, db.movimientoDao().pendientes().size());
    }

    @Test
    public void editarCambiaDatosYQuitaElTecnicoSiYaNoTieneLaEspecialidad() throws Exception {
        OrdenEntity o = crearOrden("Celular");
        Esperar.respuesta((Resultado<Boolean> x) -> repo.asignarTecnico(o.id, tecnico.id, x));
        OrdenEntity cambios = db.ordenDao().buscar(o.id);
        cambios.dispositivo = "iPhone 11";
        cambios.cotizacion = 55;
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.editar(cambios, x)).valor);
        OrdenEntity guardada = db.ordenDao().buscar(o.id);
        assertEquals("iPhone 11", guardada.dispositivo);
        assertEquals(55, guardada.cotizacion, 0.0001);
        assertEquals(tecnico.id, guardada.tecnicoId);
        assertEquals("OR-0001", guardada.folio);

        guardada.categoria = "Tablet";
        Esperar.respuesta((Resultado<Boolean> x) -> repo.editar(guardada, x));
        assertNull(db.ordenDao().buscar(o.id).tecnicoId);
    }

    @Test
    public void refrescarTraeOrdenesYLineasSinPisarLoPendiente() throws Exception {
        OrdenEntity local = crearOrden("Celular");
        red.set(false);
        OrdenEntity pendiente = db.ordenDao().buscar(local.id);
        pendiente.falla = "cambio local";
        pendiente.estadoSync = EstadoSync.PENDIENTE;
        pendiente.actualizadoEn = 1;
        db.ordenDao().guardar(pendiente);
        red.set(true);

        OrdenEntity deOtro = OrdenEntity.nueva("otro");
        deOtro.folio = "OR-0050";
        deOtro.numero = 50;
        deOtro.clienteId = cliente.id;
        deOtro.categoria = "Laptop";
        deOtro.dispositivo = "HP";
        deOtro.falla = "pantalla";
        remoto.ordenes.put(deOtro.id, deOtro.toMap());
        OrdenEntity lejana = db.ordenDao().buscar(local.id);
        lejana.falla = "version nube";
        lejana.actualizadoEn = 999999999999999L;
        remoto.ordenes.put(lejana.id, lejana.toMap());

        Esperar.Respuesta<Integer> r = Esperar.respuesta((Resultado<Integer> x) -> repo.refrescarDesdeNube(x));
        assertEquals(Integer.valueOf(1), r.valor);
        assertEquals("OR-0050", db.ordenDao().buscar(deOtro.id).folio);
        assertEquals("cambio local", db.ordenDao().buscar(local.id).falla);
        assertEquals(51, db.ordenDao().ultimoNumero() + 1);
    }

    // ---- Roles: lo que el Tecnico puede y no puede hacer ----

    private Actor luis() {
        return Actor.tecnico("luis@compucel.test", tecnico.id);
    }

    private OrdenEntity ordenAsignada() throws Exception {
        OrdenEntity o = crearOrden("Celular");
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) -> repo.asignarTecnico(o.id, tecnico.id, x)).valor);
        return db.ordenDao().buscar(o.id);
    }

    private Esperar.Respuesta<Boolean> estadoComo(Actor actor, OrdenEntity o, OrdenEntity.Estado destino) throws Exception {
        return Esperar.respuesta((Resultado<Boolean> x) -> repo.cambiarEstado(o.id, destino, actor, x));
    }

    @Test
    public void crearGuardaElTelefonoDelClienteEnLaOrden() throws Exception {
        assertEquals("7000-0000", crearOrden("Celular").clienteTelefono);
        assertEquals("7000-0000", remoto.ordenes.values().iterator().next().get("clienteTelefono"));
    }

    @Test
    public void tecnicoIniciaYCompletaSuOrden() throws Exception {
        OrdenEntity o = ordenAsignada();
        assertEquals(Boolean.TRUE, estadoComo(luis(), o, OrdenEntity.Estado.EN_PROGRESO).valor);
        assertEquals(Boolean.TRUE, estadoComo(luis(), o, OrdenEntity.Estado.COMPLETADA).valor);
        OrdenEntity cerrada = db.ordenDao().buscar(o.id);
        assertEquals(OrdenEntity.Estado.COMPLETADA, cerrada.estadoActual());
        assertTrue(cerrada.cerradaEn > 0);
    }

    @Test
    public void tecnicoNoPuedeCancelarNiSiQuieraSuOrden() throws Exception {
        OrdenEntity o = ordenAsignada();
        assertEquals(ErrorNegocio.Tipo.SIN_PERMISO, Esperar.tipo(estadoComo(luis(), o, OrdenEntity.Estado.CANCELADA)));
        assertEquals(OrdenEntity.Estado.PENDIENTE, db.ordenDao().buscar(o.id).estadoActual());
        // El administrador si puede
        assertEquals(Boolean.TRUE, estado(o, OrdenEntity.Estado.CANCELADA).valor);
    }

    @Test
    public void tecnicoNoTocaOrdenesDeOtroNiSinAsignar() throws Exception {
        OrdenEntity ajena = ordenAsignada();
        Actor otro = Actor.tecnico("otro@compucel.test", "tecnico-de-otro");
        assertEquals(ErrorNegocio.Tipo.SIN_PERMISO, Esperar.tipo(estadoComo(otro, ajena, OrdenEntity.Estado.EN_PROGRESO)));
        OrdenEntity libre = crearOrden("Laptop");
        assertEquals(ErrorNegocio.Tipo.SIN_PERMISO, Esperar.tipo(estadoComo(luis(), libre, OrdenEntity.Estado.EN_PROGRESO)));
        assertEquals(OrdenEntity.Estado.PENDIENTE, db.ordenDao().buscar(libre.id).estadoActual());
    }

    @Test
    public void tecnicoAgregaRepuestosSoloEnSusOrdenes() throws Exception {
        OrdenEntity suya = ordenAsignada();
        assertEquals(Boolean.TRUE, Esperar.respuesta((Resultado<Boolean> x) ->
                repo.agregarRepuesto(suya.id, repuesto.id, 2, luis(), x)).valor);
        assertEquals(8, db.repuestoDao().buscar(repuesto.id).stock);
        OrdenEntity ajena = crearOrden("Laptop");
        assertEquals(ErrorNegocio.Tipo.SIN_PERMISO, Esperar.tipo(Esperar.respuesta((Resultado<Boolean> x) ->
                repo.agregarRepuesto(ajena.id, repuesto.id, 1, luis(), x))));
        assertEquals(8, db.repuestoDao().buscar(repuesto.id).stock);
    }

    @Test
    public void historialDelClienteSoloTraeSusOrdenesDeLaMasNuevaALaMasVieja() throws Exception {
        OrdenEntity primera = crearOrden("Celular");
        OrdenEntity segunda = crearOrden("Laptop");
        ClienteEntity otro = ClienteEntity.nuevo("admin");
        otro.nombre = "Beto Ruiz";
        otro.telefono = "7111-1111";
        otro.estadoSync = EstadoSync.SINCRONIZADO;
        db.clienteDao().guardar(otro);
        OrdenEntity ajena = datos("Celular");
        ajena.clienteId = otro.id;
        Esperar.respuesta((Resultado<Boolean> x) -> repo.crear(ajena, x));
        List<OrdenEntity> historial = Valores.de(repo.deCliente(cliente.id));
        assertEquals(2, historial.size());
        assertTrue(historial.get(0).creadaEn >= historial.get(1).creadaEn);
        assertEquals(1, Valores.de(repo.deCliente(otro.id)).size());
        assertTrue(Valores.de(repo.deCliente("no-existe")).isEmpty());
        assertNotNull(primera);
        assertNotNull(segunda);
    }

    @Test
    public void listaDeTecnicoSoloTraeSusOrdenesYLasCuenta() throws Exception {
        OrdenEntity suya = ordenAsignada();
        crearOrden("Laptop");
        List<OrdenEntity> lista = Valores.de(repo.listaDeTecnico(tecnico.id, "", null));
        assertEquals(1, lista.size());
        assertEquals(suya.id, lista.get(0).id);
        assertEquals(Integer.valueOf(1), Valores.de(repo.cuantasDeTecnico(tecnico.id, OrdenEntity.Estado.PENDIENTE)));
        assertEquals(Integer.valueOf(0), Valores.de(repo.cuantasDeTecnico(tecnico.id, OrdenEntity.Estado.EN_PROGRESO)));
        assertTrue(Valores.de(repo.listaDeTecnico(tecnico.id, "no-existe", null)).isEmpty());
    }

    @Test
    public void refrescarDeTecnicoSoloBajaSusOrdenesConSusRepuestos() throws Exception {
        OrdenEntity suya = ordenAsignada();
        Esperar.respuesta((Resultado<Boolean> x) -> repo.agregarRepuesto(suya.id, repuesto.id, 2, luis(), x));
        OrdenEntity ajena = crearOrden("Laptop");
        // Un telefono nuevo: no tiene nada de las ordenes
        for (OrdenEntity o : db.ordenDao().todas()) {
            db.ordenDao().quitarLineas(o.id);
            db.ordenDao().quitar(o.id);
        }
        Esperar.Respuesta<Integer> r = Esperar.respuesta((Resultado<Integer> x) -> repo.refrescarDeTecnico(tecnico.id, x));
        assertEquals(Integer.valueOf(1), r.valor);
        assertNotNull(db.ordenDao().buscar(suya.id));
        assertNull(db.ordenDao().buscar(ajena.id));
        assertEquals(1, db.ordenDao().lineasDe(suya.id).size());
    }

    @Test
    public void refrescarDeTecnicoSueltaLaOrdenQueLeQuitaronPeroNoLaPendiente() throws Exception {
        OrdenEntity suya = ordenAsignada();
        OrdenEntity segunda = crearOrden("Laptop");
        Esperar.respuesta((Resultado<Boolean> x) -> repo.asignarTecnico(segunda.id, tecnico.id, x));
        // El administrador reasigna ambas en la nube; en el telefono una tiene un cambio sin enviar
        remoto.ordenes.get(suya.id).put("tecnicoId", "otro");
        remoto.ordenes.get(segunda.id).put("tecnicoId", "otro");
        OrdenEntity pendiente = db.ordenDao().buscar(segunda.id);
        pendiente.estadoSync = EstadoSync.PENDIENTE;
        db.ordenDao().guardar(pendiente);

        Esperar.respuesta((Resultado<Integer> x) -> repo.refrescarDeTecnico(tecnico.id, x));
        assertNull(db.ordenDao().buscar(suya.id));
        assertNotNull(db.ordenDao().buscar(segunda.id));
    }

    @Test
    public void refrescarDeTecnicoSinRedFalla() throws Exception {
        red.set(false);
        assertEquals(ErrorNegocio.Tipo.SIN_CONEXION,
                Esperar.tipo(Esperar.respuesta((Resultado<Integer> x) -> repo.refrescarDeTecnico(tecnico.id, x))));
    }
}
