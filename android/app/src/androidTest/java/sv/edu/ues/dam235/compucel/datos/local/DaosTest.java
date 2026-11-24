package sv.edu.ues.dam235.compucel.datos.local;

import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class DaosTest {

    @Rule
    public InstantTaskExecutorRule reglaInstantanea = new InstantTaskExecutorRule();

    private AppDatabase db;
    private ClienteDao clientes;
    private UsuarioDao usuarios;

    @Before
    public void crear() {
        Context ctx = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase.class).allowMainThreadQueries().build();
        clientes = db.clienteDao();
        usuarios = db.usuarioDao();
    }

    @After
    public void cerrar() {
        db.close();
    }

    private static <T> T valor(LiveData<T> datos) throws InterruptedException {
        AtomicReference<T> resultado = new AtomicReference<>();
        CountDownLatch listo = new CountDownLatch(1);
        datos.observeForever(v -> {
            resultado.set(v);
            listo.countDown();
        });
        assertTrue(listo.await(2, TimeUnit.SECONDS));
        return resultado.get();
    }

    private static ClienteEntity cliente(String nombre, String telefono) {
        ClienteEntity c = ClienteEntity.nuevo("a@b.co");
        c.nombre = nombre;
        c.telefono = telefono;
        return c;
    }

    @Test
    public void clienteNuevoEsPendienteYActivo() {
        ClienteEntity c = ClienteEntity.nuevo("a@b.co");
        assertEquals(EstadoSync.PENDIENTE, c.estadoSync);
        assertTrue(c.activo);
        assertEquals(36, c.id.length());
    }

    @Test
    public void clientePendienteApareceEnPendientes() {
        clientes.guardar(cliente("Maria Elena Flores", "7654-3210"));
        assertEquals(1, clientes.pendientes().size());
    }

    @Test
    public void guardarDosVecesElMismoIdNoDuplica() throws Exception {
        ClienteEntity c = cliente("Maria Elena Flores", "7654-3210");
        clientes.guardar(c);
        clientes.guardar(c);
        assertEquals(1, clientes.pendientes().size());
        assertEquals(Integer.valueOf(1), valor(clientes.observarTotal()));
    }

    @Test
    public void eliminadoNoSaleEnListaPeroSiEnPendientes() throws Exception {
        ClienteEntity c = cliente("Maria Elena Flores", "7654-3210");
        c.eliminado = true;
        clientes.guardar(c);
        assertTrue(valor(clientes.observarLista(true, "")).isEmpty());
        assertEquals(1, clientes.pendientes().size());
        assertEquals(Integer.valueOf(0), valor(clientes.observarTotal()));
    }

    @Test
    public void filtroPorNombreYTelefono() throws Exception {
        clientes.guardar(cliente("María Elena Flores", "7654-3210"));
        clientes.guardar(cliente("Carlos Menjívar", "7812-4455"));
        assertEquals(1, valor(clientes.observarLista(true, "7812")).size());
        assertEquals(1, valor(clientes.observarLista(true, "maría")).size());
        assertEquals(2, valor(clientes.observarLista(true, "")).size());
        assertEquals(0, valor(clientes.observarLista(false, "")).size());
    }

    @Test
    public void listaOrdenadaPorNombre() throws Exception {
        clientes.guardar(cliente("ana Beatriz Cruz", "7003-9981"));
        clientes.guardar(cliente("Carlos Menjívar", "7812-4455"));
        clientes.guardar(cliente("Ana Abarca Ruiz", "7000-0001"));
        List<ClienteEntity> lista = valor(clientes.observarLista(true, ""));
        assertEquals("Ana Abarca Ruiz", lista.get(0).nombre);
        assertEquals("Carlos Menjívar", lista.get(2).nombre);
    }

    @Test
    public void contadoresDeInicio() throws Exception {
        ClienteEntity activo = cliente("Maria Elena Flores", "7654-3210");
        activo.estadoSync = EstadoSync.SINCRONIZADO;
        ClienteEntity inactivo = cliente("Carlos Menjivar", "7812-4455");
        inactivo.activo = false;
        clientes.guardar(activo);
        clientes.guardar(inactivo);
        assertEquals(Integer.valueOf(1), valor(clientes.observarTotalActivos()));
        assertEquals(Integer.valueOf(2), valor(clientes.observarTotal()));
        assertEquals(Integer.valueOf(1), valor(clientes.observarPendientes()));
    }

    @Test
    public void borrarQuitaLaFila() {
        ClienteEntity c = cliente("Maria Elena Flores", "7654-3210");
        clientes.guardar(c);
        clientes.borrar(c.id);
        assertEquals(null, clientes.buscar(c.id));
    }

    @Test
    public void usuarioSeGuardaYBusca() throws Exception {
        UsuarioEntity u = new UsuarioEntity();
        u.correo = "erick@ues.edu.sv";
        u.nombre = "Erick Hernandez";
        u.claveHash = "$2a$10$hash";
        u.estadoSync = EstadoSync.PENDIENTE;
        usuarios.guardar(u);
        assertNotNull(usuarios.buscar("erick@ues.edu.sv"));
        assertEquals(1, usuarios.pendientes().size());
        assertEquals(Integer.valueOf(1), valor(usuarios.observarPendientes()));
    }

    @Test
    public void usuarioToMapNoLlevaEstado() {
        UsuarioEntity u = new UsuarioEntity();
        u.correo = "erick@ues.edu.sv";
        u.nombre = "Erick Hernandez";
        u.claveHash = "$2a$10$hash";
        u.estadoSync = EstadoSync.PENDIENTE;
        assertFalse(u.toMap().containsKey("estadoSync"));
        assertEquals("Erick Hernandez", UsuarioEntity.fromMap(u.toMap()).nombre);
        assertEquals(EstadoSync.SINCRONIZADO, UsuarioEntity.fromMap(u.toMap()).estadoSync);
    }

    @Test
    public void clienteToMapYFromMap() {
        ClienteEntity c = cliente("Maria Elena Flores", "7654-3210");
        c.correo = "mflores@correo.com";
        assertFalse(c.toMap().containsKey("estadoSync"));
        assertFalse(c.toMap().containsKey("eliminado"));
        ClienteEntity copia = ClienteEntity.fromMap(c.id, c.toMap());
        assertEquals(c.id, copia.id);
        assertEquals("mflores@correo.com", copia.correo);
        assertTrue(copia.activo);
        assertEquals(EstadoSync.SINCRONIZADO, copia.estadoSync);
    }

    private RepuestoEntity repuesto(String codigo, String nombre, String categoria, double precio, int stock) {
        RepuestoEntity r = RepuestoEntity.nuevo("a@b.co");
        r.codigo = codigo;
        r.nombre = nombre;
        r.categoria = categoria;
        r.precio = precio;
        r.stock = stock;
        db.repuestoDao().guardar(r);
        return r;
    }

    private List<RepuestoEntity> filtrar(String texto, sv.edu.ues.dam235.compucel.datos.FiltroRepuestos f) throws InterruptedException {
        sv.edu.ues.dam235.compucel.datos.RepuestoRepositorio repo =
                new sv.edu.ues.dam235.compucel.datos.RepuestoRepositorio(db.repuestoDao(), null, () -> false, Runnable::run);
        return valor(repo.lista(texto, f));
    }

    @Test
    public void listaDeRepuestosBuscaPorNombreOCodigoYSaltaLosEliminados() throws Exception {
        repuesto("PAN-001", "Pantalla OLED", "Pantallas", 85, 8);
        repuesto("BAT-001", "Bateria iPhone", "Baterias", 30, 3);
        RepuestoEntity borrado = repuesto("BAT-002", "Bateria vieja", "Baterias", 10, 3);
        borrado.eliminado = true;
        db.repuestoDao().guardar(borrado);
        sv.edu.ues.dam235.compucel.datos.FiltroRepuestos sin = new sv.edu.ues.dam235.compucel.datos.FiltroRepuestos();
        assertEquals(2, filtrar("", sin).size());
        assertEquals(1, filtrar("pan", sin).size());
        assertEquals(1, filtrar("bat-001", sin).size());
    }

    @Test
    public void listaDeRepuestosFiltraPorCategoriaPrecioYEstadoDeStock() throws Exception {
        repuesto("PAN-001", "Pantalla OLED", "Pantallas", 85, 8);
        repuesto("BAT-001", "Bateria iPhone", "Baterias", 30, 3);
        repuesto("CAR-001", "Cargador USB-C", "Cargadores", 12, 0);
        sv.edu.ues.dam235.compucel.datos.FiltroRepuestos f = new sv.edu.ues.dam235.compucel.datos.FiltroRepuestos();
        f.categorias.add("Baterias");
        f.categorias.add("Cargadores");
        assertEquals(2, filtrar("", f).size());
        f.precioMin = 20;
        assertEquals(1, filtrar("", f).size());
        f.limpiar();
        f.bajo = true;
        f.agotado = true;
        assertEquals(2, filtrar("", f).size());
        f.agotado = false;
        assertEquals("BAT-001", filtrar("", f).get(0).codigo);
        f.limpiar();
        f.disponible = true;
        assertEquals("PAN-001", filtrar("", f).get(0).codigo);
    }

    @Test
    public void contadoresDeStockBajoYCategorias() throws Exception {
        repuesto("PAN-001", "Pantalla OLED", "Pantallas", 85, 8);
        repuesto("BAT-001", "Bateria iPhone", "Baterias", 30, 3);
        repuesto("CAR-001", "Cargador USB-C", "Cargadores", 12, 0);
        assertEquals(Integer.valueOf(2), valor(db.repuestoDao().observarStockBajo()));
        assertEquals(java.util.Arrays.asList("Baterias", "Cargadores", "Pantallas"), valor(db.repuestoDao().observarCategorias()));
    }

    private TecnicoEntity tecnico(String nombre, String dui, String telefono, TecnicoEntity.Estado estado) {
        TecnicoEntity t = TecnicoEntity.nuevo("erick@ues.edu.sv");
        t.nombre = nombre;
        t.dui = dui;
        t.telefono = telefono;
        t.estado = estado.name();
        db.tecnicoDao().guardar(t);
        return t;
    }

    @Test
    public void listaDeTecnicosFiltraPorEstadoBuscaYDejaLosInactivosAlFinal() throws Exception {
        tecnico("Carlos Mejia", "01234567-8", "7123-4567", TecnicoEntity.Estado.OCUPADO);
        tecnico("Ana Lopez", "98765432-1", "7000-1111", TecnicoEntity.Estado.DISPONIBLE);
        tecnico("Bruno Diaz", "11111111-1", "7222-3333", TecnicoEntity.Estado.INACTIVO);
        sv.edu.ues.dam235.compucel.datos.TecnicoRepositorio repo =
                new sv.edu.ues.dam235.compucel.datos.TecnicoRepositorio(db.tecnicoDao(), null, () -> false, Runnable::run);
        List<TecnicoEntity> todos = valor(repo.lista("", null));
        assertEquals(3, todos.size());
        assertEquals("Bruno Diaz", todos.get(2).nombre);
        assertEquals(1, valor(repo.lista("", TecnicoEntity.Estado.DISPONIBLE)).size());
        assertEquals(1, valor(repo.lista("98765432", null)).size());
        assertEquals(1, valor(repo.lista("7123", null)).size());
        assertEquals(1, valor(repo.lista("carl", TecnicoEntity.Estado.OCUPADO)).size());
        assertEquals(Integer.valueOf(1), valor(db.tecnicoDao().observarDisponibles()));
        assertEquals(Integer.valueOf(3), valor(db.tecnicoDao().observarTotal()));
    }
}
