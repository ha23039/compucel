package sv.edu.ues.dam235.compucel.ui.ordenes;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import sv.edu.ues.dam235.compucel.R;
import sv.edu.ues.dam235.compucel.datos.Actor;
import sv.edu.ues.dam235.compucel.datos.ErrorNegocio;
import sv.edu.ues.dam235.compucel.datos.FiltroRepuestos;
import sv.edu.ues.dam235.compucel.datos.OrdenRepositorio;
import sv.edu.ues.dam235.compucel.datos.RepuestoRepositorio;
import sv.edu.ues.dam235.compucel.datos.Resultado;
import sv.edu.ues.dam235.compucel.datos.TecnicoRepositorio;
import sv.edu.ues.dam235.compucel.datos.local.OrdenEntity;
import sv.edu.ues.dam235.compucel.datos.local.RepuestoEntity;
import sv.edu.ues.dam235.compucel.datos.local.TecnicoEntity;

/** Hojas inferiores del detalle de la orden: cambiar estado (ORD-05), asignar tecnico (ORD-06) y agregar repuesto (ORD-07). */
final class HojasOrden {

    private HojasOrden() {
    }

    /** Resultado con aviso en pantalla; cierra la hoja cuando termina bien. */
    private static Resultado<Boolean> avisar(AppCompatActivity a, BottomSheetDialog hoja, int enNube, int enLocal) {
        return new Resultado<Boolean>() {
            @Override
            public void exito(Boolean sincronizado) {
                a.runOnUiThread(() -> {
                    Toast.makeText(a, sincronizado ? enNube : enLocal, Toast.LENGTH_LONG).show();
                    if (hoja != null) {
                        hoja.dismiss();
                    }
                });
            }

            @Override
            public void error(Exception e) {
                a.runOnUiThread(() -> {
                    int mensaje = R.string.error_general;
                    if (e instanceof ErrorNegocio) {
                        switch (((ErrorNegocio) e).getTipo()) {
                            case STOCK_INSUFICIENTE:
                                mensaje = R.string.error_stock_insuficiente;
                                break;
                            case ORDEN_FINAL:
                                mensaje = R.string.orden_final_aviso;
                                break;
                            case SIN_TECNICO:
                                mensaje = R.string.estado_requiere_tecnico;
                                break;
                            case SIN_PERMISO:
                                mensaje = R.string.error_sin_permiso;
                                break;
                            default:
                                break;
                        }
                    }
                    Toast.makeText(a, mensaje, Toast.LENGTH_LONG).show();
                });
            }
        };
    }

    // ---- ORD-05 ----

    static void cambiarEstado(AppCompatActivity a, OrdenEntity orden, int unidadesADevolver,
                              OrdenRepositorio repo, Actor actor) {
        BottomSheetDialog hoja = new BottomSheetDialog(a);
        View vista = LayoutInflater.from(a).inflate(R.layout.hoja_estado, null);
        hoja.setContentView(vista);
        RadioGroup grupo = vista.findViewById(R.id.grupoEstados);
        MaterialButton btConfirmar = vista.findViewById(R.id.btConfirmar);
        OrdenEntity.Estado[] destinos = orden.estadoActual().transiciones();
        if (destinos.length == 0) {
            vista.findViewById(R.id.tvSinTransiciones).setVisibility(View.VISIBLE);
            btConfirmar.setVisibility(View.GONE);
        }
        for (OrdenEntity.Estado destino : destinos) {
            RadioButton radio = new RadioButton(a);
            radio.setId(View.generateViewId());
            radio.setTag(destino);
            boolean sinTecnico = destino == OrdenEntity.Estado.EN_PROGRESO && !orden.tieneTecnico();
            String texto = a.getString(InsigniaOrden.etiqueta(destino)) + "\n"
                    + a.getString(sinTecnico ? R.string.estado_requiere_tecnico : descripcion(destino));
            radio.setText(texto);
            radio.setEnabled(!sinTecnico);
            radio.setTextColor(ContextCompat.getColor(a, R.color.on_surface));
            radio.setPadding(radio.getPaddingLeft(), 24, 0, 24);
            grupo.addView(radio);
        }
        grupo.setOnCheckedChangeListener((g, id) -> btConfirmar.setEnabled(true));
        btConfirmar.setOnClickListener(v -> {
            View elegido = grupo.findViewById(grupo.getCheckedRadioButtonId());
            if (elegido == null) {
                return;
            }
            OrdenEntity.Estado destino = (OrdenEntity.Estado) elegido.getTag();
            if (destino == OrdenEntity.Estado.CANCELADA) {
                confirmarCancelacion(a, hoja, orden, unidadesADevolver, repo, actor);
            } else {
                aplicarEstado(a, hoja, orden, destino, repo, actor, R.string.estado_cambiado);
            }
        });
        hoja.show();
    }

