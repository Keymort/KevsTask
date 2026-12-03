package com.kevs.task.ui.theme

import android.app.Activity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat

/* Paletas intercambiables: cada área de la app tiene su propio color. */

enum class Area { Hoy, Agenda, Tareas, Finanzas, Mas }

data class Paleta(
    val nombre: String,
    val hoy: Color,
    val agenda: Color,
    val tareas: Color,
    val finanzas: Color,
    val mas: Color
) {
    fun color(a: Area): Color = when (a) {
        Area.Hoy -> hoy
        Area.Agenda -> agenda
        Area.Tareas -> tareas
        Area.Finanzas -> finanzas
        Area.Mas -> mas
    }

    val todos: List<Color> get() = listOf(hoy, agenda, tareas, finanzas, mas)
}

val Paletas = listOf(
    Paleta("Índigo", Color(0xFF4F46E5), Color(0xFF0891B2), Color(0xFF7C3AED), Color(0xFF059669), Color(0xFFDB2777)),
    Paleta("Esmeralda", Color(0xFF0F766E), Color(0xFF0891B2), Color(0xFF7C3AED), Color(0xFF059669), Color(0xFFC2410C)),
    Paleta("Menta y turquesa", Color(0xFF0D9488), Color(0xFF06B6D4), Color(0xFF14B8A6), Color(0xFF10B981), Color(0xFF2DD4BF)),
    Paleta("Océano", Color(0xFF1D4ED8), Color(0xFF0284C7), Color(0xFF4F46E5), Color(0xFF0D9488), Color(0xFF0E7490)),
    Paleta("Atardecer", Color(0xFFE11D48), Color(0xFFEA580C), Color(0xFFDB2777), Color(0xFFD97706), Color(0xFF9333EA)),
    Paleta("Bosque", Color(0xFF166534), Color(0xFF0F766E), Color(0xFF4D7C0F), Color(0xFF15803D), Color(0xFF92400E)),
    Paleta("Formal", Color(0xFF1F3A5F), Color(0xFF334155), Color(0xFF3730A3), Color(0xFF065F46), Color(0xFF7C2D12))
)

fun mezclar(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f
)

private val Negro = Color(0xFF0A0D12)
private val Gris = Color(0xFF6B7280)
private val Ambar = Color(0xFFF59E0B)

