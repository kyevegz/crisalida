package com.example.crisalida.ui.theme.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.data.BorradorReto
import com.example.crisalida.data.DatosReto
import com.example.crisalida.data.FormulariosAbiertos
import com.example.crisalida.data.Haptica
import com.example.crisalida.data.TOTAL_PASOS_RETO
import com.example.crisalida.data.erroresDelPasoReto
import com.example.crisalida.data.hayContenidoParaBorradorReto
import com.example.crisalida.data.limiteDelRetoMillis
import com.example.crisalida.data.nombreDelPasoReto
import com.example.crisalida.data.pasoAnteriorReto
import com.example.crisalida.data.pasoSiguienteReto
import com.example.crisalida.data.primerPasoConErroresReto
import com.example.crisalida.data.textoIndicadorPasoReto
import com.example.crisalida.data.MarketplaceRepositorio
import com.example.crisalida.data.MiniaturaLocal
import com.example.crisalida.data.prepararFoto
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.RetoPublicadoResponse
import com.example.crisalida.data.RetoPublicarRequest
import com.example.crisalida.data.RetosPublicadosRepositorio
import com.example.crisalida.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import com.example.crisalida.ui.theme.Paleta

private val PrVino: Color get() = Paleta.titulo
private val PrGris: Color get() = Paleta.textoGris
private val PrTexto: Color get() = Paleta.textoCampo
private val PrFondoVolver: Color get() = Paleta.fondoBotonVolver
private val PrFondoIntro: Color get() = Paleta.fondoIntro
private val PrCampo: Color get() = Paleta.tarjeta
private val PrError: Color get() = Paleta.error
private val PrFondoError: Color get() = Paleta.fondoError
private val PrFondoExito: Color get() = Paleta.fondoExito
private val PrVerde: Color get() = Paleta.exito

private const val MAX_TITULO = 120
private const val MAX_DESCRIPCION = 1500

