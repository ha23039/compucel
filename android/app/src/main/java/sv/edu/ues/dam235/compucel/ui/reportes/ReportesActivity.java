package sv.edu.ues.dam235.compucel.ui.reportes;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;

import sv.edu.ues.dam235.compucel.R;

/** REP-01 Indice: una tarjeta por reporte. */
public class ReportesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_reportes);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        LinearLayout indice = findViewById(R.id.llIndice);
        tarjeta(indice, ReporteActivity.ESTADO, R.drawable.ic_assignment_indice, R.string.rep_estado_titulo, R.string.rep_estado_detalle);
        tarjeta(indice, ReporteActivity.INGRESOS, R.drawable.ic_trending, R.string.rep_ingresos_titulo, R.string.rep_ingresos_detalle);
        tarjeta(indice, ReporteActivity.REPUESTOS, R.drawable.ic_build, R.string.rep_repuestos_titulo, R.string.rep_repuestos_detalle);
        tarjeta(indice, ReporteActivity.SIN_ASIGNAR, R.drawable.ic_person_add, R.string.rep_sin_asignar_titulo, R.string.rep_sin_asignar_detalle);
        tarjeta(indice, ReporteActivity.PRODUCTIVIDAD, R.drawable.ic_people, R.string.rep_productividad_titulo, R.string.rep_productividad_detalle);
        tarjeta(indice, ReporteActivity.INVENTARIO, R.drawable.ic_inventory, R.string.rep_inventario_titulo, R.string.rep_inventario_detalle);
    }

    private void tarjeta(LinearLayout padre, int tipo, @DrawableRes int icono, @StringRes int titulo, @StringRes int detalle) {
        MaterialCardView tarjeta = (MaterialCardView) LayoutInflater.from(this)
                .inflate(R.layout.item_reporte_indice, padre, false);
        ImageView iv = tarjeta.findViewById(R.id.ivIcono);
        iv.setImageResource(icono);
        iv.setColorFilter(ContextCompat.getColor(this, R.color.primary));
        ((TextView) tarjeta.findViewById(R.id.tvTitulo)).setText(titulo);
        ((TextView) tarjeta.findViewById(R.id.tvDetalle)).setText(detalle);
        tarjeta.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReporteActivity.class);
            intent.putExtra(ReporteActivity.EXTRA_TIPO, tipo);
            startActivity(intent);
        });
        padre.addView(tarjeta);
    }
}
