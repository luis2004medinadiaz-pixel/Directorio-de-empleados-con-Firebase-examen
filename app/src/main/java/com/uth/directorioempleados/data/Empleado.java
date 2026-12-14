package com.uth.directorioempleados.data;

import com.google.firebase.database.Exclude;
import com.google.firebase.database.IgnoreExtraProperties;

import java.util.HashMap;
import java.util.Map;

/**
 * Empleado del directorio.
 *
 * Estructura en Realtime Database:
 * empleados/{id}/ { id, nombre, cargo, latitud, longitud }
 */
@IgnoreExtraProperties
public class Empleado {

    private String id = "";
    private String nombre = "";
    private String cargo = "";
    private double latitud;
    private double longitud;

    /** Constructor vacío requerido por Firebase. */
    public Empleado() {
    }

    public Empleado(String nombre, String cargo, double latitud, double longitud) {
        this.nombre = nombre;
        this.cargo = cargo;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public double getLatitud() {
        return latitud;
    }

    public void setLatitud(double latitud) {
        this.latitud = latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public void setLongitud(double longitud) {
        this.longitud = longitud;
    }

    /** Mapa que se escribe en Realtime Database. */
    @Exclude
    public Map<String, Object> toMap() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("id", id);
        datos.put("nombre", nombre);
        datos.put("cargo", cargo);
        datos.put("latitud", latitud);
        datos.put("longitud", longitud);
        return datos;
    }
}