/**
 * Publicar un microrreto (issue 7.5), por pasos (issue 12.3): 1) qué necesitas, 2) recompensa y plazo, 3) revisar y publicar.
 * Las reglas de «paso completo» están en data/PasosReto.kt (sin Android, con pruebas unitarias).
 * Antes de llegar aquí se pasa por la puerta del correo (PuertaCorreo): el servidor exige correo verificado.
 * Tras enviarlo, el reto queda "en revisión" y se explica claramente.
 * Foto de referencia: opcional y UNA sola (el servidor guarda una por reto). Se sube después de crear el reto; si falla,
 * el reto ya quedó enviado y se ofrece reintentar solo la foto.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PublicarRetoScreen(
    onNavigate: (String) -> Unit,
    onVerificarCorreo: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val contexto = LocalContext.current
    val categoriasCarga = rememberCarga { MarketplaceRepositorio.categorias("reto") }

    var paso by rememberSaveable { mutableIntStateOf(1) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var categoriaId by rememberSaveable { mutableStateOf<Int?>(null) }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var recompensa by rememberSaveable { mutableStateOf("") }
    var fechaMillis by rememberSaveable { mutableStateOf<Long?>(null) }   // día elegido (medianoche UTC, como lo da el selector)
    var hora by rememberSaveable { mutableStateOf<Int?>(null) }
    var minuto by rememberSaveable { mutableStateOf<Int?>(null) }

    var errorEnvio by remember { mutableStateOf<String?>(null) }
    var fotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var fotoBytes by remember { mutableStateOf<ByteArray?>(null) }      // la foto ya comprimida, lista para subir
    var avisoFoto by remember { mutableStateOf<String?>(null) }         // la foto no se pudo subir (el reto sí se envió)
    var subiendoFoto by remember { mutableStateOf(false) }
    var retoIdEnviado by remember { mutableStateOf<String?>(null) }
    val launcherGaleria = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) { fotoUri = uri; fotoBytes = null; errorEnvio = null }
    }

    // campos que la usuaria ya tocó: solo a esos se les muestra el mensaje de error (no se regaña antes de tiempo)
    var tocados by remember { mutableStateOf(setOf<String>()) }
    var enviando by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<RetoPublicadoResponse?>(null) }
    var pideCorreo by remember { mutableStateOf<String?>(null) }
    // una clave por reto: si se toca dos veces o se corta la conexión, el servidor no crea el reto repetido
    var claveEnvio by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var verFecha by remember { mutableStateOf(false) }
    var verHora by remember { mutableStateOf(false) }
    var avisoBorrador by remember { mutableStateOf<String?>(null) }
    var borradorGuardado by remember { mutableStateOf(BorradorReto.leer(contexto)) }
    val enfoqueEncabezado = remember { FocusRequester() }

    val campoDescripcion = rememberCampoConDictado(
        texto = descripcion,
        alCambiar = { descripcion = it.take(MAX_DESCRIPCION) },
        maximo = MAX_DESCRIPCION
    )

    val datos = DatosReto(titulo, categoriaId, descripcion, recompensa, fechaMillis, hora, minuto)
    val pendientes = erroresDelPasoReto(paso, datos, System.currentTimeMillis())
    fun errorDe(campo: String): String? = if (campo in tocados) pendientes[campo] else null
    fun marcar(campo: String) { tocados = tocados + campo }

    // ---- borrador (un solo reto a la vez, cifrado; no incluye la foto)
    fun guardarBorrador(): Boolean = BorradorReto.guardar(contexto, datos, paso)
    val guardarAlCerrar: () -> Unit = { if (resultado == null && hayContenidoParaBorradorReto(datos)) guardarBorrador() }
    val guardarAlCerrarActual by rememberUpdatedState(guardarAlCerrar)
    DisposableEffect(Unit) {
        val g: () -> Unit = { guardarAlCerrarActual() }
        FormulariosAbiertos.registrar(g)
        onDispose { FormulariosAbiertos.quitar(g) }
    }

    // al cambiar de paso: arriba, el foco en el título del paso (TalkBack lo lee) y se limpia el aviso del borrador
    var primeraVez by remember { mutableStateOf(true) }
    LaunchedEffect(paso) {
        avisoBorrador = null
        if (primeraVez) { primeraVez = false; return@LaunchedEffect }
        scrollState.scrollTo(0)
        try { enfoqueEncabezado.requestFocus() } catch (e: Exception) { /* el título aún no se dibuja: no pasa nada */ }
    }

    BackHandler(enabled = paso > 1 && resultado == null && !enviando) { paso = pasoAnteriorReto(paso) }

    suspend fun subirFoto(retoId: String, bytes: ByteArray) {
        subiendoFoto = true
        avisoFoto = null
        when (val f = RetosPublicadosRepositorio.subirFoto(retoId, bytes)) {
            is ResultadoApi.Exito -> Unit
            is ResultadoApi.Error -> avisoFoto = f.mensaje
        }
        subiendoFoto = false
    }

    fun publicar() {
        if (enviando) return
        errorEnvio = null
        // se revisa TODO otra vez (el plazo pudo vencerse mientras escribía) y se vuelve al primer paso con problemas
        val pasoConProblemas = primerPasoConErroresReto(datos, System.currentTimeMillis())
        if (pasoConProblemas != null) {
            tocados = setOf("titulo", "categoria", "descripcion", "recompensa", "fecha", "hora")
            paso = pasoConProblemas
            Haptica.error()
            return
        }
        val limite = limiteDelRetoMillis(fechaMillis!!, hora!!, minuto!!)
        val peticion = RetoPublicarRequest(
            titulo = titulo.trim().replace(Regex("\\s+"), " "),
            categoriaId = categoriaId!!,
            descripcion = descripcion.trim(),
            compensacion = recompensa.toDouble(),
            fechaLimite = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(Date(limite))
        )
        scope.launch {
            enviando = true
            // la foto se prepara ANTES de publicar: si no se puede leer, no se crea nada y se avisa
            val uri = fotoUri
            if (uri != null && fotoBytes == null) {
                fotoBytes = withContext(Dispatchers.IO) { prepararFoto(contexto, uri) }
                if (fotoBytes == null) {
                    errorEnvio = "No pudimos leer esa foto. Elige otra o quítala para publicar sin foto."
                    Haptica.error()
                    enviando = false
                    return@launch
                }
            }
            when (val r = RetosPublicadosRepositorio.publicar(peticion, claveEnvio)) {
                is ResultadoApi.Exito -> {
                    resultado = r.datos
                    retoIdEnviado = r.datos.retoId
                    BorradorReto.borrar(contexto)
                    borradorGuardado = null
                    Haptica.exito()
                    val bytes = fotoBytes
                    if (bytes != null) subirFoto(r.datos.retoId, bytes)
                }
                is ResultadoApi.Error -> {
                    Haptica.error()
                    if (r.codigoHttp == 403 && r.mensaje.contains("correo", ignoreCase = true)) {
                        guardarBorrador()   // se guarda antes de ir a verificar el correo: no se pierde lo escrito
                        pideCorreo = r.mensaje
                    } else errorEnvio = r.mensaje   // filtros de seguridad (422), límites, sin conexión...
                }
            }
            enviando = false
        }
    }

    fun empezarOtro() {
        titulo = ""; categoriaId = null; descripcion = ""; recompensa = ""
        fechaMillis = null; hora = null; minuto = null
        fotoUri = null; fotoBytes = null; avisoFoto = null; retoIdEnviado = null
        tocados = emptySet(); errorEnvio = null; resultado = null; paso = 1
        claveEnvio = UUID.randomUUID().toString()
    }

    fun continuarBorrador(b: BorradorReto.Guardado) {
        titulo = b.datos.titulo; categoriaId = b.datos.categoriaId; descripcion = b.datos.descripcion
        recompensa = b.datos.recompensa; fechaMillis = b.datos.fechaMillis; hora = b.datos.hora; minuto = b.datos.minuto
        tocados = emptySet(); errorEnvio = null
        paso = b.paso
        borradorGuardado = null
    }

    // «Continuar» desde el Perfil: se retoma el borrador sin volver a preguntar
    LaunchedEffect(Unit) {
        if (BorradorReto.continuarAlAbrir) {
            BorradorReto.continuarAlAbrir = false
            val guardado = borradorGuardado
            if (guardado != null && resultado == null && !hayContenidoParaBorradorReto(datos)) continuarBorrador(guardado)
        }
    }

    CrisalidaScaffold(currentTitle = "Publicar reto", selectedTab = 5, onNavigate = onNavigate) { innerPadding ->
        ContenidoCentrado(innerPadding) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    onClick = { onNavigate("perfil") },
                    shape = RoundedCornerShape(18.dp),
                    color = PrFondoVolver,
                    shadowElevation = 1.dp
                ) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = PrVino, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mi perfil", fontFamily = OutfitFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrVino)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ConEscalaLimitada(tope = 1.3f) {
                    Text("Microrretos", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = PrVino,
                        modifier = Modifier.semantics { heading() })
                }
                Text("Publicar un reto", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PrVino)

                val enviado = resultado
                // la explicación grande solo en el primer paso (en los demás estorba); después de enviar, sí
                if (enviado != null || paso == 1) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = PrFondoIntro),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(Paleta.tituloFijo.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Outlined.VolunteerActivism, contentDescription = null, tint = Paleta.blanco, modifier = Modifier.size(22.dp)) }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Recibe ayuda mientras ayudas", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = PrVino)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Al publicar una tarea o «reto» en el que necesites ayuda, también estás ayudando a otra mujer que quizás necesita un ingreso extra. " +
                                            "Gracias por colaborar con la comunidad. Ten presentes las normas para hacer de Crisálida un espacio seguro para todas.",
                                    fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = PrGris
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (enviado != null) {
                    RetoEnRevision(
                        mensaje = enviado.mensaje,
                        avisoFoto = avisoFoto,
                        subiendoFoto = subiendoFoto,
                        onReintentarFoto = {
                            val id = retoIdEnviado
                            val bytes = fotoBytes
                            if (id != null && bytes != null) scope.launch { subirFoto(id, bytes) }
                        },
                        onPerfil = { onNavigate("perfil") },
                        onOtro = { empezarOtro() }
                    )
                } else {
                    // ---- borrador guardado antes: solo se ofrece si el formulario está vacío
                    val guardado = borradorGuardado
                    if (guardado != null && !hayContenidoParaBorradorReto(datos)) {
                        TarjetaBorradorReto(
                            paso = guardado.paso,
                            onContinuar = { continuarBorrador(guardado) },
                            onDescartar = { BorradorReto.borrar(contexto); borradorGuardado = null }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    EncabezadoPaso(paso = paso, enfoque = enfoqueEncabezado)
                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Paleta.superficie),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            when (paso) {
                                1 -> {
                                    // ---- título
                                    Etiqueta("Título descriptivo", arriba = 0.dp)
                                    CampoTexto(
                                        valor = titulo,
                                        onCambio = { titulo = it.take(MAX_TITULO) },
                                        placeholder = "Ej. Pasar a Excel unas cuentas",
                                        error = errorDe("titulo"),
                                        contador = "${titulo.length}/$MAX_TITULO",
                                        capitalizacion = KeyboardCapitalization.Sentences,
                                        alPerderFoco = { marcar("titulo") }
                                    )

                                    // ---- categoría (las da el servidor)
                                    Etiqueta("Selecciona una categoría")
                                    when (val e = categoriasCarga.estado) {
                                        is Carga.Cargando -> IndicadorCargando()
                                        is Carga.Falla -> ErrorDeCarga(e, categoriasCarga.recargar, "Necesitas internet para elegir la categoría.")
                                        is Carga.Lista -> FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            e.datos.categorias.forEach { c ->
                                                ChipCategoria(c.nombre, categoriaId == c.id) { categoriaId = c.id; marcar("categoria") }
                                            }
                                        }
                                    }
                                    errorDe("categoria")?.let { TextoError(it) }

                                    // ---- foto de referencia (opcional, una sola)
                                    Etiqueta("Imagen de referencia (opcional)")
                                    Text("Puedes agregar una foto que ayude a entender lo que necesitas.", fontFamily = JakartaSansFont, fontSize = 13.sp, color = PrGris)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val foto = fotoUri
                                    if (foto != null) {
                                        Box(modifier = Modifier.size(120.dp).clip(RoundedCornerShape(8.dp)).background(Paleta.fondoNeutro)) {
                                            MiniaturaLocal(uri = foto, modifier = Modifier.fillMaxSize())
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(Paleta.velo)
                                                    .clickable(onClickLabel = "Quitar la foto") { fotoUri = null; fotoBytes = null },
                                                contentAlignment = Alignment.Center
                                            ) { Text("✕", fontSize = 14.sp, color = Paleta.blanco) }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .size(120.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, PrVino.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                .background(PrCampo)
                                                .clickable(onClickLabel = "Agregar una foto", role = Role.Button) { launcherGaleria.launch("image/*") },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = PrVino, modifier = Modifier.size(36.dp))
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("+ Agregar foto", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrVino)
                                        }
                                    }

                                    // ---- descripción
                                    Etiqueta("Descripción")
                                    CampoTexto(
                                        campo = campoDescripcion,
                                        valor = descripcion,
                                        onCambio = { descripcion = it.take(MAX_DESCRIPCION) },
                                        placeholder = "Cuenta qué necesitas, para cuándo y cómo quieres recibirlo.",
                                        error = errorDe("descripcion"),
                                        contador = "${descripcion.length}/$MAX_DESCRIPCION",
                                        capitalizacion = KeyboardCapitalization.Sentences,
                                        lineasMin = 4,
                                        alPerderFoco = { marcar("descripcion") }
                                    )
                                    BotonDictado(alDictar = { campoDescripcion.dictar(it) })
                                }

                                2 -> {
                                    // ---- recompensa
                                    var tuvoFocoRecompensa by remember { mutableStateOf(false) }
                                    Etiqueta("Recompensa", arriba = 0.dp)
                                    OutlinedTextField(
                                        value = recompensa,
                                        onValueChange = { recompensa = soloMonto(it) },
                                        prefix = { Text("\$", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = PrVino) },
                                        suffix = { Text("MXN", fontFamily = JakartaSansFont, color = PrGris) },
                                        placeholder = { Text("150.00", fontFamily = JakartaSansFont, fontSize = 14.sp) },
                                        isError = errorDe("recompensa") != null,
                                        supportingText = {
                                            val e = errorDe("recompensa")
                                            if (e != null) Text(e, color = PrError) else Text("Entre \$10 y \$5,000 MXN.", color = PrGris)
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .widthIn(min = 180.dp, max = 260.dp)
                                            .onFocusChanged {
                                                if (it.hasFocus) tuvoFocoRecompensa = true
                                                else if (tuvoFocoRecompensa) { tuvoFocoRecompensa = false; marcar("recompensa") }
                                            },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = coloresCampo(),
                                        textStyle = TextStyle(fontFamily = JakartaSansFont, fontSize = 15.sp, color = PrTexto)
                                    )

                                    // ---- fecha y hora límite
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Etiqueta("Fecha límite", arriba = 0.dp)
                                            CampoSeleccion(
                                                icono = Icons.Outlined.CalendarMonth,
                                                texto = fechaMillis?.let { formatoFecha(it) } ?: "Seleccionar día",
                                                descripcion = "Elegir el día límite",
                                                error = errorDe("fecha") != null,
                                                modifier = Modifier.fillMaxWidth()
                                            ) { verFecha = true }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Etiqueta("Hora límite", arriba = 0.dp)
                                            CampoSeleccion(
                                                icono = Icons.Outlined.Schedule,
                                                texto = if (hora != null && minuto != null) formatoHora(hora!!, minuto!!) else "Seleccionar hora",
                                                descripcion = "Elegir la hora límite",
                                                error = errorDe("hora") != null,
                                                modifier = Modifier.fillMaxWidth()
                                            ) { verHora = true }
                                        }
                                    }
                                    errorDe("fecha")?.let { TextoError(it) }
                                    errorDe("hora")?.let { TextoError(it) }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "El plazo puede ser desde una hora hasta 60 días a partir de ahora.",
                                        fontFamily = JakartaSansFont, fontSize = 13.sp, color = PrGris
                                    )
                                }

                                else -> {
                                    // ---- resumen para revisar antes de publicar
                                    Text(
                                        "Revisa que todo esté bien. Si algo no te convence, toca «Cambiar».",
                                        fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = PrGris
                                    )
                                    val nombreCategoria = (categoriasCarga.estado as? Carga.Lista)
                                        ?.datos?.categorias?.firstOrNull { it.id == categoriaId }?.nombre ?: "Elegida"
                                    FilaResumen("Título", titulo.trim().replace(Regex("\\s+"), " ")) { paso = 1 }
                                    FilaResumen("Categoría", nombreCategoria) { paso = 1 }
                                    FilaResumen("Descripción", descripcion.trim()) { paso = 1 }
                                    FilaResumen("Imagen de referencia", if (fotoUri != null) "" else "Sin foto", miniatura = fotoUri) { paso = 1 }
                                    FilaResumen(
                                        "Recompensa",
                                        recompensa.toDoubleOrNull()?.let { String.format(Locale.US, "\$%.2f MXN", it) } ?: recompensa
                                    ) { paso = 2 }
                                    FilaResumen(
                                        "Fecha y hora límite",
                                        if (fechaMillis != null && hora != null && minuto != null)
                                            "${formatoFecha(fechaMillis!!)}, ${formatoHora(hora!!, minuto!!)}" else ""
                                    ) { paso = 2 }
                                }
                            }
                        }
                    }

                    if (paso == TOTAL_PASOS_RETO) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            "*Recuerda que todos los retos pasan por una revisión previa para asegurarnos de que no se publique nada inapropiado. " +
                                    "Nuestro equipo se encargará de aprobarlo o rechazarlo a la brevedad.",
                            fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 19.sp, color = PrGris
                        )
                        errorEnvio?.let { mensaje ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = PrFondoError),
                                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Revisa esto antes de publicar", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrError)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(mensaje, fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = PrTexto)
                                }
                            }
                        }
                    }

                    // ---- botones de navegación
                    Spacer(modifier = Modifier.height(16.dp))
                    if (paso < TOTAL_PASOS_RETO) {
                        Button(
                            onClick = { paso = pasoSiguienteReto(paso) },
                            enabled = pendientes.isEmpty(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Paleta.tituloFijo)
                        ) { Text("Siguiente", fontFamily = OutfitFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp) }
                        if (pendientes.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Para continuar:", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PrError)
                            pendientes.values.forEach { mensaje ->
                                Text(
                                    "• $mensaje",
                                    fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = PrTexto,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = { publicar() },
                            enabled = !enviando,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Paleta.tituloFijo)
                        ) {
                            if (enviando) CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Paleta.blanco, strokeWidth = 2.dp)
                            else Text("Publicar microrreto", fontFamily = OutfitFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = Paleta.blanco)
                        }
                    }
                    if (paso > 1) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { paso = pasoAnteriorReto(paso) },
                            enabled = !enviando,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, PrVino)
                        ) { Text("Atrás", fontFamily = OutfitFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = PrVino) }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            avisoBorrador = when {
                                !hayContenidoParaBorradorReto(datos) -> "Escribe algo para poder guardar el borrador."
                                guardarBorrador() -> "Borrador guardado. Podrás continuar desde el paso $paso."
                                else -> "No pudimos guardar el borrador. Inténtalo de nuevo."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Guardar borrador", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = PrVino) }
                    avisoBorrador?.let {
                        Text(
                            it, fontFamily = JakartaSansFont, fontSize = 13.sp, color = PrGris,
                            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    if (verFecha) {
        val estado = rememberDatePickerState(initialSelectedDateMillis = fechaMillis)
        DatePickerDialog(
            onDismissRequest = { verFecha = false; marcar("fecha") },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { fechaMillis = it }
                    marcar("fecha")
                    verFecha = false
                }) { Text("Aceptar", fontWeight = FontWeight.Bold, color = PrVino) }
            },
            dismissButton = { TextButton(onClick = { verFecha = false; marcar("fecha") }) { Text("Cancelar", color = PrVino) } }
        ) { DatePicker(state = estado) }
    }

    if (verHora) {
        val estado = rememberTimePickerState(initialHour = hora ?: 18, initialMinute = minuto ?: 0, is24Hour = false)
        AlertDialog(
            onDismissRequest = { verHora = false; marcar("hora") },
            title = { Text("Hora límite", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = PrVino) },
            text = { Column(modifier = Modifier.verticalScroll(rememberScrollState())) { TimePicker(state = estado) } },
            confirmButton = {
                TextButton(onClick = {
                    hora = estado.hour; minuto = estado.minute; marcar("hora"); marcar("fecha")
                    verHora = false
                }) { Text("Aceptar", fontWeight = FontWeight.Bold, color = PrVino) }
            },
            dismissButton = { TextButton(onClick = { verHora = false; marcar("hora") }) { Text("Cancelar", color = PrVino) } },
            containerColor = Paleta.superficie
        )
    }

    pideCorreo?.let { mensaje ->
        AlertDialog(
            onDismissRequest = { pideCorreo = null },
            title = { Text("Verifica tu correo", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = PrVino) },
            text = {
                Text("$mensaje Guardamos tu reto como borrador: verifica tu correo y vuelve aquí para continuar.", fontFamily = JakartaSansFont, color = PrGris)
            },
            confirmButton = {
                TextButton(onClick = { pideCorreo = null; onVerificarCorreo() }) { Text("Verificar correo", fontWeight = FontWeight.Bold, color = PrVino) }
            },
            dismissButton = { TextButton(onClick = { pideCorreo = null }) { Text("Ahora no", color = PrVino) } },
            containerColor = Paleta.superficie
        )
    }
}

