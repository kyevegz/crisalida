package com.example.crisalida.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.google.gson.annotations.SerializedName
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/* ================================================================
 * Datos y repositorios de TODO lo que no es login/radar:
 * progreso, perfil, marketplace, retos, publicaciones y bienestar.
 * (Los endpoints correspondientes están en ApiService, en ApiCrisalida.kt)
 * ================================================================ */

// ======================================================== PROGRESO / PERFIL

data class NivelInfo(
    val nivel: Int,
    val nombre: String,
    val descripcion: String?,
    val actividades: Int,
    @SerializedName("actividades_siguiente") val actividadesSiguiente: Int?,
    @SerializedName("siguiente_nombre") val siguienteNombre: String?,
    val porcentaje: Int
)

data class LiluInfo(
    val nombre: String,
    val flores: Int,
    val reposo: Boolean = false,                      // true: Lilu duerme (sin actividad varios días o cuenta suspendida)
    val etapa: Int,                                   // 1 Huevo · 2 Larva · 3 Mariposa
    @SerializedName("etapa_nombre") val etapaNombre: String,
    @SerializedName("flores_siguiente") val floresSiguiente: Int?,
    @SerializedName("siguiente_nombre") val siguienteNombre: String?,
    val porcentaje: Int
)

data class EstadisticasInfo(
    @SerializedName("retos_completados") val retosCompletados: Int,
    @SerializedName("ventas_completadas") val ventasCompletadas: Int,
    @SerializedName("calificacion_promedio") val calificacionPromedio: Double?
)

data class ProgresoResponse(
    val seudonimo: String,
    val avatar: String,
    val nivel: NivelInfo,
    val lilu: LiluInfo,
    val estadisticas: EstadisticasInfo
)

/** Lo que devuelve GET radar/resultado (las habilidades que se detectaron en el radar). */
data class ResultadoRadarResponse(
    @SerializedName("areas_fuertes") val areasFuertes: List<String>,
    @SerializedName("areas_oportunidad") val areasOportunidad: List<String>,
    val habilidades: List<HabilidadDto>
)

data class NivelMapaDto(
    val nivel: Int,
    val nombre: String,
    val descripcion: String?,
    @SerializedName("actividades_requeridas") val actividadesRequeridas: Int
)
data class EtapaLiluDto(
    val etapa: Int,
    val nombre: String,
    @SerializedName("flores_requeridas") val floresRequeridas: Int
)
data class NivelesResponse(
    val niveles: List<NivelMapaDto>,
    @SerializedName("etapas_lilu") val etapasLilu: List<EtapaLiluDto>
)

/** Flores que da cada acción: venta, reto, publicacion, nivel, bienestar_emocion, bienestar_monitoreo, ... */
data class ReglasResponse(val reglas: Map<String, Int>)

/** Frases de «Respira con Lilu»: el servidor elige unas pocas al azar según el estado de Lilu ("normal" o "reposo"). */
data class FraseApoyoDto(val id: Int = 0, val texto: String = "")
data class FrasesApoyoResponse(val estado: String = "normal", val frases: List<FraseApoyoDto> = emptyList())

data class AvatarRequest(val avatar: String)
data class AvatarResponse(val avatar: String)

// ======================================================== MARKETPLACE / PORTAFOLIO

data class CategoriaDto(val id: Int, val ambito: String, val nombre: String)
data class CategoriasResponse(val categorias: List<CategoriaDto>)

/** Ajustes que el servidor entrega para publicar: la tarifa por hora con la que se calcula la sugerencia de precio. */
data class ConfiguracionMarketplaceResponse(@SerializedName("tarifa_hora_base") val tarifaHoraBase: Double?)