/** Genera el esquema de Material 3 a partir de un color semilla. */
fun esquema(semilla: Color, oscuro: Boolean): ColorScheme = if (!oscuro) {
    lightColorScheme(
        primary = semilla, onPrimary = Color.White,
        primaryContainer = mezclar(semilla, Color.White, 0.84f), onPrimaryContainer = mezclar(semilla, Negro, 0.6f),
        secondary = mezclar(semilla, Gris, 0.45f), onSecondary = Color.White,
        secondaryContainer = mezclar(semilla, Color.White, 0.9f), onSecondaryContainer = mezclar(semilla, Negro, 0.65f),
        tertiary = Color(0xFFB45309), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFEF3C7), onTertiaryContainer = Color(0xFF451A03),
        background = mezclar(semilla, Color.White, 0.95f), onBackground = Color(0xFF111827),
        surface = Color.White, onSurface = Color(0xFF111827),
        surfaceVariant = mezclar(semilla, Color.White, 0.9f), onSurfaceVariant = Color(0xFF5B6470),
        surfaceTint = semilla,
        outline = mezclar(semilla, Gris, 0.7f), outlineVariant = mezclar(semilla, Color.White, 0.82f),
        error = Color(0xFFDC2626), onError = Color.White,
        errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF7F1D1D),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = mezclar(semilla, Color.White, 0.97f),
        surfaceContainer = mezclar(semilla, Color.White, 0.94f),
        surfaceContainerHigh = mezclar(semilla, Color.White, 0.92f),
        surfaceContainerHighest = mezclar(semilla, Color.White, 0.89f)
    )
} else {
    val p = mezclar(semilla, Color.White, 0.38f)
    darkColorScheme(
        primary = p, onPrimary = mezclar(semilla, Negro, 0.75f),
        primaryContainer = mezclar(semilla, Negro, 0.5f), onPrimaryContainer = mezclar(semilla, Color.White, 0.8f),
        secondary = mezclar(p, Gris, 0.35f), onSecondary = Negro,
        secondaryContainer = mezclar(semilla, Negro, 0.7f), onSecondaryContainer = mezclar(semilla, Color.White, 0.8f),
        tertiary = Color(0xFFFCD34D), onTertiary = Color(0xFF451A03),
        tertiaryContainer = Color(0xFF78350F), onTertiaryContainer = Color(0xFFFEF3C7),
        background = mezclar(semilla, Negro, 0.92f), onBackground = Color(0xFFE5E7EB),
        surface = mezclar(semilla, Negro, 0.88f), onSurface = Color(0xFFE5E7EB),
        surfaceVariant = mezclar(semilla, Negro, 0.8f), onSurfaceVariant = Color(0xFFA7B0BC),
        surfaceTint = p,
        outline = mezclar(semilla, Gris, 0.6f), outlineVariant = mezclar(semilla, Negro, 0.75f),
        error = Color(0xFFF87171), onError = Color(0xFF450A0A),
        errorContainer = Color(0xFF7F1D1D), onErrorContainer = Color(0xFFFEE2E2),
        surfaceContainerLowest = mezclar(semilla, Negro, 0.95f),
        surfaceContainerLow = mezclar(semilla, Negro, 0.9f),
        surfaceContainer = mezclar(semilla, Negro, 0.86f),
        surfaceContainerHigh = mezclar(semilla, Negro, 0.83f),
        surfaceContainerHighest = mezclar(semilla, Negro, 0.8f)
    )
}

private val base = Typography()
private val Tipografia = base.copy(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold)
)

data class Estilo(val oscuro: Boolean, val paleta: Paleta)

val LocalEstilo = compositionLocalOf { Estilo(false, Paletas[0]) }

@Composable
fun KevsTheme(semilla: Color, estilo: Estilo, content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val ctrl = WindowCompat.getInsetsController(window, view)
            ctrl.isAppearanceLightStatusBars = !estilo.oscuro
            ctrl.isAppearanceLightNavigationBars = !estilo.oscuro
        }
    }
    CompositionLocalProvider(LocalEstilo provides estilo) {
        MaterialTheme(colorScheme = esquema(semilla, estilo.oscuro), typography = Tipografia, content = content)
    }
}

/** Degradado de las tarjetas principales. */
@Composable
fun degradado(): Brush {
    val c = MaterialTheme.colorScheme
    val oscuro = LocalEstilo.current.oscuro
    val a = if (oscuro) c.primaryContainer else c.primary
    return Brush.linearGradient(listOf(a, mezclar(a, if (oscuro) Color.Black else Ambar, 0.28f)))
}

/** Colores de apoyo que respetan modo claro/oscuro. */
object Tonos {
    @Composable
    fun esClaro(): Boolean = !LocalEstilo.current.oscuro

    @Composable
    fun ingreso(): Color = if (esClaro()) Color(0xFF047857) else Color(0xFF6EE7B7)

    @Composable
    fun gasto(): Color = if (esClaro()) Color(0xFFDC2626) else Color(0xFFFCA5A5)

    @Composable
    fun aviso(): Color = if (esClaro()) Color(0xFFB45309) else Color(0xFFFCD34D)

    @Composable
    fun prioridad(p: Int): Color = when (p) {
        0 -> gasto()
        1 -> aviso()
        2 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }

    /** Colores para gráficas basados en la paleta activa. */
    @Composable
    fun serie(): List<Color> =
        LocalEstilo.current.paleta.todos + listOf(Color(0xFFF59E0B), Color(0xFF64748B), Color(0xFFEC4899), Color(0xFF84CC16))
}
