package sv.edu.ues.dam235.compucel.ui.inventario;

import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.Locale;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;

/** Insignia de estado de stock (Disponible, Stock bajo, Agotado) y formato del precio. */
final class InsigniaStock {

    private InsigniaStock() {
    }

    static void aplicar(TextView insignia, RepuestoEntity r) {
        int fondo;
        int texto;
        int etiqueta;
        switch (r.estadoStock()) {
            case AGOTADO:
                fondo = R.drawable.fondo_badge_error;
                texto = R.color.error_texto;
                etiqueta = R.string.stock_agotado;
                break;
            case BAJO:
                fondo = R.drawable.fondo_badge_advertencia;
                texto = R.color.advertencia_texto;
                etiqueta = R.string.stock_bajo;
                break;
            default:
                fondo = R.drawable.fondo_badge_exito;
                texto = R.color.exito_texto;
                etiqueta = R.string.stock_disponible;
                break;
        }
        insignia.setBackgroundResource(fondo);
        insignia.setTextColor(ContextCompat.getColor(insignia.getContext(), texto));
        insignia.setText(insignia.getContext().getString(R.string.stock_con_cantidad,
                insignia.getContext().getString(etiqueta), r.stock));
    }

    static String precio(double valor) {
        return String.format(Locale.US, "$%.2f", valor);
    }
}
