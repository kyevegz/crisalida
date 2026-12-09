package com.example.crisalida.ui.theme.screens

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.ui.theme.*
import com.example.crisalida.data.FotoRemota
import com.example.crisalida.data.MarketplaceRepositorio
import com.example.crisalida.data.ProgresoRepositorio
import com.example.crisalida.data.PublicacionDto
import com.example.crisalida.ui.theme.screens.CrisalidaScaffold
import com.example.crisalida.ui.theme.Paleta
import com.example.crisalida.data.RUTA_CREAR_PRODUCTO
import com.example.crisalida.data.SesionActual
import com.example.crisalida.data.puedeCrearProducto
private val MkTitulo: Color get() = Paleta.tituloRosa
private val MkGrisContador: Color get() = Paleta.textoGris
private val MkChipSeleccionado: Color get() = Paleta.vinoFijo
private val MkChipNormal: Color get() = Paleta.chipNormal
private val MkFondoCard: Color get() = Paleta.tarjetaGris
private val MkTagVendedoraFondo: Color get() = Paleta.fondoEtiquetaVendedora
private val MkTagVendedoraPunto: Color get() = Paleta.textoPrincipal
private val MkVerdePuntoMedio: Color get() = Paleta.verdePunto
private val MkVerdeTextoPunto: Color get() = Paleta.verdeTextoPunto
private val MkVerdeBotonComprar: Color get() = Paleta.verdeBoton

private val MargenIzq = 19.dp
private val MargenDer = 11.dp

data class ProductoMarketplaceUi(
    val id: String,
    val titulo: String,
    val vendedora: String,
    val calificacion: String,
    val ventas: Int,
    val puntoEntrega: String,
    val precio: String,
    val esServicio: Boolean = false,
    val notaPrecio: String? = null,
    val categoria: String,
    val esMia: Boolean = false,
    @DrawableRes val imagenRes: Int? = null,
    val imagenRuta: String? = null   //foto del servidor
)

