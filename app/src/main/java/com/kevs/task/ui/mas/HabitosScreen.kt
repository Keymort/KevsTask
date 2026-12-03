package com.kevs.task.ui.mas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Autorenew
import com.kevs.task.ui.theme.Tonos
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel

/** Lunes de la semana que contiene el día indicado. */
fun lunesDe(dia: Long): Long = dia - (Fmt.dia(dia).dayOfWeek.value - 1)

/** Días seguidos cumplidos hasta hoy (si hoy aún no se marca, cuenta desde ayer). */
fun racha(marcados: Set<Long>, hoy: Long): Int {
    var d = if (hoy in marcados) hoy else hoy - 1
    var n = 0
    while (d in marcados) { n++; d-- }
    return n
}

@Composable
fun HabitosScreen(vm: KevsViewModel, onBack: () -> Unit) {
    val habitos by vm.habitos.collectAsStateWithLifecycle()
    val registros by vm.registrosHabito.collectAsStateWithLifecycle()
    val hoy = Fmt.hoy()
    var lunes by rememberSaveable { mutableLongStateOf(lunesDe(hoy)) }
    var editando by remember { mutableStateOf<Habito?>(null) }
    var verInactivos by remember { mutableStateOf(false) }

    val activos = habitos.filter { it.activo }
    val semana = lunes..(lunes + 6)
    val cumplidos = activos.sumOf { h -> registros.count { it.habitoId == h.id && it.fecha in semana } }
    val metaTotal = activos.sumOf { it.metaSemanal }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Hábitos", "Semana del ${Fmt.corta(lunes)} al ${Fmt.corta(lunes + 6)}", onBack = onBack) {
            IconButton(onClick = { editando = Habito(nombre = "", creado = hoy) }) { Icon(Icons.Filled.Add, "Nuevo hábito") }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                val pct = if (metaTotal > 0) (cumplidos * 100 / metaTotal).coerceAtMost(100) else 0
                TarjetaHeroe("Cumplimiento semanal", "$pct%", subtitulo = "$cumplidos de $metaTotal días cumplidos") {
                    Spacer(Modifier.height(10.dp))
                    ProgresoHeroe(pct / 100f)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { lunes -= 7 }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Semana anterior") }
                        Text(
                            if (lunes == lunesDe(hoy)) "Esta semana" else "Semana del ${Fmt.corta(lunes)}",
                            style = MaterialTheme.typography.labelLarge, color = androidx.compose.ui.graphics.Color.White,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { lunes += 7 }, enabled = lunes + 7 <= hoy) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Semana siguiente")
                        }
                    }
                }
            }
            if (activos.isEmpty()) item {
                Vacio("Agrega hábitos como levantarte temprano, dormir 8 h, estudiar, practicar inglés, leer, meditar u ordenar tu espacio.")
            }
            items(activos, key = { it.id }) { h ->
                val marcados = registros.filter { it.habitoId == h.id }.map { it.fecha }.toSet()
                HabitoTarjeta(h, marcados, lunes, hoy,
                    onToggle = { dia -> vm.alternarHabito(h.id, dia, dia in marcados) },
                    onEditar = { editando = h })
            }
            val inactivos = habitos.filter { !it.activo }
            if (inactivos.isNotEmpty()) item {
                TextButton(onClick = { verInactivos = !verInactivos }) {
                    Text(if (verInactivos) "Ocultar hábitos pausados" else "Ver hábitos pausados (${inactivos.size})")
                }
            }
            if (verInactivos) items(inactivos, key = { "i${it.id}" }) { h ->
                Tarjeta(onClick = { editando = h }) {
                    Text(h.nombre, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Pausado", style = MaterialTheme.typography.bodySmall)
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    editando?.let { h -> HabitoDialogo(h, { vm.guardar(it) }, { vm.borrar(it) }, { editando = null }) }
}

@Composable
private fun HabitoTarjeta(h: Habito, marcados: Set<Long>, lunes: Long, hoy: Long, onToggle: (Long) -> Unit, onEditar: () -> Unit) {
    val enSemana = (lunes..lunes + 6).count { it in marcados }
    val r = racha(marcados, hoy)
    Tarjeta(onClick = onEditar) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoCirculo(Icons.Outlined.Autorenew, if (enSemana >= h.metaSemanal) Tonos.ingreso() else MaterialTheme.colorScheme.primary, 36.dp)
            Spacer(Modifier.width(12.dp))
            Text(h.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                "$enSemana/${h.metaSemanal}",
                style = MaterialTheme.typography.titleSmall,
                color = if (enSemana >= h.metaSemanal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in 0..6) {
                val dia = lunes + i
                val hecho = dia in marcados
                val futuro = dia > hoy
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Cat.diasCortos[i], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (hecho) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .border(
                                1.dp,
                                when {
                                    hecho -> MaterialTheme.colorScheme.primary
                                    dia == hoy -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                                CircleShape
                            )
                            .clickable(enabled = !futuro) { onToggle(dia) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            Fmt.dia(dia).dayOfMonth.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                hecho -> MaterialTheme.colorScheme.onPrimary
                                futuro -> MaterialTheme.colorScheme.outline
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
        if (r > 1) {
            Spacer(Modifier.height(8.dp))
            Text("Racha actual: $r días seguidos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

@Composable
private fun HabitoDialogo(inicial: Habito, onGuardar: (Habito) -> Unit, onBorrar: (Habito) -> Unit, onDismiss: () -> Unit) {
    var nombre by remember { mutableStateOf(inicial.nombre) }
    var meta by remember { mutableIntStateOf(inicial.metaSemanal) }
    var activo by remember { mutableStateOf(inicial.activo) }
    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nuevo hábito" else "Editar hábito",
        onDismiss = onDismiss,
        puedeGuardar = nombre.isNotBlank(),
        onGuardar = { onGuardar(inicial.copy(nombre = nombre.trim(), metaSemanal = meta, activo = activo)); onDismiss() },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(nombre, { nombre = it }, "Hábito (ej. Practicar inglés 20 min)")
        Subtitulo("Objetivo: días por semana")
        ChipsSelector((1..7).map { it.toString() }, meta.toString(), { meta = it.toInt() })
        if (inicial.id != 0L) Interruptor("Activo", activo) { activo = it }
    }
}