// ---------------------------------------------------------------- Pasos

/** «Paso 2 de 3» + nombre del paso + barra. TalkBack lo lee de una vez y el foco cae aquí al cambiar de paso. */
@Composable
private fun EncabezadoPaso(paso: Int, enfoque: FocusRequester) {
    val indicador = textoIndicadorPasoReto(paso)
    val nombre = nombreDelPasoReto(paso)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(enfoque)
            .focusable()
            .clearAndSetSemantics {
                contentDescription = "$indicador. $nombre"
                heading()
                liveRegion = LiveRegionMode.Polite
            }
    ) {
        Text(indicador, fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PrGris)
        Text(nombre, fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = PrVino)
    }
    Spacer(modifier = Modifier.height(8.dp))
    LinearProgressIndicator(
        progress = { paso / TOTAL_PASOS_RETO.toFloat() },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).clearAndSetSemantics { },
        color = Paleta.tituloFijo,
        trackColor = Paleta.rosaClaro
    )
}

@Composable
private fun TarjetaBorradorReto(paso: Int, onContinuar: () -> Unit, onDescartar: () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PrFondoIntro),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("Tienes un reto a medias", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = PrVino,
                modifier = Modifier.semantics { heading() })
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Lo dejaste en el paso $paso de $TOTAL_PASOS_RETO. ¿Quieres continuar desde ahí?",
                fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = PrGris
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onContinuar,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Paleta.tituloFijo)
                ) { Text("Continuar", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = Paleta.blanco) }
                TextButton(onClick = onDescartar, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Descartar", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = PrVino)
                }
            }
        }
    }
}