@Composable
fun MarketplaceScreen(
    onNavigate: (String) -> Unit,
    onAbrirDetalle: (String) -> Unit = {}
) {
    //Filtros: "Todos", los dos tipos y las categorías reales de la base de datos
    val categoriasCarga = rememberCarga { MarketplaceRepositorio.categorias() }
    val categoriasDto = ((categoriasCarga.estado as? Carga.Lista)?.datos?.categorias ?: emptyList())
        .filter { it.ambito != "reto" }
    val categorias = listOf("Todos", "Productos", "Servicios") + categoriasDto.map { it.nombre }

    var seleccionCategoria by remember { mutableIntStateOf(0) }
    val tipo: String? = when (seleccionCategoria) { 1 -> "producto"; 2 -> "servicio"; else -> null }
    val categoriaId: Int? = if (seleccionCategoria >= 3) categoriasDto.getOrNull(seleccionCategoria - 3)?.id else null

    // Catálogo real: se vuelve a pedir cada vez que cambia el filtro
    val catalogo = rememberCarga(tipo, categoriaId, ProgresoRepositorio.version) { MarketplaceRepositorio.catalogo(tipo = tipo, categoriaId = categoriaId) }
    val productosFiltrados: List<ProductoMarketplaceUi> =
        (catalogo.estado as? Carga.Lista)?.datos?.publicaciones?.map { it.aMarketplaceUi() } ?: emptyList()

    CrisalidaScaffold(
        currentTitle = "Marketplace",
        selectedTab = 1, //pestaña del Marketplace seleccionada
        onNavigate = onNavigate
    ) { innerPadding ->
        // Las tarjetas se acomodan solas según el ancho: 1 columna en teléfono, 2 o más en pantallas anchas.
        // Los encabezados (título, chips, mensajes) ocupan todo el ancho.
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 320.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(ColorFondoApp)
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = MargenIzq, end = MargenDer, top = 16.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    // el título cede espacio al contador: antes, en pantallas angostas el contador desaparecía
                    Text(
                        text = "Explorar por rubro",
                        fontFamily = OutfitFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        color = MkTitulo,
                        modifier = Modifier.semantics { heading() }.weight(1f)
                    )
                    Text(
                        text = "${productosFiltrados.size} publicaciones",
                        fontFamily = JakartaSansFont,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        color = MkGrisContador,
                        modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
                    )
                }
            }

            // «Crear producto»: solo para la vendedora (15.3b). Abre la misma pantalla que el Perfil y la orden de voz.
            if (puedeCrearProducto(SesionActual.esCompradora, SesionActual.esCamuflaje)) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Button(
                        onClick = { onNavigate(RUTA_CREAR_PRODUCTO) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = MargenIzq, end = MargenDer, top = 10.dp)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Paleta.verdeOscuro)
                    ) {
                        Text(
                            text = "+  Crear producto",
                            fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.blanco
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(
                    modifier = Modifier.padding(top = 10.dp),
                    contentPadding = PaddingValues(start = MargenIzq, end = MargenDer),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(categorias.size) { i ->
                        ChipFiltro(categorias[i], i == seleccionCategoria) { seleccionCategoria = i }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) { Spacer(modifier = Modifier.height(8.dp)) }

            item(span = { GridItemSpan(maxLineSpan) }) {
                when (val e = catalogo.estado) {
                    is Carga.Cargando -> IndicadorCargando()
                    is Carga.Falla -> ErrorDeCarga(e, catalogo.recargar, "No podemos mostrar los productos y servicios sin conexión.")
                    is Carga.Lista -> if (productosFiltrados.isEmpty()) {
                        Text(
                            text = "Todavía no hay publicaciones en este rubro.",
                            fontFamily = JakartaSansFont, fontSize = 14.sp, color = MkGrisContador,
                            modifier = Modifier.padding(start = MargenIzq, end = MargenDer, top = 8.dp)
                        )
                    }
                }
            }

            // Lista de Tarjetas de Productos / Servicios
            items(productosFiltrados) { producto ->
                ProductoCard(
                    producto = producto,
                    modifier = Modifier.padding(start = MargenIzq, end = MargenDer, top = 14.dp),
                    onAbrir = { onAbrirDetalle(producto.id) },
                    onComprarClick = { onAbrirDetalle(producto.id) },
                    onBloqueada = catalogo.recargar   // al bloquear, la lista se vuelve a pedir sin lo de esa persona
                )
            }
        }
    }
}

