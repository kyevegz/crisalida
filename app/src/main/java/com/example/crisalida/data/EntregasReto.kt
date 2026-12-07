package com.example.crisalida.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/* ================================================================
 * Entrega del trabajo en un reto (issue 13.11b). Rutas del servidor (entregas_retos.py, issue 13.11a):
 *   POST /retos/aceptaciones/{id}/entregar             texto y/o archivo (base64, máx. 2 MB)
 *   GET  /retos/aceptaciones/{id}/entrega              la última entrega: solo la vendedora que la hizo y quien publicó el reto
 *   GET  /retos/aceptaciones/{id}/entrega/archivo      el archivo, solo con sesión (no hay URL pública)
 * Las reglas de tipo y tamaño se revisan aquí para avisar enseguida, pero el servidor las vuelve a revisar y manda su propio aviso.
 * ================================================================ */

const val MAX_TEXTO_ENTREGA = 2000
const val MAX_ARCHIVO_ENTREGA_BYTES = 2 * 1024 * 1024

/** Lo que el servidor acepta: PDF, imágenes, Word, Excel, CSV y TXT. */
val EXTENSIONES_ENTREGA = listOf("pdf", "jpg", "jpeg", "png", "webp", "docx", "xlsx", "csv", "txt")
const val TIPOS_ENTREGA_TEXTO = "PDF, imagen (JPG, PNG o WebP), Word, Excel, CSV o TXT"

data class ArchivoEntregaRequest(
    @SerializedName("nombre") val nombre: String,
    @SerializedName("contenido") val contenido: String          // base64
)

data class EntregaRetoRequest(
    @SerializedName("texto") val texto: String? = null,
    @SerializedName("archivo") val archivo: ArchivoEntregaRequest? = null
)

data class ArchivoVistoDto(
    @SerializedName("nombre") val nombre: String,
    @SerializedName("tipo") val tipo: String? = null,
    @SerializedName("bytes") val bytes: Int = 0,
    @SerializedName("ruta") val ruta: String? = null
)

data class EntregaVistaDto(
    @SerializedName("numero") val numero: Int = 1,
    @SerializedName("texto") val texto: String? = null,
    @SerializedName("archivo") val archivo: ArchivoVistoDto? = null,
    @SerializedName("enviada_en") val enviadaEn: String? = null
)

data class VerEntregaResponse(
    @SerializedName("aceptacion_id") val aceptacionId: String = "",
    @SerializedName("reto") val reto: String? = null,
    @SerializedName("estado") val estado: String = "",
    @SerializedName("rechazos") val rechazos: Int = 0,
    @SerializedName("motivo_rechazo") val motivoRechazo: String? = null,
    @SerializedName("es_mi_entrega") val esMiEntrega: Boolean = false,
    @SerializedName("entrega") val entrega: EntregaVistaDto? = null
)

/** Un archivo que la vendedora eligió en su teléfono. */
class ArchivoElegido(val nombre: String, val bytes: ByteArray)

/** Lo que se guarda en la cola de envíos (cifrado) de una entrega sin conexión. El archivo va aparte, también cifrado. */
data class EntregaPendiente(
    val aceptacionId: String = "",
    val texto: String? = null,
    val archivoNombre: String? = null
)

// ---------------------------------------------------------------- reglas puras (se prueban sin celular)

fun extensionDe(nombre: String): String = nombre.substringAfterLast('.', "").lowercase(Locale.ROOT)

/** «850 KB», «1.4 MB». */
fun textoPeso(bytes: Int): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${(bytes + 512) / 1024} KB"
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

/** Por qué NO se puede adjuntar este archivo (null si sí). [bytes] es su peso, o null si el teléfono no lo dijo. */
fun problemaConArchivo(nombre: String, bytes: Int?): String? {
    if (extensionDe(nombre) !in EXTENSIONES_ENTREGA) return "Ese tipo de archivo no se acepta. Usa $TIPOS_ENTREGA_TEXTO."
    if (bytes != null && bytes <= 0) return "Ese archivo está vacío."
    if (bytes != null && bytes > MAX_ARCHIVO_ENTREGA_BYTES) return "El archivo pesa ${textoPeso(bytes)} y el máximo es 2 MB."
    return null
}

/** El mensaje sin espacios de sobra y de a lo más 2,000 letras; null si quedó vacío. */
fun limpiarMensajeEntrega(texto: String?): String? = texto.orEmpty().trim().take(MAX_TEXTO_ENTREGA).ifBlank { null }

/** Para entregar hace falta un mensaje, un archivo o los dos. */
fun puedeEntregar(texto: String?, archivo: ArchivoElegido?): Boolean = limpiarMensajeEntrega(texto) != null || archivo != null

private const val ALFABETO_BASE64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

/** Base64 estándar con relleno, sin saltos de línea. Propio para poder probarlo sin Android (la app admite Android 7). */
fun aBase64(bytes: ByteArray): String {
    val salida = StringBuilder((bytes.size + 2) / 3 * 4)
    var i = 0
    while (i < bytes.size) {
        val b0 = bytes[i].toInt() and 0xff
        val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xff else 0
        val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xff else 0
        salida.append(ALFABETO_BASE64[b0 shr 2])
        salida.append(ALFABETO_BASE64[((b0 and 0x03) shl 4) or (b1 shr 4)])
        salida.append(if (i + 1 < bytes.size) ALFABETO_BASE64[((b1 and 0x0f) shl 2) or (b2 shr 6)] else '=')
        salida.append(if (i + 2 < bytes.size) ALFABETO_BASE64[b2 and 0x3f] else '=')
        i += 3
    }
    return salida.toString()
}

