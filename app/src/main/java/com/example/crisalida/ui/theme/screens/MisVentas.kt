package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.data.GrupoVenta
import com.example.crisalida.data.ReembolsosRepositorio
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.ResumenVentas
import com.example.crisalida.data.SesionActual
import com.example.crisalida.data.VentaItem
import com.example.crisalida.data.VentasRepositorio
import com.example.crisalida.data.etiquetaEstadoVenta
import com.example.crisalida.data.etiquetaFiltroVenta
import com.example.crisalida.data.explicacionDeVenta
import com.example.crisalida.data.formatearPesos
import com.example.crisalida.data.resumenVentaParaVoz
import com.example.crisalida.data.textoFechaCorta
import com.example.crisalida.data.textoSinVentas
import com.example.crisalida.data.textoTotalVentas
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta
import kotlinx.coroutines.launch

/**
 * Pestaña «Mis ventas» del Perfil de la vendedora (issue 15.6b). Reemplaza la caja amarilla de «Reembolsos»:
 * ahora cada venta es su propia tarjeta y el reembolso se ve dentro de la tarjeta de su venta.
 * Los datos vienen del servidor (GET /pagos/ventas); no trae nada de la compradora. Se pide por tandas de 30.
 */
@Composable
fun SeccionMisVentas(modifier: Modifier = Modifier) {
    if (SesionActual.esCompradora || SesionActual.esCamuflaje) return

    val scope = rememberCoroutineScope()
    var indiceFiltro by rememberSaveable { mutableStateOf(0) }
    val filtro = GrupoVenta.values()[indiceFiltro]
    var intento by remember { mutableIntStateOf(0) }
    val ventas: SnapshotStateList<VentaItem> = remember { mutableStateListOf() }
    var resumen by remember { mutableStateOf<ResumenVentas?>(null) }
    var hayMas by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(true) }
    var pidiendoMas by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var descuentos by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }   // lo que se le descontará por cada reembolso hecho

    LaunchedEffect(filtro, intento) {
        cargando = true
        error = null
        ventas.clear()
        when (val r = VentasRepositorio.mias(filtro, 0)) {
            is ResultadoApi.Exito -> { ventas.addAll(r.datos.ventas); resumen = r.datos.resumen; hayMas = r.datos.hayMas }
            is ResultadoApi.Error -> error = r.mensaje
        }
        cargando = false
    }
    LaunchedEffect(intento) {
        // el descuento solo lo trae la ruta de reembolsos; si falla, la tarjeta dice lo general
        descuentos = (ReembolsosRepositorio.ventasConReembolso() as? ResultadoApi.Exito)?.datos?.ventas
            ?.associate { it.pedidoId to (it.descuentoCentavos ?: 0) }.orEmpty()
    }

    Column(modifier.fillMaxWidth()) {
        Text(
            "Mis ventas", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 28.sp,
            color = Paleta.titulo, modifier = Modifier.semantics { heading() }
        )
        resumen?.let {
            Text(textoTotalVentas(it), fontFamily = JakartaSansFont, fontSize = 14.sp, color = Paleta.textoGris)
        }
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GrupoVenta.values().forEachIndexed { i, grupo ->
                val activo = i == indiceFiltro
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (activo) Paleta.tituloFijo else Paleta.barraFondo)
                        .selectable(selected = activo, onClick = { indiceFiltro = i }, role = Role.RadioButton)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        etiquetaFiltroVenta(resumen, grupo), fontFamily = OutfitFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        color = if (activo) Paleta.blanco else Paleta.textoGris
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        when {
            cargando -> IndicadorCargando()
            error != null -> MensajeError("No pudimos ver tus ventas. $error", onReintentar = { intento++ })
            ventas.isEmpty() -> Text(
                textoSinVentas(filtro), fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.textoGris
            )
            else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ventas.forEach { TarjetaVenta(it, descuentos[it.pedidoId]) }
                if (hayMas) {
                    Button(
                        onClick = {
                            scope.launch {
                                pidiendoMas = true
                                when (val r = VentasRepositorio.mias(filtro, ventas.size)) {
                                    is ResultadoApi.Exito -> { ventas.addAll(r.datos.ventas); resumen = r.datos.resumen; hayMas = r.datos.hayMas }
                                    is ResultadoApi.Error -> error = r.mensaje
                                }
                                pidiendoMas = false
                            }
                        },
                        enabled = !pidiendoMas,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Paleta.tituloFijo)
                    ) {
                        if (pidiendoMas) CircularProgressIndicator(Modifier.size(20.dp), color = Paleta.blanco, strokeWidth = 2.dp)
                        else Text("Ver más ventas", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = Paleta.blanco)
                    }
                }
            }
        }
    }
}

// Una venta, una tarjeta. Si tiene reembolso, su estado va en la etiqueta amarilla de esa misma tarjeta.
@Composable
private fun TarjetaVenta(venta: VentaItem, descuentoCentavos: Int?) {
    val conReembolso = venta.reembolso?.enCurso == true || venta.grupo == "reembolsadas"
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Paleta.fondoItem)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { contentDescription = resumenVentaParaVoz(venta, descuentoCentavos) }
    ) {
        Text(
            venta.publicacion ?: if (venta.tipo == "reto") "Reto" else "Venta",
            fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Paleta.titulo
        )
        Text(
            (venta.precioCentavos?.let { formatearPesos(it) } ?: "—") + (textoFechaCorta(venta.fecha)?.let { " · $it" } ?: ""),
            fontFamily = JakartaSansFont, fontSize = 14.sp, color = Paleta.textoPrincipal
        )
        Spacer(Modifier.height(8.dp))
        Text(
            etiquetaEstadoVenta(venta), fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            color = if (conReembolso) Paleta.amarilloTexto else Paleta.textoGris,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (conReembolso) Paleta.amarilloFondo else Paleta.barraFondo)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            explicacionDeVenta(venta, descuentoCentavos),
            fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris
        )
    }
}