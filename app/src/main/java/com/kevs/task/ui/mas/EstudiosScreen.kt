package com.kevs.task.ui.mas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.ui.agenda.EventoDialogo
import com.kevs.task.ui.agenda.EventoFila
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel
import kotlin.math.roundToInt

@Composable
fun EstudiosScreen(vm: KevsViewModel, onBack: () -> Unit) {
    val cursos by vm.cursos.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val tareas by vm.tareas.collectAsStateWithLifecycle()
    val hoy = Fmt.hoy()
    var filtro by rememberSaveable { mutableStateOf("En proceso") }
    var editando by remember { mutableStateOf<Curso?>(null) }
    var evento by remember { mutableStateOf<Evento?>(null) }

    val areas = setOf("Estudios", "Trabajo")
    val proximas = eventos
        .filter { it.categoria in areas && it.estado != "Cancelado" }
        .mapNotNull { e -> e.proximaOcurrencia(hoy)?.takeIf { it <= hoy + 30 }?.let { e to it } }
        .sortedBy { it.second }
    val pendientesArea = tareas.count { !it.completada && it.categoria in areas }
    val lista = cursos.filter { it.estado == filtro }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Estudios y trabajo", onBack = onBack) {
            IconButton(onClick = { editando = Curso(nombre = "", estado = filtro) }) { Icon(Icons.Filled.Add, "Nuevo") }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Seccion("Próximas entregas, exámenes y entrevistas") {
                    if (proximas.isEmpty()) {
                        Vacio("Registra exámenes, entregas o entrevistas en la Agenda con categoría Estudios o Trabajo y aparecerán aquí.")
                    }
                    proximas.forEach { (e, dia) -> EventoFila(e, false, { evento = e }, mostrarFecha = dia) }
                    if (pendientesArea > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "$pendientesArea tareas pendientes de estudios y trabajo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                ChipsSelector(
                    Cat.estadosCurso.map { e -> "$e (${cursos.count { it.estado == e }})" },
                    "$filtro (${lista.size})",
                    { filtro = it.substringBefore(" (") }
                )
            }
            if (lista.isEmpty()) item {
                Vacio(
                    when (filtro) {
                        "Quiero hacer" -> "Anota cursos, certificaciones o idiomas que te gustaría estudiar."
                        "Terminado" -> "Aquí quedarán tus cursos terminados."
                        else -> "Sin cursos en proceso."
                    }
                )
            }
            items(lista, key = { it.id }) { c ->
                Tarjeta(onClick = { editando = c }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoCirculo(Icons.Outlined.School, tamano = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(c.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Etiqueta(c.tipo)
                    }
                    if (c.plataforma.isNotBlank()) {
                        Text(c.plataforma, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (c.estado != "Quiero hacer") {
                        Spacer(Modifier.height(10.dp))
                        Progreso(c.progreso / 100f)
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        buildList {
                            if (c.estado != "Quiero hacer") add("${c.progreso}%")
                            c.fechaInicio?.let { add("Inicio ${Fmt.corta(it)}") }
                            c.fechaFin?.let { add((if (c.estado == "Terminado") "Terminado " else "Termina ") + Fmt.corta(it)) }
                        }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    editando?.let { c -> CursoDialogo(c, { vm.guardar(it) }, { vm.borrar(it) }, { editando = null }) }
    evento?.let { e -> EventoDialogo(e, eventos, { vm.guardar(it) }, { vm.borrar(it) }, { evento = null }) }
}

@Composable
private fun CursoDialogo(inicial: Curso, onGuardar: (Curso) -> Unit, onBorrar: (Curso) -> Unit, onDismiss: () -> Unit) {
    var nombre by remember { mutableStateOf(inicial.nombre) }
    var tipo by remember { mutableStateOf(inicial.tipo) }
    var plataforma by remember { mutableStateOf(inicial.plataforma) }
    var estado by remember { mutableStateOf(inicial.estado) }
    var progreso by remember { mutableFloatStateOf(inicial.progreso.toFloat()) }
    var inicio by remember { mutableStateOf(inicial.fechaInicio) }
    var fin by remember { mutableStateOf(inicial.fechaFin) }
    var notas by remember { mutableStateOf(inicial.notas) }

    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nuevo curso o meta de aprendizaje" else "Editar",
        onDismiss = onDismiss,
        puedeGuardar = nombre.isNotBlank(),
        onGuardar = {
            onGuardar(
                inicial.copy(
                    nombre = nombre.trim(), tipo = tipo, plataforma = plataforma.trim(), estado = estado,
                    progreso = progreso.roundToInt(), fechaInicio = inicio, fechaFin = fin, notas = notas.trim()
                )
            )
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(nombre, { nombre = it }, "Nombre")
        OpcionSelector("Tipo", Cat.tiposCurso, tipo, { tipo = it })
        Campo(plataforma, { plataforma = it }, "Plataforma o institución")
        Subtitulo("Estado")
        ChipsSelector(Cat.estadosCurso, estado, { estado = it })
        if (estado == "En proceso") {
            Subtitulo("Avance: ${progreso.roundToInt()}%")
            Slider(value = progreso, onValueChange = { progreso = it }, valueRange = 0f..100f, steps = 19)
        }
        CampoFecha("Fecha de inicio", inicio, { inicio = it }, opcional = true)
        CampoFecha(if (estado == "Terminado") "Fecha de término" else "Fecha estimada de término", fin, { fin = it }, opcional = true)
        Campo(notas, { notas = it }, "Notas", unaLinea = false)
    }
}
