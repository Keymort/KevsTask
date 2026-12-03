package com.kevs.task.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kevs.task.ui.theme.degradado

/* Piezas visuales compartidas con el estilo de Kevs Wallet. */

/** Tarjeta principal con degradado del color del área. */
@Composable
fun TarjetaHeroe(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    contenido: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(degradado())
            .padding(20.dp)
    ) {
        Text(titulo, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
        Spacer(Modifier.height(4.dp))
        Text(valor, style = MaterialTheme.typography.headlineMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitulo != null) {
            Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
        }
        CompositionLocalProvider(LocalContentColor provides Color.White) { contenido() }
    }
}

/** Dato pequeño dentro de la tarjeta principal. */
@Composable
fun DatoHeroe(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
        Text(valor, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Barra de progreso blanca para usar sobre el degradado. */
@Composable
fun ProgresoHeroe(valor: Float) {
    LinearProgressIndicator(
        progress = { valor.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
        color = Color.White,
        trackColor = Color.White.copy(alpha = 0.3f)
    )
}

/** Ícono dentro de un círculo de color suave. */
@Composable
fun IconoCirculo(icono: ImageVector, color: Color = MaterialTheme.colorScheme.primary, tamano: Dp = 40.dp) {
    Box(
        Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, null, tint = color, modifier = Modifier.size(tamano * 0.55f))
    }
}

/** Acceso rápido (ícono en círculo + texto). */
@Composable
fun AccionRapida(texto: String, icono: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconoCirculo(icono, tamano = 46.dp)
        Spacer(Modifier.height(6.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
fun Leyenda(texto: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
