package com.example.crisalida.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Borradores de retos (issue 12.3): puede haber varios a la vez, hasta [MAXIMO].
 * Todo vive en UNA sola entrada de AlmacenamientoCifrado (AES-256-GCM con llave del Keystore), como los borradores de
 * productos, así que se borra al cerrar sesión o al salir de emergencia. Guarda los textos, la recompensa, el día y la
 * hora, y el paso en el que se quedó. Nunca guarda la foto.
 */
object BorradorReto {
    const val MAXIMO = 10
    private const val LISTA = "borradores_reto"
    private const val UNICO_ANTIGUO = "borrador_reto"   // versión de prueba con un solo borrador: se pasa a la lista
    private val candado = Any()

    /** Borrador que el formulario debe abrir al entrar (lo pone «Abrir y editar»; solo en memoria). */
    @Volatile var porAbrir: String? = null

    data class Guardado(val id: String, val datos: DatosReto, val paso: Int, val actualizadoEn: Long)

    private fun aJson(g: Guardado): JSONObject {
        val d = g.datos
        val j = JSONObject()
            .put("id", g.id)
            .put("titulo", d.titulo)
            .put("descripcion", d.descripcion)
            .put("recompensa", d.recompensa)
            .put("paso", pasoValidoReto(g.paso))
            .put("actualizadoEn", g.actualizadoEn)
        d.categoriaId?.let { j.put("categoriaId", it) }
        d.fechaMillis?.let { j.put("fechaMillis", it) }
        d.hora?.let { j.put("hora", it) }
        d.minuto?.let { j.put("minuto", it) }
        return j
    }

    private fun deJson(j: JSONObject): Guardado? {
        val id = j.optString("id")
        if (id.isBlank()) return null
        val datos = DatosReto(
            titulo = j.optString("titulo"),
            categoriaId = if (j.has("categoriaId")) j.getInt("categoriaId") else null,
            descripcion = j.optString("descripcion"),
            recompensa = j.optString("recompensa"),
            fechaMillis = if (j.has("fechaMillis")) j.getLong("fechaMillis") else null,
            hora = if (j.has("hora")) j.getInt("hora") else null,
            minuto = if (j.has("minuto")) j.getInt("minuto") else null
        )
        return Guardado(id, datos, pasoValidoReto(j.optInt("paso", 1)), j.optLong("actualizadoEn"))
    }

    private fun leerLista(contexto: Context): MutableList<Guardado> {
        val lista = mutableListOf<Guardado>()
        val texto = AlmacenamientoCifrado.leer(contexto, LISTA)
        if (texto != null) {
            try {
                val arr = JSONArray(texto)
                for (i in 0 until arr.length()) {
                    try { deJson(arr.getJSONObject(i))?.let { lista.add(it) } } catch (e: Exception) { /* uno dañado no tira los demás */ }
                }
            } catch (e: Exception) { /* lista dañada: se empieza de cero */ }
        }
        return lista
    }

    private fun escribirLista(contexto: Context, lista: List<Guardado>): Boolean {
        val arr = JSONArray()
        lista.forEach { arr.put(aJson(it)) }
        return AlmacenamientoCifrado.guardar(contexto, LISTA, arr.toString())
    }

    /** Los más recientes primero. También pasa a la lista el borrador único de la versión anterior, si lo hay. */
    fun listar(contexto: Context): List<Guardado> = synchronized(candado) {
        migrar(contexto)
        leerLista(contexto).sortedByDescending { it.actualizadoEn }
    }

    fun obtener(contexto: Context, id: String): Guardado? = synchronized(candado) {
        leerLista(contexto).firstOrNull { it.id == id }
    }

    fun lleno(contexto: Context): Boolean = synchronized(candado) { leerLista(contexto).size >= MAXIMO }

    /**
     * Crea (id = null) o actualiza un borrador. Devuelve su id, o null si no se pudo guardar
     * (también si es nuevo y ya hay [MAXIMO]: quien llama avisa con [lleno]).
     */
    fun guardar(contexto: Context, id: String?, datos: DatosReto, paso: Int): String? = synchronized(candado) {
        val lista = leerLista(contexto)
        val existente = id?.let { buscado -> lista.indexOfFirst { it.id == buscado } } ?: -1
        if (existente < 0 && lista.size >= MAXIMO) return null
        val idFinal = if (existente >= 0) id!! else UUID.randomUUID().toString()
        val nuevo = Guardado(idFinal, datos, pasoValidoReto(paso), System.currentTimeMillis())
        if (existente >= 0) lista[existente] = nuevo else lista.add(nuevo)
        if (escribirLista(contexto, lista)) idFinal else null
    }

    fun eliminar(contexto: Context, id: String) {
        synchronized(candado) {
            val lista = leerLista(contexto)
            if (lista.removeAll { it.id == id }) escribirLista(contexto, lista)
        }
    }

    /** Borra todos (lo usa «Borrar mi historial», vía Borradores.borrarTodos). */
    fun borrarTodos(contexto: Context) {
        synchronized(candado) {
            AlmacenamientoCifrado.borrar(contexto, LISTA)
            AlmacenamientoCifrado.borrar(contexto, UNICO_ANTIGUO)
            porAbrir = null
        }
    }

    /** El borrador único de la versión anterior pasa a la lista; solo se borra el viejo si la lista se guardó bien. */
    private fun migrar(contexto: Context) {
        val viejo = AlmacenamientoCifrado.leer(contexto, UNICO_ANTIGUO) ?: return
        try {
            val j = JSONObject(viejo)
            j.put("id", UUID.randomUUID().toString())
            val g = deJson(j)
            if (g != null && hayContenidoParaBorradorReto(g.datos)) {
                val lista = leerLista(contexto)
                if (lista.size < MAXIMO) {
                    lista.add(g)
                    if (!escribirLista(contexto, lista)) return
                }
            }
        } catch (e: Exception) { /* dañado: se descarta */ }
        AlmacenamientoCifrado.borrar(contexto, UNICO_ANTIGUO)
    }
}
