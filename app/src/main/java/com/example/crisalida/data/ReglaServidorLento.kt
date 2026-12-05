package com.example.crisalida.data

// Reglas (sin Android, con pruebas) para cuando el servidor gratuito de Render está "dormido" (issue 12.7).

/** Pasado este tiempo esperando una respuesta se avisa que el servidor se está despertando. */
const val UMBRAL_AVISO_SERVIDOR_MS = 8_000L

const val TEXTO_SERVIDOR_DESPERTANDO = "Estamos despertando el servidor, puede tardar hasta 1 minuto"
const val TEXTO_SERVIDOR_NO_RESPONDIO =
    "El servidor no respondió a tiempo. Lo que escribiste sigue aquí; inténtalo de nuevo."

// esperas (ms) antes de cada reintento automático; son 3 reintentos como máximo
private val PAUSAS_REINTENTO_MS = longArrayOf(3_000L, 5_000L, 8_000L)

/** [transcurridoMs] = cuánto lleva la petición más antigua sin respuesta; null si no hay ninguna esperando. */
fun debeAvisarServidorLento(transcurridoMs: Long?): Boolean =
    transcurridoMs != null && transcurridoMs >= UMBRAL_AVISO_SERVIDOR_MS

/**
 * Códigos con los que Render contesta mientras arranca el servidor. La petición ni siquiera llegó a la app,
 * así que repetirla es seguro. (Un 504 no se repite solo: la app pudo haber recibido ya la petición.)
 */
fun esFallaDeArranque(codigoHttp: Int): Boolean = codigoHttp == 502 || codigoHttp == 503

/** Cuánto esperar antes del reintento número [reintentosHechos] + 1; null si ya no se debe reintentar. */
fun pausaAntesDeReintentar(reintentosHechos: Int): Long? =
    if (reintentosHechos < 0) null else PAUSAS_REINTENTO_MS.getOrNull(reintentosHechos)