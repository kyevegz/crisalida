package com.example.crisalida.ui.theme.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.data.SeguimientoServidor
import com.example.crisalida.data.TEXTO_SERVIDOR_DESPERTANDO
import com.example.crisalida.data.debeAvisarServidorLento
import com.example.crisalida.ui.theme.ColorTextoPrincipal
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.Paleta
import kotlinx.coroutines.delay

/**
 * Aviso «Estamos despertando el servidor» (issue 12.7): aparece arriba cuando una petición lleva 8 s o más sin
 * respuesta, con un indicador de progreso, y desaparece solo cuando el servidor contesta. No intercepta toques,
 * no mueve el contenido y se anuncia a TalkBack (región en vivo). Va dentro del Box que ocupa toda la pantalla.
 */
@Composable
fun BoxScope.AvisoServidorDespertando() {
    val inicio = SeguimientoServidor.inicioMasAntiguo
    var ahora by remember { mutableLongStateOf(SeguimientoServidor.ahora()) }
    // mientras haya una petición esperando, se revisa el reloj cada medio segundo
    LaunchedEffect(inicio) {
        while (inicio != null) {
            ahora = SeguimientoServidor.ahora()
            delay(500)
        }
    }
    val visible = debeAvisarServidorLento(inicio?.let { ahora - it })

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp, start = 16.dp, end = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .background(ColorTextoPrincipal.copy(alpha = 0.95f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(color = Paleta.blanco, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(TEXTO_SERVIDOR_DESPERTANDO, fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.blanco)
        }
    }
}