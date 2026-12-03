package com.kevs.task.ui.hoy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.Ajustes
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.ui.agenda.EventoDialogo
import com.kevs.task.ui.agenda.EventoFila
import com.kevs.task.ui.agenda.HechoDialogo
import com.kevs.task.ui.agenda.RecordatorioDialogo
import com.kevs.task.ui.agenda.RecordatorioFila
import com.kevs.task.ui.finanzas.entre
import com.kevs.task.ui.finanzas.gastos
import com.kevs.task.ui.finanzas.ingresos
import com.kevs.task.ui.mas.EntrenamientoDialogo
import com.kevs.task.ui.tareas.TareaDialogo
import com.kevs.task.ui.tareas.TareaFila
import com.kevs.task.ui.theme.Tonos
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel
import java.time.LocalTime
import java.time.YearMonth

/** Pantalla principal: el reporte diario con todo lo que importa hoy. */
@Composable
fun HoyScreen(vm: KevsViewModel, ajustes: Ajustes, onIr: (String) -> Unit) {
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val tareas by vm.tareas.collectAsStateWithLifecycle()
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val objetivos by vm.objetivos.collectAsStateWithLifecycle()
    val recordatorios by vm.recordatorios.collectAsStateWithLifecycle()
    val habitos by vm.habitos.collectAsStateWithLifecycle()
    val registros by vm.registrosHabito.collectAsStateWithLifecycle()
    val rutinas by vm.rutinas.collectAsStateWithLifecycle()
    val entrenos by vm.entrenamientos.collectAsStateWithLifecycle()
    val movimientos by vm.movimientos.collectAsStateWithLifecycle()

    var tarea by remember { mutableStateOf<Tarea?>(null) }
    var evento by remember { mutableStateOf<Evento?>(null) }
    var recordatorio by remember { mutableStateOf<Recordatorio?>(null) }
    var hecho by remember { mutableStateOf<Recordatorio?>(null) }
    var entreno by remember { mutableStateOf<Entrenamiento?>(null) }

    val hoy = Fmt.hoy()
    val eventosHoy = eventos.filter { it.estado != "Cancelado" && it.ocurreEn(hoy) }.sortedBy { it.horaInicio ?: -1 }
    val pendientes = tareas.filter { !it.completada }
    val vencidas = pendientes.filter { it.vencida(hoy) }
    val deHoy = pendientes.filter { !it.vencida(hoy) && (it.fechaLimite == hoy || it.fechaPlaneada == hoy) }
    val importantes = pendientes.filter { it !in deHoy && !it.vencida(hoy) && it.prioridad == 0 }
    val prioridades = (deHoy + importantes).sortedWith(compareBy({ it.prioridad }, { it.fechaLimite ?: Long.MAX_VALUE }))
    val carga = deHoy.sumOf { it.minutosEstimados ?: 30 } + eventosHoy.sumOf { e ->
        val i = e.horaInicio; val f = e.horaFin
        if (i != null && f != null && f > i) f - i else 0
    }
    val sobrecarga = deHoy.size > ajustes.limiteTareas || carga > ajustes.minutosDia + 120
    val pagos = recordatorios.filter { it.activo && it.proximaFecha <= hoy + 3 }
    val proximas = eventos
        .filter { it.estado != "Cancelado" && it.importancia == "Alta" }
        .mapNotNull { e -> e.proximaOcurrencia(hoy + 1)?.takeIf { it <= hoy + 14 }?.let { e to it } }
        .sortedBy { it.second }
    val habitosActivos = habitos.filter { it.activo }
    val diaSemana = Fmt.dia(hoy).dayOfWeek.value
    val rutinasHoy = rutinas.filter { diaSemana in it.diasLista() }
    val entrenoHoy = entrenos.filter { it.fecha == hoy }
    val mes = YearMonth.now()
    val movMes = movimientos.entre(mes.atDay(1).toEpochDay(), mes.atEndOfMonth().toEpochDay())

    val saludo = when (LocalTime.now().hour) {
        in 5..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }

    Column(Modifier.fillMaxSize()) {
        Encabezado(
            titulo = if (ajustes.nombre.isNotBlank()) "$saludo, ${ajustes.nombre}" else saludo,
            subtitulo = Fmt.larga(hoy)
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Resumen del día
            item {
                val hechasHoy = tareas.count { it.completada && it.fechaCompletada == hoy }
                val totalHoy = deHoy.size + hechasHoy
                val habitosHechos = habitosActivos.count { h -> registros.any { it.habitoId == h.id && it.fecha == hoy } }
                TarjetaHeroe(
                    "Progreso de hoy",
                    if (totalHoy == 0) "Día libre de tareas" else "$hechasHoy de $totalHoy tareas",
                    subtitulo = if (totalHoy > 0 && hechasHoy == totalHoy) "¡Todo listo por hoy!" else null
                ) {
                    if (totalHoy > 0) {
                        Spacer(Modifier.height(10.dp))
                        ProgresoHeroe(hechasHoy.toFloat() / totalHoy)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row {
                        DatoHeroe("Eventos", eventosHoy.size.toString(), Modifier.weight(1f))
                        DatoHeroe("Vencidas", vencidas.size.toString(), Modifier.weight(1f))
                        DatoHeroe("Hábitos", "$habitosHechos/${habitosActivos.size}", Modifier.weight(1f))
                        DatoHeroe("Carga", Fmt.duracion(carga), Modifier.weight(1f))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth()) {
                    AccionRapida("Tarea", Icons.Outlined.TaskAlt, Modifier.weight(1f)) {
                        tarea = Tarea(titulo = "", fechaRegistro = hoy, fechaPlaneada = hoy)
                    }
                    AccionRapida("Evento", Icons.Outlined.Event, Modifier.weight(1f)) { evento = Evento(titulo = "", fecha = hoy) }
                    AccionRapida("Entreno", Icons.Outlined.FitnessCenter, Modifier.weight(1f)) { entreno = Entrenamiento(fecha = hoy) }
                    AccionRapida("Reportes", Icons.Outlined.Insights, Modifier.weight(1f)) { onIr("reportes") }
                }
            }

            if (sobrecarga) item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Día sobrecargado", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(
                                "Tienes ${deHoy.size} tareas y ~${Fmt.duracion(carga)} de trabajo. Reparte lo que no sea urgente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        TextButton(onClick = { onIr("tareas") }) { Text("Organizar") }
                    }
                }
            }

            if (vencidas.isNotEmpty()) item {
                Seccion("Vencidas (${vencidas.size})", accion = "Pasar a hoy", onAccion = {
                    vm.reprogramar(vencidas, hoy)
                }) {
                    vencidas.sortedBy { it.fechaLimite ?: 0L }.take(5).forEach { t ->
                        TareaFila(t, hoy, { vm.alternarTarea(t) }, { tarea = t })
                    }
                    if (vencidas.size > 5) Vacio("y ${vencidas.size - 5} más…")
                }
            }

            item {
                Seccion("Agenda de hoy", accion = "Agregar", onAccion = { evento = Evento(titulo = "", fecha = hoy) }) {
                    if (eventosHoy.isEmpty()) Vacio("Sin compromisos en el calendario.")
                    eventosHoy.forEach { e ->
                        EventoFila(e, conflictos(e.copy(fecha = hoy), eventos).isNotEmpty(), { evento = e })
                    }
                }
            }

            item {
                Seccion("Prioridades del día", accion = "Agregar", onAccion = { tarea = Tarea(titulo = "", fechaRegistro = hoy, fechaPlaneada = hoy) }) {
                    if (prioridades.isEmpty()) Vacio("Nada urgente para hoy. Buen momento para avanzar en tus proyectos u objetivos.")
                    prioridades.forEach { t -> TareaFila(t, hoy, { vm.alternarTarea(t) }, { tarea = t }) }
                }
            }

            if (pagos.isNotEmpty()) item {
                Seccion("Pagos y recordatorios", accion = "Ver todos", onAccion = { onIr("agenda") }) {
                    pagos.forEach { r -> RecordatorioFila(r, hoy, { hecho = r }, { recordatorio = r }) }
                }
            }

            if (habitosActivos.isNotEmpty()) item {
                Seccion("Hábitos de hoy", accion = "Ver semana", onAccion = { onIr("habitos") }) {
                    habitosActivos.forEach { h ->
                        val marcado = registros.any { it.habitoId == h.id && it.fecha == hoy }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { vm.alternarHabito(h.id, hoy, marcado) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = marcado, onCheckedChange = { vm.alternarHabito(h.id, hoy, marcado) })
                            Text(h.nombre, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            item {
                Seccion("Entrenamiento", accion = "Registrar", onAccion = { entreno = Entrenamiento(fecha = hoy) }) {
                    when {
                        entrenoHoy.isNotEmpty() -> entrenoHoy.forEach { e ->
                            Text(
                                "✓ ${e.rutina.ifBlank { e.tipo }}" + (e.duracionMin?.let { " · ${Fmt.duracion(it)}" } ?: ""),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        rutinasHoy.isNotEmpty() -> rutinasHoy.forEach { r ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Hoy toca: ${r.nombre}", style = MaterialTheme.typography.bodyLarge)
                                    if (eventosHoy.any { it.horaInicio != null }) {
                                        Text(
                                            "Acomódalo entre tus compromisos de hoy.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(onClick = { entreno = Entrenamiento(fecha = hoy, rutina = r.nombre) }) { Text("Hecho") }
                            }
                        }
                        rutinas.isEmpty() -> Vacio("Crea tus rutinas en Más › Salud y gimnasio.")
                        else -> Vacio("Hoy no tienes rutina asignada: día de descanso o recuperación.")
                    }
                }
            }

            if (proximas.isNotEmpty()) item {
                Seccion("Se aproxima (14 días)") {
                    proximas.take(6).forEach { (e, dia) -> EventoFila(e, false, { evento = e }, mostrarFecha = dia) }
                }
            }

            item {
                Seccion("Finanzas de ${Fmt.mesSolo(mes).lowercase()}", accion = "Ver", onAccion = { onIr("finanzas") }) {
                    val ing = movMes.ingresos(); val gas = movMes.gastos()
                    Row {
                        Dato("Ingresos", Fmt.dinero(ing), Modifier.weight(1f), Tonos.ingreso())
                        Dato("Gastos", Fmt.dinero(gas), Modifier.weight(1f), Tonos.gasto())
                        Dato("Balance", Fmt.dinero(ing - gas), Modifier.weight(1f))
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    tarea?.let { t -> TareaDialogo(t, proyectos, objetivos, { vm.guardar(it) }, { vm.borrar(it) }, { tarea = null }) }
    evento?.let { e -> EventoDialogo(e, eventos, { vm.guardar(it) }, { vm.borrar(it) }, { evento = null }) }
    recordatorio?.let { r -> RecordatorioDialogo(r, { vm.guardar(it) }, { vm.borrar(it) }, { recordatorio = null }) }
    hecho?.let { r -> HechoDialogo(r, { g -> vm.marcarHecho(r, g) }, { hecho = null }) }
    entreno?.let { e -> EntrenamientoDialogo(e, rutinas, { vm.guardar(it) }, { vm.borrar(it) }, { entreno = null }) }
}
