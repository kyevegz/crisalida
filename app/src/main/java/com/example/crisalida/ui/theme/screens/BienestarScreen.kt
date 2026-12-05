package com.example.crisalida.ui.theme.screens

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import com.example.crisalida.ui.theme.ColorTextoEnlace
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.ui.theme.*
import com.example.crisalida.data.BienestarRepositorio
import com.example.crisalida.data.FloresResponse
import com.example.crisalida.data.ProgresoRepositorio
import com.example.crisalida.data.ResultadoApi
import kotlinx.coroutines.launch
import com.example.crisalida.ui.theme.screens.CrisalidaScaffold
import com.example.crisalida.ui.theme.Paleta
data class EmocionItem(val emoji: String, val nombre: String)

@Composable
fun BienestarScreen(
    onNavigate: (String) -> Unit,
    onVerRegistros: () -> Unit = {}
) {
    // emociones, solo se meustran algunas, las demás se pueden buscar en el pequeño buscador
    val emocionesBase = listOf(
        EmocionItem("😊", "Calmada"),
        EmocionItem("⚡", "Con energía"),
        EmocionItem("😔", "Abrumada"),
        EmocionItem("🤝", "Buscando apoyo"),
        EmocionItem("😢", "Triste"),
        EmocionItem("🥺", "Sola"),
        EmocionItem("😠", "Enojada"),
        EmocionItem("😤", "Frustrada"),
        EmocionItem("🥱", "Cansada"),
        EmocionItem("💖", "Cariñosa"),
        EmocionItem("🕊️", "Compasiva"),
        EmocionItem("🌿", "Contemplativa"),
        EmocionItem("🛡️", "Cautelosa"),
        EmocionItem("✨", "Inspirada"),
        EmocionItem("🌧️", "Melancólica"),
        EmocionItem("🔥", "Motivada"),
        EmocionItem("🧘‍♀️", "Centrada"),
        EmocionItem("🌪️", "Ansiosa"),
        EmocionItem("🔋", "Agotada"),
        EmocionItem("🌱", "Esperanzada"),
        EmocionItem("🧩", "Confundida"),
        EmocionItem("🎯", "Enfocada"),
        EmocionItem("🌊", "Sensible"),
        EmocionItem("☀️", "Optimista"),
        EmocionItem("🥺", "Vulnerable"),
        EmocionItem("🍂", "Nostálgica"),
        EmocionItem("💔", "Desanimada"),
        EmocionItem("🌸", "Agradecida"),
        EmocionItem("😌", "Tranquila"),
        EmocionItem("💫", "Satisfecha"),
        EmocionItem("🌊", "Desbordada"),
        EmocionItem("🥀", "Insegura")
    )

    var searchQuery by remember { mutableStateOf("") }
    val emocionesFiltradas = if (searchQuery.isBlank()) {
        emocionesBase.take(6)
    } else {
        emocionesBase.filter { it.nombre.contains(searchQuery, ignoreCase = true) }
    }
    var emocionSeleccionada by remember { mutableStateOf<String?>(null) }
    var floresEmocionGuardadas by remember { mutableStateOf(false) }

    // monitoreo (escala de 1 al 5)
    var tensionFisica by remember { mutableStateOf<Int?>(null) }     // 1 al 5
    var claridadMental by remember { mutableStateOf<Int?>(null) }    // 1 al 5
    var nivelEnergia by remember { mutableStateOf<Int?>(null) }      // 1 al 5
    var floresMonitoreoGuardadas by remember { mutableStateOf(false) }

    // el botón se habilita hasta contestar los 3
    val monitoreoCompleto = tensionFisica != null && claridadMental != null && nivelEnergia != null

    // preguntas de acompañamiento
    val preguntasReflexion = PreguntasReflexion
    val respuestasPreguntas = remember { mutableStateMapOf<Int, String>() }
    var floresPreguntasGuardadas by remember { mutableStateOf(false) }
    val hayPreguntaRespondida = respuestasPreguntas.values.any { it.isNotBlank() }

    // bitácora
    var textoBitacora by remember { mutableStateOf("") }
    var floresBitacoraGuardadas by remember { mutableStateOf(false) }

    // lo que viene del servidor son los bloques con flores de hoy y el valor de las flores
    val scope = rememberCoroutineScope()
    var guardando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }

    val reglasCarga = rememberCarga { ProgresoRepositorio.reglas() }
    val reglas = (reglasCarga.estado as? Carga.Lista)?.datos?.reglas ?: emptyMap()
    fun fl(clave: String, porDefecto: Int) = reglas[clave] ?: porDefecto

    val hoyCarga = rememberCarga { BienestarRepositorio.hoy() }
    val hoy = (hoyCarga.estado as? Carga.Lista)?.datos

    // el formulario siempre empieza en blanco; aquí solo se marcan los bloques que ya dieron flores hoy
    LaunchedEffect(hoy) {
        if (hoy != null) {
            floresEmocionGuardadas = hoy.floresCobradas["emocion"] == true
            floresMonitoreoGuardadas = hoy.floresCobradas["monitoreo"] == true
            floresPreguntasGuardadas = hoy.floresCobradas["reflexion"] == true
            floresBitacoraGuardadas = hoy.floresCobradas["bitacora"] == true
        }
    }

    // alExito recibe true si el servidor lo CONFIRMÓ, y false si quedó guardado en la cola de envíos (sin conexión)
    fun guardar(accion: suspend () -> ResultadoApi<FloresResponse>, alExito: (confirmado: Boolean) -> Unit) {
        if (guardando) return
        guardando = true
        scope.launch {
            when (val r = accion()) {
                is ResultadoApi.Exito -> {
                    alExito(!r.datos.enCola)
                    aviso = if (r.datos.enCola) "Sin conexión: tu registro quedó guardado en tu teléfono y se enviará solo cuando vuelva el internet. Las flores se sumarán cuando el servidor lo confirme."
                    else if (r.datos.floresGanadas > 0) "🌸 ¡+${r.datos.floresGanadas} flores sumadas para Lilu!"
                    else "Registro guardado ✓. Las flores de este bloque ya las ganaste hoy; puedes seguir registrando cuando quieras y mañana ganarás flores otra vez."
                }
                is ResultadoApi.Error -> aviso = r.mensaje
            }
            guardando = false
        }
    }

    CrisalidaScaffold(
        currentTitle = "Bienestar emocional",
        selectedTab = 3,
        onNavigate = onNavigate
    ) { innerPadding ->
        ContenidoCentrado(innerPadding) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(vertical = 24.dp)
            ) {
                item {
                    ConEscalaLimitada(tope = 1.3f) {
                        Text(
                            text = "Bienestar emocional",
                            fontFamily = OutfitFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            color = ColorTextoPrincipal,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tu sentir es completamente válido. Este espacio es privado y no juzga. Puedes registrarte a cualquier hora y las veces que quieras (las flores se ganan la primera vez del día en cada bloque). Lo que escribes se guarda cifrado y solo se muestra en tu cuenta.",
                        fontFamily = JakartaSansFont,
                        fontSize = 14.sp,
                        color = ColorTextoPrincipal,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                item {
                    Text(
                        text = "¿Cómo te sientes en este momento?",
                        fontFamily = JakartaSansFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = ColorTextoPrincipal,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Busca tu emoción (ej. triste, cansada...)", fontFamily = JakartaSansFont, fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ColorPlaceholder) },   // decorativo: el campo ya dice qué se busca
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Paleta.superficie,
                            unfocusedContainerColor = Paleta.superficie,
                            focusedBorderColor = ColorBotonEntrar,
                            unfocusedBorderColor = ColorCamposFondo
                        ),
                        textStyle = TextStyle(fontFamily = JakartaSansFont, fontSize = 15.sp, color = ColorTextoPrincipal)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        emocionesFiltradas.chunked(2).forEach { fila ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                fila.forEach { item ->
                                    val isSelected = emocionSeleccionada == item.nombre
                                    Surface(
                                        onClick = { emocionSeleccionada = item.nombre },
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (isSelected) ColorBotonEntrar else Paleta.superficie,
                                        shadowElevation = 1.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .semantics { role = Role.RadioButton; selected = isSelected }   // 12.9: TalkBack dice «seleccionada»
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = item.emoji, fontSize = 20.sp)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = item.nombre,
                                                fontFamily = JakartaSansFont,
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) Paleta.blanco else ColorTextoPrincipal
                                            )
                                        }
                                    }
                                }
                                if (fila.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    FilaGuardar {
                        Text(
                            modifier = Modifier.padding(end = 12.dp),
                            text = if (floresEmocionGuardadas) "🌸 Hoy ya ganaste las flores de este bloque" else "Gana ${fl("bienestar_emocion", 5)} flores para tu mascota",
                            fontFamily = JakartaSansFont,
                            fontSize = 13.sp,
                            color = if (floresEmocionGuardadas) Paleta.exito else ColorPlaceholder,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = {
                                val e = emocionSeleccionada
                                if (e != null) guardar({ BienestarRepositorio.guardarEmocion(e) }) { confirmado -> if (confirmado) floresEmocionGuardadas = true; emocionSeleccionada = null; searchQuery = "" }
                            },
                            enabled = emocionSeleccionada != null && !guardando,
                            colors = ButtonDefaults.buttonColors(containerColor = ColorBotonEntrar),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.heightIn(min = 38.dp)
                        ) {
                            Text(text = "Guardar emoción", fontFamily = JakartaSansFont, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }

                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Paleta.superficie),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Monitoreo corporal y emocional",
                                fontFamily = OutfitFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = ColorTextoPrincipal,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "Evalúa tus sensaciones actuales en las tres dimensiones:",
                                fontFamily = JakartaSansFont,
                                fontSize = 13.sp,
                                color = ColorPlaceholder
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            // tensión
                            Text(
                                text = "1. Tensión en hombros y cuerpo",
                                fontFamily = JakartaSansFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColorTextoPrincipal
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            EscalaConCaritas(
                                seleccionActual = tensionFisica,
                                onSelect = { tensionFisica = it },
                                pregunta = "Tensión en hombros y cuerpo"
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // claridad
                            Text(
                                text = "2. Claridad mental",
                                fontFamily = JakartaSansFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColorTextoPrincipal
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            EscalaConCaritas(
                                seleccionActual = claridadMental,
                                onSelect = { claridadMental = it },
                                pregunta = "Claridad mental"
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // energía
                            Text(
                                text = "3. Nivel de energía disponible",
                                fontFamily = JakartaSansFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColorTextoPrincipal
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            EscalaConCaritas(
                                seleccionActual = nivelEnergia,
                                onSelect = { nivelEnergia = it },
                                pregunta = "Nivel de energía disponible"
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            FilaGuardar {
                                Text(
                                    modifier = Modifier.padding(end = 12.dp),
                                    text = if (floresMonitoreoGuardadas) "🌸 Hoy ya ganaste las flores de este bloque" else "Gana ${fl("bienestar_monitoreo", 3)} flores (responde las 3)",
                                    fontFamily = JakartaSansFont,
                                    fontSize = 12.sp,
                                    color = if (floresMonitoreoGuardadas) Paleta.exito else ColorPlaceholder,
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = {
                                        val t = tensionFisica; val c = claridadMental; val n = nivelEnergia
                                        if (t != null && c != null && n != null) {
                                            guardar({ BienestarRepositorio.guardarMonitoreo(t, c, n) }) { confirmado -> if (confirmado) floresMonitoreoGuardadas = true; tensionFisica = null; claridadMental = null; nivelEnergia = null }
                                        }
                                    },
                                    enabled = monitoreoCompleto && !guardando, // solo si contestó los 3
                                    colors = ButtonDefaults.buttonColors(containerColor = ColorBotonEntrar),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.heightIn(min = 38.dp)
                                ) {
                                    Text(text = "Guardar monitoreo", fontFamily = JakartaSansFont, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }

                item {
                    Text(
                        text = "Preguntas de acompañamiento",
                        fontFamily = OutfitFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = ColorTextoPrincipal,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Responde los pensamientos que resuenen en este momento:",
                        fontFamily = JakartaSansFont,
                        fontSize = 13.sp,
                        color = ColorPlaceholder
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        preguntasReflexion.forEachIndexed { index, pregunta ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = Paleta.superficie),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = pregunta,
                                        fontFamily = JakartaSansFont,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ColorTextoPrincipal
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val campoReflexion = rememberCampoConDictado(
                                        texto = respuestasPreguntas[index] ?: "",
                                        alCambiar = { respuestasPreguntas[index] = it }
                                    )
                                    OutlinedTextField(
                                        value = campoReflexion.valor,
                                        onValueChange = campoReflexion::alEscribir,
                                        placeholder = { Text("Escribe tu reflexión...", fontFamily = JakartaSansFont, fontSize = 13.sp) },
                                        modifier = Modifier.fillMaxWidth().focusRequester(campoReflexion.enfoque),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Paleta.tarjeta,
                                            unfocusedContainerColor = Paleta.tarjeta,
                                            focusedBorderColor = ColorBotonEntrar,
                                            unfocusedBorderColor = ColorCamposFondo
                                        ),
                                        textStyle = TextStyle(fontFamily = JakartaSansFont, fontSize = 14.sp, color = ColorTextoPrincipal)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    BotonDictado(alDictar = { campoReflexion.dictar(it) })
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    FilaGuardar {
                        Text(
                            modifier = Modifier.padding(end = 12.dp),
                            text = if (floresPreguntasGuardadas) "🌸 Hoy ya ganaste las flores de este bloque" else "Gana ${fl("bienestar_reflexion", 8)} flores (responde al menos 1)",
                            fontFamily = JakartaSansFont,
                            fontSize = 12.sp,
                            color = if (floresPreguntasGuardadas) Paleta.exito else ColorPlaceholder,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = {
                                if (hayPreguntaRespondida) {
                                    val respuestas = preguntasReflexion.indices.map { respuestasPreguntas[it].orEmpty() }
                                    guardar({ BienestarRepositorio.guardarReflexion(respuestas) }) { confirmado -> if (confirmado) floresPreguntasGuardadas = true; respuestasPreguntas.clear() }
                                }
                            },
                            enabled = hayPreguntaRespondida && !guardando,
                            colors = ButtonDefaults.buttonColors(containerColor = ColorBotonEntrar),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.heightIn(min = 38.dp)
                        ) {
                            Text(text = "Guardar reflexión", fontFamily = JakartaSansFont, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }

                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Paleta.superficie),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Bitácora confidencial",
                                fontFamily = OutfitFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = ColorTextoPrincipal,
                                modifier = Modifier.semantics { heading() }
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            val campoBitacora = rememberCampoConDictado(texto = textoBitacora, alCambiar = { textoBitacora = it })
                            OutlinedTextField(
                                value = campoBitacora.valor,
                                onValueChange = campoBitacora::alEscribir,
                                placeholder = {
                                    Text(
                                        "Si las palabras quieren salir, déjalas rodar sin corregirte ni juzgarte...",
                                        fontFamily = JakartaSansFont,
                                        fontSize = 14.sp,
                                        color = ColorPlaceholder
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp)
                                    .focusRequester(campoBitacora.enfoque),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Paleta.tarjeta,
                                    unfocusedContainerColor = Paleta.tarjeta,
                                    focusedBorderColor = ColorBotonEntrar,
                                    unfocusedBorderColor = ColorCamposFondo
                                ),
                                textStyle = TextStyle(fontFamily = JakartaSansFont, fontSize = 15.sp, color = ColorTextoPrincipal)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            BotonDictado(alDictar = { campoBitacora.dictar(it) })

                            Spacer(modifier = Modifier.height(14.dp))

                            FilaGuardar {
                                Text(
                                    modifier = Modifier.padding(end = 12.dp),
                                    text = if (floresBitacoraGuardadas) "🌸 Hoy ya ganaste las flores de este bloque" else "Gana ${fl("bienestar_bitacora", 12)} flores",
                                    fontFamily = JakartaSansFont,
                                    fontSize = 13.sp,
                                    color = if (floresBitacoraGuardadas) Paleta.exito else ColorPlaceholder,
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = {
                                        if (textoBitacora.isNotBlank()) {
                                            guardar({ BienestarRepositorio.guardarBitacora(textoBitacora) }) { confirmado ->
                                                if (confirmado) floresBitacoraGuardadas = true
                                                textoBitacora = ""
                                            }
                                        }
                                    },
                                    enabled = textoBitacora.isNotBlank() && !guardando,
                                    colors = ButtonDefaults.buttonColors(containerColor = ColorBotonEntrar),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 42.dp)
                                ) {
                                    Text(
                                        text = "Guardar bitácora",
                                        fontFamily = OutfitFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Paleta.blanco
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Se guarda cifrada en nuestro servidor y solo se muestra cuando entras a tu cuenta con tu PIN. Puedes releerla y borrar cualquier registro desde «Ver mis registros».",
                                fontFamily = JakartaSansFont,
                                fontSize = 12.sp,
                                color = ColorPlaceholder,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }

                item {
                    OutlinedButton(
                        onClick = onVerRegistros,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Text(
                            "Ver mis registros",
                            fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ColorTextoEnlace
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }

    aviso?.let { texto ->
        AlertDialog(
            onDismissRequest = { aviso = null },
            text = { Text(text = texto, fontFamily = JakartaSansFont, color = ColorTextoPrincipal) },
            confirmButton = {
                TextButton(onClick = { aviso = null }) {
                    Text("Entendido", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = ColorTextoEnlace)
                }
            },
            containerColor = Paleta.superficie
        )
    }
}

// el mensaje de flores y el botón de guardar: en una línea si caben, y si no (pantalla angosta
// o texto grande) el botón baja al renglón de abajo en vez de salirse de la pantalla
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilaGuardar(contenido: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        contenido()
    }
}

// escala del 1 al 5 con caritas: las 5 casillas se reparten el ancho disponible (no miden 56 dp fijos,
// que en pantallas de 320 dp se salían de la tarjeta)
@Composable
fun EscalaConCaritas(
    seleccionActual: Int?,
    onSelect: (Int) -> Unit,
    pregunta: String = ""   // se lee antes del nivel: «Claridad mental, nivel 2 de 5, cara sonriente»
) {
    val niveles = listOf(
        Triple(1, "1", "😁"),
        Triple(2, "2", "🙂"),
        Triple(3, "3", "😐"),
        Triple(4, "4", "🙁"),
        Triple(5, "5", "😵")
    )
    val caras = listOf("cara muy sonriente", "cara sonriente", "cara neutral", "cara triste", "cara mareada")
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        niveles.forEach { (num, label, emoji) ->
            val selected = seleccionActual == num
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) ColorTextoPrincipal else ColorCamposFondo.copy(alpha = 0.4f))
                    // 12.9: TalkBack lee «Nivel 3 de 5, botón de opción, seleccionado» (el emoji solo no dice nada útil)
                    .selectable(selected = selected, onClick = { onSelect(num) }, role = Role.RadioButton)
                    .semantics { contentDescription = (if (pregunta.isBlank()) "Nivel" else "$pregunta, nivel") + " $num de ${niveles.size}, ${caras[num - 1]}" }
                    .padding(vertical = 8.dp)
            ) {
                Text(text = emoji, fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics { })
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    modifier = Modifier.clearAndSetSemantics { },
                    text = label,
                    fontFamily = OutfitFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (selected) Paleta.blanco else ColorTextoPrincipal
                )
            }
        }
    }
}

// Para revisar sin emulador (Preview: 320 dp, texto al 200 %, horizontal)
@PreviewResponsivo
@Composable
private fun PreviewBienestarControles() {
    Column(
        modifier = Modifier
            .background(Paleta.superficie)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        EscalaConCaritas(seleccionActual = 3, onSelect = {})
        Spacer(modifier = Modifier.height(16.dp))
        FilaGuardar {
            Text(
                text = "Gana 5 flores para tu mascota",
                fontFamily = JakartaSansFont, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                color = ColorPlaceholder, modifier = Modifier.padding(end = 12.dp)
            )
            Button(onClick = {}, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = ColorBotonEntrar)) {
                Text("Guardar emoción", fontFamily = JakartaSansFont, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}