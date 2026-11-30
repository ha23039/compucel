package sv.edu.ues.dam235.compucel.datos.remoto;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.MemoryCacheSettings;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.List;

import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.local.ClienteEntity;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.ServicioEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.datos.local.UsuarioEntity;

/** Base de datos remota en Cloud Firestore (colecciones "usuarios", "clientes", "repuestos", "tecnicos", "movimientos", "ordenes" y "ordenesRepuestos"). */
public class FirestoreRemoto implements RemotoDatos {

    private static final String USUARIOS = "usuarios";
    private static final String CLIENTES = "clientes";
    private static final String REPUESTOS = "repuestos";
    private static final String TECNICOS = "tecnicos";
    private static final String MOVIMIENTOS = "movimientos";
    private static final String ORDENES = "ordenes";
    private static final String ORDENES_REPUESTOS = "ordenesRepuestos";
    private static final String SERVICIOS = "servicios";

    private final FirebaseFirestore db;

    public FirestoreRemoto() {
        db = FirebaseFirestore.getInstance();
        // Sin cache propia de Firestore: la unica base local es Room y los pendientes se ven en la app
        db.setFirestoreSettings(new FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                .build());
    }

    @Override
    public void guardarUsuario(UsuarioEntity usuario, Resultado<Void> resultado) {
        db.collection(USUARIOS).document(usuario.correo).set(usuario.toMap())
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void buscarUsuario(String correo, Resultado<UsuarioEntity> resultado) {
        db.collection(USUARIOS).document(correo).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful()) {
                            DocumentSnapshot documento = task.getResult();
                            if (documento.exists() && documento.getData() != null) {
                                resultado.exito(UsuarioEntity.fromMap(documento.getData()));
                            } else {
                                resultado.exito(null);
                            }
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    @Override
    public void guardarCliente(ClienteEntity cliente, Resultado<Void> resultado) {
        db.collection(CLIENTES).document(cliente.id).set(cliente.toMap())
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void eliminarCliente(String id, Resultado<Void> resultado) {
        db.collection(CLIENTES).document(id).delete()
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void listarClientes(Resultado<List<ClienteEntity>> resultado) {
        // Solo del servidor: sin red, la cache vacia haria creer que la nube no tiene clientes
        db.collection(CLIENTES).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            List<ClienteEntity> lista = new ArrayList<>();
                            for (QueryDocumentSnapshot documento : task.getResult()) {
                                lista.add(ClienteEntity.fromMap(documento.getId(), documento.getData()));
                            }
                            resultado.exito(lista);
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    @Override
    public void guardarRepuesto(RepuestoEntity repuesto, Resultado<Void> resultado) {
        db.collection(REPUESTOS).document(repuesto.id).set(repuesto.toMap())
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void eliminarRepuesto(String id, Resultado<Void> resultado) {
        db.collection(REPUESTOS).document(id).delete()
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void listarRepuestos(Resultado<List<RepuestoEntity>> resultado) {
        // Solo del servidor, por la misma razon que los clientes
        db.collection(REPUESTOS).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            List<RepuestoEntity> lista = new ArrayList<>();
                            for (QueryDocumentSnapshot documento : task.getResult()) {
                                lista.add(RepuestoEntity.fromMap(documento.getId(), documento.getData()));
                            }
                            resultado.exito(lista);
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    @Override
    public void guardarTecnico(TecnicoEntity tecnico, Resultado<Void> resultado) {
        db.collection(TECNICOS).document(tecnico.id).set(tecnico.toMap())
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void listarTecnicos(Resultado<List<TecnicoEntity>> resultado) {
        // Solo del servidor, por la misma razon que los clientes
        db.collection(TECNICOS).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            List<TecnicoEntity> lista = new ArrayList<>();
                            for (QueryDocumentSnapshot documento : task.getResult()) {
                                lista.add(TecnicoEntity.fromMap(documento.getId(), documento.getData()));
                            }
                            resultado.exito(lista);
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    @Override
    public void guardarMovimiento(MovimientoEntity movimiento, Resultado<Void> resultado) {
        db.collection(MOVIMIENTOS).document(movimiento.id).set(movimiento.toMap())
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void listarMovimientos(Resultado<List<MovimientoEntity>> resultado) {
        // Solo del servidor, por la misma razon que los clientes
        db.collection(MOVIMIENTOS).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            List<MovimientoEntity> lista = new ArrayList<>();
                            for (QueryDocumentSnapshot documento : task.getResult()) {
                                lista.add(MovimientoEntity.fromMap(documento.getId(), documento.getData()));
                            }
                            resultado.exito(lista);
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    @Override
    public void buscarTecnico(String id, Resultado<TecnicoEntity> resultado) {
        db.collection(TECNICOS).document(id).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful()) {
                            DocumentSnapshot documento = task.getResult();
                            if (documento.exists() && documento.getData() != null) {
                                resultado.exito(TecnicoEntity.fromMap(documento.getId(), documento.getData()));
                            } else {
                                resultado.exito(null);
                            }
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    @Override
    public void listarOrdenesDeTecnico(String tecnicoId, Resultado<List<OrdenEntity>> resultado) {
        db.collection(ORDENES).whereEqualTo("tecnicoId", tecnicoId).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            List<OrdenEntity> lista = new ArrayList<>();
                            for (QueryDocumentSnapshot documento : task.getResult()) {
                                lista.add(OrdenEntity.fromMap(documento.getId(), documento.getData()));
                            }
                            resultado.exito(lista);
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    @Override
    public void listarLineasDeOrdenes(List<String> ordenIds, Resultado<List<OrdenRepuestoEntity>> resultado) {
        if (ordenIds.isEmpty()) {
            resultado.exito(new ArrayList<>());
            return;
        }
        // "in" admite pocos valores por consulta: se pide por grupos y se juntan las respuestas
        List<Task<QuerySnapshot>> consultas = new ArrayList<>();
        for (int i = 0; i < ordenIds.size(); i += 10) {
            List<String> grupo = ordenIds.subList(i, Math.min(i + 10, ordenIds.size()));
            Query consulta = db.collection(ORDENES_REPUESTOS).whereIn("ordenId", grupo);
            consultas.add(consulta.get(Source.SERVER));
        }
        Tasks.whenAllComplete(consultas).addOnCompleteListener(new OnCompleteListener<List<Task<?>>>() {
            @Override
            public void onComplete(@NonNull Task<List<Task<?>>> todas) {
                List<OrdenRepuestoEntity> lista = new ArrayList<>();
                for (Task<QuerySnapshot> consulta : consultas) {
                    if (!consulta.isSuccessful()) {
                        resultado.error(consulta.getException());
                        return;
                    }
                    for (QueryDocumentSnapshot documento : consulta.getResult()) {
                        lista.add(OrdenRepuestoEntity.fromMap(documento.getId(), documento.getData()));
                    }
                }
                resultado.exito(lista);
            }
        });
    }

    @Override
    public void guardarOrden(OrdenEntity orden, Resultado<Void> resultado) {
        db.collection(ORDENES).document(orden.id).set(orden.toMap())
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void listarOrdenes(Resultado<List<OrdenEntity>> resultado) {
        // Solo del servidor, por la misma razon que los clientes
        db.collection(ORDENES).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            List<OrdenEntity> lista = new ArrayList<>();
                            for (QueryDocumentSnapshot documento : task.getResult()) {
                                lista.add(OrdenEntity.fromMap(documento.getId(), documento.getData()));
                            }
                            resultado.exito(lista);
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    @Override
    public void guardarLineaOrden(OrdenRepuestoEntity linea, Resultado<Void> resultado) {
        db.collection(ORDENES_REPUESTOS).document(linea.id).set(linea.toMap())
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void listarLineasOrden(Resultado<List<OrdenRepuestoEntity>> resultado) {
        db.collection(ORDENES_REPUESTOS).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            List<OrdenRepuestoEntity> lista = new ArrayList<>();
                            for (QueryDocumentSnapshot documento : task.getResult()) {
                                lista.add(OrdenRepuestoEntity.fromMap(documento.getId(), documento.getData()));
                            }
                            resultado.exito(lista);
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    @Override
    public void guardarServicio(ServicioEntity servicio, Resultado<Void> resultado) {
        db.collection(SERVICIOS).document(servicio.id).set(servicio.toMap())
                .addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void eliminarServicio(String id, Resultado<Void> resultado) {
        db.collection(SERVICIOS).document(id).delete().addOnCompleteListener(alTerminar(resultado));
    }

    @Override
    public void listarServicios(Resultado<List<ServicioEntity>> resultado) {
        // Solo del servidor, por la misma razon que los clientes
        db.collection(SERVICIOS).get(Source.SERVER)
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            List<ServicioEntity> lista = new ArrayList<>();
                            for (QueryDocumentSnapshot documento : task.getResult()) {
                                lista.add(ServicioEntity.fromMap(documento.getId(), documento.getData()));
                            }
                            resultado.exito(lista);
                        } else {
                            resultado.error(task.getException());
                        }
                    }
                });
    }

    private static OnCompleteListener<Void> alTerminar(Resultado<Void> resultado) {
        return new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                if (task.isSuccessful()) {
                    resultado.exito(null);
                } else {
                    resultado.error(task.getException());
                }
            }
        };
    }
}
