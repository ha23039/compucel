package sv.edu.ues.dam235.compucel.datos.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Una instalacion de la v0.3.0 (base de datos version 1: solo usuarios y clientes) debe llegar a la version
 * actual con todas las migraciones encadenadas y sin perder lo que ya tenia.
 */
@RunWith(AndroidJUnit4.class)
public class MigracionTest {

    private static final String NOMBRE = "migracion_prueba.db";
    private Context ctx;

    @Before
    public void prepararBaseDeLaVersion1() {
        ctx = ApplicationProvider.getApplicationContext();
        ctx.deleteDatabase(NOMBRE);
        File archivo = ctx.getDatabasePath(NOMBRE);
        archivo.getParentFile().mkdirs();
        SQLiteDatabase v1 = SQLiteDatabase.openOrCreateDatabase(archivo, null);
        v1.execSQL("CREATE TABLE IF NOT EXISTS `usuarios` (`correo` TEXT NOT NULL, `nombre` TEXT, `claveHash` TEXT,"
                + " `estadoSync` TEXT, `actualizadoEn` INTEGER NOT NULL, PRIMARY KEY(`correo`))");
        v1.execSQL("CREATE TABLE IF NOT EXISTS `clientes` (`id` TEXT NOT NULL, `nombre` TEXT, `telefono` TEXT,"
                + " `correo` TEXT, `direccion` TEXT, `activo` INTEGER NOT NULL, `creadoPor` TEXT, `estadoSync` TEXT,"
                + " `eliminado` INTEGER NOT NULL, `actualizadoEn` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        v1.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)");
        v1.execSQL("INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES (42, 'hash-de-la-version-1')");
        v1.execSQL("INSERT INTO usuarios VALUES ('erick@ues.edu.sv', 'Erick Hernandez', '$2a$10$hash', 'SINCRONIZADO', 5)");
        v1.execSQL("INSERT INTO clientes VALUES ('c1', 'Ana Perez', '7000-0000', NULL, NULL, 1, 'erick@ues.edu.sv', 'SINCRONIZADO', 0, 7)");
        v1.setVersion(1);
        v1.close();
    }

    @After
    public void limpiar() {
        ctx.deleteDatabase(NOMBRE);
    }

    @Test
    public void instalacionDeLaVersion1LlegaALaActualConsusDatos() {
        AppDatabase db = Room.databaseBuilder(ctx, AppDatabase.class, NOMBRE)
                .addMigrations(AppDatabase.MIGRACION_1_2, AppDatabase.MIGRACION_2_3, AppDatabase.MIGRACION_3_4,
                        AppDatabase.MIGRACION_4_5, AppDatabase.MIGRACION_5_6, AppDatabase.MIGRACION_6_7, AppDatabase.MIGRACION_7_8, AppDatabase.MIGRACION_8_9)
                .allowMainThreadQueries().build();
        try {
            // Lo que ya tenia
            UsuarioEntity usuario = db.usuarioDao().buscar("erick@ues.edu.sv");
            assertEquals("Erick Hernandez", usuario.nombre);
            // Las cuentas anteriores a los roles son Administrador y no tienen ficha de tecnico
            assertEquals("ADMIN", usuario.rol);
            assertNull(usuario.tecnicoId);
            // Las cuentas anteriores no tienen negocio ni telefono
            assertNull(usuario.negocio);
            assertNull(usuario.telefono);
            assertEquals("Ana Perez", db.clienteDao().buscar("c1").nombre);

            // Las tablas y columnas nuevas funcionan
            TecnicoEntity tecnico = TecnicoEntity.nuevo("erick@ues.edu.sv");
            tecnico.nombre = "Luis Mena";
            tecnico.accesoCorreo = "luis@compucel.test";
            db.tecnicoDao().guardar(tecnico);
            assertEquals("luis@compucel.test", db.tecnicoDao().buscar(tecnico.id).accesoCorreo);

            OrdenEntity orden = OrdenEntity.nueva("erick@ues.edu.sv");
            orden.folio = "OR-0001";
            orden.numero = 1;
            orden.clienteId = "c1";
            orden.clienteTelefono = "7000-0000";
            orden.cerradaEn = 99;
            db.ordenDao().guardar(orden);
            OrdenEntity leida = db.ordenDao().buscar(orden.id);
            assertNotNull(leida);
            assertEquals("7000-0000", leida.clienteTelefono);
            assertEquals(99, leida.cerradaEn);

            // El catalogo de servicios (version 9) tambien funciona
            ServicioEntity servicio = ServicioEntity.nuevo();
            servicio.nombre = "Cambio de pantalla";
            servicio.descripcion = "Incluye mano de obra";
            servicio.costo = 25;
            servicio.tiempoMinutos = 60;
            db.servicioDao().guardar(servicio);
            assertEquals(1, db.servicioDao().pendientes().size());

            UsuarioEntity cuentaTecnico = new UsuarioEntity();
            cuentaTecnico.correo = "luis@compucel.test";
            cuentaTecnico.rol = "TECNICO";
            cuentaTecnico.tecnicoId = tecnico.id;
            db.usuarioDao().guardar(cuentaTecnico);
            assertEquals(tecnico.id, db.usuarioDao().buscar("luis@compucel.test").tecnicoId);
            assertTrue(db.isOpen());
        } finally {
            db.close();
        }
    }
}
