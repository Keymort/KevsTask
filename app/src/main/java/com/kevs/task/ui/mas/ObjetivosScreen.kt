package com.kevs.task.ui.mas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.ui.tareas.DetalleConTareas
import com.kevs.task.ui.tareas.TareaDialogo
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel
import kotlin.math.roundToInt

@Composable
fun ObjetivosScreen(vm: KevsViewModel, onBack: () -> Unit, onAbrir: (Long) -> Unit) {
    val objetivos by vm.objetivos.collectAsStateWithLifecycle()
    val tareas by vm.tareas.collectAsStateWithLifecycle()
    var plazo by rememberSaveable { mutableStateOf("Corto") }
    var nuevo by remember { mutableStateOf<Objetivo?>(null) }
    val lista = objetivos.filter { it.plazo == plazo }
        .sortedWith(compareBy({ if (it.estado == "Logrado") 1 else 0 }, { it.fechaObjetivo ?: Long.MAX_VALUE }))

    Column(Modifier.fillMaxSize()) {
        Encabezado("Objetivos", onBack = onBack) {
            IconButton(onClick = { nuevo = Objetivo(titulo = "", plazo = plazo) }) { Icon(Icons.Filled.Add, "Nuevo objetivo") }
        }
        Pestanas(Cat.plazos.map { "$it plazo" }, "$plazo plazo") { plazo = it.substringBefore(" ") }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                val activos = objetivos.filter { it.estado == "En progreso" }
                val promedio = if (activos.isNotEmpty()) activos.map { progresoObjetivo(it, tareas) }.average().toFloat() else 0f
                TarjetaHeroe("Avance promedio", "${(promedio * 100).roundToInt()}%", subtitulo = "${activos.size} objetivos en progreso") {
                    Spacer(Modifier.height(10.dp))
                    ProgresoHeroe(promedio)
                    Spacer(Modifier.height(12.dp))
                    Row {
                        DatoHeroe("Logrados", objetivos.count { it.estado == "Logrado" }.toString(), Modifier.weight(1f))
                        DatoHeroe("Corto", objetivos.count { it.plazo == "Corto" }.toString(), Modifier.weight(1f))
                        DatoHeroe("Mediano", objetivos.count { it.plazo == "Mediano" }.toString(), Modifier.weight(1f))
                        DatoHeroe("Largo", objetivos.count { it.plazo == "Largo" }.toString(), Modifier.weight(1f))
                    }
                }
            }
            item {
                Text(
                    Cat.descripcionPlazo[plazo] ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (lista.isEmpty()) item { Vacio("Sin objetivos aquí. Agrega uno y conviértelo en acciones concretas.") }
            items(lista, key = { it.id }) { o ->
                val avance = progresoObjetivo(o, tareas)
                val acciones = tareas.filter { it.objetivoId == o.id }
                Tarjeta(onClick = { onAbrir(o.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoCirculo(Icons.Outlined.Flag, if (o.estado == "Logrado") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(o.titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Etiqueta(o.estado, if (o.estado == "Logrado") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                    }
                    if (o.motivo.isNotBlank()) {
                        Text(o.motivo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                    Spacer(Modifier.height(10.dp))
                    Progreso(avance)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        buildString {
                            append("${(avance * 100).roundToInt()}%")
                            if (acciones.isNotEmpty()) append(" · ${acciones.count { it.completada }}/${acciones.size} acciones")
                            o.fechaObjetivo?.let { append(" · Meta: ${Fmt.corta(it)}") }
                            append(" · ${o.categoria}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    nuevo?.let { o -> ObjetivoDialogo(o, { vm.guardar(it) }, { vm.borrar(it) }, { nuevo = null }) }
}

@Composable
fun ObjetivoDetalleScreen(id: Long, vm: KevsViewModel, onBack: () -> Unit) {
    val objetivos by vm.objetivos.collectAsStateWithLifecycle()
    val tareas by vm.tareas.collectAsStateWithLifecycle()
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val o = objetivos.find { it.id == id }
    var editar by remember { mutableStateOf(false) }
    var tarea by remember { mutableStateOf<Tarea?>(null) }
    val hoy = Fmt.hoy()

    if (o == null) {
        Column(Modifier.fillMaxSize()) {
            Encabezado("Objetivo", onBack = onBack)
            Box(Modifier.padding(20.dp)) { Vacio("Este objetivo ya no existe.") }
        }
        return
    }
    val acciones = tareas.filter { it.objetivoId == o.id }
    val avance = progresoObjetivo(o, tareas)

    DetalleConTareas(
        titulo = o.titulo,
        subtitulo = "${o.plazo} plazo · ${o.estado}",
        onBack = onBack,
        onEditar = { editar = true },
        tareas = acciones,
        hoy = hoy,
        onToggle = { vm.alternarTarea(it) },
        onEditarTarea = { tarea = it },
        onNuevaTarea = { tarea = Tarea(titulo = "", fechaRegistro = hoy, categoria = o.categoria, objetivoId = o.id, prioridad = 1) }
    ) {
        Progreso(avance)
        Text(
            if (acciones.isEmpty()) "${(avance * 100).roundToInt()}% (avance manual)"
            else "${(avance * 100).roundToInt()}% · calculado con ${acciones.size} acciones",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
        )
        LineaInfo("Descripción", o.descripcion)
        LineaInfo("Motivo", o.motivo)
        LineaInfo("Fecha objetivo", o.fechaObjetivo?.let { Fmt.larga(it) } ?: "")
        LineaInfo("Acciones necesarias", o.acciones)
        LineaInfo("Indicador de progreso", o.indicador)
        LineaInfo("Categoría", o.categoria)
        o.fechaLogro?.let { LineaInfo("Logrado", Fmt.larga(it)) }
    }

    if (editar) ObjetivoDialogo(o, { vm.guardar(it) }, { vm.borrar(it); onBack() }, { editar = false })
    tarea?.let { t -> TareaDialogo(t, proyectos, objetivos, { vm.guardar(it) }, { vm.borrar(it) }, { tarea = null }) }
}

@Composable
fun ObjetivoDialogo(inicial: Objetivo, onGuardar: (Objetivo) -> Unit, onBorrar: (Objetivo) -> Unit, onDismiss: () -> Unit) {
    var titulo by remember { mutableStateOf(inicial.titulo) }
    var descripcion by remember { mutableStateOf(inicial.descripcion) }
    var motivo by remember { mutableStateOf(inicial.motivo) }
    var plazo by remember { mutableStateOf(inicial.plazo) }
    var categoria by remember { mutableStateOf(inicial.categoria) }
    var fecha by remember { mutableStateOf(inicial.fechaObjetivo) }
    var acciones by remember { mutableStateOf(inicial.acciones) }
    var indicador by remember { mutableStateOf(inicial.indicador) }
    var progreso by remember { mutableFloatStateOf(inicial.progreso.toFloat()) }
    var estado by remember { mutableStateOf(inicial.estado) }

    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nuevo objetivo" else "Editar objetivo",
        onDismiss = onDismiss,
        puedeGuardar = titulo.isNotBlank(),
        onGuardar = {
            onGuardar(
                inicial.copy(
                    titulo = titulo.trim(), descripcion = descripcion.trim(), motivo = motivo.trim(),
                    plazo = plazo, categoria = categoria, fechaObjetivo = fecha, acciones = acciones.trim(),
                    indicador = indicador.trim(), progreso = progreso.roundToInt(), estado = estado
                )
            )
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(titulo, { titulo = it }, "Objetivo")
        Campo(descripcion, { descripcion = it }, "Descripción", unaLinea = false)
        Campo(motivo, { motivo = it }, "¿Por qué es importante?", unaLinea = false)
        Subtitulo("Plazo")
        ChipsSelector(Cat.plazos, plazo, { plazo = it })
        OpcionSelector("Área", Cat.categorias, categoria, { categoria = it })
        CampoFecha("Fecha objetivo", fecha, { fecha = it }, opcional = true)
        Campo(acciones, { acciones = it }, "Acciones necesarias", unaLinea = false)
        Campo(indicador, { indicador = it }, "Indicador de progreso (ej. 3 entrevistas al mes)")
        Subtitulo("Avance manual: ${progreso.roundToInt()}%")
        Slider(value = progreso, onValueChange = { progreso = it }, valueRange = 0f..100f, steps = 19)
        Text(
            "Si agregas acciones (tareas) al objetivo, el avance se calcula solo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Subtitulo("Estado")
        ChipsSelector(Cat.estadosObjetivo, estado, { estado = it })
    }
}
