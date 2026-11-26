package sv.edu.ues.dam235.compucel.ui.ordenes;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.Actor;
import sv.edu.ues.dam235.compucel.datos.OrdenRepositorio;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.util.Texto;

/** ORD-02 Detalle de la orden con cambiar estado, editar, asignar tecnico y agregar repuesto. */
public class OrdenDetalleActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "orden_id";

    private OrdenRepositorio ordenes;
    private OrdenEntity orden;
    private List<OrdenRepuestoEntity> lineas;
    private Menu menu;
    private Actor actor;
    private String clienteObservado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_orden_detalle);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        ordenes = Proveedor.ordenes(this);
        actor = Proveedor.sesion(this).actor();
        String id = getIntent().getStringExtra(EXTRA_ID);
        ordenes.observar(id).observe(this, actual -> {
            if (actual == null) {
                finish();
                return;
            }
            orden = actual;
            mostrar(actual);
        });
        ordenes.repuestosDe(id).observe(this, lista -> {
            lineas = lista;
            mostrarRepuestos(lista);
        });

        findViewById(R.id.btCambiarEstado).setOnClickListener(v -> {
            if (orden == null) {
                return;
            }
            if (actor.esTecnico()) {
                HojasOrden.avanzar(this, orden, ordenes, actor);
            } else {
                HojasOrden.cambiarEstado(this, orden, unidades(), ordenes, actor);
            }
        });
        findViewById(R.id.btAsignar).setOnClickListener(v -> {
            if (orden != null) {
                HojasOrden.asignarTecnico(this, orden, Proveedor.tecnicos(this), ordenes);
            }
        });
        findViewById(R.id.btAgregarRepuesto).setOnClickListener(v -> {
            if (orden != null) {
                HojasOrden.agregarRepuesto(this, orden, Proveedor.repuestos(this), ordenes, actor);
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_orden, menu);
        this.menu = menu;
        if (orden != null) {
            actualizarMenu(orden);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (orden == null) {
            return false;
        } else if (item.getItemId() == R.id.menu_editar) {
            Intent intent = new Intent(this, OrdenFormActivity.class);
            intent.putExtra(OrdenFormActivity.EXTRA_ID, orden.id);
            startActivity(intent);
            return true;
        } else if (item.getItemId() == R.id.menu_estado) {
            Toast.makeText(this, EstadoSync.PENDIENTE.equals(orden.estadoSync)
                    ? R.string.orden_pendiente_envio : R.string.sincronizacion_al_dia, Toast.LENGTH_SHORT).show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private int unidades() {
        int total = 0;
        if (lineas != null) {
            for (OrdenRepuestoEntity l : lineas) {
                total += l.cantidad;
            }
        }
        return total;
    }

    private void mostrar(OrdenEntity o) {
        OrdenEntity.Estado estado = o.estadoActual();
        ((TextView) findViewById(R.id.tvFolio)).setText(o.folio);
        InsigniaOrden.aplicar(findViewById(R.id.tvEstado), estado);
        ((TextView) findViewById(R.id.tvFecha)).setText(Texto.fechaHora(o.creadaEn));
        findViewById(R.id.tvPendiente).setVisibility(
                EstadoSync.PENDIENTE.equals(o.estadoSync) ? View.VISIBLE : View.GONE);
        dato(R.id.filaCliente, R.string.cliente, o.clienteNombre);
        mostrarTelefono(o);
        dato(R.id.filaCategoria, R.string.categoria, o.categoria);
        dato(R.id.filaDispositivo, R.string.campo_dispositivo, o.dispositivo);
        dato(R.id.filaFalla, R.string.falla, o.falla);
        dato(R.id.filaCotizacion, R.string.campo_cotizacion_corta, InsigniaOrden.dinero(o.cotizacion));
        ((TextView) findViewById(R.id.tvTecnico)).setText(o.tieneTecnico() ? o.tecnicoNombre
                : getString(R.string.sin_asignar));
        boolean abierta = !estado.esFinal();
        boolean tecnico = actor.esTecnico();
        findViewById(R.id.btAsignar).setVisibility(abierta && !tecnico ? View.VISIBLE : View.GONE);
        ((com.google.android.material.button.MaterialButton) findViewById(R.id.btAsignar))
                .setText(o.tieneTecnico() ? R.string.cambiar_tecnico : R.string.asignar_tecnico);
        findViewById(R.id.btAgregarRepuesto).setVisibility(abierta ? View.VISIBLE : View.GONE);
        // El Tecnico tiene un solo boton contextual y nada cuando la orden ya termino (MIS-02)
        boolean hayAccion = abierta;
        if (tecnico) {
            OrdenEntity.Estado siguiente = HojasOrden.siguiente(estado);
            hayAccion = siguiente != null;
            if (hayAccion) {
                ((com.google.android.material.button.MaterialButton) findViewById(R.id.btCambiarEstado)).setText(
                        siguiente == OrdenEntity.Estado.EN_PROGRESO ? R.string.iniciar_reparacion : R.string.marcar_completada);
            }
        }
        findViewById(R.id.barraAccion).setVisibility(hayAccion ? View.VISIBLE : View.GONE);
        if (menu != null) {
            actualizarMenu(o);
        }
    }

    private void actualizarMenu(OrdenEntity o) {
        menu.findItem(R.id.menu_estado).setIcon(EstadoSync.PENDIENTE.equals(o.estadoSync)
                ? R.drawable.ic_cloud_upload : R.drawable.ic_cloud_done);
        menu.findItem(R.id.menu_editar).setVisible(!o.estadoActual().esFinal() && !actor.esTecnico());
    }

    // Telefono guardado en la orden; las anteriores a ese dato lo buscan en el cliente. Tocarlo abre el marcador (MIS-02)
    private void mostrarTelefono(OrdenEntity o) {
        String telefono = o.clienteTelefono;
        dato(R.id.filaTelefono, R.string.telefono_cliente, telefono);
        View fila = findViewById(R.id.filaTelefono);
        fila.setOnClickListener(telefono == null || telefono.isEmpty() ? null : v ->
                startActivity(new Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + telefono))));
        if ((telefono == null || telefono.isEmpty()) && !o.clienteId.equals(clienteObservado)) {
            clienteObservado = o.clienteId;
            Proveedor.clientes(this).observar(o.clienteId).observe(this, c -> {
                if (c != null && c.telefono != null && !c.telefono.isEmpty()) {
                    dato(R.id.filaTelefono, R.string.telefono_cliente, c.telefono);
                    findViewById(R.id.filaTelefono).setOnClickListener(v -> startActivity(
                            new Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + c.telefono))));
                }
            });
        }
    }

    private void mostrarRepuestos(List<OrdenRepuestoEntity> lista) {
        LinearLayout contenedor = findViewById(R.id.llRepuestos);
        contenedor.removeAllViews();
        boolean hay = lista != null && !lista.isEmpty();
        findViewById(R.id.tvSinRepuestos).setVisibility(hay ? View.GONE : View.VISIBLE);
        if (!hay) {
            return;
        }
        for (OrdenRepuestoEntity l : lista) {
            View fila = LayoutInflater.from(this).inflate(R.layout.item_linea_orden, contenedor, false);
            ((TextView) fila.findViewById(R.id.tvNombre)).setText(l.nombre);
            ((TextView) fila.findViewById(R.id.tvDetalle)).setText(getString(R.string.linea_detalle,
                    l.codigo, l.cantidad, InsigniaOrden.dinero(l.precio)));
            ((TextView) fila.findViewById(R.id.tvSubtotal)).setText(InsigniaOrden.dinero(l.subtotal()));
            contenedor.addView(fila);
        }
    }

    private void dato(int idFila, @StringRes int etiqueta, String valor) {
        View fila = findViewById(idFila);
        ((TextView) fila.findViewById(R.id.tvEtiqueta)).setText(etiqueta);
        ((TextView) fila.findViewById(R.id.tvValor)).setText(
                valor == null || valor.isEmpty() ? getString(R.string.sin_dato) : valor);
    }
}
