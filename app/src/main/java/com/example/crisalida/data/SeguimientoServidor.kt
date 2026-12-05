package com.example.crisalida.data

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Lleva la cuenta de las peticiones que están esperando respuesta del servidor y desde cuándo (issue 12.7).
 * [llamarApi] avisa aquí al empezar y al terminar; el aviso «Estamos despertando el servidor» lee [inicioMasAntiguo]
 * y aplica [debeAvisarServidorLento]. No hace ninguna petición ni guarda nada.
 */
object SeguimientoServidor {
    private var siguiente = 0L
    private val inicios = HashMap<Long, Long>()

    /** Reloj (ms) en que empezó la petición más antigua que sigue esperando; null si no hay ninguna. */
    var inicioMasAntiguo by mutableStateOf<Long?>(null)
        private set

    fun ahora(): Long = SystemClock.elapsedRealtime()

    fun empezar(): Long = synchronized(this) {
        val id = siguiente++
        inicios[id] = ahora()
        inicioMasAntiguo = inicios.values.minOrNull()
        id
    }

    fun terminar(id: Long) = synchronized(this) {
        inicios.remove(id)
        inicioMasAntiguo = inicios.values.minOrNull()
    }
}