/** Una fila del resumen: lo que escribió y un botón «Cambiar» que regresa a ese paso. */
@Composable
private fun FilaResumen(titulo: String, valor: String, miniatura: Uri? = null, onCambiar: () -> Unit) {
    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider(color = PrGris.copy(alpha = 0.25f))
    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrGris)
            if (miniatura != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(Paleta.fondoNeutro)) {
                    MiniaturaLocal(uri = miniatura, modifier = Modifier.fillMaxSize())
                }
            } else {
                Text(valor.ifBlank { "—" }, fontFamily = JakartaSansFont, fontSize = 15.sp, lineHeight = 21.sp, color = PrTexto)
            }
        }
        TextButton(
            onClick = onCambiar,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Cambiar: $titulo" }
        ) { Text("Cambiar", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = PrVino) }
    }
}

// ---------------------------------------------------------------- Después de enviar

@Composable
private fun RetoEnRevision(
    mensaje: String,
    avisoFoto: String?,
    subiendoFoto: Boolean,
    onReintentarFoto: () -> Unit,
    onPerfil: () -> Unit,
    onOtro: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PrFondoExito),
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = PrVerde, modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("¡Tu reto está en revisión!", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = PrVerde,
                    modifier = Modifier.semantics { heading() })
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(mensaje, fontFamily = JakartaSansFont, fontSize = 15.sp, lineHeight = 21.sp, color = PrTexto)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Mientras lo revisamos no aparece en el tablero de retos. Cuando lo aprueben, otras mujeres podrán verlo y aceptarlo.",
                fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = PrGris
            )
        }
    }
    if (subiendoFoto) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PrVino, strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text("Subiendo tu foto…", fontFamily = JakartaSansFont, fontSize = 14.sp, color = PrGris)
        }
    }
    if (avisoFoto != null && !subiendoFoto) {
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = PrFondoError),
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Tu reto se envió, pero la foto no se pudo subir", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrError)
                Spacer(modifier = Modifier.height(4.dp))
                Text(avisoFoto, fontFamily = JakartaSansFont, fontSize = 14.sp, color = PrTexto)
                TextButton(onClick = onReintentarFoto) { Text("Reintentar subir la foto", fontWeight = FontWeight.Bold, color = PrVino) }
            }
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
    Button(
        onClick = onPerfil,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Paleta.tituloFijo)
    ) { Text("Ir a mi perfil", fontFamily = OutfitFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = Paleta.blanco) }
    Spacer(modifier = Modifier.height(8.dp))
    TextButton(onClick = onOtro, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text("Publicar otro reto", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = PrVino)
    }
}

