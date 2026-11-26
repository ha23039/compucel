package sv.edu.ues.dam235.compucel.ui.ordenes;

import android.widget.TextView;

import androidx.core.content.ContextCompat;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;

/** Insignia de estado de la orden: Pendiente (advertencia), En progreso (informacion), Completada (exito), Cancelada (neutro). */
final class InsigniaOrden {

    private InsigniaOrden() {
    }

    static int etiqueta(OrdenEntity.Estado estado) {
        switch (estado) {
            case EN_PROGRESO:
                return R.string.orden_estado_en_progreso;
            case COMPLETADA:
                return R.string.orden_estado_completada;
            case CANCELADA:
                return R.string.orden_estado_cancelada;
            default:
                return R.string.orden_estado_pendiente;
        }
    }

    static void aplicar(TextView insignia, OrdenEntity.Estado estado) {
        int fondo;
        int texto;
        switch (estado) {
            case EN_PROGRESO:
                fondo = R.drawable.fondo_badge_info;
                texto = R.color.info_texto;
                break;
            case COMPLETADA:
                fondo = R.drawable.fondo_badge_exito;
                texto = R.color.exito_texto;
                break;
            case CANCELADA:
                fondo = R.drawable.fondo_badge_neutro;
                texto = R.color.neutro_texto;
                break;
            default:
                fondo = R.drawable.fondo_badge_advertencia;
                texto = R.color.advertencia_texto;
                break;
        }
        insignia.setBackgroundResource(fondo);
        insignia.setTextColor(ContextCompat.getColor(insignia.getContext(), texto));
        insignia.setText(etiqueta(estado));
    }

    static String dinero(double valor) {
        return String.format(java.util.Locale.US, "$%.2f", valor);
    }
}