    /**
     * MIS-02: el boton contextual del Tecnico. Pendiente pasa a En progreso y En progreso a Completada,
     * esta ultima con confirmacion porque no se puede deshacer.
     */
    static void avanzar(AppCompatActivity a, OrdenEntity orden, OrdenRepositorio repo, Actor actor) {
        OrdenEntity.Estado destino = siguiente(orden.estadoActual());
        if (destino == null) {
            return;
        }
        if (destino == OrdenEntity.Estado.EN_PROGRESO) {
            aplicarEstado(a, null, orden, destino, repo, actor, R.string.estado_cambiado);
            return;
        }
        new MaterialAlertDialogBuilder(a)
                .setTitle(R.string.completar_orden_titulo)
                .setMessage(a.getString(R.string.completar_orden_mensaje, orden.folio))
                .setNegativeButton(R.string.volver_atras_cancelar, null)
                .setPositiveButton(R.string.completar_orden_confirmar, (d, b) ->
                        aplicarEstado(a, null, orden, destino, repo, actor, R.string.estado_cambiado))
                .show();
    }

    /** Estado al que el Tecnico puede llevar la orden, o null si no tiene accion (orden finalizada). */
    static OrdenEntity.Estado siguiente(OrdenEntity.Estado actual) {
        if (actual == OrdenEntity.Estado.PENDIENTE) {
            return OrdenEntity.Estado.EN_PROGRESO;
        }
        return actual == OrdenEntity.Estado.EN_PROGRESO ? OrdenEntity.Estado.COMPLETADA : null;
    }

    private static int descripcion(OrdenEntity.Estado destino) {
        switch (destino) {
            case EN_PROGRESO:
                return R.string.estado_desc_en_progreso;
            case COMPLETADA:
                return R.string.estado_desc_completada;
            default:
                return R.string.estado_desc_cancelada;
        }
    }

    // Cancelar no se puede deshacer: el dialogo dice cuantas unidades vuelven al inventario
    private static void confirmarCancelacion(AppCompatActivity a, BottomSheetDialog hoja, OrdenEntity orden,
                                             int unidades, OrdenRepositorio repo, Actor actor) {
        String mensaje = unidades > 0
                ? a.getResources().getQuantityString(R.plurals.cancelar_orden_repuestos, unidades, orden.folio, unidades)
                : a.getString(R.string.cancelar_orden_sin_repuestos, orden.folio);
        new MaterialAlertDialogBuilder(a)
                .setTitle(R.string.cancelar_orden_titulo)
                .setMessage(mensaje)
                .setNegativeButton(R.string.volver_atras_cancelar, null)
                .setPositiveButton(R.string.cancelar_orden_confirmar, (d, b) ->
                        aplicarEstado(a, hoja, orden, OrdenEntity.Estado.CANCELADA, repo, actor, R.string.orden_cancelada_aviso))
                .show();
    }

    private static void aplicarEstado(AppCompatActivity a, BottomSheetDialog hoja, OrdenEntity orden,
                                      OrdenEntity.Estado destino, OrdenRepositorio repo, Actor actor, int aviso) {
        repo.cambiarEstado(orden.id, destino, actor, avisar(a, hoja, aviso, R.string.guardado_local));
    }

    // ---- ORD-06 ----

