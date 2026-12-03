package com.kevs.task.ui.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.ui.tareas.TareaDialogo
import com.kevs.task.ui.tareas.TareaFila
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel
import java.time.YearMonth

@Composable
fun AgendaScreen(vm: KevsViewModel) {
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val recordatorios by vm.recordatorios.collectAsStateWithLifecycle()
    val tareas by vm.tareas.collectAsStateWithLifecycle()
    val ideas by vm.ideas.collectAsStateWithLifecycle()
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val objetivos by vm.objetivos.collectAsStateWithLifecycle()
    val hoy = Fmt.hoy()

    var pestana by rememberSaveable { mutableStateOf("Calendario") }
    var seleccionado by rememberSaveable { mutableLongStateOf(hoy) }
    var mesTexto by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val mes = YearMonth.parse(mesTexto)

    var evento by remember { mutableStateOf<Evento?>(null) }
    var recordatorio by remember { mutableStateOf<Recordatorio?>(null) }
    var hecho by remember { mutableStateOf<Recordatorio?>(null) }
    var tarea by remember { mutableStateOf<Tarea?>(null) }
    var menu by remember { mutableStateOf(false) }

    val activos = eventos.filter { it.estado != "Cancelado" }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Agenda", Fmt.larga(seleccionado)) {
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.Add, "Agregar") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Evento") }, onClick = {
                        menu = false; evento = Evento(titulo = "", fecha = seleccionado)
                    })
                    DropdownMenuItem(text = { Text("Recordatorio o pago") }, onClick = {
                        menu = false; recordatorio = Recordatorio(titulo = "", proximaFecha = seleccionado)
                    })
                }
            }
        }
        Pestanas(listOf("Calendario", "Pagos y recordatorios"), pestana) { pestana = it }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (pestana == "Calendario") {
                item {
                    Tarjeta {
                        CalendarioMes(
                            mes = mes,
                            hoy = hoy,
                            seleccionado = seleccionado,
                            marca = { dia ->
                                val evs = activos.filter { it.ocurreEn(dia) }
                                when {
                                    evs.any { it.importancia == "Alta" } -> 2
                                    evs.isNotEmpty() || recordatorios.any { it.ocurreEn(dia) } -> 1
                                    else -> 0
                                }
                            },
                            onSelect = { seleccionado = it },
                            onCambiarMes = { mesTexto = it.toString() }
                        )
                    }
                }
                val delDia = eventos.filter { it.ocurreEn(seleccionado) }.sortedBy { it.horaInicio ?: -1 }
                val recDia = recordatorios.filter { it.ocurreEn(seleccionado) }
                val tarDia = tareas.filter { !it.completada && (it.fechaLimite == seleccionado || it.fechaPlaneada == seleccionado) }
                val ideasDia = ideas.filter { it.fechaProgramada == seleccionado && it.etapa != "Descartada" }

                item {
                    Seccion(Fmt.relativa(seleccionado), accion = "Agregar evento", onAccion = { evento = Evento(titulo = "", fecha = seleccionado) }) {
                        if (delDia.isEmpty() && recDia.isEmpty() && tarDia.isEmpty() && ideasDia.isEmpty()) Vacio("Día libre.")
                        delDia.forEach { e ->
                            EventoFila(e, conflictos(e.copy(fecha = seleccionado), eventos).isNotEmpty() && e.estado != "Cancelado", { evento = e })
                        }
                        if (recDia.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp)); Subtitulo("Pagos y recordatorios")
                            recDia.forEach { r ->
                                RecordatorioFila(r, hoy, onHecho = { hecho = r }, onClick = { recordatorio = r })
                            }
                        }
                        if (tarDia.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp)); Subtitulo("Tareas")
                            tarDia.forEach { t -> TareaFila(t, hoy, { vm.alternarTarea(t) }, { tarea = t }) }
                        }
                        if (ideasDia.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp)); Subtitulo("Publicaciones programadas")
                            ideasDia.forEach { i -> Text("• ${i.titulo} (${i.etapa})", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
                val proximos = activos.mapNotNull { e -> e.proximaOcurrencia(hoy)?.let { e to it } }
                    .filter { it.second in hoy..(hoy + 30) && it.second != seleccionado }
                    .sortedWith(compareBy({ it.second }, { it.first.horaInicio ?: -1 }))
                    .take(10)
                item {
                    Seccion("Próximos 30 días") {
                        if (proximos.isEmpty()) Vacio("Sin eventos próximos.")
                        proximos.forEach { (e, dia) -> EventoFila(e, false, { evento = e }, mostrarFecha = dia) }
                    }
                }
            } else {
                val activosR = recordatorios.filter { it.activo }.sortedBy { it.proximaFecha }
                val vencidos = activosR.filter { it.proximaFecha < hoy }
                val proximosR = activosR.filter { it.proximaFecha >= hoy }
                val historial = recordatorios.filter { !it.activo }.sortedByDescending { it.ultimaVez ?: 0L }
                val totalMes = activosR.filter { it.proximaFecha in hoy..(hoy + 30) }.sumOf { it.monto ?: 0.0 }

                item {
                    TarjetaHeroe("Por pagar en 30 días", Fmt.dinero(totalMes)) {
                        Spacer(Modifier.height(12.dp))
                        Row {
                            DatoHeroe("Vencidos", vencidos.size.toString(), Modifier.weight(1f))
                            DatoHeroe("Próximos", proximosR.size.toString(), Modifier.weight(1f))
                            DatoHeroe("Recurrentes", activosR.count { it.recurrencia != "Única" }.toString(), Modifier.weight(1f))
                        }
                    }
                }
                if (vencidos.isNotEmpty()) item {
                    Seccion("Vencidos") {
                        vencidos.forEach { r -> RecordatorioFila(r, hoy, { hecho = r }, { recordatorio = r }) }
                    }
                }
                item {
                    Seccion("Próximos", accion = "Agregar", onAccion = { recordatorio = Recordatorio(titulo = "", proximaFecha = hoy) }) {
                        if (proximosR.isEmpty()) Vacio("Registra pagos de servicios, suscripciones, trámites o depósitos.")
                        proximosR.forEach { r -> RecordatorioFila(r, hoy, { hecho = r }, { recordatorio = r }) }
                    }
                }
                if (historial.isNotEmpty()) item {
                    Seccion("Historial") {
                        historial.take(30).forEach { r -> RecordatorioFila(r, hoy, {}, { recordatorio = r }) }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    evento?.let { e -> EventoDialogo(e, eventos, { vm.guardar(it) }, { vm.borrar(it) }, { evento = null }) }
    recordatorio?.let { r -> RecordatorioDialogo(r, { vm.guardar(it) }, { vm.borrar(it) }, { recordatorio = null }) }
    hecho?.let { r -> HechoDialogo(r, { gasto -> vm.marcarHecho(r, gasto) }, { hecho = null }) }
    tarea?.let { t -> TareaDialogo(t, proyectos, objetivos, { vm.guardar(it) }, { vm.borrar(it) }, { tarea = null }) }
}

/** Calendario mensual. marca(dia): 0 nada, 1 con actividades, 2 con algo importante. */
@Composable
fun CalendarioMes(
    mes: YearMonth,
    hoy: Long,
    seleccionado: Long,
    marca: (Long) -> Int,
    onSelect: (Long) -> Unit,
    onCambiarMes: (YearMonth) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onCambiarMes(mes.minusMonths(1)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mes anterior")
            }
            Text(
                Fmt.mes(mes),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        onCambiarMes(YearMonth.now())
                        onSelect(hoy)
                    },
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = { onCambiarMes(mes.plusMonths(1)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Mes siguiente")
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Cat.diasCortos.forEach { d ->
                Text(
                    d,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        val primero = mes.atDay(1)
        val desfase = primero.dayOfWeek.value - 1
        val totalDias = mes.lengthOfMonth()
        val filas = (desfase + totalDias + 6) / 7
        for (f in 0 until filas) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val n = f * 7 + c - desfase + 1
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (n in 1..totalDias) {
                            val dia = mes.atDay(n).toEpochDay()
                            val esSel = dia == seleccionado
                            val esHoy = dia == hoy
                            val m = marca(dia)
                            Column(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (esSel) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .then(
                                        if (esHoy && !esSel) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { onSelect(dia) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    n.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (esHoy) FontWeight.Bold else FontWeight.Normal,
                                    color = if (esSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Box(
                                    Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                m == 0 -> Color.Transparent
                                                esSel -> MaterialTheme.colorScheme.onPrimary
                                                m == 2 -> MaterialTheme.colorScheme.tertiary
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
