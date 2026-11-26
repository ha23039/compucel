package sv.edu.ues.dam235.compucel.ui.ordenes;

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

import com.google.android.material.chip.ChipGroup;

import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.Actor;
import sv.edu.ues.dam235.compucel.datos.OrdenRepositorio;
import sv.edu.ues.dam235.compucel.datos.Proveedor;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.ui.InicioFragment;
import sv.edu.ues.dam235.compucel.util.Red;

/** ORD-01 Lista de ordenes: busqueda por folio, cliente o dispositivo y filtro por estado o "Sin asignar". */
public class OrdenesFragment extends Fragment {

    private OrdenRepositorio ordenes;
    private OrdenAdapter adapter;
    private LiveData<List<OrdenEntity>> listaActual;
    private EditText edtBuscar;
    private ChipGroup grupoFiltro;
    private View estadoVacio;
    private ImageView ivVacio;
    private TextView tvVacioTitulo;
    private TextView tvVacioDetalle;
    private View btLimpiarBusqueda;
    private Actor actor;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_ordenes, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ordenes = Proveedor.ordenes(requireContext());
        actor = Proveedor.sesion(requireContext()).actor();
        edtBuscar = view.findViewById(R.id.edtBuscar);
        grupoFiltro = view.findViewById(R.id.grupoFiltro);
        estadoVacio = view.findViewById(R.id.estadoVacio);
        ivVacio = view.findViewById(R.id.ivVacio);
        tvVacioTitulo = view.findViewById(R.id.tvVacioTitulo);
        tvVacioDetalle = view.findViewById(R.id.tvVacioDetalle);
        btLimpiarBusqueda = view.findViewById(R.id.btLimpiarBusqueda);

        RecyclerView rv = view.findViewById(R.id.rvOrdenes);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new OrdenAdapter(orden -> {
            Intent intent = new Intent(requireContext(), OrdenDetalleActivity.class);
            intent.putExtra(OrdenDetalleActivity.EXTRA_ID, orden.id);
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
            grupoFiltro.check(R.id.chipTodas);
        });
        View fab = view.findViewById(R.id.fabAgregar);
        if (actor.esTecnico()) {
            prepararVistaDeTecnico(view);
            fab.setVisibility(View.GONE);
        } else {
            fab.setOnClickListener(v -> startActivity(new Intent(requireContext(), OrdenFormActivity.class)));
        }
        cargarLista();
    }

    // MIS-01: saludo, resumen de pendientes y en progreso, y sin los filtros ni acciones de gestion
    private void prepararVistaDeTecnico(View view) {
        view.findViewById(R.id.cabeceraTecnico).setVisibility(View.VISIBLE);
        ((TextView) view.findViewById(R.id.tvSaludoTecnico)).setText(getString(InicioFragment.saludo(),
                InicioFragment.primerNombre(Proveedor.sesion(requireContext()).nombreActual())));
        view.findViewById(R.id.chipSinAsignar).setVisibility(View.GONE);
        ((EditText) view.findViewById(R.id.edtBuscar)).setHint(R.string.buscar_mis_ordenes);
        TextView pendientes = view.findViewById(R.id.tvResumenPendientes);
        TextView enProgreso = view.findViewById(R.id.tvResumenEnProgreso);
        ordenes.cuantasDeTecnico(actor.tecnicoId, OrdenEntity.Estado.PENDIENTE).observe(getViewLifecycleOwner(),
                n -> pendientes.setText(String.valueOf(n == null ? 0 : n)));
        ordenes.cuantasDeTecnico(actor.tecnicoId, OrdenEntity.Estado.EN_PROGRESO).observe(getViewLifecycleOwner(),
                n -> enProgreso.setText(String.valueOf(n == null ? 0 : n)));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Con internet se traen las ordenes registradas desde otros telefonos (el Tecnico, solo las suyas)
        if (Red.hayInternet(requireContext())) {
            Resultado<Integer> ignorar = new Resultado<Integer>() {
                @Override
                public void exito(Integer valor) {
                }

                @Override
                public void error(Exception e) {
                }
            };
            if (actor.esTecnico()) {
                ordenes.refrescarDeTecnico(actor.tecnicoId, ignorar);
                // Para agregar repuestos a sus ordenes necesita el catalogo de repuestos al dia
                Proveedor.repuestos(requireContext()).refrescarDesdeNube(new Resultado<Integer>() {
                    @Override
                    public void exito(Integer valor) {
                    }

                    @Override
                    public void error(Exception e) {
                    }
                });
                return;
            }
            ordenes.refrescarDesdeNube(new Resultado<Integer>() {
                @Override
                public void exito(Integer valor) {
                }

                @Override
                public void error(Exception e) {
                }
            });
        }
    }

    private OrdenEntity.Estado estadoElegido() {
        int id = grupoFiltro.getCheckedChipId();
        if (id == R.id.chipPendiente) {
            return OrdenEntity.Estado.PENDIENTE;
        } else if (id == R.id.chipEnProgreso) {
            return OrdenEntity.Estado.EN_PROGRESO;
        } else if (id == R.id.chipCompletada) {
            return OrdenEntity.Estado.COMPLETADA;
        } else if (id == R.id.chipCancelada) {
            return OrdenEntity.Estado.CANCELADA;
        }
        return null;
    }

    private void cargarLista() {
        if (listaActual != null) {
            listaActual.removeObservers(getViewLifecycleOwner());
        }
        String texto = edtBuscar.getText().toString().trim();
        OrdenEntity.Estado estado = estadoElegido();
        boolean sinAsignar = grupoFiltro.getCheckedChipId() == R.id.chipSinAsignar;
        listaActual = actor.esTecnico()
                ? ordenes.listaDeTecnico(actor.tecnicoId, texto, estado)
                : ordenes.lista(texto, estado, sinAsignar);
        listaActual.observe(getViewLifecycleOwner(), lista -> {
            adapter.setOrdenes(lista);
            mostrarVacio(lista == null || lista.isEmpty(), texto, estado != null || sinAsignar);
        });
    }

    private void mostrarVacio(boolean vacio, String texto, boolean conFiltro) {
        estadoVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        if (!vacio) {
            return;
        }
        if (!texto.isEmpty()) {
            ivVacio.setImageResource(R.drawable.ic_search_grande);
            tvVacioTitulo.setText(getString(R.string.sin_resultados, texto));
            tvVacioDetalle.setText(R.string.sin_resultados_ordenes_detalle);
            btLimpiarBusqueda.setVisibility(View.VISIBLE);
        } else if (conFiltro) {
            ivVacio.setImageResource(R.drawable.ic_search_grande);
            tvVacioTitulo.setText(R.string.sin_ordenes_estado);
            tvVacioDetalle.setText(R.string.sin_ordenes_estado_detalle);
            btLimpiarBusqueda.setVisibility(View.VISIBLE);
        } else {
            ivVacio.setImageResource(R.drawable.ic_assignment_grande);
            tvVacioTitulo.setText(actor.esTecnico() ? R.string.sin_ordenes_tecnico : R.string.sin_ordenes);
            tvVacioDetalle.setText(actor.esTecnico() ? R.string.sin_ordenes_tecnico_detalle : R.string.sin_ordenes_detalle);
            btLimpiarBusqueda.setVisibility(View.GONE);
        }
    }
}