    static void asignarTecnico(AppCompatActivity a, OrdenEntity orden, TecnicoRepositorio tecnicos, OrdenRepositorio repo) {
        BottomSheetDialog hoja = new BottomSheetDialog(a);
        View vista = LayoutInflater.from(a).inflate(R.layout.hoja_lista_orden, null);
        hoja.setContentView(vista);
        ((TextView) vista.findViewById(R.id.tvTitulo)).setText(R.string.asignar_tecnico);
        TextView subtitulo = vista.findViewById(R.id.tvSubtitulo);
        subtitulo.setVisibility(View.VISIBLE);
        subtitulo.setText(a.getString(R.string.especialidad_requerida, orden.categoria));
        LinearLayout lista = vista.findViewById(R.id.llLista);
        TextView vacio = vista.findViewById(R.id.tvVacio);
        LiveData<List<TecnicoEntity>> datos = tecnicos.lista("", null);
        datos.observe(a, todos -> {
            lista.removeAllViews();
            boolean hay = todos != null && !todos.isEmpty();
            vacio.setVisibility(hay ? View.GONE : View.VISIBLE);
            vacio.setText(R.string.sin_tecnicos_para_asignar);
            if (!hay) {
                return;
            }
            for (TecnicoEntity tecnico : todos) {
                OrdenEntity.Motivo motivo = orden.motivoNoElegible(tecnico);
                View fila = LayoutInflater.from(a).inflate(R.layout.item_fila_hoja, lista, false);
                ((TextView) fila.findViewById(R.id.tvTitulo)).setText(tecnico.nombre);
                TextView detalle = fila.findViewById(R.id.tvDetalle);
                detalle.setText(motivo == null ? tecnico.especialidades.replace(",", ", ")
                        : textoMotivo(a, motivo, orden.categoria));
                TextView insignia = fila.findViewById(R.id.tvInsignia);
                estadoTecnico(insignia, tecnico);
                boolean elegible = motivo == null;
                fila.setEnabled(elegible);
                fila.setAlpha(elegible ? 1f : 0.55f);
                if (elegible) {
                    fila.setOnClickListener(v -> repo.asignarTecnico(orden.id, tecnico.id,
                            avisar(a, hoja, R.string.tecnico_asignado, R.string.guardado_local)));
                }
                lista.addView(fila);
            }
        });
        hoja.setOnDismissListener(d -> datos.removeObservers(a));
        hoja.show();
    }

    private static String textoMotivo(AppCompatActivity a, OrdenEntity.Motivo motivo, String categoria) {
        switch (motivo) {
            case OCUPADO:
                return a.getString(R.string.motivo_ocupado);
            case INACTIVO:
                return a.getString(R.string.motivo_inactivo);
            default:
                return a.getString(R.string.motivo_sin_especialidad, categoria);
        }
    }

