package com.example.crisalida.data

import android.app.Activity
import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// Protege lo que se ve en pantalla (las reglas están en ReglaRecientes.kt, sin Android y con pruebas):
//  1) «Apps recientes»: la miniatura muestra el contenido de la app, salvo en las pantallas sensibles
//     (bienestar, bitácora, perfil, configuración y códigos de recuperación), donde sale en blanco.
//     La usuaria puede pedir blanco SIEMPRE con «Ocultar la app en recientes» (Configuración → Seguridad).
//  2) Capturas y grabación de pantalla: se bloquean en las pantallas sensibles. La usuaria puede
//     desactivarlo en Configuración → Seguridad.
// En modo camuflaje no se aplica nada: la galería falsa debe comportarse como una galería normal.
// Android 13 o superior: setRecentsScreenshotEnabled controla la miniatura de recientes.
// Versiones anteriores: se marca la ventana como segura (FLAG_SECURE) al pasar a segundo plano.
object ProteccionPantalla {
    var bloquearCapturas by mutableStateOf(true)
        private set

    // «Ocultar la app en recientes»: apagado por defecto
    var ocultarEnRecientes by mutableStateOf(false)
        private set

    private var enPantallaSensible = false
    private var enPantallaSiempreSegura = false
    private var enSegundoPlano = false

    private const val ARCHIVO = "crisalida_ajustes"
    private const val CLAVE = "bloquear_capturas"
    private const val CLAVE_RECIENTES = "ocultar_en_recientes"
    private var cargado = false

    fun cargar(context: Context) {
        if (cargado) return
        cargado = true
        val prefs = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        bloquearCapturas = prefs.getBoolean(CLAVE, true)
        ocultarEnRecientes = prefs.getBoolean(CLAVE_RECIENTES, false)
    }

    fun cambiar(context: Context, activado: Boolean) {
        bloquearCapturas = activado
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putBoolean(CLAVE, activado).apply()
    }

    fun cambiarOcultarEnRecientes(context: Context, activado: Boolean) {
        ocultarEnRecientes = activado
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putBoolean(CLAVE_RECIENTES, activado).apply()
    }

    fun alCambiarRuta(ruta: String?) {
        enPantallaSensible = esRutaSensible(ruta)
        enPantallaSiempreSegura = esRutaSiempreSegura(ruta)
    }

    fun alPasarASegundoPlano() { enSegundoPlano = true }
    fun alVolverAPrimerPlano() { enSegundoPlano = false }

    // aplica el estado actual a la ventana de la app
    fun aplicar(activity: Activity) {
        val camuflaje = SesionActual.esCamuflaje
        // en Android 13+ existe un ajuste propio para la miniatura de recientes: con contenido salvo que toque ocultarla
        if (Build.VERSION.SDK_INT >= 33) {
            activity.setRecentsScreenshotEnabled(
                !debeOcultarEnRecientes(camuflaje, ocultarEnRecientes, enPantallaSensible, enPantallaSiempreSegura)
            )
        }

        // la ventana segura bloquea capturas y, en versiones anteriores a Android 13, oculta la miniatura de recientes
        // en el momento en que la app pasa a segundo plano
        val proteger = debeMarcarVentanaSegura(
            esCamuflaje = camuflaje,
            bloquearCapturas = bloquearCapturas,
            ocultarSiempre = ocultarEnRecientes,
            enPantallaSensible = enPantallaSensible,
            enPantallaSiempreSegura = enPantallaSiempreSegura,
            enSegundoPlano = enSegundoPlano
        )
        if (proteger) {
            activity.window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
