package sv.edu.ues.dam235.compucel.ui.inventario;

import android.view.LayoutInflater;
import android.view.View;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.FiltroRepuestos;
import sv.edu.ues.dam235.compucel.datos.RepuestoRepositorio;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.util.Campos;

/** INV-05 Hoja de filtros: el boton muestra cuantos repuestos quedan con los filtros elegidos. */
final class FiltrosRepuestosHoja {

    private final Fragment fragment;
    private final RepuestoRepositorio repuestos;
    private final FiltroRepuestos filtro;
    private final String texto;
    private final Runnable alCerrar;
    private final BottomSheetDialog hoja;
    private final ChipGroup grupoCategorias;
    private final Chip chipDisponible;
    private final Chip chipBajo;
    private final Chip chipAgotado;
    private final TextInputLayout tilMin;
    private final TextInputLayout tilMax;
    private final MaterialButton btAplicar;
    private LiveData<List<RepuestoEntity>> conteo;

    private FiltrosRepuestosHoja(Fragment fragment, RepuestoRepositorio repuestos, FiltroRepuestos filtro,
                                 String texto, Runnable alCerrar) {
        this.fragment = fragment;
        this.repuestos = repuestos;
        this.filtro = filtro;
        this.texto = texto;
        this.alCerrar = alCerrar;
        hoja = new BottomSheetDialog(fragment.requireContext());
        View vista = LayoutInflater.from(fragment.requireContext()).inflate(R.layout.hoja_filtros_repuestos, null);
        hoja.setContentView(vista);
        grupoCategorias = vista.findViewById(R.id.grupoCategorias);
        chipDisponible = vista.findViewById(R.id.chipDisponible);
        chipBajo = vista.findViewById(R.id.chipBajo);
        chipAgotado = vista.findViewById(R.id.chipAgotado);
        tilMin = vista.findViewById(R.id.tilPrecioMin);
        tilMax = vista.findViewById(R.id.tilPrecioMax);
        btAplicar = vista.findViewById(R.id.btAplicar);

        chipDisponible.setChecked(filtro.disponible);
        chipBajo.setChecked(filtro.bajo);
        chipAgotado.setChecked(filtro.agotado);
        if (filtro.precioMin > 0) {
            tilMin.getEditText().setText(numero(filtro.precioMin));
        }
        if (filtro.precioMax != FiltroRepuestos.SIN_LIMITE) {
            tilMax.getEditText().setText(numero(filtro.precioMax));
        }
        repuestos.categorias().observe(fragment.getViewLifecycleOwner(), this::mostrarCategorias);

        android.text.TextWatcher vigia = new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                recontar();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        };
        tilMin.getEditText().addTextChangedListener(vigia);
        tilMax.getEditText().addTextChangedListener(vigia);
        for (Chip chip : new Chip[]{chipDisponible, chipBajo, chipAgotado}) {
            chip.setOnCheckedChangeListener((boton, marcado) -> recontar());
        }
        vista.findViewById(R.id.btLimpiarFiltros).setOnClickListener(v -> {
            chipDisponible.setChecked(false);
            chipBajo.setChecked(false);
            chipAgotado.setChecked(false);
            grupoCategorias.clearCheck();
            tilMin.getEditText().setText("");
            tilMax.getEditText().setText("");
        });
        btAplicar.setOnClickListener(v -> {
            volcar(filtro);
            hoja.dismiss();
        });
        hoja.setOnDismissListener(d -> alCerrar.run());
        recontar();
    }

    static void mostrar(Fragment fragment, RepuestoRepositorio repuestos, FiltroRepuestos filtro, String texto,
                        Runnable alCerrar) {
        new FiltrosRepuestosHoja(fragment, repuestos, filtro, texto, alCerrar).hoja.show();
    }

    private void mostrarCategorias(List<String> categorias) {
        grupoCategorias.removeAllViews();
        if (categorias == null) {
            return;
        }
        for (String categoria : categorias) {
            Chip chip = new Chip(fragment.requireContext(), null, 0);
            chip.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelLarge);
            chip.setText(categoria);
            chip.setCheckable(true);
            chip.setChecked(filtro.categorias.contains(categoria));
            chip.setOnCheckedChangeListener((boton, marcado) -> recontar());
            grupoCategorias.addView(chip);
        }
    }

    // Copia lo que hay en la hoja a un filtro (el real al aplicar, uno temporal al contar)
    private void volcar(FiltroRepuestos destino) {
        destino.limpiar();
        for (int i = 0; i < grupoCategorias.getChildCount(); i++) {
            Chip chip = (Chip) grupoCategorias.getChildAt(i);
            if (chip.isChecked()) {
                destino.categorias.add(chip.getText().toString());
            }
        }
        destino.disponible = chipDisponible.isChecked();
        destino.bajo = chipBajo.isChecked();
        destino.agotado = chipAgotado.isChecked();
        destino.precioMin = leer(tilMin, 0);
        destino.precioMax = leer(tilMax, FiltroRepuestos.SIN_LIMITE);
    }

    private double leer(TextInputLayout campo, double vacio) {
        String t = Campos.texto(campo).trim();
        if (t.isEmpty()) {
            return vacio;
        }
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return vacio;
        }
    }

    private void recontar() {
        if (conteo != null) {
            conteo.removeObservers(fragment.getViewLifecycleOwner());
        }
        FiltroRepuestos temporal = new FiltroRepuestos();
        volcar(temporal);
        conteo = repuestos.lista(texto, temporal);
        conteo.observe(fragment.getViewLifecycleOwner(), lista ->
                btAplicar.setText(fragment.getString(R.string.ver_resultados, lista == null ? 0 : lista.size())));
    }

    private static String numero(double valor) {
        return valor == Math.rint(valor) ? String.valueOf((long) valor) : String.valueOf(valor);
    }
}
