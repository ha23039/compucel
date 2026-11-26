package sv.edu.ues.dam235.compucel.ui.reportes;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.util.Pair;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.reportes.Rango;
import sv.edu.ues.dam235.compucel.datos.reportes.Reporte;
import sv.edu.ues.dam235.compucel.datos.reportes.ReporteRepositorio;
import sv.edu.ues.dam235.compucel.datos.reportes.Reportes;
import sv.edu.ues.dam235.compucel.ui.ordenes.OrdenDetalleActivity;

/** REP-02 a REP-07: un reporte con filtro de fechas, tarjetas de resumen, detalle y exportacion CSV (REP-08). */
public class ReporteActivity extends AppCompatActivity {

    public static final String EXTRA_TIPO = "tipo";
    public static final int ESTADO = 2;
    public static final int INGRESOS = 3;
    public static final int REPUESTOS = 4;
    public static final int SIN_ASIGNAR = 5;
    public static final int PRODUCTIVIDAD = 6;
    public static final int INVENTARIO = 7;

    private int tipo;
    private ReporteRepositorio.Datos datos;
    private Reporte actual;
    private Rango rangoElegido;
    private ChipGroup grupoFechas;
    private ChipGroup grupoSegmento;
    private MaterialButton btExportar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_reporte);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        tipo = getIntent().getIntExtra(EXTRA_TIPO, ESTADO);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(titulo());
        toolbar.setNavigationOnClickListener(v -> finish());

        grupoFechas = findViewById(R.id.grupoFechas);
        grupoSegmento = findViewById(R.id.grupoSegmento);
        btExportar = findViewById(R.id.btExportar);

        // Reportes que no dependen de fechas: el estado actual del inventario o de las ordenes abiertas
        boolean sinFechas = tipo == INVENTARIO || tipo == SIN_ASIGNAR;
        findViewById(R.id.scrollFechas).setVisibility(sinFechas ? View.GONE : View.VISIBLE);
        if (sinFechas) {
            TextView nota = findViewById(R.id.tvNotaFecha);
            nota.setVisibility(View.VISIBLE);
            nota.setText(tipo == INVENTARIO ? R.string.inventario_siempre_actual : R.string.sin_asignar_siempre_actual);
        }
        if (tipo == INGRESOS) {
            segmento(R.string.agrupar_fecha, R.string.agrupar_tecnico, R.string.agrupar_categoria);
        } else if (tipo == INVENTARIO) {
            segmento(R.string.filtro_todos, R.string.stock_disponible, R.string.stock_bajo, R.string.stock_agotado);
        }
        grupoFechas.setOnCheckedStateChangeListener((g, ids) -> {
            if (g.getCheckedChipId() == R.id.chipRango && rangoElegido == null) {
                elegirRango();
            } else {
                mostrar();
            }
        });
        findViewById(R.id.chipRango).setOnClickListener(v -> {
            // Tocar "Rango" otra vez permite cambiar las fechas
            if (((Chip) v).isChecked()) {
                elegirRango();
            }
        });
        grupoSegmento.setOnCheckedStateChangeListener((g, ids) -> mostrar());
        btExportar.setOnClickListener(v -> exportar());
    }

    @Override
    protected void onResume() {
        super.onResume();
        Proveedor.reportes(this).cargar(new Resultado<ReporteRepositorio.Datos>() {
            @Override
            public void exito(ReporteRepositorio.Datos valor) {
                runOnUiThread(() -> {
                    datos = valor;
                    mostrar();
                });
            }

            @Override
            public void error(Exception e) {
                runOnUiThread(() -> Snackbar.make(findViewById(R.id.coordinador), R.string.error_general, Snackbar.LENGTH_LONG).show());
            }
        });
    }

    private @StringRes int titulo() {
        switch (tipo) {
            case INGRESOS:
                return R.string.rep_ingresos_titulo;
            case REPUESTOS:
                return R.string.rep_repuestos_titulo;
            case SIN_ASIGNAR:
                return R.string.rep_sin_asignar_titulo;
            case PRODUCTIVIDAD:
                return R.string.rep_productividad_titulo;
            case INVENTARIO:
                return R.string.rep_inventario_titulo;
            default:
                return R.string.rep_estado_titulo;
        }
    }

    private String nombreArchivo() {
        switch (tipo) {
            case INGRESOS:
                return "ingresos";
            case REPUESTOS:
                return "repuestos-usados";
            case SIN_ASIGNAR:
                return "ordenes-sin-asignar";
            case PRODUCTIVIDAD:
                return "productividad";
            case INVENTARIO:
                return "inventario";
            default:
                return "reparaciones-por-estado";
        }
    }

    private void segmento(@StringRes int... etiquetas) {
        findViewById(R.id.scrollSegmento).setVisibility(View.VISIBLE);
        for (int i = 0; i < etiquetas.length; i++) {
            Chip chip = (Chip) LayoutInflater.from(this).inflate(R.layout.chip_segmento, grupoSegmento, false);
            chip.setId(View.generateViewId());
            chip.setText(etiquetas[i]);
            chip.setChecked(i == 0);
            grupoSegmento.addView(chip);
        }
    }

    private int segmentoElegido() {
        int id = grupoSegmento.getCheckedChipId();
        return id == View.NO_ID ? 0 : grupoSegmento.indexOfChild(grupoSegmento.findViewById(id));
    }

    private void elegirRango() {
        MaterialDatePicker<Pair<Long, Long>> selector = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText(R.string.elegir_rango).build();
        selector.addOnPositiveButtonClickListener(seleccion -> {
            rangoElegido = Rango.entreFechasUtc(seleccion.first, seleccion.second, TimeZone.getDefault());
            SimpleDateFormat f = new SimpleDateFormat("dd/MM", Locale.US);
            ((Chip) findViewById(R.id.chipRango)).setText(f.format(new Date(rangoElegido.desde)) + " – " + f.format(new Date(rangoElegido.hasta)));
            mostrar();
        });
        selector.addOnNegativeButtonClickListener(v -> {
            if (rangoElegido == null) {
                grupoFechas.check(R.id.chipMes);
            }
        });
        selector.addOnCancelListener(d -> {
            if (rangoElegido == null) {
                grupoFechas.check(R.id.chipMes);
            }
        });
        selector.show(getSupportFragmentManager(), "rango");
    }

    private Rango rango() {
        long ahora = System.currentTimeMillis();
        TimeZone zona = TimeZone.getDefault();
        int id = grupoFechas.getCheckedChipId();
        if (id == R.id.chipHoy) {
            return Rango.hoy(ahora, zona);
        } else if (id == R.id.chip7Dias) {
            return Rango.ultimosSieteDias(ahora, zona);
        } else if (id == R.id.chipRango && rangoElegido != null) {
            return rangoElegido;
        }
        return Rango.mes(ahora, zona);
    }

    private Reporte calcular() {
        TimeZone zona = TimeZone.getDefault();
        switch (tipo) {
            case INGRESOS:
                int s = segmentoElegido();
                return Reportes.ingresos(datos.ordenes, rango(),
                        s == 1 ? Reportes.Agrupar.TECNICO : s == 2 ? Reportes.Agrupar.CATEGORIA : Reportes.Agrupar.FECHA, zona);
            case REPUESTOS:
                return Reportes.repuestosUsados(datos.lineas, datos.ordenes, rango());
            case SIN_ASIGNAR:
                return Reportes.sinAsignar(datos.ordenes, zona);
            case PRODUCTIVIDAD:
                return Reportes.productividad(datos.ordenes, datos.tecnicos, rango());
            case INVENTARIO:
                int e = segmentoElegido();
                return Reportes.inventario(datos.repuestos, e == 1 ? RepuestoEntity.Stock.DISPONIBLE
                        : e == 2 ? RepuestoEntity.Stock.BAJO : e == 3 ? RepuestoEntity.Stock.AGOTADO : null);
            default:
                return Reportes.porEstado(datos.ordenes, rango());
        }
    }

    private void mostrar() {
        if (datos == null) {
            return;
        }
        actual = calcular();
        GridLayout grid = findViewById(R.id.gridResumen);
        grid.removeAllViews();
        for (Reporte.Dato d : actual.resumen) {
            View tarjeta = LayoutInflater.from(this).inflate(R.layout.item_reporte_dato, grid, false);
            ((TextView) tarjeta.findViewById(R.id.tvEtiqueta)).setText(d.etiqueta);
            ((TextView) tarjeta.findViewById(R.id.tvValor)).setText(d.valor);
            grid.addView(tarjeta);
        }
        LinearLayout lista = findViewById(R.id.llFilas);
        lista.removeAllViews();
        // El reporte por estado siempre muestra sus cuatro filas aunque valgan cero
        boolean vacio = actual.filas.isEmpty();
        findViewById(R.id.tvVacio).setVisibility(vacio ? View.VISIBLE : View.GONE);
        for (Reporte.Fila f : actual.filas) {
            View fila = LayoutInflater.from(this).inflate(R.layout.item_reporte_fila, lista, false);
            ((TextView) fila.findViewById(R.id.tvTitulo)).setText(f.titulo);
            TextView detalle = fila.findViewById(R.id.tvDetalle);
            detalle.setVisibility(f.detalle == null ? View.GONE : View.VISIBLE);
            detalle.setText(f.detalle);
            ((TextView) fila.findViewById(R.id.tvValor)).setText(f.valor);
            ProgressBar barra = fila.findViewById(R.id.barra);
            if (f.proporcion >= 0) {
                barra.setVisibility(View.VISIBLE);
                barra.setProgress((int) Math.round(f.proporcion * 1000));
                barra.setProgressTintList(ColorStateList.valueOf(ContextCompat.getColor(this, colorDe(f.rol))));
            }
            if (f.ordenId != null) {
                fila.setOnClickListener(v -> {
                    Intent intent = new Intent(this, OrdenDetalleActivity.class);
                    intent.putExtra(OrdenDetalleActivity.EXTRA_ID, f.ordenId);
                    startActivity(intent);
                });
            }
            lista.addView(fila);
        }
        btExportar.setEnabled(true);
    }

    private static int colorDe(Reporte.Rol rol) {
        switch (rol) {
            case EXITO:
                return R.color.exito_punto;
            case ADVERTENCIA:
                return R.color.advertencia_punto;
            case INFO:
                return R.color.info_punto;
            case ERROR:
                return R.color.error_punto;
            default:
                return R.color.neutro_punto;
        }
    }

    // REP-08: escribe el CSV en la cache de la app y ofrece compartirlo
    private void exportar() {
        if (actual == null) {
            return;
        }
        Reporte reporte = actual;
        btExportar.setEnabled(false);
        btExportar.setText(R.string.exportando);
        new Thread(() -> {
            try {
                File carpeta = new File(getCacheDir(), "reportes");
                if (!carpeta.exists() && !carpeta.mkdirs()) {
                    throw new java.io.IOException("No se pudo crear la carpeta");
                }
                String sello = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
                File archivo = new File(carpeta, nombreArchivo() + "-" + sello + ".csv");
                try (FileOutputStream salida = new FileOutputStream(archivo)) {
                    salida.write(reporte.csv().getBytes(StandardCharsets.UTF_8));
                }
                Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".archivos", archivo);
                runOnUiThread(() -> {
                    btExportar.setEnabled(true);
                    btExportar.setText(R.string.exportar_csv);
                    Snackbar.make(findViewById(R.id.coordinador), R.string.reporte_exportado, Snackbar.LENGTH_LONG)
                            .setAction(R.string.compartir, v -> compartir(uri)).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    btExportar.setEnabled(true);
                    btExportar.setText(R.string.exportar_csv);
                    Snackbar.make(findViewById(R.id.coordinador), R.string.error_exportar, Snackbar.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void compartir(Uri uri) {
        Intent envio = new Intent(Intent.ACTION_SEND);
        envio.setType("text/csv");
        envio.putExtra(Intent.EXTRA_STREAM, uri);
        envio.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(envio, getString(R.string.compartir_reporte)));
    }
}
