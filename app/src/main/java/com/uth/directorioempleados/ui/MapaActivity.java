package com.uth.directorioempleados.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.uth.directorioempleados.R;
import com.uth.directorioempleados.data.Empleado;
import com.uth.directorioempleados.data.EmpleadoRepository;
import com.uth.directorioempleados.databinding.ActivityMapaBinding;

import org.osmdroid.api.IGeoPoint;
import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Mapa con OpenStreetMap (osmdroid). No requiere API Key ni facturación.
 * Muestra un marcador por empleado; al tocar el marcador se abre una ventana
 * con el nombre, el cargo y las coordenadas del empleado.
 */
public class MapaActivity extends AppCompatActivity {

    /** Centro por defecto: centro de Tegucigalpa. */
    private static final double LATITUD_CENTRO = 14.0723;
    private static final double LONGITUD_CENTRO = -87.1921;

    private ActivityMapaBinding binding;
    private EmpleadoRepository repositorio;
    private ValueEventListener listener;
    private final List<Empleado> empleados = new ArrayList<>();
    private boolean centrado = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // osmdroid debe configurarse ANTES de inflar el MapView.
        configurarOsmdroid();

        binding = ActivityMapaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        configurarMapa();

        try {
            repositorio = new EmpleadoRepository();
        } catch (IllegalStateException e) {
            mostrarConfiguracionFaltante();
            return;
        }

        escucharEmpleados();
    }

    private void configurarOsmdroid() {
        IConfigurationProvider osm = Configuration.getInstance();
        // Identifica la app ante el servidor de teselas de OpenStreetMap.
        osm.setUserAgentValue("DirectorioEmpleados/1.0 (" + getPackageName() + ")");

        File almacenamiento = getExternalFilesDir(null);
        if (almacenamiento == null) {
            almacenamiento = getFilesDir();
        }
        File base = new File(almacenamiento, "osmdroid");
        osm.setOsmdroidBasePath(base);
        osm.setOsmdroidTileCache(new File(base, "tiles"));
    }

    private void configurarMapa() {
        MapView mapa = binding.mapa;
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.setTilesScaledToDpi(true);
        mapa.getController().setZoom(13.0);
        mapa.getController().setCenter(new GeoPoint(LATITUD_CENTRO, LONGITUD_CENTRO));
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

    private void dibujarMarcadores() {
        MapView mapa = binding.mapa;
        mapa.getOverlays().clear();

        for (Empleado empleado : empleados) {
            GeoPoint posicion = new GeoPoint(empleado.getLatitud(), empleado.getLongitud());
            Marker marcador = new Marker(mapa);
            marcador.setPosition(posicion);
            marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marcador.setTitle(empleado.getNombre());
            marcador.setSnippet(String.format(Locale.getDefault(), "%s\nLat %.5f · Lng %.5f",
                    empleado.getCargo(), empleado.getLatitud(), empleado.getLongitud()));
            mapa.getOverlays().add(marcador);
        }
        mapa.invalidate();

        if (!centrado && !empleados.isEmpty()) {
            centrarEnEmpleados();
            centrado = true;
        }
    }

    private void centrarEnEmpleados() {
        MapView mapa = binding.mapa;
        if (empleados.isEmpty()) {
            return;
        }
        if (empleados.size() == 1) {
            Empleado empleado = empleados.get(0);
            mapa.getController().setCenter(new GeoPoint(empleado.getLatitud(), empleado.getLongitud()));
            mapa.getController().setZoom(15.0);
            return;
        }

        List<IGeoPoint> puntos = new ArrayList<>();
        for (Empleado empleado : empleados) {
            puntos.add(new GeoPoint(empleado.getLatitud(), empleado.getLongitud()));
        }
        BoundingBox caja = BoundingBox.fromGeoPoints(puntos);
        mapa.zoomToBoundingBox(caja, true, 120);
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
    protected void onResume() {
        super.onResume();
        if (binding != null) {
            binding.mapa.onResume();
        }
    }

    @Override
    protected void onPause() {
        if (binding != null) {
            binding.mapa.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (repositorio != null && listener != null) {
            repositorio.dejarDeEscuchar(listener);
        }
        if (binding != null) {
            binding.mapa.onDetach();
        }
        super.onDestroy();
    }
}