data class PublicacionDto(
    val id: String,
    val tipo: String,                                  // "producto" o "servicio"
    val titulo: String,
    val descripcion: String?,
    val precio: Double,
    @SerializedName("nota_precio") val notaPrecio: String?,
    @SerializedName("opcion_entrega") val opcionEntrega: Int?,            // productos: 1 domicilio · 2 guía ciega · 3 encargo
    @SerializedName("modalidad_servicio") val modalidadServicio: Int?,    // servicios: 1 en mi casa · 2 a domicilio
    @SerializedName("esquema_cobro") val esquemaCobro: Int?,
    @SerializedName("tiempo_elaboracion_horas") val tiempoElaboracionHoras: Int?,
    @SerializedName("zona_publica") val zonaPublica: String?,
    @SerializedName("categoria_id") val categoriaId: Int,
    val categoria: String,
    val vendedora: String?,
    @SerializedName("vendedora_avatar") val vendedoraAvatar: String?,
    @SerializedName("es_mia") val esMia: Boolean,
    val vendidos: Int,
    val calificacion: Double?,
    @SerializedName("por_encargo") val porEncargo: Boolean,
    val imagenes: List<String>,                        // rutas tipo "/imagenes/<id>" (ver FotoRemota)
    // Solo en "mis publicaciones" (portafolio):
    val estado: String?,
    @SerializedName("pedidos_pendientes") val pedidosPendientes: Int?,
    @SerializedName("punto_entrega") val puntoEntrega: String?,
    @SerializedName("costo_insumos") val costoInsumos: Double? = null,
    @SerializedName("horas_dedicacion") val horasDedicacion: Double? = null,
    @SerializedName("creada_en") val creadaEn: String? = null
)

data class CatalogoResponse(val publicaciones: List<PublicacionDto>)

data class PublicacionRequest(
    val tipo: String,
    val categoria: String,
    val titulo: String,
    val descripcion: String,
    val precio: Double,
    @SerializedName("nota_precio") val notaPrecio: String? = null,
    @SerializedName("opcion_entrega") val opcionEntrega: Int? = null,
    @SerializedName("modalidad_servicio") val modalidadServicio: Int? = null,
    @SerializedName("esquema_cobro") val esquemaCobro: Int? = null,
    @SerializedName("costo_insumos") val costoInsumos: Double? = null,
    @SerializedName("horas_dedicacion") val horasDedicacion: Double? = null,
    @SerializedName("tiempo_elaboracion_horas") val tiempoElaboracionHoras: Int? = null,
    @SerializedName("zona_publica") val zonaPublica: String? = null,
    @SerializedName("punto_entrega") val puntoEntrega: String? = null
)

data class PublicacionCreadaResponse(
    val id: String,
    val estado: String,                                // "en_revision" o "activo"
    @SerializedName("flores_ganadas") val floresGanadas: Int
)

data class PublicacionEditadaResponse(
    val id: String,
    val estado: String,
    @SerializedName("reenviada_a_revision") val reenviadaARevision: Boolean
)

data class ImagenSubidaResponse(val id: String, val orden: Int, val url: String)
data class EstadoRequest(val estado: String)          // "activo" o "pausado"
data class EstadoResponse(val estado: String)

// ======================================================== RETOS

data class RetoDto(
    @SerializedName("reto_id") val retoId: String,
    val titulo: String,
    val descripcion: String,
    val compensacion: Double,
    @SerializedName("duracion_min") val duracionMin: Int,
    val dificultad: String,                            // "facil" | "media" | "dificil"
    @SerializedName("habilidad_requerida") val habilidadRequerida: String?,
    val etiqueta: String?,
    @SerializedName("fecha_limite") val fechaLimite: String,
    @SerializedName("categoria_id") val categoriaId: Int,
    val categoria: String,
    val contratista: String,                           // seudónimo de quien publicó el reto (nunca correo ni nombre real)
    @SerializedName("contratista_avatar") val contratistaAvatar: String? = null,   // su avatar (emoji); los retos de demo no lo tienen
    // Solo en "mis retos":
    @SerializedName("aceptacion_id") val aceptacionId: String?,
    val estado: String?,                               // aceptado | entregado | validado | abandonado
    // Foto del reto (ruta tipo "/retos/<id>/imagen", ver FotoRemota) y, en el detalle, mi estado en el reto:
    @SerializedName("imagen_ruta") val imagenRuta: String? = null,
    @SerializedName("mi_estado") val miEstado: String? = null,
    // Solo en el detalle: si el reto lo publicó la propia usuaria, y si hay una cuenta detrás que se pueda bloquear
    // (los retos de demo no la tienen). Si el servidor no los manda, valen false: sin «Bloquear».
    @SerializedName("es_mio") val esMio: Boolean = false,
    val bloqueable: Boolean = false
)

