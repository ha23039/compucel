package sv.edu.ues.dam235.compucel.ui.ordenes;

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
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.util.Texto;

/** Tarjetas de ORD-01: folio, estado, cliente, dispositivo, tecnico (o "Sin asignar") y fecha. */
public class OrdenAdapter extends RecyclerView.Adapter<OrdenAdapter.Fila> {

    public interface AlTocar {
        void orden(OrdenEntity orden);
    }

    private final List<OrdenEntity> ordenes = new ArrayList<>();
    private final AlTocar alTocar;

    public OrdenAdapter(AlTocar alTocar) {
        this.alTocar = alTocar;
    }

    public void setOrdenes(List<OrdenEntity> nuevas) {
        ordenes.clear();
        if (nuevas != null) {
            ordenes.addAll(nuevas);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Fila(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_orden, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion) {
        OrdenEntity orden = ordenes.get(posicion);
        enlazar(fila.itemView, orden);
        fila.itemView.setOnClickListener(v -> alTocar.orden(orden));
    }

    /** Rellena una tarjeta item_orden; tambien la usa el historial del cliente. */
    public static void enlazar(View vista, OrdenEntity orden) {
        ((TextView) vista.findViewById(R.id.tvFolio)).setText(orden.folio);
        InsigniaOrden.aplicar(vista.findViewById(R.id.tvEstado), orden.estadoActual());
        ((TextView) vista.findViewById(R.id.tvCliente)).setText(orden.clienteNombre);
        ((TextView) vista.findViewById(R.id.tvDispositivo)).setText(vista.getContext().getString(
                R.string.dispositivo_categoria, orden.dispositivo, orden.categoria));
        ((TextView) vista.findViewById(R.id.tvTecnico)).setText(orden.tieneTecnico() ? orden.tecnicoNombre
                : vista.getContext().getString(R.string.sin_asignar));
        ((TextView) vista.findViewById(R.id.tvFecha)).setText(Texto.fechaHora(orden.creadaEn));
        vista.findViewById(R.id.ivPendiente).setVisibility(
                EstadoSync.PENDIENTE.equals(orden.estadoSync) ? View.VISIBLE : View.GONE);
    }

    @Override
    public int getItemCount() {
        return ordenes.size();
    }

    static class Fila extends RecyclerView.ViewHolder {
        final TextView tvFolio;
        final TextView tvEstado;
        final TextView tvCliente;
        final TextView tvDispositivo;
        final TextView tvTecnico;
        final TextView tvFecha;
        final ImageView ivPendiente;

        Fila(View vista) {
            super(vista);
            tvFolio = vista.findViewById(R.id.tvFolio);
            tvEstado = vista.findViewById(R.id.tvEstado);
            tvCliente = vista.findViewById(R.id.tvCliente);
            tvDispositivo = vista.findViewById(R.id.tvDispositivo);
            tvTecnico = vista.findViewById(R.id.tvTecnico);
            tvFecha = vista.findViewById(R.id.tvFecha);
            ivPendiente = vista.findViewById(R.id.ivPendiente);
        }
    }
}
