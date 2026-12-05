package com.example.crisalida.ui.theme.screens

import com.example.crisalida.ui.theme.lineasMaximas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.R
import com.example.crisalida.ui.theme.*
import com.example.crisalida.data.FotoRemota
import com.example.crisalida.data.Borradores
import com.example.crisalida.data.EstadoCuenta
import com.example.crisalida.data.ProgresoRepositorio
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.RetosRepositorio
import com.example.crisalida.data.SesionActual
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import com.example.crisalida.data.PublicacionDto
import com.example.crisalida.data.MarketplaceRepositorio
import com.example.crisalida.data.RetoDto
import kotlinx.coroutines.launch
import com.example.crisalida.ui.theme.screens.CrisalidaScaffold
import com.example.crisalida.ui.theme.Paleta


private val MkFondo: Color get() = Paleta.tarjetaGris
private val MkTitulo: Color get() = Paleta.titulo
private val MkSubtitulo: Color get() = Paleta.textoGris
private val MkMorado: Color get() = Paleta.moradoAcento
private val MkVerde: Color get() = Paleta.verdeOscuro
private val MkVerdeChip: Color get() = Paleta.verdeChip
private val MkTextoOscuro: Color get() = Paleta.textoOscuro
private val MkTextoSuave: Color get() = Paleta.textoSuave
private val MkSuperficieSuave: Color get() = Paleta.superficieSuave
private val MkChipFondo: Color get() = Paleta.chipRosa
private val MkChipTexto: Color get() = Paleta.chipRosaTexto
private val MkTrack: Color get() = Paleta.pistaBarra
private val MargenIzqArriba = 19.dp
private val MargenDerArriba = 12.dp
private val MargenTarjetas = 15.dp

