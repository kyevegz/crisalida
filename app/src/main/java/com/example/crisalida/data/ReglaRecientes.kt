package com.example.crisalida.data

/*
 * Reglas de cuándo se protege la pantalla (issue 12.2), sin nada de Android para poder probarlas.
 *
 *  - «Apps recientes»: la miniatura muestra el contenido de la app, salvo en las pantallas sensibles (incluidos el
 *    registro y los formularios de correo y datos personales) y cuando la usuaria activó «Ocultar la app en recientes» (entonces siempre sale en blanco).
 *  - Capturas y grabación de pantalla: se bloquean en las pantallas sensibles si el interruptor de Seguridad está
 *    encendido, y SIEMPRE en las pantallas de códigos de recuperación.
 *  - En modo camuflaje no se protege nada: la galería falsa debe comportarse como una galería normal.
 */

// pantallas sensibles (nombres de ruta de la navegación)
private val RUTAS_SENSIBLES = setOf("bienestar", "bienestar_registros", "perfil", "como_subo_de_nivel", "configuracion", "completar_datos")

// pantallas cuya ruta lleva un parámetro (registro con el rol, puerta del correo y las categorías de Configuración, 15.4b):
// se comparan por el inicio, así sirve tanto con el patrón («register/{rol}») como con la ruta concreta («register/compradora»)
private val PREFIJOS_SENSIBLES = listOf("register/", "requiere_correo/", CategoriaConfiguracion.PREFIJO_RUTA)

// pantallas que SIEMPRE bloquean las capturas, aunque la usuaria apague el interruptor de Configuración
private val RUTAS_SIEMPRE_SEGURAS = setOf("codigo_recuperacion", "recuperar_pin_codigo", "recuperar_pin_correo")

fun esRutaSensible(ruta: String?): Boolean =
    ruta != null && (ruta in RUTAS_SENSIBLES || PREFIJOS_SENSIBLES.any { ruta.startsWith(it) })

fun esRutaSiempreSegura(ruta: String?): Boolean = ruta in RUTAS_SIEMPRE_SEGURAS

/** ¿La miniatura de «apps recientes» debe salir en blanco? */
fun debeOcultarEnRecientes(
    esCamuflaje: Boolean,
    ocultarSiempre: Boolean,
    enPantallaSensible: Boolean,
    enPantallaSiempreSegura: Boolean
): Boolean = !esCamuflaje && (ocultarSiempre || enPantallaSensible || enPantallaSiempreSegura)

/** ¿Se bloquean las capturas y la grabación de pantalla ahora? */
fun debeBloquearCapturas(
    esCamuflaje: Boolean,
    bloquearCapturas: Boolean,
    enPantallaSensible: Boolean,
    enPantallaSiempreSegura: Boolean
): Boolean = !esCamuflaje && (enPantallaSiempreSegura || (bloquearCapturas && enPantallaSensible))

/**
 * ¿La ventana se marca como segura (FLAG_SECURE)? Sirve para bloquear capturas y, en Android 12 o anterior, para que
 * la miniatura de recientes salga en blanco (en esas versiones solo se logra al pasar a segundo plano).
 */
fun debeMarcarVentanaSegura(
    esCamuflaje: Boolean,
    bloquearCapturas: Boolean,
    ocultarSiempre: Boolean,
    enPantallaSensible: Boolean,
    enPantallaSiempreSegura: Boolean,
    enSegundoPlano: Boolean
): Boolean =
    debeBloquearCapturas(esCamuflaje, bloquearCapturas, enPantallaSensible, enPantallaSiempreSegura) ||
            (enSegundoPlano && debeOcultarEnRecientes(esCamuflaje, ocultarSiempre, enPantallaSensible, enPantallaSiempreSegura))