package sv.edu.ues.dam235.compucel.datos.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.annotation.NonNull;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import androidx.annotation.NonNull;

/** Base de datos local (SQLite con Room). */
@Database(entities = {UsuarioEntity.class, ClienteEntity.class, RepuestoEntity.class, TecnicoEntity.class,
        MovimientoEntity.class, OrdenEntity.class, OrdenRepuestoEntity.class, ServicioEntity.class}, version = 9, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static final String NOMBRE = "compucel.db";
    private static volatile AppDatabase instancia;

    public abstract UsuarioDao usuarioDao();

    public abstract ClienteDao clienteDao();

    public abstract RepuestoDao repuestoDao();

    public abstract TecnicoDao tecnicoDao();

    public abstract MovimientoDao movimientoDao();

    public abstract OrdenDao ordenDao();

    /** Version 2: agrega el inventario de repuestos sin tocar usuarios ni clientes. */
    static final Migration MIGRACION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `repuestos` (`id` TEXT NOT NULL, `codigo` TEXT, `nombre` TEXT,"
                    + " `descripcion` TEXT, `categoria` TEXT, `precio` REAL NOT NULL, `stock` INTEGER NOT NULL,"
                    + " `ubicacion` TEXT, `creadoPor` TEXT, `estadoSync` TEXT, `eliminado` INTEGER NOT NULL,"
                    + " `actualizadoEn` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        }
    };

    /** Version 3: agrega los tecnicos sin tocar lo anterior. */
    static final Migration MIGRACION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `tecnicos` (`id` TEXT NOT NULL, `nombre` TEXT, `dui` TEXT,"
                    + " `telefono` TEXT, `correo` TEXT, `especialidades` TEXT, `estado` TEXT, `ingresoEn` INTEGER NOT NULL,"
                    + " `creadoPor` TEXT, `estadoSync` TEXT, `actualizadoEn` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        }
    };

    /** Version 4: agrega el historial de movimientos de stock. */
    static final Migration MIGRACION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `movimientos` (`id` TEXT NOT NULL, `repuestoId` TEXT, `tipo` TEXT,"
                    + " `cantidad` INTEGER NOT NULL, `folio` TEXT, `fecha` INTEGER NOT NULL, `creadoPor` TEXT,"
                    + " `estadoSync` TEXT, `actualizadoEn` INTEGER NOT NULL, PRIMARY KEY(`id`))");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_repuestoId` ON `movimientos` (`repuestoId`)");
        }
    };

    /** Version 5: agrega las ordenes de reparacion y los repuestos usados en cada una. */
    static final Migration MIGRACION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `ordenes` (`id` TEXT NOT NULL, `folio` TEXT, `numero` INTEGER NOT NULL,"
                    + " `clienteId` TEXT, `clienteNombre` TEXT, `categoria` TEXT, `dispositivo` TEXT, `falla` TEXT,"
                    + " `cotizacion` REAL NOT NULL, `estado` TEXT, `tecnicoId` TEXT, `tecnicoNombre` TEXT,"
                    + " `creadoPor` TEXT, `creadaEn` INTEGER NOT NULL, `estadoSync` TEXT, `actualizadoEn` INTEGER NOT NULL,"
                    + " PRIMARY KEY(`id`))");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_ordenes_estado` ON `ordenes` (`estado`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_ordenes_tecnicoId` ON `ordenes` (`tecnicoId`)");
            db.execSQL("CREATE TABLE IF NOT EXISTS `ordenes_repuestos` (`id` TEXT NOT NULL, `ordenId` TEXT, `repuestoId` TEXT,"
                    + " `codigo` TEXT, `nombre` TEXT, `cantidad` INTEGER NOT NULL, `precio` REAL NOT NULL,"
                    + " `fecha` INTEGER NOT NULL, `estadoSync` TEXT, `actualizadoEn` INTEGER NOT NULL, PRIMARY KEY(`id`))");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_ordenes_repuestos_ordenId` ON `ordenes_repuestos` (`ordenId`)");
        }
    };

    /** Version 6: la orden recuerda cuando se cerro, para los reportes por fecha. */
    static final Migration MIGRACION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `ordenes` ADD COLUMN `cerradaEn` INTEGER NOT NULL DEFAULT 0");
        }
    };

    /** Version 7: roles (cuenta con rol y ficha de tecnico), acceso del tecnico y telefono del cliente en la orden. */
    static final Migration MIGRACION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `usuarios` ADD COLUMN `rol` TEXT NOT NULL DEFAULT 'ADMIN'");
            db.execSQL("ALTER TABLE `usuarios` ADD COLUMN `tecnicoId` TEXT");
            db.execSQL("ALTER TABLE `tecnicos` ADD COLUMN `accesoCorreo` TEXT");
            db.execSQL("ALTER TABLE `ordenes` ADD COLUMN `clienteTelefono` TEXT");
        }
    };

    /** Version 8: negocio y telefono de la cuenta (formulario de registro). */
    static final Migration MIGRACION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `usuarios` ADD COLUMN `negocio` TEXT");
            db.execSQL("ALTER TABLE `usuarios` ADD COLUMN `telefono` TEXT");
        }
    };

    /** Version 9: catalogo de servicios del taller (modulo Servicios). */
    static final Migration MIGRACION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `servicios` (`id` TEXT NOT NULL, `nombre` TEXT, `descripcion` TEXT,"
                    + " `costo` REAL NOT NULL, `tiempoMinutos` INTEGER NOT NULL, `estadoSync` TEXT,"
                    + " `eliminado` INTEGER NOT NULL, `actualizadoEn` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        }
    };

    public abstract ServicioDao servicioDao();

    public static AppDatabase obtener(Context context) {
        if (instancia == null) {
            synchronized (AppDatabase.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, NOMBRE)
                            .addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6, MIGRACION_6_7,
                                    MIGRACION_7_8, MIGRACION_8_9).build();
                }
            }
        }
        return instancia;
    }
}
