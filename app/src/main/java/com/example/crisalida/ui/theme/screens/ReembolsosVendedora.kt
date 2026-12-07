package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.data.ReembolsosRepositorio
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.SesionActual
import com.example.crisalida.data.VentaConReembolso
import com.example.crisalida.data.explicacionVenta
import com.example.crisalida.data.formatearPesos
import com.example.crisalida.data.textoEstadoVenta
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta

/**
 * Aviso «Reembolsos» en el Perfil de la vendedora (issue 13.10b): sus ventas con un reembolso en curso o hecho hace poco,
 * para que sepa por qué un pago no le llega o se le descontó. No muestra nada de la compradora ni lo que escribió.
 * No se ve para la compradora, en modo camuflaje, si no hay nada que mostrar, ni cuando los pagos están apagados.
 */
@Composable
fun TarjetaReembolsosEnVentas(modifier: Modifier = Modifier) {
    if (SesionActual.esCompradora || SesionActual.esCamuflaje) return

    val resultado by produceState<ResultadoApi<com.example.crisalida.data.VentasConReembolsoResponse>?>(null) {
        value = ReembolsosRepositorio.ventasConReembolso()
    }
    val ventas = (resultado as? ResultadoApi.Exito)?.datos?.ventas.orEmpty()
    if (ventas.isEmpty()) return          // cargando, apagado, con error o sin reembolsos: no estorba

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Paleta.amarilloFondo)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Reembolsos", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 18.sp,
            color = Paleta.amarilloTexto, modifier = Modifier.semantics { heading() }
        )
        ventas.forEach { FilaVentaConReembolso(it) }
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun FilaVentaConReembolso(venta: VentaConReembolso) {
    val estado = textoEstadoVenta(venta)
    val explicacion = explicacionVenta(venta)
    val nombre = venta.publicacion ?: "Venta"
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = "$nombre, ${formatearPesosParaVoz(venta)}, $estado. $explicacion" }) {
        Text("$nombre · ${formatearPesos(venta.precioCentavos)}", fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Paleta.amarilloTexto)
        Text(estado, fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Paleta.amarilloTexto)
        Text(explicacion, fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.amarilloTexto)
    }
}

private fun formatearPesosParaVoz(venta: VentaConReembolso): String = com.example.crisalida.data.pesosParaVoz(venta.precioCentavos)
