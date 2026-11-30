package sv.edu.ues.dam235.compucel.ui.tecnicos;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.LayoutInflater;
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

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.TecnicoRepositorio;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.OrdenRepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.reportes.EstadisticasTecnico;
import sv.edu.ues.dam235.compucel.datos.reportes.Rango;
import sv.edu.ues.dam235.compucel.ui.ordenes.OrdenAdapter;
import sv.edu.ues.dam235.compucel.ui.ordenes.OrdenDetalleActivity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.util.Texto;

/** TEC-02 Detalle del tecnico con disponibilidad, editar e inactivar (TEC-04). */
public class TecnicoDetalleActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "tecnico_id";

    private TecnicoRepositorio tecnicos;
    private TecnicoEntity tecnico;
    private Menu menu;
    private MaterialButtonToggleGroup grupoDisponibilidad;
    // Evita que poner el control segmentado desde el codigo vuelva a disparar el cambio
    private boolean actualizandoControl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tecnico_detalle);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tecnicos = Proveedor.tecnicos(this);
        grupoDisponibilidad = findViewById(R.id.grupoDisponibilidad);
        grupoDisponibilidad.addOnButtonCheckedListener((grupo, boton, marcado) -> {
            if (!marcado || actualizandoControl || tecnico == null || !tecnico.activo()) {
                return;
            }
            TecnicoEntity.Estado nuevo = boton == R.id.btOcupado ? TecnicoEntity.Estado.OCUPADO : TecnicoEntity.Estado.DISPONIBLE;
            if (nuevo != tecnico.estadoActual()) {
                tecnicos.cambiarEstado(tecnico.id, nuevo, avisar(R.string.estado_actualizado, R.string.guardado_local));
            }
        });

        String id = getIntent().getStringExtra(EXTRA_ID);
        tecnicos.observar(id).observe(this, actual -> {
            if (actual == null) {
                finish();
                return;
            }
            tecnico = actual;
            mostrar(actual);
        });

        // TEC-02: historial de reparaciones y estadisticas del periodo elegido
        Proveedor.ordenes(this).listaDeTecnico(id, "", null).observe(this, lista -> {
            ordenesDelTecnico = lista == null ? new ArrayList<>() : lista;
            mostrarHistorial();
            mostrarEstadisticas();
        });
        Proveedor.ordenes(this).lineasDeTecnico(id).observe(this, lineas -> {
            lineasDelTecnico = lineas == null ? new ArrayList<>() : lineas;
            mostrarEstadisticas();
        });
        ((com.google.android.material.chip.ChipGroup) findViewById(R.id.grupoPeriodo))
                .setOnCheckedStateChangeListener((grupo, marcados) -> mostrarEstadisticas());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_tecnico, menu);
        this.menu = menu;
        if (tecnico != null) {
            actualizarMenu(tecnico);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (tecnico == null) {
            return false;
        } else if (item.getItemId() == R.id.menu_editar) {
            Intent intent = new Intent(this, TecnicoFormActivity.class);
            intent.putExtra(TecnicoFormActivity.EXTRA_ID, tecnico.id);
            startActivity(intent);
            return true;
        } else if (item.getItemId() == R.id.menu_restablecer) {
            pedirClaveNueva();
            return true;
        } else if (item.getItemId() == R.id.menu_activo) {
            confirmarCambioDeActivo();
            return true;
        } else if (item.getItemId() == R.id.menu_estado) {
            Toast.makeText(this, EstadoSync.PENDIENTE.equals(tecnico.estadoSync)
                    ? R.string.tecnico_pendiente : R.string.sincronizacion_al_dia, Toast.LENGTH_SHORT).show();
            return true;
        } else {
            return super.onOptionsItemSelected(item);
        }
    }

    private List<OrdenEntity> ordenesDelTecnico = new ArrayList<>();
    private List<OrdenRepuestoEntity> lineasDelTecnico = new ArrayList<>();

    private Rango periodoElegido() {
        long ahora = System.currentTimeMillis();
        TimeZone zona = TimeZone.getDefault();
        int marcado = ((com.google.android.material.chip.ChipGroup) findViewById(R.id.grupoPeriodo)).getCheckedChipId();
        if (marcado == R.id.chip7Dias) {
            return Rango.ultimosSieteDias(ahora, zona);
        } else if (marcado == R.id.chipTodo) {
            return new Rango(0, Long.MAX_VALUE);
        }
        return Rango.mes(ahora, zona);
    }

    private void mostrarEstadisticas() {
        EstadisticasTecnico e = EstadisticasTecnico.calcular(ordenesDelTecnico, lineasDelTecnico, periodoElegido());
        dato(findViewById(R.id.filaCompletadas), R.string.estadistica_completadas, String.valueOf(e.completadas));
        dato(findViewById(R.id.filaPromedio), R.string.estadistica_promedio,
                e.completadas == 0 ? getString(R.string.sin_dato) : sv.edu.ues.dam235.compucel.datos.reportes.Reportes.duracion(e.horasPromedio));
        dato(findViewById(R.id.filaRepuestosUsados), R.string.estadistica_repuestos, String.valueOf(e.repuestosUsados));
        dato(findViewById(R.id.filaEnCurso), R.string.estadistica_en_curso, String.valueOf(e.enCurso));
    }

    private void mostrarHistorial() {
        LinearLayout lista = findViewById(R.id.listaHistorial);
        lista.removeAllViews();
        findViewById(R.id.tvSinHistorial).setVisibility(ordenesDelTecnico.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflador = LayoutInflater.from(this);
        for (OrdenEntity orden : ordenesDelTecnico) {
            View tarjeta = inflador.inflate(R.layout.item_orden, lista, false);
            OrdenAdapter.enlazar(tarjeta, orden);
            tarjeta.setOnClickListener(v -> {
                Intent intent = new Intent(this, OrdenDetalleActivity.class);
                intent.putExtra(OrdenDetalleActivity.EXTRA_ID, orden.id);
                startActivity(intent);
            });
            lista.addView(tarjeta);
        }
    }

    private void mostrar(TecnicoEntity t) {
        ((TextView) findViewById(R.id.tvAvatar)).setText(Texto.iniciales(t.nombre));
        ((TextView) findViewById(R.id.tvNombre)).setText(t.nombre);
        InsigniaTecnico.aplicar(findViewById(R.id.tvEstado), t);
        findViewById(R.id.badgePendiente).setVisibility(EstadoSync.PENDIENTE.equals(t.estadoSync) ? View.VISIBLE : View.GONE);
        findViewById(R.id.bannerInactivo).setVisibility(t.activo() ? View.GONE : View.VISIBLE);
        actualizandoControl = true;
        grupoDisponibilidad.check(t.estadoActual() == TecnicoEntity.Estado.OCUPADO ? R.id.btOcupado : R.id.btDisponible);
        actualizandoControl = false;
        findViewById(R.id.btDisponible).setEnabled(t.activo());
        findViewById(R.id.btOcupado).setEnabled(t.activo());
        dato(findViewById(R.id.filaTelefono), R.string.telefono, t.telefono);
        dato(findViewById(R.id.filaCorreo), R.string.correo, t.correo);
        dato(findViewById(R.id.filaDui), R.string.etiqueta_dui, t.dui);
        dato(findViewById(R.id.filaEspecialidades), R.string.etiqueta_especialidades, String.join(", ", t.listaEspecialidades()));
        dato(findViewById(R.id.filaAntiguedad), R.string.etiqueta_antiguedad, InsigniaTecnico.antiguedad(this, t));
        dato(findViewById(R.id.filaAcceso), R.string.etiqueta_acceso, t.accesoCorreo == null ? getString(R.string.sin_acceso) : t.accesoCorreo);
        if (menu != null) {
            actualizarMenu(t);
        }
    }

    private void actualizarMenu(TecnicoEntity t) {
        menu.findItem(R.id.menu_estado).setIcon(EstadoSync.PENDIENTE.equals(t.estadoSync)
                ? R.drawable.ic_cloud_upload : R.drawable.ic_cloud_done);
        menu.findItem(R.id.menu_activo).setTitle(t.activo() ? R.string.inactivar : R.string.activar);
        menu.findItem(R.id.menu_restablecer).setVisible(t.accesoCorreo != null);
    }

    // El administrador define una contrasena temporal nueva para un tecnico que la olvido
    private void pedirClaveNueva() {
        com.google.android.material.textfield.TextInputLayout til = new com.google.android.material.textfield.TextInputLayout(this);
        til.setHint(getString(R.string.acceso_clave));
        til.setEndIconMode(com.google.android.material.textfield.TextInputLayout.END_ICON_PASSWORD_TOGGLE);
        com.google.android.material.textfield.TextInputEditText campo = new com.google.android.material.textfield.TextInputEditText(til.getContext());
        campo.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        til.addView(campo);
        int margen = (int) (24 * getResources().getDisplayMetrics().density);
        android.widget.FrameLayout contenedor = new android.widget.FrameLayout(this);
        contenedor.setPadding(margen, margen / 2, margen, 0);
        contenedor.addView(til);
        androidx.appcompat.app.AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.restablecer_clave)
                .setMessage(getString(R.string.restablecer_clave_mensaje, tecnico.accesoCorreo))
                .setView(contenedor)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.guardar, null)
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String clave = campo.getText() == null ? "" : campo.getText().toString();
            if (!sv.edu.ues.dam235.compucel.util.Validaciones.claveValida(clave)) {
                til.setError(getString(R.string.error_clave));
                return;
            }
            Proveedor.usuarios(this).restablecerClave(tecnico.accesoCorreo, clave, new Resultado<Boolean>() {
                @Override
                public void exito(Boolean sincronizado) {
                    runOnUiThread(() -> {
                        dialogo.dismiss();
                        Toast.makeText(TecnicoDetalleActivity.this,
                                sincronizado ? R.string.restablecer_clave_hecho : R.string.guardado_local, Toast.LENGTH_LONG).show();
                    });
                }

                @Override
                public void error(Exception e) {
                    runOnUiThread(() -> til.setError(getString(R.string.error_acceso_sin_conexion)));
                }
            });
        }));
        dialogo.show();
    }

    private void dato(View fila, @StringRes int etiqueta, String valor) {
        ((TextView) fila.findViewById(R.id.tvEtiqueta)).setText(etiqueta);
        ((TextView) fila.findViewById(R.id.tvValor)).setText(
                valor == null || valor.isEmpty() ? getString(R.string.sin_dato) : valor);
    }

    // TEC-04: inactivar conserva el historial; activar devuelve al tecnico como disponible
    private void confirmarCambioDeActivo() {
        if (!tecnico.activo()) {
            dialogoCambioDeActivo(0);
            return;
        }
        // Si tiene ordenes en progreso se avisa antes de inactivarlo
        Proveedor.ordenes(this).enProgresoDeTecnico(tecnico.id, new Resultado<Integer>() {
            @Override
            public void exito(Integer enProgreso) {
                runOnUiThread(() -> dialogoCambioDeActivo(enProgreso == null ? 0 : enProgreso));
            }

            @Override
            public void error(Exception e) {
                runOnUiThread(() -> dialogoCambioDeActivo(0));
            }
        });
    }

    private void dialogoCambioDeActivo(int enProgreso) {
        boolean activo = tecnico.activo();
        String mensaje = getString(activo ? R.string.inactivar_tecnico_mensaje : R.string.activar_tecnico_mensaje, tecnico.nombre);
        if (enProgreso > 0) {
            mensaje = getResources().getQuantityString(R.plurals.aviso_tecnico_con_ordenes, enProgreso, enProgreso) + "\n\n" + mensaje;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(activo ? R.string.inactivar_tecnico_titulo : R.string.activar_tecnico_titulo)
                .setMessage(mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(activo ? R.string.inactivar : R.string.activar, (dialogo, boton) ->
                        tecnicos.cambiarEstado(tecnico.id,
                                activo ? TecnicoEntity.Estado.INACTIVO : TecnicoEntity.Estado.DISPONIBLE,
                                avisar(activo ? R.string.tecnico_inactivado : R.string.tecnico_activado, R.string.guardado_local)))
                .show();
    }

    private Resultado<Boolean> avisar(@StringRes int enNube, @StringRes int enLocal) {
        return new Resultado<Boolean>() {
            @Override
            public void exito(Boolean sincronizado) {
                runOnUiThread(() -> Toast.makeText(TecnicoDetalleActivity.this,
                        sincronizado ? enNube : enLocal, Toast.LENGTH_LONG).show());
            }

            @Override
            public void error(Exception e) {
                runOnUiThread(() -> Toast.makeText(TecnicoDetalleActivity.this,
                        R.string.error_general, Toast.LENGTH_LONG).show());
            }
        };
    }
}
