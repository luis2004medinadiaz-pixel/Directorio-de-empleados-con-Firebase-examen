package com.uth.directorioempleados.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.uth.directorioempleados.R;
import com.uth.directorioempleados.databinding.ActivityLoginBinding;
import com.uth.directorioempleados.util.AuthErrorMessages;

/** Pantalla de inicio de sesión con correo y contraseña (Firebase Authentication). */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        try {
            auth = FirebaseAuth.getInstance();
        } catch (IllegalStateException e) {
            mostrarConfiguracionFaltante();
            return;
        }

        // Si la sesión sigue abierta, entra directo al directorio.
        if (auth.getCurrentUser() != null) {
            abrirPrincipal();
            return;
        }

        binding.btnIngresar.setOnClickListener(v -> iniciarSesion());
    }

    private void iniciarSesion() {
        String correo = texto(binding.editCorreo);
        String contrasena = texto(binding.editContrasena);

        boolean valido = true;
        if (correo.isEmpty()) {
            binding.inputCorreo.setError(getString(R.string.error_correo_vacio));
            valido = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            binding.inputCorreo.setError(getString(R.string.error_correo_invalido));
            valido = false;
        } else {
            binding.inputCorreo.setError(null);
        }

        if (contrasena.isEmpty()) {
            binding.inputContrasena.setError(getString(R.string.error_contrasena_vacia));
            valido = false;
        } else if (contrasena.length() < 6) {
            binding.inputContrasena.setError(getString(R.string.error_contrasena_corta));
            valido = false;
        } else {
            binding.inputContrasena.setError(null);
        }

        if (!valido) {
            return;
        }

        setCargando(true);
        auth.signInWithEmailAndPassword(correo, contrasena)
                .addOnCompleteListener(this, tarea -> {
                    setCargando(false);
                    if (tarea.isSuccessful()) {
                        abrirPrincipal();
                    } else {
                        String mensaje = AuthErrorMessages.mensaje(tarea.getException(), this);
                        Snackbar.make(binding.getRoot(), mensaje, Snackbar.LENGTH_LONG).show();
                        binding.inputContrasena.setError(mensaje);
                        binding.inputContrasena.requestFocus();
                    }
                });
    }

    private void setCargando(boolean cargando) {
        binding.progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
        binding.btnIngresar.setEnabled(!cargando);
        binding.inputCorreo.setEnabled(!cargando);
        binding.inputContrasena.setEnabled(!cargando);
    }

    private void abrirPrincipal() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void mostrarConfiguracionFaltante() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.configuracion_faltante_titulo)
                .setMessage(R.string.configuracion_faltante_mensaje)
                .setPositiveButton(R.string.cerrar, (d, w) -> finish())
                .setCancelable(false)
                .show();
    }

    private String texto(android.widget.EditText campo) {
        if (campo.getText() == null) {
            return "";
        }
        return campo.getText().toString().trim();
    }
}
