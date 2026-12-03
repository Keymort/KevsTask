package com.kevs.task.ui.tareas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.ui.theme.Tonos
import com.kevs.task.util.Fmt

/** Fila de tarea: barra de prioridad, casilla y detalles. */
@Composable
fun TareaFila(t: Tarea, hoy: Long, onToggle: () -> Unit, onClick: () -> Unit, extra: String? = null) {
    val vencida = t.vencida(hoy)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(34.dp)
                .background(Tonos.prioridad(t.prioridad), RoundedCornerShape(2.dp))
        )
        Checkbox(checked = t.completada, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f)) {
            Text(
                t.titulo,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (t.completada) TextDecoration.LineThrough else null,
                color = if (t.completada) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val detalles = buildList {
                if (t.completada) {
                    t.fechaCompletada?.let { add("Completada " + Fmt.relativa(it).lowercase()) }
                } else {
                    val limite = t.fechaLimite
                    if (limite != null) add((if (vencida) "Venció " else "Vence ") + Fmt.relativa(limite).lowercase())
                    else add("Algún día")
                    t.fechaPlaneada?.let { if (it != limite) add("Planeada " + Fmt.relativa(it).lowercase()) }
                }
                t.minutosEstimados?.let { add(Fmt.duracion(it)) }
                add(t.categoria)
                if (t.estado == "En proceso" || t.estado == "Pospuesta") add(t.estado)
                if (extra != null) add(extra)
            }
            Text(
                detalles.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = if (vencida) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TareaDialogo(
    inicial: Tarea,
    proyectos: List<Proyecto>,
    objetivos: List<Objetivo>,
    onGuardar: (Tarea) -> Unit,
    onBorrar: (Tarea) -> Unit,
    onDismiss: () -> Unit
) {
    var titulo by remember { mutableStateOf(inicial.titulo) }
    var descripcion by remember { mutableStateOf(inicial.descripcion) }
    var categoria by remember { mutableStateOf(inicial.categoria) }
    var prioridad by remember { mutableIntStateOf(inicial.prioridad) }
    var limite by remember { mutableStateOf(inicial.fechaLimite) }
    var planeada by remember { mutableStateOf(inicial.fechaPlaneada) }
    var minutos by remember { mutableStateOf(inicial.minutosEstimados?.toString() ?: "") }
    var estado by remember { mutableStateOf(inicial.estado) }
    var proyectoId by remember { mutableStateOf(inicial.proyectoId) }
    var objetivoId by remember { mutableStateOf(inicial.objetivoId) }

    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nueva tarea" else "Editar tarea",
        onDismiss = onDismiss,
        puedeGuardar = titulo.isNotBlank(),
        onGuardar = {
            val completada = estado == "Completada"
            onGuardar(
                inicial.copy(
                    titulo = titulo.trim(),
                    descripcion = descripcion.trim(),
                    categoria = categoria,
                    prioridad = prioridad,
                    fechaLimite = limite,
                    fechaPlaneada = planeada,
                    minutosEstimados = minutos.toIntOrNull(),
                    estado = estado,
                    proyectoId = proyectoId,
                    objetivoId = objetivoId,
                    fechaCompletada = if (completada) (inicial.fechaCompletada ?: Fmt.hoy()) else null
                )
            )
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(titulo, { titulo = it }, "Nombre")
        Campo(descripcion, { descripcion = it }, "Descripción", unaLinea = false)
        Subtitulo("Prioridad")
        ChipsSelector(Cat.prioridades, Cat.prioridades[prioridad], { prioridad = Cat.prioridades.indexOf(it) })
        OpcionSelector("Categoría", Cat.categorias, categoria, { categoria = it })
        CampoFecha("Fecha límite", limite, { limite = it }, opcional = true)
        CampoFecha("Planeada para", planeada, { planeada = it }, opcional = true)
        Campo(minutos, { v -> minutos = v.filter { it.isDigit() } }, "Tiempo estimado (minutos)", numerico = true)
        OpcionSelector("Estado", Cat.estadosTarea, estado, { estado = it })
        if (proyectos.isNotEmpty()) {
            Selector(
                "Proyecto",
                listOf<Proyecto?>(null) + proyectos,
                proyectos.find { it.id == proyectoId },
                { it?.nombre ?: "Ninguno" },
                { proyectoId = it?.id }
            )
        }
        if (objetivos.isNotEmpty()) {
            Selector(
                "Objetivo",
                listOf<Objetivo?>(null) + objetivos,
                objetivos.find { it.id == objetivoId },
                { it?.titulo ?: "Ninguno" },
                { objetivoId = it?.id }
            )
        }
        Text(
            "Sin fecha límite, la tarea queda como actividad para \"algún día\".",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Muestra el plan sugerido de la semana y permite aplicarlo. */
@Composable
fun PlanDialogo(plan: List<Propuesta>, minutosDia: Int, onAplicar: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Plan sugerido de la semana") },
        text = {
            if (plan.isEmpty()) {
                Text("No hay tareas con fecha o de prioridad alta para repartir.")
            } else {
                Column(
                    Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Reparto con un máximo de ${Fmt.duracion(minutosDia)} por día. Al aplicarlo se fija el día planeado; la fecha límite no cambia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    plan.groupBy { it.dia }.toSortedMap().forEach { (dia, items) ->
                        val total = items.sumOf { it.tarea.minutosEstimados ?: 30 }
                        Column {
                            Text(
                                "${Fmt.relativa(dia)} · ${Fmt.duracion(total)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            items.forEach {
                                Text("• ${it.tarea.titulo}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAplicar(); onDismiss() }, enabled = plan.isNotEmpty()) { Text("Aplicar plan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}
