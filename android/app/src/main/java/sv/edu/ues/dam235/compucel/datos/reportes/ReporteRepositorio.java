package sv.edu.ues.dam235.compucel.datos.reportes;

import java.util.List;
import java.util.concurrent.Executor;

import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.local.OrdenDao;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoDao;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoDao;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;

/** Lee de la base local todo lo que necesitan los reportes. Los reportes se calculan sin conexion. */
public class ReporteRepositorio {

    /** Foto de los datos en un momento. */
    public static final class Datos {
        public List<OrdenEntity> ordenes;
        public List<OrdenRepuestoEntity> lineas;
        public List<TecnicoEntity> tecnicos;
        public List<RepuestoEntity> repuestos;
    }

    private final OrdenDao ordenDao;
    private final TecnicoDao tecnicoDao;
    private final RepuestoDao repuestoDao;
    private final Executor executor;

    public ReporteRepositorio(OrdenDao ordenDao, TecnicoDao tecnicoDao, RepuestoDao repuestoDao, Executor executor) {
        this.ordenDao = ordenDao;
        this.tecnicoDao = tecnicoDao;
        this.repuestoDao = repuestoDao;
        this.executor = executor;
    }

    public void cargar(Resultado<Datos> resultado) {
        executor.execute(() -> {
            try {
                Datos d = new Datos();
                d.ordenes = ordenDao.todas();
                d.lineas = ordenDao.todasLineas();
                d.tecnicos = tecnicoDao.todos();
                d.repuestos = repuestoDao.vivos();
                resultado.exito(d);
            } catch (RuntimeException e) {
                resultado.error(e);
            }
        });
    }
}
