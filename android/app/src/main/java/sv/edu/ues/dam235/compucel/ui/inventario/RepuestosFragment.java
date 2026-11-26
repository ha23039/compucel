package sv.edu.ues.dam235.compucel.ui.inventario;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;

import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.FiltroRepuestos;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.RepuestoRepositorio;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.util.Red;

/** INV-01 Lista de repuestos: busqueda por nombre o codigo, filtros (INV-05) y aviso de stock bajo. */
public class RepuestosFragment extends Fragment {

    private RepuestoRepositorio repuestos;
    private RepuestoAdapter adapter;
    private LiveData<List<RepuestoEntity>> listaActual;
    private final FiltroRepuestos filtro = new FiltroRepuestos();
    private EditText edtBuscar;
    private View estadoVacio;
    private ImageView ivVacio;
    private TextView tvVacioTitulo;
    private TextView tvVacioDetalle;
    private View btLimpiarBusqueda;
    private Chip chipCategoria;
    private Chip chipStock;
    private Chip chipPrecio;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_repuestos, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        repuestos = Proveedor.repuestos(requireContext());
        edtBuscar = view.findViewById(R.id.edtBuscar);
        estadoVacio = view.findViewById(R.id.estadoVacio);
        ivVacio = view.findViewById(R.id.ivVacio);
        tvVacioTitulo = view.findViewById(R.id.tvVacioTitulo);
        tvVacioDetalle = view.findViewById(R.id.tvVacioDetalle);
        btLimpiarBusqueda = view.findViewById(R.id.btLimpiarBusqueda);
        chipCategoria = view.findViewById(R.id.chipCategoria);
        chipStock = view.findViewById(R.id.chipStock);
        chipPrecio = view.findViewById(R.id.chipPrecio);

        RecyclerView rv = view.findViewById(R.id.rvRepuestos);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RepuestoAdapter(repuesto -> {
            Intent intent = new Intent(requireContext(), RepuestoDetalleActivity.class);
            intent.putExtra(RepuestoDetalleActivity.EXTRA_ID, repuesto.id);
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
        View.OnClickListener abrirHoja = v -> FiltrosRepuestosHoja.mostrar(this, repuestos, filtro,
                edtBuscar.getText().toString().trim(), () -> {
                    marcarChips();
                    cargarLista();
                });
        chipCategoria.setOnClickListener(abrirHoja);
        chipStock.setOnClickListener(abrirHoja);
        chipPrecio.setOnClickListener(abrirHoja);
        btLimpiarBusqueda.setOnClickListener(v -> {
            edtBuscar.setText("");
            filtro.limpiar();
            marcarChips();
            cargarLista();
        });
        view.findViewById(R.id.btVerStockBajo).setOnClickListener(v -> {
            filtro.limpiar();
            filtro.bajo = true;
            filtro.agotado = true;
            marcarChips();
            cargarLista();
        });
        View fab = view.findViewById(R.id.fabAgregar);
        if (Proveedor.sesion(requireContext()).esTecnico()) {
            fab.setVisibility(View.GONE); // MIS-03: el Tecnico solo consulta
        } else {
            fab.setOnClickListener(v -> startActivity(new Intent(requireContext(), RepuestoFormActivity.class)));
        }

        TextView tvBanner = view.findViewById(R.id.tvBannerStock);
        View banner = view.findViewById(R.id.bannerStock);
        repuestos.stockBajo().observe(getViewLifecycleOwner(), n -> {
            int total = n == null ? 0 : n;
            banner.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
            tvBanner.setText(getResources().getQuantityString(R.plurals.banner_stock_bajo, total, total));
        });
        marcarChips();
        cargarLista();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Con internet se traen los repuestos registrados desde otros telefonos
        if (Red.hayInternet(requireContext())) {
            repuestos.refrescarDesdeNube(new Resultado<Integer>() {
                @Override
                public void exito(Integer valor) {
                }

                @Override
                public void error(Exception e) {
                }
            });
        }
    }

    // Un chip queda marcado cuando su criterio esta activo en el filtro
    private void marcarChips() {
        chipCategoria.setChecked(!filtro.categorias.isEmpty());
        chipStock.setChecked(filtro.disponible || filtro.bajo || filtro.agotado);
        chipPrecio.setChecked(filtro.precioMin > 0 || filtro.precioMax != FiltroRepuestos.SIN_LIMITE);
    }

    private void cargarLista() {
        if (listaActual != null) {
            listaActual.removeObservers(getViewLifecycleOwner());
        }
        String texto = edtBuscar.getText().toString().trim();
        listaActual = repuestos.lista(texto, filtro);
        listaActual.observe(getViewLifecycleOwner(), lista -> {
            adapter.setRepuestos(lista);
            mostrarVacio(lista == null || lista.isEmpty(), texto);
        });
    }

    private void mostrarVacio(boolean vacio, String texto) {
        estadoVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        if (!vacio) {
            return;
        }
        if (!texto.isEmpty()) {
            ivVacio.setImageResource(R.drawable.ic_search_grande);
            tvVacioTitulo.setText(getString(R.string.sin_resultados, texto));
            tvVacioDetalle.setText(R.string.sin_resultados_repuestos_detalle);
            btLimpiarBusqueda.setVisibility(View.VISIBLE);
        } else if (filtro.activos() > 0) {
            ivVacio.setImageResource(R.drawable.ic_search_grande);
            tvVacioTitulo.setText(R.string.sin_resultados_filtros);
            tvVacioDetalle.setText(R.string.sin_resultados_filtros_detalle);
            btLimpiarBusqueda.setVisibility(View.VISIBLE);
        } else {
            ivVacio.setImageResource(R.drawable.ic_inventory_grande);
            tvVacioTitulo.setText(R.string.sin_repuestos);
            tvVacioDetalle.setText(R.string.sin_repuestos_detalle);
            btLimpiarBusqueda.setVisibility(View.GONE);
        }
    }
}
