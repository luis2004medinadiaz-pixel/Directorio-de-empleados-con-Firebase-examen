package com.uth.directorioempleados.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.uth.directorioempleados.R;
import com.uth.directorioempleados.data.Empleado;
import com.uth.directorioempleados.data.EmpleadoRepository;
import com.uth.directorioempleados.databinding.ActivityMainBinding;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Lista del directorio de empleados (CRUD sobre Realtime Database). */
public class MainActivity extends AppCompatActivity implements EmpleadoAdapter.OnEmpleadoListener {

    private ActivityMainBinding binding;
    private FirebaseAuth auth;
    private EmpleadoRepository repositorio;
    private EmpleadoAdapter adaptador;
    private ValueEventListener listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        try {
            auth = FirebaseAuth.getInstance();
        } catch (IllegalStateException e) {
            mostrarConfiguracionFaltante();
            return;
        }

        if (auth.getCurrentUser() == null) {
            irAlLogin();
            return;
        }

        // El subtítulo se pone en la ActionBar (si existe) para que no lo borre AppCompat.
        if (getSupportActionBar() != null) {
            getSupportActionBar().setSubtitle(auth.getCurrentUser().getEmail());
            getSupportActionBar().setDisplayShowTitleEnabled(true);
        } else {
            binding.toolbar.setSubtitle(auth.getCurrentUser().getEmail());
        }

        try {
            repositorio = new EmpleadoRepository();
        } catch (IllegalStateException e) {
            mostrarConfiguracionFaltante();
            return;
        }

        adaptador = new EmpleadoAdapter(this);
        binding.lista.setLayoutManager(new LinearLayoutManager(this));
        binding.lista.setAdapter(adaptador);
        binding.fabAgregar.setOnClickListener(v -> abrirFormulario(null));

        cargarEmpleados();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        return onMenuItemSelected(item) || super.onOptionsItemSelected(item);
    }

    private boolean onMenuItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_mapa) {
            startActivity(new Intent(this, MapaActivity.class));
            return true;
        }
        if (id == R.id.action_demo) {
            confirmarDatosDemo();
            return true;
        }
        if (id == R.id.action_logout) {
            confirmarCerrarSesion();
            return true;
        }
        return false;
    }

    private void cargarEmpleados() {
        listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Empleado> empleados = new ArrayList<>();
                for (DataSnapshot hijo : snapshot.getChildren()) {
                    Empleado empleado = hijo.getValue(Empleado.class);
                    if (empleado != null) {
                        empleado.setId(hijo.getKey());
                        empleados.add(empleado);
                    }
                }
                empleados.sort(Comparator.comparing(
                        e -> e.getNombre() == null ? "" : e.getNombre(),
                        String.CASE_INSENSITIVE_ORDER));

                adaptador.setEmpleados(empleados);
                binding.progreso.setVisibility(View.GONE);
                binding.estadoVacio.setVisibility(empleados.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progreso.setVisibility(View.GONE);
                mostrarMensaje(getString(R.string.error_cargar_datos, error.getMessage()));
            }
        };
        repositorio.escuchar(listener);
    }

    @Override
    public void onEditar(Empleado empleado) {
        abrirFormulario(empleado);
    }

    @Override
    public void onEliminar(Empleado empleado) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirmar_eliminar_titulo)
                .setMessage(getString(R.string.confirmar_eliminar_mensaje, empleado.getNombre()))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.eliminar, (dialogo, which) ->
                        repositorio.eliminar(empleado.getId(), (error, referencia) -> {
                            if (error == null) {
                                mostrarMensaje(getString(R.string.empleado_eliminado, empleado.getNombre()));
                            } else {
                                mostrarMensaje(getString(R.string.error_eliminar, error.getMessage()));
                            }
                        }))
                .show();
    }

    private void abrirFormulario(Empleado empleado) {
        Intent intent = new Intent(this, EmpleadoFormActivity.class);
        if (empleado != null) {
            intent.putExtra(EmpleadoFormActivity.EXTRA_ID, empleado.getId());
            intent.putExtra(EmpleadoFormActivity.EXTRA_NOMBRE, empleado.getNombre());
            intent.putExtra(EmpleadoFormActivity.EXTRA_CARGO, empleado.getCargo());
            intent.putExtra(EmpleadoFormActivity.EXTRA_LATITUD, empleado.getLatitud());
            intent.putExtra(EmpleadoFormActivity.EXTRA_LONGITUD, empleado.getLongitud());
        }
        startActivity(intent);
    }

    private void confirmarDatosDemo() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.demo_titulo)
                .setMessage(R.string.demo_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.cargar, (dialogo, which) ->
                        repositorio.cargarDatosDemo((error, referencia) -> {
                            if (error == null) {
                                mostrarMensaje(getString(R.string.demo_cargado));
                            } else {
                                mostrarMensaje(getString(R.string.demo_error, error.getMessage()));
                            }
                        }))
                .show();
    }

    private void confirmarCerrarSesion() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.cerrar_sesion_titulo)
                .setMessage(R.string.cerrar_sesion_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.cerrar_sesion, (dialogo, which) -> {
                    auth.signOut();
                    irAlLogin();
                })
                .show();
    }

    private void irAlLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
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

    @Override
    protected void onDestroy() {
        if (repositorio != null && listener != null) {
            repositorio.dejarDeEscuchar(listener);
        }
        super.onDestroy();
    }
}
