package sv.edu.ues.dam235.compucel.datos.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface RepuestoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardar(RepuestoEntity repuesto);

    @Query("SELECT * FROM repuestos WHERE id = :id")
    RepuestoEntity buscar(String id);

    @Query("SELECT * FROM repuestos WHERE id = :id")
    LiveData<RepuestoEntity> observar(String id);

    /**
     * Busqueda por nombre o codigo con los filtros de INV-05. Una lista de categorias vacia no filtra;
     * los tres estados de stock en falso tampoco (lo resuelve el repositorio pasando todos en verdadero).
     */
    @Query("SELECT * FROM repuestos WHERE eliminado = 0"
            + " AND (nombre LIKE '%' || :filtro || '%' OR codigo LIKE '%' || :filtro || '%')"
            + " AND (:sinCategorias = 1 OR categoria IN (:categorias))"
            + " AND precio >= :precioMin AND precio <= :precioMax"
            + " AND ((:disponible = 1 AND stock >= 5) OR (:bajo = 1 AND stock BETWEEN 1 AND 4)"
            + " OR (:agotado = 1 AND stock <= 0))"
            + " ORDER BY nombre COLLATE NOCASE")
    LiveData<List<RepuestoEntity>> observarLista(String filtro, boolean sinCategorias, List<String> categorias,
                                                 double precioMin, double precioMax,
                                                 boolean disponible, boolean bajo, boolean agotado);

    @Query("SELECT DISTINCT categoria FROM repuestos WHERE eliminado = 0 AND categoria IS NOT NULL"
            + " AND categoria <> '' ORDER BY categoria COLLATE NOCASE")
    LiveData<List<String>> observarCategorias();

    /** Cuantos repuestos vivos usan ese codigo (sin distinguir mayusculas), sin contar el propio. */
    @Query("SELECT COUNT(*) FROM repuestos WHERE eliminado = 0 AND codigo = :codigo COLLATE NOCASE AND id <> :id")
    int contarCodigo(String codigo, String id);

    @Query("SELECT * FROM repuestos WHERE eliminado = 0 ORDER BY nombre COLLATE NOCASE")
    List<RepuestoEntity> vivos();

    @Query("SELECT * FROM repuestos WHERE estadoSync = 'PENDIENTE'")
    List<RepuestoEntity> pendientes();

    @Query("SELECT * FROM repuestos WHERE estadoSync = 'SINCRONIZADO'")
    List<RepuestoEntity> sincronizados();

    @Query("SELECT COUNT(*) FROM repuestos WHERE estadoSync = 'PENDIENTE'")
    LiveData<Integer> observarPendientes();

    @Query("SELECT COUNT(*) FROM repuestos WHERE eliminado = 0 AND stock < 5")
    LiveData<Integer> observarStockBajo();

    @Query("SELECT COUNT(*) FROM repuestos WHERE eliminado = 0")
    LiveData<Integer> observarTotal();

    @Query("DELETE FROM repuestos WHERE id = :id")
    void borrar(String id);
}