private val TamanoMascotaGrande = 410.dp

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    onAbrirReto: (String) -> Unit = {},
    onAbrirProducto: (String) -> Unit = {},   // la compradora abre productos del marketplace desde Inicio
    onPublicarReto: () -> Unit = {}           // la compradora publica retos
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    //datos del servidor: progreso (nivel y flores) y un microrreto abierto
    val progreso = rememberProgreso()
    val datos = (progreso.estado as? Carga.Lista)?.datos
    val retoCarga = rememberCarga(ProgresoRepositorio.version) { RetosRepositorio.tablero() }
    val reglas = (rememberCarga { soloVendedora { ProgresoRepositorio.reglas() } }.estado as? Carga.Lista)?.datos?.reglas
    val floresBitacora = reglas?.get("bienestar_bitacora") ?: 12
    val reto: RetoDto? = (retoCarga.estado as? Carga.Lista)?.datos?.retos?.firstOrNull()
    var aceptando by remember { mutableStateOf(false) }
    var avisoReto by remember { mutableStateOf<String?>(null) }

    // tras una sesión cerrada por inactividad con un formulario abierto: se ofrece seguir con ese borrador
    val contextoBorrador = androidx.compose.ui.platform.LocalContext.current
    var borradorInterrumpido by remember { mutableStateOf<Borradores.Borrador?>(null) }
    LaunchedEffect(SesionActual.usuariaId) { EstadoCuenta.refrescar() }   // ¿la cuenta está en reposo? (aviso con «Reactivar»)
    LaunchedEffect(SesionActual.usuariaId) {
        if (SesionActual.token != null && !SesionActual.esCompradora && !SesionActual.esCamuflaje) {
            borradorInterrumpido = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                Borradores.interrumpido(contextoBorrador)
            }
        }
    }

    CrisalidaScaffold(
        currentTitle = "Inicio",
        selectedTab = 2,
        onNavigate = onNavigate
    ) { innerPadding ->
        ContenidoCentrado(innerPadding) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                AvisoCuentaSuspendida(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
                Spacer(modifier = Modifier.height(24.dp))

                //saludo
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = MargenIzqArriba, end = MargenDerArriba)
                ) {
                    Text(
                        text = "Hola, ${SesionActual.seudonimo}",
                        fontFamily = JakartaSansFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = MkTitulo,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (SesionActual.esCompradora) "¡Bienvenida a Crisálida!\nUn lugar seguro y privado para todas."
                        else "Bienvenida a tu espacio seguro, privado e impenetrable",
                        fontFamily = JakartaSansFont,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        color = MkSubtitulo
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // La compradora ve su propio Inicio (marketplace y publicar retos); lo demás es de la vendedora
                if (SesionActual.esCompradora) {
                    InicioCompradora(onNavigate, onAbrirProducto, onPublicarReto)
                } else {
                    //bitácora, lleva a Bienestar
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MkFondo),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = MargenIzqArriba, end = MargenDerArriba)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { onNavigate("bienestar") }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MkChipFondo),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    tint = MkChipTexto,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tu bitácora de hoy",
                                    fontFamily = JakartaSansFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MkTitulo,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    text = "Escribe lo que traes en la cabeza o en el corazón, sin presiones. " +
                                            "Es privada y te da $floresBitacora flores la primera vez del día.",
                                    fontFamily = JakartaSansFont,
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp,
                                    color = MkTextoSuave
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MkTitulo,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { onNavigate("bienestar") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = MargenIzqArriba, end = MargenDerArriba)
                            .heightIn(min = 41.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MkMorado),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Ir a bienestar emocional",
                            fontFamily = JakartaSansFont,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            color = Paleta.blanco
                        )
                    }

                    // la mascota se ajusta al ancho de la pantalla (máximo 410 dp): antes medía 410 dp fijos y en
                    // pantallas angostas se cortaban las alas
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mascotagrande),
                            contentDescription = "Mascota Lilu",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .widthIn(max = TamanoMascotaGrande)
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )
                    }
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Paleta.superficie),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MargenTarjetas)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 13.dp, top = 8.dp, end = 8.dp)
                            ) {
                                // Mascota pequeña + chip "Sereno" (medidas fijas: su texto crece poco)
                                ConEscalaLimitada(tope = 1.1f) {
                                    Box(modifier = Modifier.width(58.dp).height(81.dp)) {
                                        Image(
                                            painter = painterResource(id = imagenLilu(datos?.lilu?.etapa, datos?.lilu?.reposo == true)),
                                            contentDescription = if (datos?.lilu?.reposo == true) "Lilu durmiendo" else "Lilu sereno",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(width = 58.dp, height = 60.dp)
                                        )
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .wrapContentWidth(unbounded = true)
                                                .clip(CircleShape)
                                                .background(MkVerdeChip)
                                                .padding(horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (datos?.lilu?.reposo == true) Icons.Outlined.Bedtime else Icons.Outlined.WbSunny,
                                                contentDescription = null,
                                                tint = Paleta.blanco,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Spacer(modifier = Modifier.width(1.dp))
                                            Text(
                                                text = if (datos?.lilu?.reposo == true) "Descansa" else "Sereno",
                                                fontFamily = JakartaSansFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                color = Paleta.blanco
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(15.dp))

                                // antes medía 400 dp fijos: en pantallas angostas la frase se salía de la tarjeta
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "REFUGIO AMABLE",
                                        fontFamily = OutfitFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        lineHeight = 18.sp,
                                        color = MkTitulo
                                    )
                                    Text(
                                        text = "«Tu esfuerzo nunca caduca. Hoy tu único trabajo es dar un respiro a tu ritmo».",
                                        fontFamily = JakartaSansFont,
                                        fontSize = 13.sp,
                                        lineHeight = 21.sp,
                                        color = MkTextoOscuro
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(15.dp))
                            //caja de nivel
                            Column(
                                modifier = Modifier
                                    .padding(start = 8.dp, end = 8.dp, bottom = 10.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MkSuperficieSuave)
                                    .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = datos?.let { "Nivel ${it.nivel.nivel}:\n${it.nivel.nombre}" } ?: "Nivel…",
                                        fontFamily = JakartaSansFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp,
                                        color = MkTextoOscuro,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        modifier = Modifier.padding(start = 8.dp, end = 17.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Eco,
                                            contentDescription = null,
                                            tint = MkVerde,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = datos?.lilu?.let { l ->
                                                if (l.floresSiguiente != null) "${l.flores} / ${l.floresSiguiente}\nFlores" else "${l.flores}\nFlores"
                                            } ?: "…\nFlores",
                                            fontFamily = JakartaSansFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            lineHeight = 19.sp,
                                            color = MkVerde
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(MkTrack)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(((datos?.lilu?.porcentaje ?: 0) / 100f).coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .background(MkVerde)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.heightIn(min = 40.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LockClock,
                                        contentDescription = null,
                                        tint = MkVerde,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "Cero pérdida de progreso",
                                        fontFamily = JakartaSansFont,
                                        fontSize = 13.sp,
                                        color = MkTextoSuave
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(9.dp))

                    Button(
                        onClick = { onNavigate("mascota") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MargenTarjetas)
                            .heightIn(min = 41.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MkMorado),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Ir con Lilu",
                            fontFamily = JakartaSansFont,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            color = Paleta.blanco
                        )
                    }


                    Spacer(modifier = Modifier.height(36.dp))

                    // Tarjeta Micro-reto
                    if (reto == null) {
                        when (val e = retoCarga.estado) {
                            is Carga.Cargando -> IndicadorCargando()
                            is Carga.Falla -> ErrorDeCarga(e, retoCarga.recargar, "No podemos mostrar los microrretos sin conexión.")
                            is Carga.Lista -> Text(
                                text = "Por ahora no hay microrretos abiertos. ¡Vuelve pronto!",
                                modifier = Modifier.padding(horizontal = MargenTarjetas),
                                fontFamily = JakartaSansFont, fontSize = 14.sp, color = MkTextoSuave
                            )
                        }
                    } else Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MargenTarjetas)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MkSuperficieSuave)
                            .clickable(role = Role.Button) { onAbrirReto(reto.retoId) }
                            .padding(start = 5.dp, end = 5.dp, top = 5.dp)
                    ) {
                        //etiqueta de complejidad y duración aprox
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MkChipFondo)
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = MkChipTexto,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(1.dp))
                            Text(
                                text = "${when (reto?.dificultad) { "facil" -> "Fácil"; "media" -> "Media"; else -> "Difícil" }} • ${reto?.duracionMin ?: 0} min",
                                fontFamily = JakartaSansFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MkChipTexto
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            //foto del reto, si no tiene, o mientras carga, se ve el marcador
                            FotoRemota(
                                ruta = reto.imagenRuta,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 80.dp, height = 78.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                alternativa = {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 80.dp, height = 78.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ColorCamposFondo),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Image,
                                            contentDescription = null,
                                            tint = MkTextoSuave,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = reto?.titulo ?: "",
                                    fontFamily = OutfitFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MkTextoOscuro,
                                    maxLines = lineasMaximas(2),
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = reto?.descripcion ?: "",
                                    fontFamily = JakartaSansFont,
                                    fontSize = 15.sp,
                                    color = MkTextoSuave,
                                    maxLines = lineasMaximas(2),
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "+" + formatoPrecio(reto?.compensacion ?: 0.0) + " MXN",
                                    fontFamily = JakartaSansFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MkVerde
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                val r = reto ?: return@Button
                                if (!aceptando) {
                                    aceptando = true
                                    scope.launch {
                                        avisoReto = when (val res = RetosRepositorio.aceptar(r.retoId)) {
                                            is ResultadoApi.Exito -> "¡Reto aceptado! Encuéntralo en la pestaña Retos."
                                            is ResultadoApi.Error -> res.mensaje
                                        }
                                        aceptando = false
                                        retoCarga.recargar()
                                    }
                                }
                            },
                            enabled = !aceptando,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MkVerde),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bolt,
                                contentDescription = null,
                                tint = Paleta.blanco,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Aceptar Micro-Reto",
                                fontFamily = OutfitFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = Paleta.blanco,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(38.dp))
                    }

                    // líneas de ayuda, al final del Inicio de la vendedora (issue 12.1)
                    TarjetaLineasAyuda(modifier = Modifier.padding(horizontal = MargenTarjetas))
                }   // fin de lo que ve la vendedora

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    borradorInterrumpido?.let { b ->
        AlertDialog(
            onDismissRequest = { Borradores.olvidarInterrumpido(contextoBorrador); borradorInterrumpido = null },
            title = { Text("Tenías un borrador sin terminar", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = MkTextoOscuro) },
            text = {
                Text(
                    "Tu sesión se cerró por inactividad y guardamos «${b.titulo}» en este teléfono, cifrado. ¿Quieres continuarlo?",
                    fontFamily = JakartaSansFont, color = MkTextoOscuro, modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Borradores.olvidarInterrumpido(contextoBorrador)
                    Borradores.porAbrir = b.id
                    borradorInterrumpido = null
                    onNavigate("publicar_producto")
                }) { Text("Continuar", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = MkMorado) }
            },
            dismissButton = {
                TextButton(onClick = { Borradores.olvidarInterrumpido(contextoBorrador); borradorInterrumpido = null }) {
                    Text("Ahora no", fontFamily = JakartaSansFont, color = MkMorado)
                }
            },
            containerColor = Paleta.superficie
        )
    }

    avisoReto?.let { texto ->
        AlertDialog(
            onDismissRequest = { avisoReto = null },
            text = { Text(text = texto, fontFamily = JakartaSansFont, color = MkTextoOscuro, modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton(onClick = { avisoReto = null }) {
                    Text(text = "Entendido", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = MkMorado)
                }
            },
            containerColor = Paleta.superficie
        )
    }
}
// Inicio de la compradora: mascota decorativa, dos productos del marketplace y la invitación a publicar un reto
@Composable
private fun InicioCompradora(
    onNavigate: (String) -> Unit,
    onAbrirProducto: (String) -> Unit,
    onPublicarReto: () -> Unit
) {
    val catalogo = rememberCarga { MarketplaceRepositorio.catalogo() }
    val destacados = (catalogo.estado as? Carga.Lista)?.datos?.publicaciones?.take(2).orEmpty()

    Spacer(modifier = Modifier.height(8.dp))
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.mascotagrande),
            contentDescription = null,   // es decorativa
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .widthIn(max = TamanoMascotaGrande)
                .fillMaxWidth()
                .aspectRatio(1f)
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
    TituloInicio("Explora nuestro marketplace")
    Text(
        text = "Lleno de talento y habilidad de mujeres increíbles",
        fontFamily = JakartaSansFont,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = MkSubtitulo,
        modifier = Modifier.padding(start = MargenIzqArriba, end = MargenDerArriba)
    )
    Spacer(modifier = Modifier.height(8.dp))

    when (val e = catalogo.estado) {
        is Carga.Cargando -> IndicadorCargando()
        is Carga.Falla -> ErrorDeCarga(e, catalogo.recargar, "No podemos mostrar los productos destacados sin conexión.")
        is Carga.Lista -> if (destacados.isEmpty()) {
            Text(
                text = "Aún no hay publicaciones. ¡Vuelve pronto!",
                fontFamily = JakartaSansFont, fontSize = 14.sp, color = MkTextoSuave,
                modifier = Modifier.padding(horizontal = MargenTarjetas)
            )
        }
    }
    destacados.forEach { p ->
        ProductoDestacado(p, onAbrirProducto)
        Spacer(modifier = Modifier.height(10.dp))
    }

    Spacer(modifier = Modifier.height(4.dp))
    BotonInicio("Ir a marketplace") { onNavigate("marketplace") }

    // líneas de ayuda, debajo de la sugerencia del marketplace (issue 12.1)
    Spacer(modifier = Modifier.height(24.dp))
    TarjetaLineasAyuda(modifier = Modifier.padding(horizontal = MargenTarjetas))

    Spacer(modifier = Modifier.height(24.dp))
    TituloInicio("O publica un microrreto")
    Text(
        text = "Ideal si necesitas ayuda con algo muy específico y rápido.\nProcura consultar nuestras directrices de seguridad antes.",
        fontFamily = JakartaSansFont,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = MkSubtitulo,
        modifier = Modifier.padding(start = MargenIzqArriba, end = MargenDerArriba)
    )
    Spacer(modifier = Modifier.height(12.dp))
    BotonInicio("Quiero publicar un reto", onPublicarReto)
}

