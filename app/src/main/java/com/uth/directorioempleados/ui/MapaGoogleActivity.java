package com.uth.directorioempleados.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.uth.directorioempleados.R;
import com.uth.directorioempleados.data.Empleado;
import com.uth.directorioempleados.data.EmpleadoRepository;
import com.uth.directorioempleados.databinding.ActivityMapaGoogleBinding;
import com.uth.directorioempleados.databinding.InfoWindowBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Versión alternativa del mapa usando Google Maps (requiere API Key y facturación).
 *
 * La app usa actualmente la versión con OpenStreetMap (MapaActivity).
 * Para volver a Google Maps:
 *   1. Pon tu API Key en AndroidManifest.xml (com.google.android.geo.API_KEY).
 *   2. Agrega esta actividad al AndroidManifest.xml:
 *        <activity android:name=".ui.MapaGoogleActivity" android:exported="false" />
 *   3. En MainActivity cambia "new Intent(this, MapaActivity.class)" por
 *      "new Intent(this, MapaGoogleActivity.class)".
 */
public class MapaGoogleActivity extends AppCompatActivity implements OnMapReadyCallback {

    /** Centro por defecto: centro de Tegucigalpa. */
    private static final LatLng TEGUCIGALPA = new LatLng(14.0723, -87.1921);

    private ActivityMapaGoogleBinding binding;
    private EmpleadoRepository repositorio;
    private ValueEventListener listener;
    private GoogleMap mapa;
    private final List<Empleado> empleados = new ArrayList<>();
    private boolean centrado = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMapaGoogleBinding.inflate(getLayoutInflater());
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

        SupportMapFragment fragmento = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapa);
        if (fragmento != null) {
            fragmento.getMapAsync(this);
        }

        escucharEmpleados();
    }

    private void escucharEmpleados() {
        listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                empleados.clear();
                for (DataSnapshot hijo : snapshot.getChildren()) {
                    Empleado empleado = hijo.getValue(Empleado.class);
                    if (empleado != null) {
                        empleado.setId(hijo.getKey());
                        empleados.add(empleado);
                    }
                }
                binding.progreso.setVisibility(View.GONE);
                if (empleados.isEmpty()) {
                    mostrarMensaje(getString(R.string.mapa_sin_empleados));
                }
                dibujarMarcadores();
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
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mapa = googleMap;
        mapa.getUiSettings().setZoomControlsEnabled(true);
        mapa.getUiSettings().setMapToolbarEnabled(false);
        mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(TEGUCIGALPA, 12f));

        mapa.setInfoWindowAdapter(new GoogleMap.InfoWindowAdapter() {
            @Override
            public View getInfoWindow(@NonNull Marker marcador) {
                InfoWindowBinding info = InfoWindowBinding.inflate(LayoutInflater.from(MapaGoogleActivity.this));
                info.txtNombreInfo.setText(marcador.getTitle());
                info.txtCargoInfo.setText(marcador.getSnippet());

                Object etiqueta = marcador.getTag();
                if (etiqueta instanceof Empleado) {
                    Empleado empleado = (Empleado) etiqueta;
                    info.txtCoordenadasInfo.setText(String.format(Locale.getDefault(),
                            "Lat %.5f · Lng %.5f",
                            empleado.getLatitud(), empleado.getLongitud()));
                }
                return info.getRoot();
            }

            @Override
            public View getInfoContents(@NonNull Marker marcador) {
                return null;
            }
        });

        mapa.setOnMarkerClickListener(marcador -> {
            marcador.showInfoWindow();
            return true;
        });

        dibujarMarcadores();
    }

    private void dibujarMarcadores() {
        if (mapa == null) {
            return;
        }
        mapa.clear();
        for (Empleado empleado : empleados) {
            LatLng posicion = new LatLng(empleado.getLatitud(), empleado.getLongitud());
            Marker marcador = mapa.addMarker(new MarkerOptions()
                    .position(posicion)
                    .title(empleado.getNombre())
                    .snippet(empleado.getCargo()));
            if (marcador != null) {
                marcador.setTag(empleado);
            }
        }
        if (!centrado && !empleados.isEmpty()) {
            centrarEnEmpleados();
            centrado = true;
        }
    }

    private void centrarEnEmpleados() {
        if (mapa == null || empleados.isEmpty()) {
            return;
        }
        if (empleados.size() == 1) {
            Empleado empleado = empleados.get(0);
            mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(empleado.getLatitud(), empleado.getLongitud()), 15f));
            return;
        }
        LatLngBounds.Builder constructor = new LatLngBounds.Builder();
        for (Empleado empleado : empleados) {
            constructor.include(new LatLng(empleado.getLatitud(), empleado.getLongitud()));
        }
        try {
            mapa.animateCamera(CameraUpdateFactory.newLatLngBounds(constructor.build(), 160));
        } catch (IllegalStateException e) {
            Empleado primero = empleados.get(0);
            mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(primero.getLatitud(), primero.getLongitud()), 13f));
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

    @Override
    protected void onDestroy() {
        if (repositorio != null && listener != null) {
            repositorio.dejarDeEscuchar(listener);
        }
        super.onDestroy();
    }
}