// ---------------------------------------------------------------- Piezas del formulario

@Composable
private fun Etiqueta(texto: String, arriba: androidx.compose.ui.unit.Dp = 16.dp) {
    Spacer(modifier = Modifier.height(arriba))
    Text(texto, fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrTexto)
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun TextoError(texto: String) {
    Text(texto, fontFamily = JakartaSansFont, fontSize = 12.sp, color = PrError, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun coloresCampo() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = PrCampo, unfocusedContainerColor = PrCampo,
    focusedBorderColor = PrVino, unfocusedBorderColor = ColorCamposFondo,
    errorContainerColor = PrCampo, errorBorderColor = PrError
)

@Composable
private fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    placeholder: String,
    error: String?,
    contador: String,
    capitalizacion: KeyboardCapitalization,
    lineasMin: Int = 1,
    campo: CampoConDictado? = null,   // solo para el campo que tiene botón de dictado (issue 11.1)
    alPerderFoco: () -> Unit = {}     // para mostrar el error hasta que la usuaria termina de escribir (issue 12.3)
) {
    var tuvoFoco by remember { mutableStateOf(false) }
    val detectorFoco = Modifier.onFocusChanged {
        if (it.hasFocus) tuvoFoco = true
        else if (tuvoFoco) { tuvoFoco = false; alPerderFoco() }
    }
    val marcador: @Composable () -> Unit = { Text(placeholder, fontFamily = JakartaSansFont, fontSize = 14.sp) }
    val ayuda: @Composable () -> Unit = {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(error.orEmpty(), color = PrError, modifier = Modifier.weight(1f))
            Text(contador, color = PrGris)
        }
    }
    val opciones = KeyboardOptions(capitalization = capitalizacion)
    val colores = coloresCampo()
    val estilo = TextStyle(fontFamily = JakartaSansFont, fontSize = 15.sp, color = PrTexto)

    if (campo != null) {
        // con cursor propio: después de dictar, el cursor queda al final y el campo recibe el foco
        OutlinedTextField(
            value = campo.valor,
            onValueChange = campo::alEscribir,
            placeholder = marcador,
            isError = error != null,
            supportingText = ayuda,
            singleLine = lineasMin == 1,
            minLines = lineasMin,
            keyboardOptions = opciones,
            modifier = Modifier.fillMaxWidth().then(detectorFoco).focusRequester(campo.enfoque),
            shape = RoundedCornerShape(8.dp),
            colors = colores,
            textStyle = estilo
        )
    } else {
        OutlinedTextField(
            value = valor,
            onValueChange = onCambio,
            placeholder = marcador,
            isError = error != null,
            supportingText = ayuda,
            singleLine = lineasMin == 1,
            minLines = lineasMin,
            keyboardOptions = opciones,
            modifier = Modifier.fillMaxWidth().then(detectorFoco),
            shape = RoundedCornerShape(8.dp),
            colors = colores,
            textStyle = estilo
        )
    }
}

