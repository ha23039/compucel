package sv.edu.ues.dam235.compucel.ui.inventario;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.ErrorNegocio;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.RepuestoRepositorio;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.util.Campos;

/** INV-03 Agregar o editar repuesto. El codigo es unico y no se cambia despues de crearlo. */
public class RepuestoFormActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "repuesto_id";

    private TextInputLayout tilCodigo;
    private TextInputLayout tilNombre;
    private TextInputLayout tilDescripcion;
    private TextInputLayout tilCategoria;
    private TextInputLayout tilPrecio;
    private TextInputLayout tilStock;
    private TextInputLayout tilUbicacion;
    private MaterialButton btGuardar;
    private RepuestoRepositorio repuestos;
    // Se crea una sola vez: repetir "Guardar" no duplica el repuesto
    private RepuestoEntity repuesto;
    private boolean edicion;
    private boolean huboCambios;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_repuesto_form);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> salir());
        tilCodigo = findViewById(R.id.tilCodigo);
        tilNombre = findViewById(R.id.tilNombre);
        tilDescripcion = findViewById(R.id.tilDescripcion);
        tilCategoria = findViewById(R.id.tilCategoria);
        tilPrecio = findViewById(R.id.tilPrecio);
        tilStock = findViewById(R.id.tilStock);
        tilUbicacion = findViewById(R.id.tilUbicacion);
        btGuardar = findViewById(R.id.btGuardar);
        repuestos = Proveedor.repuestos(this);
        Campos.limpiarAlEscribir(tilCodigo, tilNombre, tilCategoria, tilPrecio, tilStock);

        String id = getIntent().getStringExtra(EXTRA_ID);
        if (id == null) {
            repuesto = RepuestoEntity.nuevo(Proveedor.sesion(this).correoActual());
            vigilarCambios();
        } else {
            edicion = true;
            toolbar.setTitle(R.string.editar_repuesto);
            btGuardar.setEnabled(false);
            // El codigo identifica al repuesto: solo se escribe al crearlo
            tilCodigo.getEditText().setEnabled(false);
            tilCodigo.setHelperText(getString(R.string.ayuda_codigo_fijo));
            // La cantidad inicial se escribe solo en el alta; despues cambia con los movimientos de las ordenes
            tilStock.getEditText().setEnabled(false);
            tilStock.setHelperText(getString(R.string.ayuda_stock_fijo));
            repuestos.observar(id).observe(this, existente -> {
                if (existente != null && repuesto == null) {
                    repuesto = existente;
                    tilCodigo.getEditText().setText(existente.codigo);
                    tilNombre.getEditText().setText(existente.nombre);
                    tilDescripcion.getEditText().setText(existente.descripcion);
                    tilCategoria.getEditText().setText(existente.categoria);
                    tilPrecio.getEditText().setText(String.format(Locale.US, "%.2f", existente.precio));
                    tilStock.getEditText().setText(String.valueOf(existente.stock));
                    tilUbicacion.getEditText().setText(existente.ubicacion);
                    btGuardar.setEnabled(true);
                    vigilarCambios();
                }
            });
        }

        btGuardar.setOnClickListener(v -> guardar());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                salir();
            }
        });
    }

    private void guardar() {
        String codigo = Campos.texto(tilCodigo).trim();
        String nombre = Campos.texto(tilNombre).trim();
        String categoria = Campos.texto(tilCategoria).trim();
        Double precio = decimal(Campos.texto(tilPrecio));
        Integer stock = entero(Campos.texto(tilStock));
        boolean valido = true;
        if (codigo.isEmpty()) {
            Campos.mostrarError(tilCodigo, R.string.error_codigo);
            valido = false;
        }
        if (nombre.isEmpty()) {
            Campos.mostrarError(tilNombre, R.string.error_nombre_obligatorio);
            valido = false;
        }
        if (categoria.isEmpty()) {
            Campos.mostrarError(tilCategoria, R.string.error_categoria);
            valido = false;
        }
        if (precio == null || precio < 0) {
            Campos.mostrarError(tilPrecio, R.string.error_precio);
            valido = false;
        }
        if (stock == null || stock < 0) {
            Campos.mostrarError(tilStock, R.string.error_stock);
            valido = false;
        }
        if (!valido) {
            return;
        }
        String descripcion = Campos.texto(tilDescripcion).trim();
        String ubicacion = Campos.texto(tilUbicacion).trim();
        repuesto.codigo = codigo;
        repuesto.nombre = nombre;
        repuesto.descripcion = descripcion.isEmpty() ? null : descripcion;
        repuesto.categoria = categoria;
        repuesto.precio = precio;
        repuesto.stock = stock;
        repuesto.ubicacion = ubicacion.isEmpty() ? null : ubicacion;
        btGuardar.setEnabled(false);
        btGuardar.setText(R.string.guardando);
        repuestos.guardar(repuesto, new Resultado<Boolean>() {
            @Override
            public void exito(Boolean sincronizado) {
                runOnUiThread(() -> {
                    Toast.makeText(RepuestoFormActivity.this,
                            sincronizado ? R.string.repuesto_guardado : R.string.guardado_local, Toast.LENGTH_LONG).show();
                    finish();
                });
            }

            @Override
            public void error(Exception e) {
                runOnUiThread(() -> {
                    btGuardar.setEnabled(true);
                    btGuardar.setText(R.string.guardar);
                    if (e instanceof ErrorNegocio
                            && ((ErrorNegocio) e).getTipo() == ErrorNegocio.Tipo.CODIGO_EXISTE) {
                        Campos.mostrarError(tilCodigo, R.string.error_codigo_existe);
                    } else {
                        Toast.makeText(RepuestoFormActivity.this, R.string.error_general, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private static Double decimal(String texto) {
        try {
            return Double.parseDouble(texto.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer entero(String texto) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Pregunta antes de salir si hay datos escritos sin guardar (patron Formulario del PRD)
    private void salir() {
        if (!huboCambios) {
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cambios_sin_guardar_titulo)
                .setMessage(R.string.cambios_sin_guardar_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.descartar, (dialogo, boton) -> finish())
                .show();
    }

    private void vigilarCambios() {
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
        for (TextInputLayout campo : new TextInputLayout[]{tilCodigo, tilNombre, tilDescripcion, tilCategoria,
                tilPrecio, tilStock, tilUbicacion}) {
            campo.getEditText().addTextChangedListener(vigia);
        }
    }
}
