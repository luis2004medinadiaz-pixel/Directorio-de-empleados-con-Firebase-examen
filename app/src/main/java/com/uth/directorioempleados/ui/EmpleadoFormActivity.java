package com.uth.directorioempleados.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.uth.directorioempleados.R;
import com.uth.directorioempleados.data.Empleado;
import com.uth.directorioempleados.data.EmpleadoRepository;
import com.uth.directorioempleados.databinding.ActivityEmpleadoFormBinding;

import java.util.Locale;

/** Formulario para crear y editar empleados con validación de datos. */
public class EmpleadoFormActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "com.uth.directorioempleados.EXTRA_ID";
    public static final String EXTRA_NOMBRE = "com.uth.directorioempleados.EXTRA_NOMBRE";
    public static final String EXTRA_CARGO = "com.uth.directorioempleados.EXTRA_CARGO";
    public static final String EXTRA_LATITUD = "com.uth.directorioempleados.EXTRA_LATITUD";
    public static final String EXTRA_LONGITUD = "com.uth.directorioempleados.EXTRA_LONGITUD";

    private ActivityEmpleadoFormBinding binding;
    private EmpleadoRepository repositorio;
    private String idActual;
    private boolean editando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEmpleadoFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        try {
            repositorio = new EmpleadoRepository();
        } catch (IllegalStateException e) {
            mostrarConfiguracionFaltante();
            return;
        }

        idActual = getIntent().getStringExtra(EXTRA_ID);
        editando = idActual != null && !idActual.trim().isEmpty();

        if (editando) {
            binding.toolbar.setTitle(R.string.editar_empleado);
            binding.btnGuardar.setText(R.string.actualizar);
            binding.editNombre.setText(getIntent().getStringExtra(EXTRA_NOMBRE));
            binding.editCargo.setText(getIntent().getStringExtra(EXTRA_CARGO));
            binding.editLatitud.setText(String.format(Locale.US, "%s",
                    getIntent().getDoubleExtra(EXTRA_LATITUD, 0)));
            binding.editLongitud.setText(String.format(Locale.US, "%s",
                    getIntent().getDoubleExtra(EXTRA_LONGITUD, 0)));
            binding.editNombre.setSelection(binding.editNombre.getText().length());
        } else {
            binding.toolbar.setTitle(R.string.nuevo_empleado);
            binding.btnGuardar.setText(R.string.guardar);
        }

        binding.btnGuardar.setOnClickListener(v -> guardar());
    }

    private void guardar() {
        String nombre = texto(binding.editNombre);
        String cargo = texto(binding.editCargo);
        Double latitud = parsearCoordenada(texto(binding.editLatitud));
        Double longitud = parsearCoordenada(texto(binding.editLongitud));
        boolean valido = true;

        if (nombre.isEmpty()) {
            binding.inputNombre.setError(getString(R.string.error_nombre));
            valido = false;
        } else {
            binding.inputNombre.setError(null);
        }

        if (cargo.isEmpty()) {
            binding.inputCargo.setError(getString(R.string.error_cargo));
            valido = false;
        } else {
            binding.inputCargo.setError(null);
        }

        String textoLatitud = texto(binding.editLatitud);
        if (textoLatitud.isEmpty()) {
            binding.inputLatitud.setError(getString(R.string.error_latitud_vacia));
            valido = false;
        } else if (latitud == null || latitud < -90 || latitud > 90) {
            binding.inputLatitud.setError(getString(R.string.error_latitud_invalida));
            valido = false;
        } else {
            binding.inputLatitud.setError(null);
        }

        String textoLongitud = texto(binding.editLongitud);
        if (textoLongitud.isEmpty()) {
            binding.inputLongitud.setError(getString(R.string.error_longitud_vacia));
            valido = false;
        } else if (longitud == null || longitud < -180 || longitud > 180) {
            binding.inputLongitud.setError(getString(R.string.error_longitud_invalida));
            valido = false;
        } else {
            binding.inputLongitud.setError(null);
        }

        if (!valido) {
            mostrarMensaje(getString(R.string.datos_invalidos));
            return;
        }

        Empleado empleado = new Empleado(nombre, cargo, latitud, longitud);
        empleado.setId(idActual == null ? "" : idActual);

        setCargando(true);
        repositorio.guardar(empleado, (error, referencia) -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            setCargando(false);
            if (error == null) {
                Toast.makeText(this, getString(R.string.empleado_guardado, nombre),
                        Toast.LENGTH_SHORT).show();
                finish();
            } else {
                mostrarMensaje(getString(R.string.error_guardar, error.getMessage()));
            }
        });
    }

    private void setCargando(boolean cargando) {
        binding.btnGuardar.setEnabled(!cargando);
        binding.btnGuardar.setText(cargando
                ? R.string.guardando
                : (editando ? R.string.actualizar : R.string.guardar));
        binding.editNombre.setEnabled(!cargando);
        binding.editCargo.setEnabled(!cargando);
        binding.editLatitud.setEnabled(!cargando);
        binding.editLongitud.setEnabled(!cargando);
    }

    private String texto(android.widget.EditText campo) {
        return campo.getText().toString().trim();
    }

    /** Acepta punto o coma decimal. Devuelve null si el texto no es un número. */
    private Double parsearCoordenada(String valor) {
        if (valor.isEmpty()) {
            return null;
        }
        try {
            double numero = Double.parseDouble(valor.replace(',', '.'));
            return Double.isFinite(numero) ? numero : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void mostrarMensaje(String mensaje) {
        Snackbar.make(binding.getRoot(), mensaje, Snackbar.LENGTH_LONG).show();
    }

    private void mostrarConfiguracionFaltante() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.configuracion_faltante_titulo)
                .setMessage(R.string.configuracion_faltante_mensaje)
                .setPositiveButton(R.string.cerrar, (d, w) -> finish())
                .setCancelable(false)
                .show();
    }
}
