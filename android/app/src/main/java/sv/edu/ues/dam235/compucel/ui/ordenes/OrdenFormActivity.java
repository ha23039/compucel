package sv.edu.ues.dam235.compucel.ui.ordenes;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.OrdenRepositorio;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.local.ClienteEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.util.Campos;

/**
 * ORD-03 Crear orden en tres pasos (cliente, dispositivo y falla, cotizacion con resumen) y
 * ORD-04 Editar orden con los mismos campos en una sola pantalla.
 */
public class OrdenFormActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "orden_id";
    private static final int PASOS = 3;

    private OrdenRepositorio ordenes;
    private OrdenEntity orden;
    private boolean edicion;
    private boolean cargada;
    private boolean huboCambios;
    private int paso = 1;
    private String clienteId;
    private String clienteNombre;
    private List<ClienteEntity> clientes = new ArrayList<>();

    private TextInputLayout tilCliente;
    private TextInputLayout tilDispositivo;
    private TextInputLayout tilFalla;
    private TextInputLayout tilCotizacion;
    private ChipGroup grupoCategoria;
    private View errorCategoria;
    private MaterialButton btAtras;
    private MaterialButton btContinuar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_orden_form);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> atras());

        ordenes = Proveedor.ordenes(this);
        tilCliente = findViewById(R.id.tilCliente);
        tilDispositivo = findViewById(R.id.tilDispositivo);
        tilFalla = findViewById(R.id.tilFalla);
        tilCotizacion = findViewById(R.id.tilCotizacion);
        grupoCategoria = findViewById(R.id.grupoCategoria);
        errorCategoria = findViewById(R.id.tvErrorCategoria);
        btAtras = findViewById(R.id.btAtras);
        btContinuar = findViewById(R.id.btContinuar);

        for (String categoria : TecnicoEntity.ESPECIALIDADES) {
            Chip chip = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
            chip.setId(View.generateViewId());
            chip.setText(categoria);
            chip.setCheckable(true);
            grupoCategoria.addView(chip);
        }
        grupoCategoria.setOnCheckedStateChangeListener((g, ids) -> {
            huboCambios = true;
            errorCategoria.setVisibility(View.GONE);
        });
        Campos.limpiarAlEscribir(tilDispositivo, tilFalla, tilCotizacion);
        vigilar(tilDispositivo, tilFalla, tilCotizacion);
        // El resumen del paso 3 sigue lo que se escribe en la cotizacion
        tilCotizacion.getEditText().addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!edicion && paso == PASOS) {
                    pintarResumen();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        Proveedor.clientes(this).lista(true, "").observe(this, lista ->
                clientes = lista == null ? new ArrayList<>() : lista);
        tilCliente.getEditText().setOnClickListener(v -> elegirCliente());
        tilCliente.setEndIconOnClickListener(v -> elegirCliente());

        String id = getIntent().getStringExtra(EXTRA_ID);
        edicion = id != null;
        if (edicion) {
            ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(R.string.editar_orden);
            findViewById(R.id.barraPasos).setVisibility(View.GONE);
            findViewById(R.id.bloqueResumen).setVisibility(View.GONE);
            btAtras.setVisibility(View.GONE);
            btContinuar.setText(R.string.guardar);
            ordenes.observar(id).observe(this, o -> {
                if (o != null && !cargada) {
                    cargada = true;
                    rellenar(o);
                }
            });
        }
        mostrarPaso();

        btAtras.setOnClickListener(v -> atras());
        btContinuar.setOnClickListener(v -> continuar());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                atras();
            }
        });
    }

    private void vigilar(TextInputLayout... campos) {
        TextWatcher vigia = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                huboCambios = true;
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        for (TextInputLayout campo : campos) {
            campo.getEditText().addTextChangedListener(vigia);
        }
    }

    private void rellenar(OrdenEntity o) {
        orden = o;
        clienteId = o.clienteId;
        clienteNombre = o.clienteNombre;
        tilCliente.getEditText().setText(o.clienteNombre);
        for (int i = 0; i < grupoCategoria.getChildCount(); i++) {
            Chip chip = (Chip) grupoCategoria.getChildAt(i);
            chip.setChecked(chip.getText().toString().equals(o.categoria));
        }
        tilDispositivo.getEditText().setText(o.dispositivo);
        tilFalla.getEditText().setText(o.falla);
        tilCotizacion.getEditText().setText(sinCeros(o.cotizacion));
        huboCambios = false;
    }

    private static String sinCeros(double valor) {
        return valor == Math.floor(valor) ? String.valueOf((long) valor) : String.valueOf(valor);
    }

    private void elegirCliente() {
        if (clientes.isEmpty()) {
            Toast.makeText(this, R.string.sin_clientes_para_orden, Toast.LENGTH_LONG).show();
            return;
        }
        String[] nombres = new String[clientes.size()];
        for (int i = 0; i < nombres.length; i++) {
            nombres[i] = clientes.get(i).nombre + " · " + clientes.get(i).telefono;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.elegir_cliente)
                .setItems(nombres, (d, cual) -> {
                    clienteId = clientes.get(cual).id;
                    clienteNombre = clientes.get(cual).nombre;
                    tilCliente.getEditText().setText(clienteNombre);
                    tilCliente.setError(null);
                    huboCambios = true;
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void mostrarPaso() {
        boolean todo = edicion;
        findViewById(R.id.paso1).setVisibility(todo || paso == 1 ? View.VISIBLE : View.GONE);
        findViewById(R.id.paso2).setVisibility(todo || paso == 2 ? View.VISIBLE : View.GONE);
        findViewById(R.id.paso3).setVisibility(todo || paso == 3 ? View.VISIBLE : View.GONE);
        if (todo) {
            return;
        }
        ((TextView) findViewById(R.id.tvPaso)).setText(getString(R.string.paso_x_de_y, paso, PASOS) + " · "
                + getString(paso == 1 ? R.string.paso_cliente : paso == 2 ? R.string.paso_dispositivo : R.string.paso_cotizacion));
        ((LinearProgressIndicator) findViewById(R.id.progresoPasos)).setProgress(paso);
        btAtras.setVisibility(paso == 1 ? View.INVISIBLE : View.VISIBLE);
        btContinuar.setText(paso == PASOS ? R.string.crear_orden : R.string.continuar);
        if (paso == PASOS) {
            pintarResumen();
        }
    }

    private void continuar() {
        if (edicion) {
            if (validarPaso1() & validarPaso2() & validarPaso3()) {
                guardar();
            }
            return;
        }
        boolean valido = paso == 1 ? validarPaso1() : paso == 2 ? validarPaso2() : validarPaso3();
        if (!valido) {
            return;
        }
        if (paso < PASOS) {
            paso++;
            mostrarPaso();
        } else {
            guardar();
        }
    }

    private void atras() {
        if (!edicion && paso > 1) {
            paso--;
            mostrarPaso();
            return;
        }
        if (!huboCambios) {
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cambios_sin_guardar_titulo)
                .setMessage(R.string.cambios_sin_guardar_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.descartar, (d, b) -> finish())
                .show();
    }

    private boolean validarPaso1() {
        if (clienteId == null) {
            Campos.mostrarError(tilCliente, R.string.error_cliente_orden);
            return false;
        }
        return true;
    }

    private String categoriaElegida() {
        int id = grupoCategoria.getCheckedChipId();
        if (id == View.NO_ID) {
            return null;
        }
        Chip chip = grupoCategoria.findViewById(id);
        return chip == null ? null : chip.getText().toString();
    }

    private boolean validarPaso2() {
        boolean valido = true;
        if (categoriaElegida() == null) {
            errorCategoria.setVisibility(View.VISIBLE);
            valido = false;
        }
        if (Campos.texto(tilDispositivo).trim().isEmpty()) {
            Campos.mostrarError(tilDispositivo, R.string.error_dispositivo);
            valido = false;
        }
        if (Campos.texto(tilFalla).trim().isEmpty()) {
            Campos.mostrarError(tilFalla, R.string.error_falla);
            valido = false;
        }
        return valido;
    }

    private Double cotizacion() {
        try {
            return Double.parseDouble(Campos.texto(tilCotizacion).trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean validarPaso3() {
        Double valor = cotizacion();
        if (valor == null || valor < 0 || valor.isNaN() || valor.isInfinite()) {
            Campos.mostrarError(tilCotizacion, R.string.error_cotizacion);
            return false;
        }
        return true;
    }

    private void pintarResumen() {
        Double valor = cotizacion();
        fila(R.id.resCliente, R.string.cliente, clienteNombre);
        fila(R.id.resCategoria, R.string.categoria, categoriaElegida());
        fila(R.id.resDispositivo, R.string.campo_dispositivo, Campos.texto(tilDispositivo).trim());
        fila(R.id.resFalla, R.string.falla, Campos.texto(tilFalla).trim());
        fila(R.id.resCotizacion, R.string.campo_cotizacion_corta, valor == null ? "" : InsigniaOrden.dinero(valor));
    }

    private void fila(int idFila, @StringRes int etiqueta, String valor) {
        View fila = findViewById(idFila);
        ((TextView) fila.findViewById(R.id.tvEtiqueta)).setText(etiqueta);
        ((TextView) fila.findViewById(R.id.tvValor)).setText(
                valor == null || valor.isEmpty() ? getString(R.string.sin_dato) : valor);
    }

    private void guardar() {
        OrdenEntity datos = edicion ? orden : OrdenEntity.nueva(Proveedor.sesion(this).correoActual());
        if (datos == null) {
            return;
        }
        datos.clienteId = clienteId;
        datos.categoria = categoriaElegida();
        datos.dispositivo = Campos.texto(tilDispositivo).trim();
        datos.falla = Campos.texto(tilFalla).trim();
        datos.cotizacion = cotizacion();
        btContinuar.setEnabled(false);
        btContinuar.setText(R.string.guardando);
        Resultado<Boolean> resultado = new Resultado<Boolean>() {
            @Override
            public void exito(Boolean sincronizado) {
                runOnUiThread(() -> {
                    Toast.makeText(OrdenFormActivity.this, edicion ? R.string.orden_guardada : R.string.orden_creada,
                            Toast.LENGTH_LONG).show();
                    if (!edicion) {
                        Intent intent = new Intent(OrdenFormActivity.this, OrdenDetalleActivity.class);
                        intent.putExtra(OrdenDetalleActivity.EXTRA_ID, datos.id);
                        startActivity(intent);
                    }
                    finish();
                });
            }

            @Override
            public void error(Exception e) {
                runOnUiThread(() -> {
                    btContinuar.setEnabled(true);
                    btContinuar.setText(edicion ? R.string.guardar : R.string.crear_orden);
                    Toast.makeText(OrdenFormActivity.this, R.string.error_general, Toast.LENGTH_LONG).show();
                });
            }
        };
        if (edicion) {
            ordenes.editar(datos, resultado);
        } else {
            ordenes.crear(datos, resultado);
        }
    }
}