@Composable
private fun ChipCategoria(texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (seleccionada) Paleta.tituloFijo else Paleta.rosaClaro,
        modifier = Modifier.heightIn(min = 44.dp).semantics { selected = seleccionada }
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                texto, fontFamily = JakartaSansFont, fontSize = 14.sp,
                fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium,
                color = if (seleccionada) Paleta.blanco else PrVino
            )
        }
    }
}

@Composable
private fun CampoSeleccion(
    icono: ImageVector,
    texto: String,
    descripcion: String,
    error: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, if (error) PrError else ColorCamposFondo, RoundedCornerShape(8.dp))
            .background(PrCampo)
            .clickable(onClickLabel = descripcion, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, contentDescription = null, tint = PrVino, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(texto, fontFamily = JakartaSansFont, fontSize = 14.sp, color = PrTexto)
    }
}

// ---------------------------------------------------------------- Ayudas

/** Deja solo dígitos y un punto decimal, con máximo 2 decimales y 5 enteros (el servidor valida el rango). */
private fun soloMonto(texto: String): String {
    val limpio = texto.filter { it.isDigit() || it == '.' }
    val punto = limpio.indexOf('.')
    if (punto < 0) return limpio.take(5)
    val enteros = limpio.substring(0, punto).take(5)
    val decimales = limpio.substring(punto + 1).replace(".", "").take(2)
    return "$enteros.$decimales"
}

private fun formatoFecha(diaUtcMillis: Long): String =
    SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("es", "MX")).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(diaUtcMillis)

private fun formatoHora(hora: Int, minuto: Int): String {
    val c = Calendar.getInstance().apply { clear(); set(2000, 0, 1, hora, minuto, 0) }
    return SimpleDateFormat("h:mm a", Locale("es", "MX")).format(c.time)
}