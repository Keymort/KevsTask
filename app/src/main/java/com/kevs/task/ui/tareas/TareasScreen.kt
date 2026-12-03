package com.kevs.task.ui.tareas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.Ajustes
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel

@Composable
fun TareasScreen(vm: KevsViewModel, ajustes: Ajustes, onAbrirProyecto: (Long) -> Unit) {
    var pestana by rememberSaveable { mutableStateOf("Tareas") }
    Column(Modifier.fillMaxSize()) {
        Encabezado("Tareas y proyectos")
        Pestanas(listOf("Tareas", "Proyectos"), pestana) { pestana = it }
        if (pestana == "Tareas") ListaTareas(vm, ajustes) else ListaProyectos(vm, onAbrirProyecto)
    }
}

@Composable
private fun ListaTareas(vm: KevsViewModel, ajustes: Ajustes) {
    val tareas by vm.tareas.collectAsStateWithLifecycle()
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val objetivos by vm.objetivos.collectAsStateWithLifecycle()
    val hoy = Fmt.hoy()
    var filtro by rememberSaveable { mutableStateOf("Con fecha") }
    var editando by remember { mutableStateOf<Tarea?>(null) }
    var verPlan by remember { mutableStateOf(false) }

    val pendientes = tareas.filter { !it.completada }
    val conFecha = pendientes.filter { it.fechaClave != null }
    val algunDia = pendientes.filter { it.fechaClave == null }
    val completadas = tareas.filter { it.completada }.sortedByDescending { it.fechaCompletada ?: 0L }
    val vencidas = pendientes.count { it.vencida(hoy) }
    val minutos = pendientes.sumOf { it.minutosEstimados ?: 0 }
    val nombreProyecto: (Tarea) -> String? = { t -> proyectos.find { it.id == t.proyectoId }?.nombre }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            val semana = tareas.count { it.completada && (it.fechaCompletada ?: -1L) in (hoy - 6)..hoy }
            TarjetaHeroe("Tareas pendientes", pendientes.size.toString()) {
                Spacer(Modifier.height(12.dp))
                Row {
                    DatoHeroe("Vencidas", vencidas.toString(), Modifier.weight(1f))
                    DatoHeroe("Hechas (7 días)", semana.toString(), Modifier.weight(1f))
                    DatoHeroe("Tiempo", if (minutos > 0) Fmt.duracion(minutos) else "—", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = { verPlan = true }) {
                    Icon(Icons.Outlined.Tune, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Organizar semana")
                }
            }
        }
        item {
            ChipsSelector(listOf("Con fecha", "Algún día", "Completadas"), filtro, { filtro = it })
        }

        when (filtro) {
            "Con fecha" -> {
                val grupos = listOf(
                    "Vencidas" to conFecha.filter { it.vencida(hoy) },
                    "Hoy" to conFecha.filter { !it.vencida(hoy) && (it.fechaClave ?: 0L) <= hoy },
                    "Próximos 7 días" to conFecha.filter { !it.vencida(hoy) && (it.fechaClave ?: 0L) in (hoy + 1)..(hoy + 7) },
                    "Más adelante" to conFecha.filter { !it.vencida(hoy) && (it.fechaClave ?: 0L) > hoy + 7 }
                ).filter { it.second.isNotEmpty() }
                if (grupos.isEmpty()) item { Vacio("No tienes tareas con fecha pendientes.") }
                grupos.forEach { (nombre, lista) ->
                    item {
                        Seccion("$nombre (${lista.size})") {
                            lista.sortedWith(compareBy({ it.fechaClave ?: 0L }, { it.prioridad })).forEach { t ->
                                TareaFila(t, hoy, { vm.alternarTarea(t) }, { editando = t }, nombreProyecto(t))
                            }
                        }
                    }
                }
            }
            "Algún día" -> item {
                Seccion("Algún día (${algunDia.size})") {
                    if (algunDia.isEmpty()) Vacio("Aquí van las actividades sin fecha que quieres hacer en algún momento.")
                    algunDia.sortedBy { it.prioridad }.forEach { t ->
                        TareaFila(t, hoy, { vm.alternarTarea(t) }, { editando = t }, nombreProyecto(t))
                    }
                }
            }
            else -> item {
                Seccion("Historial (${completadas.size})") {
                    if (completadas.isEmpty()) Vacio("Aún no hay tareas completadas.")
                    completadas.take(100).forEach { t ->
                        TareaFila(t, hoy, { vm.alternarTarea(t) }, { editando = t }, nombreProyecto(t))
                    }
                }
            }
        }
        item {
            TextButton(onClick = { editando = Tarea(titulo = "", fechaRegistro = hoy) }) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Agregar tarea")
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    editando?.let { t ->
        TareaDialogo(t, proyectos, objetivos, { vm.guardar(it) }, { vm.borrar(it) }, { editando = null })
    }
    if (verPlan) {
        val plan = remember(tareas, ajustes.minutosDia) { planSugerido(tareas, hoy, ajustes.minutosDia) }
        PlanDialogo(plan, ajustes.minutosDia, { vm.aplicarPlan(plan) }, { verPlan = false })
    }
}

@Composable
private fun ListaProyectos(vm: KevsViewModel, onAbrir: (Long) -> Unit) {
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val tareas by vm.tareas.collectAsStateWithLifecycle()
    var nuevo by remember { mutableStateOf<Proyecto?>(null) }
    val orden = listOf("Activo", "Planeación", "En pausa", "Terminado")

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${proyectos.count { it.estado == "Activo" }} activos de ${proyectos.size}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(onClick = { nuevo = Proyecto(nombre = "", fechaInicio = Fmt.hoy()) }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nuevo proyecto")
                }
            }
        }
        if (proyectos.isEmpty()) item { Vacio("Crea un proyecto y divídelo en actividades pequeñas para darle seguimiento.") }
        items(proyectos.sortedBy { orden.indexOf(it.estado) }, key = { it.id }) { p ->
            ProyectoTarjeta(p, tareas) { onAbrir(p.id) }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    nuevo?.let { p -> ProyectoDialogo(p, { vm.guardar(it) }, { vm.borrar(it) }, { nuevo = null }) }
}

@Composable
fun ProyectoTarjeta(p: Proyecto, tareas: List<Tarea>, onClick: () -> Unit) {
    val ligadas = tareas.filter { it.proyectoId == p.id }
    val avance = progresoProyecto(p, tareas)
    Tarjeta(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoCirculo(Icons.Outlined.Folder)
            Spacer(Modifier.width(12.dp))
            Text(p.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Etiqueta(p.estado, if (p.estado == "Activo") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
        }
        if (p.objetivo.isNotBlank()) {
            Text(p.objetivo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
        Spacer(Modifier.height(10.dp))
        Progreso(avance)
        Spacer(Modifier.height(6.dp))
        Text(
            buildString {
                append("${(avance * 100).toInt()}% · ${ligadas.count { it.completada }}/${ligadas.size} actividades")
                p.fechaObjetivo?.let { append(" · Meta: ${Fmt.corta(it)}") }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
