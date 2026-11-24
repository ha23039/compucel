package sv.edu.ues.dam235.compucel.ui.tecnicos;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;
import sv.edu.ues.dam235.compucel.util.Texto;

/** Tarjetas de la lista de tecnicos (TEC-01): especialidades en insignias, maximo 2 y "+N". */
public class TecnicoAdapter extends RecyclerView.Adapter<TecnicoAdapter.Fila> {

    private static final int MAXIMO_ESPECIALIDADES = 2;

    public interface AlTocar {
        void tecnico(TecnicoEntity tecnico);
    }

    private final List<TecnicoEntity> tecnicos = new ArrayList<>();
    private final AlTocar alTocar;

    public TecnicoAdapter(AlTocar alTocar) {
        this.alTocar = alTocar;
    }

    public void setTecnicos(List<TecnicoEntity> nuevos) {
        tecnicos.clear();
        if (nuevos != null) {
            tecnicos.addAll(nuevos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tecnico, parent, false);
        return new Fila(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion) {
        TecnicoEntity tecnico = tecnicos.get(posicion);
        fila.tvAvatar.setText(Texto.iniciales(tecnico.nombre));
        fila.tvNombre.setText(tecnico.nombre);
        InsigniaTecnico.aplicar(fila.tvEstado, tecnico);
        fila.tvDetalle.setText(tecnico.telefono + " · " + InsigniaTecnico.antiguedad(fila.itemView.getContext(), tecnico));
        fila.ivPendiente.setVisibility(EstadoSync.PENDIENTE.equals(tecnico.estadoSync) ? View.VISIBLE : View.GONE);
        mostrarEspecialidades(fila.llEspecialidades, tecnico.listaEspecialidades());
        fila.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                alTocar.tecnico(tecnico);
            }
        });
    }

    private static void mostrarEspecialidades(LinearLayout contenedor, List<String> especialidades) {
        contenedor.removeAllViews();
        contenedor.setVisibility(especialidades.isEmpty() ? View.GONE : View.VISIBLE);
        int mostradas = Math.min(MAXIMO_ESPECIALIDADES, especialidades.size());
        for (int i = 0; i < mostradas; i++) {
            contenedor.addView(insignia(contenedor, especialidades.get(i)));
        }
        if (especialidades.size() > mostradas) {
            contenedor.addView(insignia(contenedor, contenedor.getContext()
                    .getString(R.string.especialidades_mas, especialidades.size() - mostradas)));
        }
    }

    private static TextView insignia(LinearLayout contenedor, String texto) {
        TextView tv = new TextView(contenedor.getContext());
        tv.setText(texto);
        tv.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelSmall);
        tv.setTextColor(androidx.core.content.ContextCompat.getColor(contenedor.getContext(), R.color.neutro_texto));
        tv.setBackgroundResource(R.drawable.fondo_badge_neutro);
        int h = Math.round(8 * contenedor.getResources().getDisplayMetrics().density);
        int v = Math.round(2 * contenedor.getResources().getDisplayMetrics().density);
        tv.setPadding(h, v, h, v);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Math.round(6 * contenedor.getResources().getDisplayMetrics().density));
        tv.setLayoutParams(lp);
        return tv;
    }

    @Override
    public int getItemCount() {
        return tecnicos.size();
    }

    static class Fila extends RecyclerView.ViewHolder {
        final TextView tvAvatar;
        final TextView tvNombre;
        final TextView tvDetalle;
        final TextView tvEstado;
        final LinearLayout llEspecialidades;
        final ImageView ivPendiente;

        Fila(View vista) {
            super(vista);
            tvAvatar = vista.findViewById(R.id.tvAvatar);
            tvNombre = vista.findViewById(R.id.tvNombre);
            tvDetalle = vista.findViewById(R.id.tvDetalle);
            tvEstado = vista.findViewById(R.id.tvEstado);
            llEspecialidades = vista.findViewById(R.id.llEspecialidades);
            ivPendiente = vista.findViewById(R.id.ivPendiente);
        }
    }
}
