package com.example.crisalida.ui.theme

import androidx.compose.ui.graphics.Color

// Nombres de siempre. Ya no guardan el color: lo piden a Paleta, así cambian solos con el modo claro/oscuro
val ColorFondoApp: Color get() = Paleta.fondoApp                 // Fondo general gris claro cálido
val ColorTextoPrincipal: Color get() = Paleta.textoPrincipal     // Borgoña/Ciruela para títulos y etiquetas
val ColorCamposFondo: Color get() = Paleta.campo                 // Fondo rosado suave para inputs y PIN
val ColorBotonEntrar: Color get() = Paleta.botonEntrar           // Lila/Malva polvoriento del botón (relleno; con texto blanco encima)
val ColorTextoEnlace: Color get() = Paleta.textoEnlace           // El mismo lila cuando es TEXTO o icono suelto sobre el fondo (12.9: más legible)
val ColorPlaceholder: Color get() = Paleta.placeholder           // Tono gris-rosado para texto guía
