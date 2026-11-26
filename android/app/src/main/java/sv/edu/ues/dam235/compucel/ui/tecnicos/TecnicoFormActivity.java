package sv.edu.ues.dam235.compucel.ui.tecnicos;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.ErrorNegocio;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.TecnicoRepositorio;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.util.Campos;
import sv.edu.ues.dam235.compucel.util.Texto;
import sv.edu.ues.dam235.compucel.util.Validaciones;

/** TEC-03 Agregar o editar tecnico. El DUI es unico y no se cambia despues del alta. */
public class TecnicoFormActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "tecnico_id";

    private TextInputLayout tilNombre;
    private TextInputLayout tilDui;
    private TextInputLayout tilTelefono;
    private TextInputLayout tilCorreo;
    private TextInputLayout tilAccesoCorreo;
    private TextInputLayout tilAccesoClave;
    private View seccionAcceso;
    private ChipGroup grupoEspecialidades;
    private View tvErrorEspecialidades;
    private MaterialButton btGuardar;
    private TecnicoRepositorio tecnicos;
    // Se crea una sola vez: repetir "Guardar" no duplica el tecnico
    private TecnicoEntity tecnico;
    private boolean huboCambios;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tecnico_form);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> salir());
        tilNombre = findViewById(R.id.tilNombre);
        tilDui = findViewById(R.id.tilDui);
        tilTelefono = findViewById(R.id.tilTelefono);
        tilCorreo = findViewById(R.id.tilCorreo);
        tilAccesoCorreo = findViewById(R.id.tilAccesoCorreo);
        tilAccesoClave = findViewById(R.id.tilAccesoClave);
        seccionAcceso = findViewById(R.id.seccionAcceso);
        grupoEspecialidades = findViewById(R.id.grupoEspecialidades);
        tvErrorEspecialidades = findViewById(R.id.tvErrorEspecialidades);
        btGuardar = findViewById(R.id.btGuardar);
        tecnicos = Proveedor.tecnicos(this);
        Campos.limpiarAlEscribir(tilNombre, tilDui, tilTelefono, tilCorreo, tilAccesoCorreo, tilAccesoClave);
        darFormato(tilDui.getEditText(), true);
        darFormato(tilTelefono.getEditText(), false);
        for (int i = 0; i < grupoEspecialidades.getChildCount(); i++) {
            Chip chip = (Chip) grupoEspecialidades.getChildAt(i);
            chip.setCheckable(true);
            chip.setOnCheckedChangeListener((boton, marcado) -> {
                huboCambios = true;
                tvErrorEspecialidades.setVisibility(View.GONE);
            });
        }

        String id = getIntent().getStringExtra(EXTRA_ID);
        if (id == null) {
            tecnico = TecnicoEntity.nuevo(Proveedor.sesion(this).correoActual());
            vigilarCambios();
        } else {
            toolbar.setTitle(R.string.editar_tecnico);
            btGuardar.setEnabled(false);
            // El DUI identifica al tecnico: solo se escribe al crearlo
            tilDui.getEditText().setEnabled(false);
            tilDui.setHelperText(getString(R.string.ayuda_dui_fijo));
            tecnicos.observar(id).observe(this, existente -> {
                if (existente != null && tecnico == null) {
                    tecnico = existente;
                    tilNombre.getEditText().setText(existente.nombre);
                    tilDui.getEditText().setText(existente.dui);
                    tilTelefono.getEditText().setText(existente.telefono);
                    tilCorreo.getEditText().setText(existente.correo);
                    // Un tecnico que ya tiene acceso no lo vuelve a crear desde aqui
                    seccionAcceso.setVisibility(existente.accesoCorreo == null ? View.VISIBLE : View.GONE);
                    List<String> marcadas = existente.listaEspecialidades();
                    for (int i = 0; i < grupoEspecialidades.getChildCount(); i++) {
                        Chip chip = (Chip) grupoEspecialidades.getChildAt(i);
                        chip.setChecked(marcadas.contains(chip.getText().toString()));
                    }
                    btGuardar.setEnabled(true);
                    huboCambios = false;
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
        String nombre = Campos.texto(tilNombre).trim();
        String dui = Campos.texto(tilDui).trim();
        String telefono = Campos.texto(tilTelefono).trim();
        String correo = Validaciones.normalizarCorreo(Campos.texto(tilCorreo));
        List<String> especialidades = new ArrayList<>();
        for (int i = 0; i < grupoEspecialidades.getChildCount(); i++) {
            Chip chip = (Chip) grupoEspecialidades.getChildAt(i);
            if (chip.isChecked()) {
                especialidades.add(chip.getText().toString());
            }
        }
        boolean valido = true;
        if (nombre.isEmpty()) {
            Campos.mostrarError(tilNombre, R.string.error_nombre_obligatorio);
            valido = false;
        }
        if (!Validaciones.duiValido(dui)) {
            Campos.mostrarError(tilDui, R.string.error_dui);
            valido = false;
        }
        if (!Validaciones.telefonoValido(telefono)) {
            Campos.mostrarError(tilTelefono, R.string.error_telefono);
            valido = false;
        }
        if (!correo.isEmpty() && !Validaciones.correoValido(correo)) {
            Campos.mostrarError(tilCorreo, R.string.error_correo);
            valido = false;
        }
        if (especialidades.isEmpty()) {
            tvErrorEspecialidades.setVisibility(View.VISIBLE);
            valido = false;
        }
        // Acceso a la app (opcional): correo y contrasena van juntos
        String correoAcceso = seccionAcceso.getVisibility() == View.VISIBLE
                ? Validaciones.normalizarCorreo(Campos.texto(tilAccesoCorreo)) : "";
        String claveAcceso = seccionAcceso.getVisibility() == View.VISIBLE ? Campos.texto(tilAccesoClave) : "";
        boolean conAcceso = !correoAcceso.isEmpty() || !claveAcceso.isEmpty();
        if (conAcceso) {
            if (!Validaciones.correoValido(correoAcceso)) {
                Campos.mostrarError(tilAccesoCorreo, R.string.error_correo);
                valido = false;
            }
            if (!Validaciones.claveValida(claveAcceso)) {
                Campos.mostrarError(tilAccesoClave, R.string.error_clave);
                valido = false;
            }
        }
        if (!valido) {
            return;
        }
        tecnico.nombre = nombre;
        tecnico.dui = dui;
        tecnico.telefono = telefono;
        tecnico.correo = correo.isEmpty() ? null : correo;
        tecnico.ponerEspecialidades(especialidades);
        btGuardar.setEnabled(false);
        btGuardar.setText(R.string.guardando);
        Proveedor.accesoTecnico(this).guardar(tecnico, conAcceso ? correoAcceso : null, claveAcceso, new Resultado<Boolean>() {
            @Override
            public void exito(Boolean sincronizado) {
                runOnUiThread(() -> {
                    int mensaje = conAcceso
                            ? (sincronizado ? R.string.acceso_creado : R.string.acceso_creado_local)
                            : (sincronizado ? R.string.tecnico_guardado : R.string.guardado_local);
                    Toast.makeText(TecnicoFormActivity.this, mensaje, Toast.LENGTH_LONG).show();
                    finish();
                });
            }

            @Override
            public void error(Exception e) {
                runOnUiThread(() -> {
                    btGuardar.setEnabled(true);
                    btGuardar.setText(R.string.guardar);
                    ErrorNegocio.Tipo tipo = e instanceof ErrorNegocio ? ((ErrorNegocio) e).getTipo() : null;
                    if (tipo == ErrorNegocio.Tipo.DUI_EXISTE) {
                        Campos.mostrarError(tilDui, R.string.error_dui_existe);
                    } else if (tipo == ErrorNegocio.Tipo.CORREO_EXISTE) {
                        Campos.mostrarError(tilAccesoCorreo, R.string.error_correo_existe);
                    } else if (tipo == ErrorNegocio.Tipo.SIN_CONEXION) {
                        Toast.makeText(TecnicoFormActivity.this, R.string.error_acceso_sin_conexion, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(TecnicoFormActivity.this, R.string.error_general, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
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
        for (TextInputLayout campo : new TextInputLayout[]{tilNombre, tilDui, tilTelefono, tilCorreo, tilAccesoCorreo, tilAccesoClave}) {
            campo.getEditText().addTextChangedListener(vigia);
        }
    }

    // Da formato mientras se escribe: DUI 00000000-0 o telefono 0000-0000
    private static void darFormato(EditText campo, boolean dui) {
        campo.addTextChangedListener(new TextWatcher() {
            private boolean editando;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (editando) {
                    return;
                }
                String formato = dui ? Texto.formatoDui(s.toString()) : Texto.formatoTelefono(s.toString());
                if (!formato.equals(s.toString())) {
                    editando = true;
                    s.replace(0, s.length(), formato);
                    editando = false;
                }
            }
        });
    }
}