data class RetosResponse(val retos: List<RetoDto>)
data class AceptacionResponse(@SerializedName("aceptacion_id") val aceptacionId: String, val estado: String)

// ======================================================== BIENESTAR

data class EmocionRequest(val emocion: String)
data class MonitoreoRequest(val tension: Int, val claridad: Int, val energia: Int)
data class ReflexionRequest(val respuestas: List<String>)
data class BitacoraRequest(val texto: String)

data class FloresResponse(
    val id: String? = null,
    @SerializedName("flores_ganadas") val floresGanadas: Int,
    @SerializedName("ya_registrado_hoy") val yaRegistradoHoy: Boolean,
    val enCola: Boolean = false   // solo la app lo pone: se guardó sin conexión y AÚN no lo confirma el servidor (cero flores)
)

data class BienestarHoyResponse(
    @SerializedName("flores_cobradas") val floresCobradas: Map<String, Boolean>,   // emocion, monitoreo, reflexion, bitacora
    @SerializedName("registros_hoy") val registrosHoy: Map<String, Int>
)

/** Un registro del historial. Según el bloque vienen unos campos u otros. */
data class EntradaBienestar(
    val id: String,
    val subtipo: String,                               // emocion | monitoreo | reflexion | bitacora
    val dia: String,                                   // "2026-11-02"
    val hora: String,                                  // "18:45" (hora de México)
    val emocion: String?,
    val tension: Int?,
    val claridad: Int?,
    val energia: Int?,
    val texto: String?,                                // bitácora
    val respuestas: List<String>?                      // reflexión (una por pregunta)
)
data class EntradasBienestarResponse(val entradas: List<EntradaBienestar>)
data class BorradoResponse(val borrada: Boolean)

// ----- Datos personales opcionales: correo (se confirma con un código), municipio y localidad
data class DatosPersonalesResponse(
    val correo: String?,
    @SerializedName("correo_verificado") val correoVerificado: Boolean,
    val municipio: String?,
    val localidad: String?
)

// Gson no envía los campos nulos: solo viaja lo que la usuaria escribió
data class UbicacionRequest(val municipio: String?, val localidad: String?)

data class CorreoRequest(val correo: String)

data class CorreoGuardadoResponse(
    @SerializedName("correo_verificado") val correoVerificado: Boolean,
    @SerializedName("expira_en_minutos") val expiraEnMinutos: Int? = null,
    val mensaje: String? = null
)

data class CodigoCorreoRequest(val codigo: String)

data class CorreoVerificadoResponse(@SerializedName("correo_verificado") val correoVerificado: Boolean)

// respuesta de "borrar todo mi historial": cuántos registros se eliminaron
data class HistorialBorradoResponse(val borradas: Int = 0)

// ======================================================== REPOSITORIOS

/** Se sube de número cada vez que la usuaria gana flores o avanza; las pantallas que muestran
 *  progreso lo leen y se refrescan solas. */
object ProgresoRepositorio {
    var version by mutableIntStateOf(0)
        private set

    fun avisarCambio() { version++ }

    suspend fun yo(): ResultadoApi<ProgresoResponse> =
        llamarApi { RetrofitCliente.api.progresoYo() }.also { if (it is ResultadoApi.Exito) detectarLogros(it.datos) }

    // Sonidos (10.5): el de la flor suena EN EL MOMENTO de ganarla (ver BienestarRepositorio y publicar), no al abrir una
    // pantalla. El de subir de nivel suena cuando el progreso se refresca poco después de ganar flores y el nivel sí subió.
    private var ultimoProgreso: Pair<String, Int>? = null   // usuaria, nivel
    private var logroEsperadoHasta = 0L

    /** Se llama justo después de ganar flores: el siguiente refresco del progreso puede traer un nivel nuevo. */
    fun esperarLogro() { logroEsperadoHasta = android.os.SystemClock.elapsedRealtime() + 30_000L }

