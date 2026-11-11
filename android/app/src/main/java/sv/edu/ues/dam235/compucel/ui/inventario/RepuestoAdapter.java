package sv.edu.ues.dam235.compucel.ui.inventario;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.local.EstadoSync;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;

/** Tarjetas de la lista de repuestos (INV-01). */
public class RepuestoAdapter extends RecyclerView.Adapter<RepuestoAdapter.Fila> {

    public interface AlTocar {
        void repuesto(RepuestoEntity repuesto);
    }

    private final List<RepuestoEntity> repuestos = new ArrayList<>();
    private final AlTocar alTocar;

    public RepuestoAdapter(AlTocar alTocar) {
        this.alTocar = alTocar;
    }

    public void setRepuestos(List<RepuestoEntity> nuevos) {
        repuestos.clear();
        if (nuevos != null) {
            repuestos.addAll(nuevos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_repuesto, parent, false);
        return new Fila(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion) {
        RepuestoEntity repuesto = repuestos.get(posicion);
        fila.tvNombre.setText(repuesto.nombre);
        fila.tvDetalle.setText(repuesto.codigo + " · " + repuesto.categoria);
        fila.tvPrecio.setText(InsigniaStock.precio(repuesto.precio));
        InsigniaStock.aplicar(fila.tvStock, repuesto);
        fila.ivPendiente.setVisibility(EstadoSync.PENDIENTE.equals(repuesto.estadoSync) ? View.VISIBLE : View.GONE);
        fila.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                alTocar.repuesto(repuesto);
            }
        });
    }

    @Override
    public int getItemCount() {
        return repuestos.size();
    }

    static class Fila extends RecyclerView.ViewHolder {
        final TextView tvNombre;
        final TextView tvDetalle;
        final TextView tvPrecio;
        final TextView tvStock;
        final ImageView ivPendiente;

        Fila(View vista) {
            super(vista);
            tvNombre = vista.findViewById(R.id.tvNombre);
            tvDetalle = vista.findViewById(R.id.tvDetalle);
            tvPrecio = vista.findViewById(R.id.tvPrecio);
            tvStock = vista.findViewById(R.id.tvStock);
            ivPendiente = vista.findViewById(R.id.ivPendiente);
        }
    }
}
