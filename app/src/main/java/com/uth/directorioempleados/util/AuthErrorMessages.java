package com.uth.directorioempleados.util;

import android.content.Context;

import com.google.firebase.auth.FirebaseAuthException;
import com.uth.directorioempleados.R;

/** Traduce los errores de Firebase Authentication a mensajes claros en español. */
public final class AuthErrorMessages {

    private AuthErrorMessages() {
    }

    public static String mensaje(Exception excepcion, Context contexto) {
        if (excepcion == null) {
            return contexto.getString(R.string.error_desconocido);
        }

        String codigo = "";
        if (excepcion instanceof FirebaseAuthException) {
            codigo = ((FirebaseAuthException) excepcion).getErrorCode();
        }

        switch (codigo) {
            case "ERROR_INVALID_EMAIL":
                return contexto.getString(R.string.error_correo_invalido);
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_INVALID_CREDENTIAL":
                return contexto.getString(R.string.error_credenciales);
            case "ERROR_USER_NOT_FOUND":
                return contexto.getString(R.string.error_usuario_no_existe);
            case "ERROR_USER_DISABLED":
                return contexto.getString(R.string.error_usuario_deshabilitado);
            case "ERROR_TOO_MANY_REQUESTS":
                return contexto.getString(R.string.error_demasiados_intentos);
            case "ERROR_NETWORK_REQUEST_FAILED":
                return contexto.getString(R.string.error_sin_red);
            case "ERROR_OPERATION_NOT_ALLOWED":
                return contexto.getString(R.string.error_proveedor_deshabilitado);
            case "ERROR_API_KEY_INVALID":
            case "ERROR_INVALID_API_KEY":
                return contexto.getString(R.string.error_configuracion_firebase);
            default:
                break;
        }

        String detalle = excepcion.getMessage();
        if (detalle != null && detalle.toLowerCase().contains("api key")) {
            return contexto.getString(R.string.error_configuracion_firebase);
        }
        return detalle != null && !detalle.isEmpty()
                ? detalle
                : contexto.getString(R.string.error_desconocido);
    }
}