    private fun detectarLogros(p: ProgresoResponse) {
        val usuaria = SesionActual.usuariaId
        val previo = ultimoProgreso
        ultimoProgreso = usuaria to p.nivel.nivel
        if (previo == null || previo.first != usuaria) return
        val esperado = android.os.SystemClock.elapsedRealtime() < logroEsperadoHasta
        if (esperado && p.nivel.nivel > previo.second) {
            logroEsperadoHasta = 0L
            Sonidos.reproducir(Sonido.NIVEL)
        }
    }

    /** Al cerrar sesión se olvida lo anterior: la siguiente usuaria no «sube de nivel» por comparar con otra cuenta. */
    fun olvidarLogros() { ultimoProgreso = null; logroEsperadoHasta = 0L }

    suspend fun habilidades(): ResultadoApi<ResultadoRadarResponse> = llamarApi { RetrofitCliente.api.radarResultado() }

    suspend fun reglas(): ResultadoApi<ReglasResponse> = llamarApi { RetrofitCliente.api.reglasFlores() }

    suspend fun niveles(): ResultadoApi<NivelesResponse> = llamarApi { RetrofitCliente.api.niveles() }

    suspend fun cambiarAvatar(emoji: String): ResultadoApi<AvatarResponse> =
        llamarApi { RetrofitCliente.api.cambiarAvatar(AvatarRequest(emoji)) }
            .also { if (it is ResultadoApi.Exito) { SesionActual.avatar = it.datos.avatar; avisarCambio() } }
}

object FrasesRepositorio {
    suspend fun apoyo(): ResultadoApi<FrasesApoyoResponse> = llamarApi { RetrofitCliente.api.frasesApoyo() }
}

object MarketplaceRepositorio {
    suspend fun categorias(ambito: String? = null): ResultadoApi<CategoriasResponse> =
        llamarApi { RetrofitCliente.api.categorias(ambito) }

    suspend fun detalle(id: String): ResultadoApi<PublicacionDto> = llamarApi { RetrofitCliente.api.marketplaceDetalle(id) }

    suspend fun configuracion(): ResultadoApi<ConfiguracionMarketplaceResponse> = llamarApi { RetrofitCliente.api.marketplaceConfiguracion() }

    suspend fun catalogo(tipo: String? = null, categoriaId: Int? = null, busqueda: String? = null): ResultadoApi<CatalogoResponse> =
        llamarApi { RetrofitCliente.api.marketplace(tipo, categoriaId, busqueda?.takeIf { it.isNotBlank() }) }
}

object RetosRepositorio {
    suspend fun tablero(categoriaId: Int? = null, dificultad: String? = null, busqueda: String? = null): ResultadoApi<RetosResponse> =
        llamarApi { RetrofitCliente.api.retos(categoriaId, dificultad, busqueda?.takeIf { it.isNotBlank() }) }

    suspend fun mis(): ResultadoApi<RetosResponse> = llamarApi { RetrofitCliente.api.misRetos() }

    suspend fun detalle(retoId: String): ResultadoApi<RetoDto> = llamarApi { RetrofitCliente.api.retoDetalle(retoId) }

    suspend fun aceptar(retoId: String): ResultadoApi<AceptacionResponse> = llamarApi { RetrofitCliente.api.aceptarReto(retoId) }

    /** Sin conexión, la entrega queda en la cola de envíos y devuelve estado = ColaEnvios.ESTADO_EN_COLA. */
    suspend fun entregar(aceptacionId: String): ResultadoApi<EstadoResponse> =
        ColaEnvios.enviar(TipoEnvio.ENTREGA_RETO, aceptacionId, alEncolar = { EstadoResponse(ColaEnvios.ESTADO_EN_COLA) }) { clave ->
            RetrofitCliente.api.entregarReto(aceptacionId, clave)
        }

    suspend fun abandonar(aceptacionId: String): ResultadoApi<EstadoResponse> = llamarApi { RetrofitCliente.api.abandonarReto(aceptacionId) }
}

