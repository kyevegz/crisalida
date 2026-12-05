package com.example.crisalida.data

import android.content.Context
import org.json.JSONObject

/**
 * Borrador del reto que se está escribiendo (issue 12.3). Es UNO solo por usuaria (un reto a la vez), cifrado con
 * AlmacenamientoCifrado como los demás borradores, así que se borra al cerrar sesión o al salir de emergencia.
 * Guarda los textos, la recompensa, el día y la hora, y el paso en el que se quedó. Nunca guarda la foto.
 */
object BorradorReto {
    private const val CLAVE = "borrador_reto"

    /** Lo pone el Perfil al tocar «Continuar»: el formulario lo lee una vez y abre directo en el paso guardado (solo en memoria). */
    @Volatile var continuarAlAbrir: Boolean = false

    data class Guardado(val datos: DatosReto, val paso: Int, val actualizadoEn: Long)

    fun guardar(contexto: Context, datos: DatosReto, paso: Int): Boolean {
        val j = JSONObject()
            .put("titulo", datos.titulo)
            .put("descripcion", datos.descripcion)
            .put("recompensa", datos.recompensa)
            .put("paso", pasoValidoReto(paso))
            .put("actualizadoEn", System.currentTimeMillis())
        datos.categoriaId?.let { j.put("categoriaId", it) }
        datos.fechaMillis?.let { j.put("fechaMillis", it) }
        datos.hora?.let { j.put("hora", it) }
        datos.minuto?.let { j.put("minuto", it) }
        return AlmacenamientoCifrado.guardar(contexto, CLAVE, j.toString())
    }

    /** El borrador guardado, o null si no hay o no se puede leer. */
    fun leer(contexto: Context): Guardado? {
        val texto = AlmacenamientoCifrado.leer(contexto, CLAVE) ?: return null
        return try {
            val j = JSONObject(texto)
            val datos = DatosReto(
                titulo = j.optString("titulo"),
                categoriaId = if (j.has("categoriaId")) j.getInt("categoriaId") else null,
                descripcion = j.optString("descripcion"),
                recompensa = j.optString("recompensa"),
                fechaMillis = if (j.has("fechaMillis")) j.getLong("fechaMillis") else null,
                hora = if (j.has("hora")) j.getInt("hora") else null,
                minuto = if (j.has("minuto")) j.getInt("minuto") else null
            )
            if (!hayContenidoParaBorradorReto(datos)) null
            else Guardado(datos, pasoValidoReto(j.optInt("paso", 1)), j.optLong("actualizadoEn"))
        } catch (e: Exception) { null }
    }

    fun borrar(contexto: Context) {
        AlmacenamientoCifrado.borrar(contexto, CLAVE)
    }
}