/** El cuerpo de la petición. Es pesado con un archivo grande: llamarlo fuera del hilo principal. */
fun cuerpoDeEntrega(texto: String?, nombreArchivo: String?, bytesArchivo: ByteArray?): EntregaRetoRequest =
    EntregaRetoRequest(
        texto = limpiarMensajeEntrega(texto),
        archivo = if (nombreArchivo != null && bytesArchivo != null) ArchivoEntregaRequest(nombreArchivo, aBase64(bytesArchivo)) else null
    )

private val gsonEntrega = Gson()

fun entregaPendienteAJson(p: EntregaPendiente): String = gsonEntrega.toJson(p)

/** Lee lo guardado en la cola. null si es de una versión anterior (que solo guardaba el id de la aceptación) o está dañado. */
fun leerEntregaPendiente(datos: String): EntregaPendiente? {
    if (!datos.trimStart().startsWith("{")) return null
    val p = runCatching { gsonEntrega.fromJson(datos, EntregaPendiente::class.java) }.getOrNull() ?: return null
    return p.takeIf { it.aceptacionId.isNotBlank() && (!it.texto.isNullOrBlank() || it.archivoNombre != null) }
}

/** ¿Es la misma entrega (de la misma aceptación)? Sirve para no guardar dos veces lo que ya espera en la cola. */
fun mismaEntrega(datosA: String, datosB: String): Boolean {
    val a = leerEntregaPendiente(datosA)?.aceptacionId
    val b = leerEntregaPendiente(datosB)?.aceptacionId
    return if (a != null && b != null) a == b else datosA == datosB
}

const val AVISO_ENTREGA_EN_COLA =
    "Sin conexión: tu entrega quedó guardada en tu teléfono y se enviará sola cuando vuelva el internet. " +
        "Se marcará como entregada cuando el servidor lo confirme."
const val AVISO_ENTREGA_LISTA = "¡Entregado! Cuando quien publicó el reto lo valide, recibirás tus flores."

/** El texto de un error al entregar: el del servidor (que explica el porqué) y uno propio si el archivo pesa demasiado. */
fun mensajeDeErrorEntrega(error: ResultadoApi.Error): String = when {
    error.codigoHttp == 413 -> "La entrega pesa demasiado. El archivo puede ser de hasta 2 MB."
    error.codigoHttp == 404 -> "Este reto ya no está en curso. Puede que ya lo hayas entregado."
    else -> error.mensaje
}

/** Lo que dice la tarjeta de quien publicó el reto sobre lo que le llegó. */
fun resumenDeEntrega(e: EntregaVistaDto?): String = when {
    e == null -> "Todavía no hay nada que ver."
    e.archivo != null && !e.texto.isNullOrBlank() -> "Mensaje y un archivo (${e.archivo.nombre})"
    e.archivo != null -> "Un archivo (${e.archivo.nombre})"
    else -> "Un mensaje"
}

// ---------------------------------------------------------------- abrir el archivo (copia temporal en la caché privada)

object EntregasArchivos {
    private const val CARPETA = "entregas"

    private fun carpeta(contexto: Context) = File(contexto.cacheDir, CARPETA)

    /** Guarda una copia para pasársela a la app que lo abre. La carpeta se vacía antes, así no se acumulan. */
    fun guardarParaAbrir(contexto: Context, nombre: String, bytes: ByteArray): Uri? = try {
        val dir = carpeta(contexto)
        dir.deleteRecursively()
        dir.mkdirs()
        val archivo = File(dir, File(nombre).name.ifBlank { "entrega" })
        archivo.writeBytes(bytes)
        FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo)
    } catch (e: Exception) {
        null
    }

    /** Se llama al cerrar sesión y en la salida de emergencia: no deja copias de lo que entregaron. */
    fun borrar(contexto: Context) {
        try { carpeta(contexto).deleteRecursively() } catch (e: Exception) { }
    }
}

object EntregasRetoRepositorio {
    /**
     * Entrega el reto. Sin conexión queda en la cola de envíos (cifrada, con su archivo) y la respuesta trae
     * estado = ColaEnvios.ESTADO_EN_COLA; si el servidor rechaza algo (tipo, tamaño), llega como error con su motivo.
     */
    suspend fun entregar(aceptacionId: String, texto: String?, archivo: ArchivoElegido?): ResultadoApi<EstadoResponse> {
        val mensaje = limpiarMensajeEntrega(texto)
        val cuerpo = withContext(Dispatchers.Default) { cuerpoDeEntrega(mensaje, archivo?.nombre, archivo?.bytes) }
        val datos = entregaPendienteAJson(EntregaPendiente(aceptacionId, mensaje, archivo?.nombre))
        return ColaEnvios.enviar(
            TipoEnvio.ENTREGA_RETO, datos, fotos = listOfNotNull(archivo?.bytes),
            alEncolar = { EstadoResponse(ColaEnvios.ESTADO_EN_COLA) }
        ) { clave -> RetrofitCliente.api.entregarReto(aceptacionId, cuerpo, clave) }
    }

    suspend fun ver(aceptacionId: String): ResultadoApi<VerEntregaResponse> =
        llamarApi { RetrofitCliente.api.verEntrega(aceptacionId) }

    /** Baja el archivo (máx. 2 MB) con la sesión de la usuaria. */
    suspend fun bajarArchivo(aceptacionId: String): ResultadoApi<ByteArray> =
        when (val r = llamarApi { RetrofitCliente.api.bajarArchivoEntrega(aceptacionId) }) {
            is ResultadoApi.Exito -> try {
                ResultadoApi.Exito(withContext(Dispatchers.IO) { r.datos.bytes() })
            } catch (e: Exception) {
                ResultadoApi.Error("No pudimos descargar el archivo. Inténtalo de nuevo.")
            }
            is ResultadoApi.Error -> r
        }
}