object PublicacionesRepositorio {
    /**
     * Publica. Si no hay conexión, la publicación (y sus [fotos], ya comprimidas) queda en la cola de envíos y la
     * respuesta trae estado = ColaEnvios.ESTADO_EN_COLA y 0 flores: todavía NO está publicada.
     */
    suspend fun publicar(datos: PublicacionRequest, fotos: List<ByteArray> = emptyList()): ResultadoApi<PublicacionCreadaResponse> =
        ColaEnvios.enviar(
            TipoEnvio.PUBLICACION, ColaEnvios.aJson(datos), fotos,
            alEncolar = { PublicacionCreadaResponse(id = "", estado = ColaEnvios.ESTADO_EN_COLA, floresGanadas = 0) }
        ) { clave -> RetrofitCliente.api.publicar(datos, clave) }
            .also { if (it is ResultadoApi.Exito) ProgresoRepositorio.avisarCambio() }

    suspend fun mias(): ResultadoApi<CatalogoResponse> = llamarApi { RetrofitCliente.api.misPublicaciones() }

    /** Guarda los cambios de una publicación propia (el tipo producto/servicio no cambia). */
    suspend fun editar(id: String, datos: PublicacionRequest): ResultadoApi<PublicacionEditadaResponse> =
        llamarApi { RetrofitCliente.api.editarPublicacion(id, datos) }
            .also { if (it is ResultadoApi.Exito) ProgresoRepositorio.avisarCambio() }

    /** [imagenRuta] es la ruta que manda el servidor, p. ej. "/imagenes/<id>". */
    suspend fun borrarFoto(publicacionId: String, imagenRuta: String): ResultadoApi<BorradoResponse> =
        llamarApi { RetrofitCliente.api.borrarImagen(publicacionId, imagenRuta.substringAfterLast('/')) }
            .also { if (it is ResultadoApi.Exito) ProgresoRepositorio.avisarCambio() }

    suspend fun cambiarEstado(id: String, estado: String): ResultadoApi<EstadoResponse> =
        llamarApi { RetrofitCliente.api.cambiarEstadoPublicacion(id, EstadoRequest(estado)) }

    /** Sube una foto ya comprimida (JPEG, máx. 400 KB). Ver prepararFoto() en Fotos.kt. */
    suspend fun subirFoto(publicacionId: String, jpeg: ByteArray): ResultadoApi<ImagenSubidaResponse> =
        llamarApi { RetrofitCliente.api.subirImagen(publicacionId, jpeg.toRequestBody("image/jpeg".toMediaType())) }
            .also { if (it is ResultadoApi.Exito) ProgresoRepositorio.avisarCambio() }
}

object BienestarRepositorio {
    private fun <T> ResultadoApi<T>.avisandoFlores(): ResultadoApi<T> {
        if (this is ResultadoApi.Exito && ((datos as? FloresResponse)?.floresGanadas ?: 0) > 0) {
            Sonidos.reproducir(Sonido.FLOR)        // suena al registrar algo que da flores (bitácora, reflexión, monitoreo...)
            ProgresoRepositorio.esperarLogro()
            ProgresoRepositorio.avisarCambio()
        }
        return this
    }

    suspend fun hoy(): ResultadoApi<BienestarHoyResponse> = llamarApi { RetrofitCliente.api.bienestarHoy() }

    // Sin conexión, el registro queda en la cola de envíos: 0 flores y enCola = true hasta que el servidor lo confirme
    private fun floresEnCola() = FloresResponse(floresGanadas = 0, yaRegistradoHoy = false, enCola = true)

    suspend fun guardarEmocion(emocion: String): ResultadoApi<FloresResponse> {
        val cuerpo = EmocionRequest(emocion)
        return ColaEnvios.enviar(TipoEnvio.EMOCION, ColaEnvios.aJson(cuerpo), alEncolar = { floresEnCola() }) { clave ->
            RetrofitCliente.api.guardarEmocion(cuerpo, clave)
        }.avisandoFlores()
    }

    suspend fun guardarMonitoreo(tension: Int, claridad: Int, energia: Int): ResultadoApi<FloresResponse> {
        val cuerpo = MonitoreoRequest(tension, claridad, energia)
        return ColaEnvios.enviar(TipoEnvio.MONITOREO, ColaEnvios.aJson(cuerpo), alEncolar = { floresEnCola() }) { clave ->
            RetrofitCliente.api.guardarMonitoreo(cuerpo, clave)
        }.avisandoFlores()
    }