@Composable
private fun ChipFiltro(texto: String, activo: Boolean, onClick: () -> Unit) {
    // el toque mide 48 dp y TalkBack dice si está seleccionado (issue 12.9)
    ChipAccesible(
        seleccionado = activo,
        colorFondo = if (activo) MkChipSeleccionado else MkChipNormal,
        alturaPastilla = 30.dp,
        margenHorizontal = 14.dp,
        onClick = onClick
    ) {
        Text(
            text = texto,
            fontFamily = OutfitFont,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = if (activo) Paleta.blanco else Paleta.textoNegro
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductoCard(
    producto: ProductoMarketplaceUi,
    modifier: Modifier = Modifier,
    onAbrir: () -> Unit = {},
    onComprarClick: () -> Unit,
    onBloqueada: () -> Unit = {}
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MkFondoCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier.fillMaxWidth().clickable(role = Role.Button) { onAbrir() }
    ) {
        Column(
            modifier = Modifier.padding(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Paleta.neutroClaro),
                contentAlignment = Alignment.Center
            ) {
                if (producto.imagenRuta != null) {
                    FotoRemota(
                        ruta = producto.imagenRuta,
                        modifier = Modifier.fillMaxSize(),
                        alternativa = {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                tint = MkGrisContador,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    )
                } else if (producto.imagenRes != null) {
                    Image(
                        painter = painterResource(id = producto.imagenRes),
                        contentDescription = producto.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    //marcador visual por defecto si aún no hay imagen
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        tint = MkGrisContador,
                        modifier = Modifier.size(48.dp)
                    )
                }
                // reportar o bloquear a quien publicó (en tus propias publicaciones no aparece)
                if (!producto.esMia) {
                    IconosReportarBloquear(
                        objetivo = ObjetivoSeguridad.PUBLICACION, objetivoId = producto.id, nombre = producto.vendedora,
                        puedeBloquear = true, onBloqueada = onBloqueada,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                // Insignia / Tag del seudónimo
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MkTagVendedoraFondo)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MkTagVendedoraPunto)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = producto.vendedora,
                        fontFamily = JakartaSansFont,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MkTagVendedoraPunto
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.StarBorder,
                        contentDescription = "Rating",
                        tint = Paleta.textoNegro,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "${producto.calificacion} (${producto.ventas} ventas)",
                        fontFamily = JakartaSansFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = Paleta.textoNegro
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = producto.titulo,
                fontFamily = OutfitFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                color = Paleta.textoNegro
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MkVerdePuntoMedio)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MkVerdeTextoPunto,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = producto.puntoEntrega,
                    fontFamily = JakartaSansFont,
                    fontSize = 13.sp,
                    color = MkVerdeTextoPunto,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(14.dp))


            // si el precio y el botón no caben en una línea, el botón baja
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = producto.precio,
                        fontFamily = OutfitFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                        color = Paleta.textoNegro
                    )
                    if (producto.notaPrecio != null) {
                        Text(
                            text = producto.notaPrecio,
                            fontFamily = JakartaSansFont,
                            fontSize = 12.sp,
                            color = MkGrisContador
                        )
                    }
                }

                if (producto.esMia) {
                    //si el producto es de la usuaria actual, no se compra
                    Box(
                        modifier = Modifier
                            .widthIn(min = 135.dp)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MkTagVendedoraFondo)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (producto.esServicio) "Este es tu servicio" else "Este es tu producto",
                            fontFamily = OutfitFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = MkTagVendedoraPunto
                        )
                    }
                } else {
                    Button(
                        onClick = onComprarClick,
                        modifier = Modifier
                            .widthIn(min = 135.dp)
                            .heightIn(min = 40.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MkVerdeBotonComprar),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "Comprar",
                            fontFamily = OutfitFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 19.sp,
                            color = Paleta.blanco
                        )
                    }
                }
            }
        }
    }
}


private fun PublicacionDto.aMarketplaceUi() = ProductoMarketplaceUi(
    id = id,
    titulo = titulo,
    vendedora = vendedora ?: "Vendedora",
    calificacion = calificacion?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "Nueva",
    ventas = vendidos,
    puntoEntrega = entregaPublicaTexto(),
    precio = formatoPrecio(precio) + " MXN" + (if (notaPrecio.isNullOrBlank()) "" else "*"),
    esServicio = tipo == "servicio",
    notaPrecio = notaPrecio?.takeIf { it.isNotBlank() }?.let { "*$it" },
    categoria = categoria,
    esMia = esMia,
    imagenRuta = imagenes.firstOrNull()
)


@PreviewResponsivo
@Composable
private fun ProductoCardPreview() {
    Column(modifier = Modifier.background(ColorFondoApp).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
        ProductoCard(
            producto = ProductoMarketplaceUi(
                id = "1", titulo = "Tamales de rajas con queso hechos por encargo",
                vendedora = "Mariposa_de_la_montaña_2026", calificacion = "4.8", ventas = 132,
                puntoEntrega = "Punto de entrega: Plaza principal, Pénjamo, Guanajuato",
                precio = "1,250.00 MXN*", notaPrecio = "*Precio por docena", categoria = "Comida"
            ),
            modifier = Modifier.padding(start = MargenIzq, end = MargenDer, top = 14.dp),
            onComprarClick = {}
        )
    }
}