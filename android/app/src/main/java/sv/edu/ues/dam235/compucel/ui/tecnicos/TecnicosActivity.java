package sv.edu.ues.dam235.compucel.ui.tecnicos;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.LiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.TecnicoRepositorio;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.util.Red;

/** TEC-01 Lista de tecnicos: busqueda por nombre, DUI o telefono y filtro Todos / Disponibles / Ocupados / Inactivos. */
public class TecnicosActivity extends AppCompatActivity {

    private TecnicoRepositorio tecnicos;
    private TecnicoAdapter adapter;
    private LiveData<List<TecnicoEntity>> listaActual;
    private EditText edtBuscar;
    private ChipGroup grupoFiltro;
    private View estadoVacio;
    private ImageView ivVacio;
    private TextView tvVacioTitulo;
    private TextView tvVacioDetalle;
    private View btLimpiarBusqueda;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tecnicos);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tecnicos = Proveedor.tecnicos(this);
        edtBuscar = findViewById(R.id.edtBuscar);
        grupoFiltro = findViewById(R.id.grupoFiltro);
        estadoVacio = findViewById(R.id.estadoVacio);
        ivVacio = findViewById(R.id.ivVacio);
        tvVacioTitulo = findViewById(R.id.tvVacioTitulo);
        tvVacioDetalle = findViewById(R.id.tvVacioDetalle);
        btLimpiarBusqueda = findViewById(R.id.btLimpiarBusqueda);

        RecyclerView rv = findViewById(R.id.rvTecnicos);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TecnicoAdapter(tecnico -> {
            Intent intent = new Intent(this, TecnicoDetalleActivity.class);
            intent.putExtra(TecnicoDetalleActivity.EXTRA_ID, tecnico.id);
            startActivity(intent);
        });
        rv.setAdapter(adapter);

        edtBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                cargarLista();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        grupoFiltro.setOnCheckedStateChangeListener((grupo, ids) -> cargarLista());
        btLimpiarBusqueda.setOnClickListener(v -> {
            edtBuscar.setText("");
            grupoFiltro.check(R.id.chipTodos);
        });
        findViewById(R.id.fabAgregar).setOnClickListener(v ->
                startActivity(new Intent(this, TecnicoFormActivity.class)));
        cargarLista();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Con internet se traen los tecnicos registrados desde otros telefonos
        if (Red.hayInternet(this)) {
            tecnicos.refrescarDesdeNube(new Resultado<Integer>() {
                @Override
                public void exito(Integer valor) {
                }

                @Override
                public void error(Exception e) {
                }
            });
        }
    }

    private TecnicoEntity.Estado estadoElegido() {
        int id = grupoFiltro.getCheckedChipId();
        if (id == R.id.chipDisponibles) {
            return TecnicoEntity.Estado.DISPONIBLE;
        } else if (id == R.id.chipOcupados) {
            return TecnicoEntity.Estado.OCUPADO;
        } else if (id == R.id.chipInactivos) {
            return TecnicoEntity.Estado.INACTIVO;
        }
        return null;
    }

    private void cargarLista() {
        if (listaActual != null) {
            listaActual.removeObservers(this);
        }
        String texto = edtBuscar.getText().toString().trim();
        TecnicoEntity.Estado estado = estadoElegido();
        listaActual = tecnicos.lista(texto, estado);
        listaActual.observe(this, lista -> {
            adapter.setTecnicos(lista);
            mostrarVacio(lista == null || lista.isEmpty(), texto, estado);
        });
    }

    private void mostrarVacio(boolean vacio, String texto, TecnicoEntity.Estado estado) {
        estadoVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        if (!vacio) {
            return;
        }
        if (!texto.isEmpty()) {
            ivVacio.setImageResource(R.drawable.ic_search_grande);
            tvVacioTitulo.setText(getString(R.string.sin_resultados, texto));
            tvVacioDetalle.setText(R.string.sin_resultados_tecnicos_detalle);
            btLimpiarBusqueda.setVisibility(View.VISIBLE);
        } else if (estado != null) {
            ivVacio.setImageResource(R.drawable.ic_people_grande);
            tvVacioTitulo.setText(R.string.sin_tecnicos_estado);
            tvVacioDetalle.setText(R.string.sin_tecnicos_estado_detalle);
            btLimpiarBusqueda.setVisibility(View.VISIBLE);
        } else {
            ivVacio.setImageResource(R.drawable.ic_people_grande);
            tvVacioTitulo.setText(R.string.sin_tecnicos);
            tvVacioDetalle.setText(R.string.sin_tecnicos_detalle);
            btLimpiarBusqueda.setVisibility(View.GONE);
        }
    }
}