    suspend fun guardarReflexion(respuestas: List<String>): ResultadoApi<FloresResponse> {
        val cuerpo = ReflexionRequest(respuestas)
        return ColaEnvios.enviar(TipoEnvio.REFLEXION, ColaEnvios.aJson(cuerpo), alEncolar = { floresEnCola() }) { clave ->
            RetrofitCliente.api.guardarReflexion(cuerpo, clave)
        }.avisandoFlores()
    }

    suspend fun guardarBitacora(texto: String): ResultadoApi<FloresResponse> {
        val cuerpo = BitacoraRequest(texto)
        return ColaEnvios.enviar(TipoEnvio.BITACORA, ColaEnvios.aJson(cuerpo), alEncolar = { floresEnCola() }) { clave ->
            RetrofitCliente.api.guardarBitacora(cuerpo, clave)
        }.avisandoFlores()
    }

    suspend fun entradas(subtipo: String): ResultadoApi<EntradasBienestarResponse> =
        llamarApi { RetrofitCliente.api.entradasBienestar(subtipo) }

    suspend fun borrarEntrada(id: String): ResultadoApi<BorradoResponse> =
        llamarApi { RetrofitCliente.api.borrarEntradaBienestar(id) }
            .also { if (it is ResultadoApi.Exito) CacheLocal.borrar(Caches.bitacora) }   // la copia local no conserva lo que se borró

    /** Borra TODO el historial de bienestar. No toca flores, nivel ni a Lilu (eso lo garantiza el servidor). */
    suspend fun borrarHistorial(): ResultadoApi<HistorialBorradoResponse> =
        llamarApi { RetrofitCliente.api.borrarHistorialBienestar() }
            .also {
                if (it is ResultadoApi.Exito) {
                    CacheLocal.borrar(Caches.bitacora)   // también se borra la copia guardada en el teléfono
                    ProgresoRepositorio.avisarCambio()   // que las pantallas se recarguen vacías
                }
            }
}

object DatosPersonalesRepositorio {
    suspend fun mios(): ResultadoApi<DatosPersonalesResponse> = llamarApi { RetrofitCliente.api.misDatos() }

    /** Guarda lo que venga escrito; lo que esté vacío no se manda (no borra nada). */
    suspend fun guardarUbicacion(municipio: String, localidad: String): ResultadoApi<DatosPersonalesResponse> =
        llamarApi {
            RetrofitCliente.api.guardarUbicacion(
                UbicacionRequest(municipio.trim().ifBlank { null }, localidad.trim().ifBlank { null })
            )
        }

    /** Cambia solo el municipio. Vacío lo borra (el servidor así lo entiende). */
    suspend fun actualizarMunicipio(valor: String): ResultadoApi<DatosPersonalesResponse> =
        llamarApi { RetrofitCliente.api.guardarUbicacion(UbicacionRequest(municipio = valor.trim(), localidad = null)) }

    /** Cambia solo la localidad. Vacío la borra. */
    suspend fun actualizarLocalidad(valor: String): ResultadoApi<DatosPersonalesResponse> =
        llamarApi { RetrofitCliente.api.guardarUbicacion(UbicacionRequest(municipio = null, localidad = valor.trim())) }

    /** Guarda el correo (queda sin verificar) y el servidor envía el código. También sirve para reenviarlo. */
    suspend fun guardarCorreo(correo: String): ResultadoApi<CorreoGuardadoResponse> =
        llamarApi { RetrofitCliente.api.guardarCorreo(CorreoRequest(correo.trim())) }

    suspend fun verificarCorreo(codigo: String): ResultadoApi<CorreoVerificadoResponse> =
        llamarApi { RetrofitCliente.api.verificarCorreo(CodigoCorreoRequest(codigo.trim())) }

    /** ¿Ya tiene correo guardado? */
    suspend fun tieneCorreo(): Boolean =
        (mios() as? ResultadoApi.Exito)?.datos?.correo != null

    /** ¿Tiene el correo VERIFICADO? Es lo que exige el servidor para publicar retos (si no, se abre CompletarDatosScreen en modo CORREO_PARA_RETOS). */
    suspend fun correoVerificado(): Boolean =
        (mios() as? ResultadoApi.Exito)?.datos?.correoVerificado == true
}