@Composable
private fun TituloInicio(texto: String) {
    Text(
        text = texto,
        fontFamily = OutfitFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        color = MkTitulo,
        modifier = Modifier
            .padding(start = MargenIzqArriba, end = MargenDerArriba)
            .semantics { heading() }
    )
}

@Composable
private fun BotonInicio(texto: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MargenTarjetas)
            .heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MkMorado),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text = texto, fontFamily = JakartaSansFont, fontSize = 15.sp, color = Paleta.blanco)
    }
}

// producto del marketplace en Inicio: foto, categoría, título, descripción, precio y «Ver producto»
@Composable
private fun ProductoDestacado(p: PublicacionDto, onAbrir: (String) -> Unit) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MkSuperficieSuave),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MargenTarjetas)
            .clickable(role = Role.Button) { onAbrir(p.id) }
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row {
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 78.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Paleta.neutroClaro)
                ) {
                    FotoRemota(ruta = p.imagenes.firstOrNull(), modifier = Modifier.fillMaxSize())
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = p.categoria,
                        fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 11.sp,
                        color = MkMorado
                    )
                    Text(
                        text = p.titulo,
                        fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = MkTextoOscuro, maxLines = lineasMaximas(2), overflow = TextOverflow.Ellipsis
                    )
                    p.descripcion?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            fontFamily = JakartaSansFont, fontSize = 13.sp,
                            color = MkTextoSuave, maxLines = lineasMaximas(2), overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatoPrecio(p.precio) + " MXN",
                        fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        color = MkVerde
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onAbrir(p.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MkVerde),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(text = "Ver producto", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.blanco)
            }
        }
    }
}