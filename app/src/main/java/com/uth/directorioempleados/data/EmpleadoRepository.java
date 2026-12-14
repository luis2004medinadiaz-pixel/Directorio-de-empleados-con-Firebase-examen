package com.uth.directorioempleados.data;

import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Repositorio de empleados sobre Firebase Realtime Database.
 * El nodo "empleados" solo es accesible para usuarios autenticados
 * (ver firebase/database.rules.json).
 */
public class EmpleadoRepository {

    public static final String NODO = "empleados";

    private final DatabaseReference referencia;

    public EmpleadoRepository() {
        referencia = FirebaseDatabase.getInstance().getReference(NODO);
        // Mantiene los datos sincronizados aunque la app pase a segundo plano.
        referencia.keepSynced(true);
    }

    /** Escucha en tiempo real los cambios del directorio. */
    public void escuchar(ValueEventListener listener) {
        referencia.addValueEventListener(listener);
    }

    /** Deja de escuchar cambios (llamar en onDestroy). */
    public void dejarDeEscuchar(ValueEventListener listener) {
        referencia.removeEventListener(listener);
    }

    /**
     * Crea o actualiza un empleado.
     * Si el empleado no tiene id se genera una clave única con push().
     */
    public void guardar(Empleado empleado, DatabaseReference.CompletionListener listener) {
        String id = empleado.getId();
        if (id == null || id.trim().isEmpty()) {
            id = referencia.push().getKey();
        }
        if (id == null) {
            // Sin conexión y sin clave generada: no se puede guardar.
            listener.onComplete(DatabaseError.fromException(
                    new IllegalStateException("No se pudo generar el identificador del empleado")), null);
            return;
        }
        empleado.setId(id);
        referencia.child(id).setValue(empleado.toMap(), listener);
    }

    /** Elimina un empleado por su identificador. */
    public void eliminar(String id, DatabaseReference.CompletionListener listener) {
        referencia.child(id).removeValue(listener);
    }

    /** Inserta tres empleados ficticios para probar el mapa y el CRUD. */
    public void cargarDatosDemo(DatabaseReference.CompletionListener listener) {
        Map<String, Object> demo = new HashMap<>();

        Empleado carlos = new Empleado("Carlos Mejía", "Gerente de Ventas", 14.0716, -87.1923);
        carlos.setId("emp-carlos");
        Empleado ana = new Empleado("Ana Torres", "Contadora", 14.0900, -87.2047);
        ana.setId("emp-ana");
        Empleado luis = new Empleado("Luis Fernández", "Técnico de Soporte", 14.0608, -87.2172);
        luis.setId("emp-luis");

        demo.put(carlos.getId(), carlos.toMap());
        demo.put(ana.getId(), ana.toMap());
        demo.put(luis.getId(), luis.toMap());

        referencia.updateChildren(demo, listener);
    }
}