    private static void estadoTecnico(TextView insignia, TecnicoEntity t) {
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

    // ---- ORD-07 ----

    static void agregarRepuesto(AppCompatActivity a, OrdenEntity orden, RepuestoRepositorio repuestos,
                                OrdenRepositorio repo, Actor actor) {
        BottomSheetDialog hoja = new BottomSheetDialog(a);
        View vista = LayoutInflater.from(a).inflate(R.layout.hoja_lista_orden, null);
        hoja.setContentView(vista);
        ((TextView) vista.findViewById(R.id.tvTitulo)).setText(R.string.agregar_repuesto_orden);
        EditText edtBuscar = vista.findViewById(R.id.edtBuscar);
        edtBuscar.setVisibility(View.VISIBLE);
        LinearLayout lista = vista.findViewById(R.id.llLista);
        TextView vacio = vista.findViewById(R.id.tvVacio);
        View panel = vista.findViewById(R.id.panelCantidad);
        TextView tvSeleccion = vista.findViewById(R.id.tvSeleccion);
        TextView tvDisponible = vista.findViewById(R.id.tvDisponible);
        TextView tvCantidad = vista.findViewById(R.id.tvCantidad);
        MaterialButton btMenos = vista.findViewById(R.id.btMenos);
        MaterialButton btMas = vista.findViewById(R.id.btMas);
        MaterialButton btAgregar = vista.findViewById(R.id.btAgregar);
        View scroll = vista.findViewById(R.id.scrollLista);

        // Estado de la seleccion: repuesto elegido y cantidad
        final RepuestoEntity[] elegido = {null};
        final int[] cantidad = {1};
        Runnable pintarCantidad = () -> {
            tvCantidad.setText(String.valueOf(cantidad[0]));
            btMenos.setEnabled(cantidad[0] > 1);
            btMas.setEnabled(elegido[0] != null && cantidad[0] < elegido[0].stock);
        };
        btMenos.setOnClickListener(v -> {
            cantidad[0]--;
            pintarCantidad.run();
        });
        btMas.setOnClickListener(v -> {
            cantidad[0]++;
            pintarCantidad.run();
        });
        btAgregar.setOnClickListener(v -> {
            if (elegido[0] == null) {
                return;
            }
            btAgregar.setEnabled(false);
            repo.agregarRepuesto(orden.id, elegido[0].id, cantidad[0], actor, new Resultado<Boolean>() {
                @Override
                public void exito(Boolean sincronizado) {
                    a.runOnUiThread(() -> {
                        Toast.makeText(a, R.string.repuesto_agregado, Toast.LENGTH_LONG).show();
                        hoja.dismiss();
                    });
                }

                @Override
                public void error(Exception e) {
                    a.runOnUiThread(() -> {
                        btAgregar.setEnabled(true);
                        boolean sinStock = e instanceof ErrorNegocio
                                && ((ErrorNegocio) e).getTipo() == ErrorNegocio.Tipo.STOCK_INSUFICIENTE;
                        Toast.makeText(a, sinStock ? R.string.error_stock_insuficiente : R.string.error_general,
                                Toast.LENGTH_LONG).show();
                    });
                }
            });
        });

        final LiveData<List<RepuestoEntity>>[] datos = new LiveData[]{null};
        Runnable cargar = () -> {
            if (datos[0] != null) {
                datos[0].removeObservers(a);
            }
            datos[0] = repuestos.lista(edtBuscar.getText().toString().trim(), new FiltroRepuestos());
            datos[0].observe(a, todos -> {
                lista.removeAllViews();
                boolean hay = todos != null && !todos.isEmpty();
                vacio.setVisibility(hay ? View.GONE : View.VISIBLE);
                vacio.setText(R.string.sin_repuestos_encontrados);
                if (!hay) {
                    return;
                }
                for (RepuestoEntity repuesto : todos) {
                    View fila = LayoutInflater.from(a).inflate(R.layout.item_fila_hoja, lista, false);
                    ((TextView) fila.findViewById(R.id.tvTitulo)).setText(repuesto.nombre);
                    ((TextView) fila.findViewById(R.id.tvDetalle)).setText(
                            repuesto.codigo + " · " + InsigniaOrden.dinero(repuesto.precio));
                    stock((TextView) fila.findViewById(R.id.tvInsignia), repuesto);
                    boolean hayStock = repuesto.stock > 0;
                    fila.setEnabled(hayStock);
                    fila.setAlpha(hayStock ? 1f : 0.55f);
                    if (hayStock) {
                        fila.setOnClickListener(v -> {
                            elegido[0] = repuesto;
                            cantidad[0] = 1;
                            tvSeleccion.setText(repuesto.nombre);
                            tvDisponible.setText(a.getString(R.string.disponible_n, repuesto.stock));
                            panel.setVisibility(View.VISIBLE);
                            pintarCantidad.run();
                        });
                    }
                    lista.addView(fila);
                }
            });
        };
        edtBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                cargar.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        hoja.setOnDismissListener(d -> {
            if (datos[0] != null) {
                datos[0].removeObservers(a);
            }
        });
        scroll.setVisibility(View.VISIBLE);
        cargar.run();
        hoja.show();
    }

    private static void stock(TextView insignia, RepuestoEntity r) {
        int fondo;
        int texto;
        String etiqueta;
        switch (r.estadoStock()) {
            case AGOTADO:
                fondo = R.drawable.fondo_badge_error;
                texto = R.color.error_texto;
                etiqueta = insignia.getContext().getString(R.string.stock_agotado);
                break;
            case BAJO:
                fondo = R.drawable.fondo_badge_advertencia;
                texto = R.color.advertencia_texto;
                etiqueta = insignia.getContext().getString(R.string.disponible_n, r.stock);
                break;
            default:
                fondo = R.drawable.fondo_badge_exito;
                texto = R.color.exito_texto;
                etiqueta = insignia.getContext().getString(R.string.disponible_n, r.stock);
                break;
        }
        insignia.setBackgroundResource(fondo);
        insignia.setTextColor(ContextCompat.getColor(insignia.getContext(), texto));
        insignia.setText(etiqueta);
    }
}
