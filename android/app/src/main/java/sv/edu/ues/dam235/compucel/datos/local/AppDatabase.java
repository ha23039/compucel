package sv.edu.ues.dam235.compucel.datos.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import androidx.annotation.NonNull;

/** Base de datos local (SQLite con Room). */
@Database(entities = {UsuarioEntity.class, ClienteEntity.class, RepuestoEntity.class}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static final String NOMBRE = "compucel.db";
    private static volatile AppDatabase instancia;

    public abstract UsuarioDao usuarioDao();

    public abstract ClienteDao clienteDao();

    public abstract RepuestoDao repuestoDao();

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

    public static AppDatabase obtener(Context context) {
        if (instancia == null) {
            synchronized (AppDatabase.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, NOMBRE)
                            .addMigrations(MIGRACION_1_2).build();
                }
            }
        }
        return instancia;
    }
}
