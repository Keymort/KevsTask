package com.kevs.task.ui.mas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kevs.task.ui.Encabezado
import com.kevs.task.ui.IconoCirculo
import com.kevs.task.ui.Tarjeta
import com.kevs.task.ui.theme.Tonos

private data class Modulo(val ruta: String, val titulo: String, val descripcion: String, val icono: ImageVector)

private val modulos = listOf(
    Modulo("habitos", "Hábitos y rutinas", "Cumplimiento diario y semanal", Icons.Outlined.Autorenew),
    Modulo("objetivos", "Objetivos", "Corto, mediano y largo plazo", Icons.Outlined.Flag),
    Modulo("estudios", "Estudios y trabajo", "Cursos, certificaciones, idiomas y empleo", Icons.Outlined.School),
    Modulo("salud", "Salud y gimnasio", "Rutinas, entrenamientos y peso", Icons.Outlined.FitnessCenter),
    Modulo("ideas", "Ideas y contenido", "Publicaciones, videos y negocios", Icons.Outlined.Lightbulb),
    Modulo("reportes", "Reportes", "Semanal, mensual y anual", Icons.Outlined.Insights),
    Modulo("ajustes", "Ajustes y respaldo", "Tema, avisos y copia de seguridad", Icons.Outlined.Settings)
)

@Composable
fun MasScreen(onIr: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Encabezado("Más", "Todas las áreas de tu agenda")
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(modulos) { m ->
                Tarjeta(onClick = { onIr(m.ruta) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val colores = Tonos.serie()
                        IconoCirculo(m.icono, colores[modulos.indexOf(m) % colores.size], 46.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(m.titulo, style = MaterialTheme.typography.titleMedium)
                            Text(m.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
