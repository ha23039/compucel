package sv.edu.ues.dam235.compucel.ui.inventario;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.local.MovimientoEntity;
import sv.edu.ues.dam235.compucel.datos.RepuestoRepositorio;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.util.Texto;

import java.util.List;

/** INV-02 Detalle del repuesto con editar y eliminar (INV-04). */
public class RepuestoDetalleActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "repuesto_id";

    private RepuestoRepositorio repuestos;
    private RepuestoEntity repuesto;
    private Menu menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_repuesto_detalle);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        repuestos = Proveedor.repuestos(this);
        String id = getIntent().getStringExtra(EXTRA_ID);
        repuestos.observar(id).observe(this, actual -> {
            // Si se elimino (o se confirmo el borrado en la nube) ya no hay nada que mostrar
            if (actual == null || actual.eliminado) {
                finish();
                return;
            }
            repuesto = actual;
            mostrar(actual);
        });
        Proveedor.movimientos(this).deRepuesto(id).observe(this, this::mostrarMovimientos);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_repuesto, menu);
        this.menu = menu;
        if (repuesto != null) {
            actualizarMenu(repuesto);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (repuesto == null) {
            return false;
        } else if (item.getItemId() == R.id.menu_editar) {
            Intent intent = new Intent(this, RepuestoFormActivity.class);
            intent.putExtra(RepuestoFormActivity.EXTRA_ID, repuesto.id);
            startActivity(intent);
            return true;
        } else if (item.getItemId() == R.id.menu_eliminar) {
            confirmarEliminar();
            return true;
        } else if (item.getItemId() == R.id.menu_estado) {
            Toast.makeText(this, EstadoSync.PENDIENTE.equals(repuesto.estadoSync)
                    ? R.string.repuesto_pendiente : R.string.sincronizacion_al_dia, Toast.LENGTH_SHORT).show();
            return true;
        } else {
            return super.onOptionsItemSelected(item);
        }
    }

    private void mostrar(RepuestoEntity r) {
        ((TextView) findViewById(R.id.tvNombre)).setText(r.nombre);
        ((TextView) findViewById(R.id.tvCodigo)).setText(r.codigo);
        InsigniaStock.aplicar(findViewById(R.id.tvStock), r);
        findViewById(R.id.badgePendiente).setVisibility(
                EstadoSync.PENDIENTE.equals(r.estadoSync) ? View.VISIBLE : View.GONE);
        dato(findViewById(R.id.filaDisponible), R.string.etiqueta_disponible, String.valueOf(r.stock));
        dato(findViewById(R.id.filaComprometido), R.string.etiqueta_comprometido, "0");
        Proveedor.ordenes(this).comprometidoDe(r.id).observe(this, n ->
                dato(findViewById(R.id.filaComprometido), R.string.etiqueta_comprometido, String.valueOf(n == null ? 0 : n)));
        dato(findViewById(R.id.filaUbicacion), R.string.etiqueta_ubicacion, r.ubicacion);
        dato(findViewById(R.id.filaCategoria), R.string.etiqueta_categoria, r.categoria);
        dato(findViewById(R.id.filaPrecio), R.string.etiqueta_precio, InsigniaStock.precio(r.precio));
        dato(findViewById(R.id.filaDescripcion), R.string.etiqueta_descripcion, r.descripcion);
        if (menu != null) {
            actualizarMenu(r);
        }
    }

    // INV-02: historial de solo lectura, del mas reciente al mas antiguo
    private void mostrarMovimientos(List<MovimientoEntity> movimientos) {
        ViewGroup lista = findViewById(R.id.listaMovimientos);
        View vacio = findViewById(R.id.vacioMovimientos);
        lista.removeAllViews();
        boolean hay = movimientos != null && !movimientos.isEmpty();
        vacio.setVisibility(hay ? View.GONE : View.VISIBLE);
        lista.setVisibility(hay ? View.VISIBLE : View.GONE);
        if (!hay) {
            return;
        }
        for (MovimientoEntity m : movimientos) {
            View fila = LayoutInflater.from(this).inflate(R.layout.item_movimiento, lista, false);
            boolean entrada = m.tipoActual() == MovimientoEntity.Tipo.ENTRADA_CANCELACION;
            ((TextView) fila.findViewById(R.id.tvTipo)).setText(entrada ? R.string.movimiento_entrada : R.string.movimiento_salida);
            String fecha = Texto.fechaHora(m.fecha);
            if (m.folio != null && !m.folio.isEmpty()) {
                fecha += " · " + getString(R.string.movimiento_folio, m.folio);
            }
            ((TextView) fila.findViewById(R.id.tvFecha)).setText(fecha);
            TextView cantidad = fila.findViewById(R.id.tvCantidad);
            cantidad.setText((entrada ? "+" : "-") + m.cantidad);
            cantidad.setTextColor(ContextCompat.getColor(this, entrada ? R.color.exito_texto : R.color.error_texto));
            lista.addView(fila);
        }
    }

    private void actualizarMenu(RepuestoEntity r) {
        boolean soloLectura = Proveedor.sesion(this).esTecnico();
        menu.findItem(R.id.menu_editar).setVisible(!soloLectura);
        menu.findItem(R.id.menu_eliminar).setVisible(!soloLectura);
        menu.findItem(R.id.menu_estado).setIcon(EstadoSync.PENDIENTE.equals(r.estadoSync)
                ? R.drawable.ic_cloud_upload : R.drawable.ic_cloud_done);
    }

    private void dato(View fila, @StringRes int etiqueta, String valor) {
        ((TextView) fila.findViewById(R.id.tvEtiqueta)).setText(etiqueta);
        ((TextView) fila.findViewById(R.id.tvValor)).setText(
                valor == null || valor.isEmpty() ? getString(R.string.sin_dato) : valor);
    }

    private void confirmarEliminar() {
        // INV-04: si hay ordenes abiertas con este repuesto se avisa antes de borrarlo
        Proveedor.ordenes(this).abiertasConRepuesto(repuesto.id, new Resultado<Integer>() {
            @Override
            public void exito(Integer abiertas) {
                runOnUiThread(() -> dialogoEliminar(abiertas == null ? 0 : abiertas));
            }

            @Override
            public void error(Exception e) {
                runOnUiThread(() -> dialogoEliminar(0));
            }
        });
    }

    private void dialogoEliminar(int abiertas) {
        String mensaje = getString(R.string.eliminar_repuesto_mensaje, repuesto.nombre);
        if (abiertas > 0) {
            mensaje = getResources().getQuantityString(R.plurals.aviso_repuesto_en_ordenes, abiertas, abiertas) + "\n\n" + mensaje;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.eliminar_repuesto_titulo)
                .setMessage(mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.eliminar, (dialogo, boton) ->
                        repuestos.eliminar(repuesto.id, new Resultado<Boolean>() {
                            @Override
                            public void exito(Boolean sincronizado) {
                                runOnUiThread(() -> Toast.makeText(RepuestoDetalleActivity.this,
                                        sincronizado ? R.string.repuesto_eliminado : R.string.eliminado_local,
                                        Toast.LENGTH_LONG).show());
                            }

                            @Override
                            public void error(Exception e) {
                                runOnUiThread(() -> Toast.makeText(RepuestoDetalleActivity.this,
                                        R.string.error_general, Toast.LENGTH_LONG).show());
                            }
                        }))
                .show();
    }
}
