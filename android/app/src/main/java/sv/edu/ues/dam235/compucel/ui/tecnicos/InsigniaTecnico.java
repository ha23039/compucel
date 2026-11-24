package sv.edu.ues.dam235.compucel.ui.tecnicos;

import android.content.Context;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;

/** Insignia de estado del tecnico (Disponible, Ocupado, Inactivo) y texto de antiguedad. */
final class InsigniaTecnico {

    private InsigniaTecnico() {
    }

    static void aplicar(TextView insignia, TecnicoEntity t) {
        int fondo;
        int texto;
        int etiqueta;
        switch (t.estadoActual()) {
            case OCUPADO:
                fondo = R.drawable.fondo_badge_advertencia;
                texto = R.color.advertencia_texto;
                etiqueta = R.string.estado_ocupado;
                break;
            case INACTIVO:
                fondo = R.drawable.fondo_badge_neutro;
                texto = R.color.neutro_texto;
                etiqueta = R.string.estado_inactivo;
                break;
            default:
                fondo = R.drawable.fondo_badge_exito;
                texto = R.color.exito_texto;
                etiqueta = R.string.estado_disponible;
                break;
        }
        insignia.setBackgroundResource(fondo);
        insignia.setTextColor(ContextCompat.getColor(insignia.getContext(), texto));
        insignia.setText(etiqueta);
    }

    static String antiguedad(Context context, TecnicoEntity t) {
        int meses = t.mesesDeAntiguedad(System.currentTimeMillis());
        if (meses < 1) {
            return context.getString(R.string.antiguedad_nueva);
        }
        if (meses < 12) {
            return context.getResources().getQuantityString(R.plurals.antiguedad_meses, meses, meses);
        }
        int anios = meses / 12;
        return context.getResources().getQuantityString(R.plurals.antiguedad_anios, anios, anios);
    }
}
