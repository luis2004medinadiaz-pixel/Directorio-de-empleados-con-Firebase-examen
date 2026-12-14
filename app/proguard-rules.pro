# Reglas ProGuard/R8 para el proyecto.
# No se usa minificación en este proyecto, pero el archivo es requerido por la plantilla.

# Modelo de datos usado por Firebase Realtime Database (reflexión)
-keepclassmembers class com.uth.directorioempleados.data.Empleado {
    <fields>;
    <init>();
    *** get*();
    void set*(***);
}
