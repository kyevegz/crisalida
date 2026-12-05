package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Chip de filtro (issue 12.9): la zona que se toca mide 48 dp aunque la pastilla se vea más baja, y TalkBack
 * anuncia si está seleccionado («botón de opción, seleccionado»). Antes eran cajas con `clickable` de 30 a 36 dp
 * y sin estado.
 */
@Composable
fun ChipAccesible(
    seleccionado: Boolean,
    colorFondo: Color,
    alturaPastilla: Dp,
    margenHorizontal: Dp,
    onClick: () -> Unit,
    multiple: Boolean = false,   // true = varias opciones se pueden marcar a la vez (casilla); false = una sola (botón de opción)
    habilitado: Boolean = true,
    contenido: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .then(
                if (multiple) Modifier.toggleable(value = seleccionado, enabled = habilitado, role = Role.Checkbox, onValueChange = { onClick() })
                else Modifier.selectable(selected = seleccionado, enabled = habilitado, onClick = onClick, role = Role.RadioButton)
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = alturaPastilla)
                .clip(CircleShape)
                .background(colorFondo)
                .padding(horizontal = margenHorizontal),
            contentAlignment = Alignment.Center,
            content = contenido
        )
    }
}
