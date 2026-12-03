package com.kevs.task.ui.mas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.ui.finanzas.PorCategoria
import com.kevs.task.ui.finanzas.comparacion
import com.kevs.task.ui.finanzas.entre
import com.kevs.task.ui.finanzas.gastos
import com.kevs.task.ui.finanzas.ingresos
import com.kevs.task.ui.theme.Tonos
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel
import java.time.LocalDate
import java.time.YearMonth

private data class Periodo(val desde: Long, val hasta: Long, val nombre: String, val anterior: Periodo?, val siguiente: Periodo?)

/** Calcula el periodo (semana, mes o año) desplazado `n` veces desde hoy. */
private fun periodo(tipo: String, n: Int, incluirVecinos: Boolean = true): Periodo {
    val hoy = LocalDate.now()
    val (desde, hasta, nombre) = when (tipo) {
        "Semana" -> {
            val l = LocalDate.ofEpochDay(lunesDe(hoy.toEpochDay())).plusWeeks(n.toLong())
            Triple(l, l.plusDays(6), "Semana del ${Fmt.corta(l.toEpochDay())} al ${Fmt.corta(l.plusDays(6).toEpochDay())}")
        }
        "Mes" -> {
            val m = YearMonth.now().plusMonths(n.toLong())
            Triple(m.atDay(1), m.atEndOfMonth(), Fmt.mes(m))
        }
        else -> {
            val y = hoy.year + n
            Triple(LocalDate.of(y, 1, 1), LocalDate.of(y, 12, 31), "Año $y")
        }
    }
    return Periodo(
        desde.toEpochDay(), hasta.toEpochDay(), nombre,
        if (incluirVecinos) periodo(tipo, n - 1, false) else null,
        if (incluirVecinos) periodo(tipo, n + 1, false) else null
    )
}

@Composable
fun ReportesScreen(vm: KevsViewModel, onBack: () -> Unit) {
    val tareas by vm.tareas.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val movimientos by vm.movimientos.collectAsStateWithLifecycle()
    val metas by vm.metas.collectAsStateWithLifecycle()
    val habitos by vm.habitos.collectAsStateWithLifecycle()
    val registros by vm.registrosHabito.collectAsStateWithLifecycle()
    val objetivos by vm.objetivos.collectAsStateWithLifecycle()
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val cursos by vm.cursos.collectAsStateWithLifecycle()
    val ideas by vm.ideas.collectAsStateWithLifecycle()
    val entrenos by vm.entrenamientos.collectAsStateWithLifecycle()
    val recordatorios by vm.recordatorios.collectAsStateWithLifecycle()

    var tipo by rememberSaveable { mutableStateOf("Semana") }
    var desplazamiento by rememberSaveable { mutableIntStateOf(0) }
    val p = periodo(tipo, desplazamiento)
    val rango = p.desde..p.hasta
    val hoy = Fmt.hoy()
    val dias = (p.hasta - p.desde + 1).toInt()

    // --- Cálculos ---
    val completadas = tareas.filter { it.completada && (it.fechaCompletada ?: -1L) in rango }
    val pendientes = tareas.filter { !it.completada }
    val vencidas = pendientes.filter { it.vencida(hoy) }
    val eventosPeriodo = eventos.filter { e -> e.estado != "Cancelado" && (p.desde..minOf(p.hasta, p.desde + 400)).any { e.ocurreEn(it) } }
    val movs = movimientos.entre(p.desde, p.hasta)
    val movsAnt = p.anterior?.let { movimientos.entre(it.desde, it.hasta) } ?: emptyList()
    val entrenosP = entrenos.filter { it.fecha in rango && it.tipo != "Descanso" }
    val hastaHabitos = minOf(p.hasta, hoy)
    val diasTranscurridos = (hastaHabitos - p.desde + 1).coerceAtLeast(0).toInt()
    val habitosStats = habitos.filter { it.activo }.map { h ->
        val hechos = registros.count { it.habitoId == h.id && it.fecha in rango }
        val esperado = (h.metaSemanal * diasTranscurridos / 7.0).coerceAtLeast(if (diasTranscurridos > 0) 1.0 else 0.0)
        Triple(h, hechos, if (esperado > 0) (hechos / esperado).toFloat().coerceAtMost(1f) else 0f)
    }
    val objetivosLogrados = objetivos.filter { (it.fechaLogro ?: -1L) in rango }
    val proyectosTerminados = proyectos.filter { (it.fechaTerminado ?: -1L) in rango }
    val cursosTerminados = cursos.filter { it.estado == "Terminado" && (it.fechaFin ?: -1L) in rango }
    val publicadas = ideas.filter { it.etapa == "Publicada" && (it.fechaProgramada ?: -1L) in rango }

    val mejoras = buildList {
        habitosStats.filter { it.third < 0.6f && diasTranscurridos >= 3 }.forEach { add("Hábito \"${it.first.nombre}\" por debajo de tu meta (${(it.third * 100).toInt()}%).") }
        val g = movs.gastos(); val gA = movsAnt.gastos()
        if (gA > 0 && g > gA * 1.1) add("Tus gastos subieron ${((g - gA) / gA * 100).toInt()}% respecto al periodo anterior.")
        if (movs.ingresos() > 0 && g > movs.ingresos()) add("Gastaste más de lo que ingresaste en este periodo.")
        if (vencidas.isNotEmpty()) add("Tienes ${vencidas.size} tareas vencidas: reprográmalas o descártalas.")
        objetivos.filter { it.estado == "En progreso" && progresoObjetivo(it, tareas) == 0f }.take(3)
            .forEach { add("El objetivo \"${it.titulo}\" aún no tiene avance: define su primera acción.") }
        if (tipo == "Semana" && entrenosP.isEmpty() && desplazamiento <= 0) add("No registraste entrenamientos esta semana.")
        if (pendientes.size > 25) add("Acumulas ${pendientes.size} pendientes: considera depurar o pasar algunas a \"algún día\".")
    }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Reportes", onBack = onBack)
        Pestanas(listOf("Semana", "Mes", "Año"), tipo) { tipo = it; desplazamiento = 0 }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { desplazamiento-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Anterior") }
                    Text(p.nombre, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    IconButton(onClick = { desplazamiento++ }, enabled = desplazamiento < 0) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Siguiente")
                    }
                }
            }
            item {
                TarjetaHeroe(p.nombre, "${completadas.size} tareas completadas") {
                    Spacer(Modifier.height(12.dp))
                    Row {
                        DatoHeroe("Balance", Fmt.dinero(movs.ingresos() - movs.gastos()), Modifier.weight(1f))
                        DatoHeroe("Entrenos", entrenosP.size.toString(), Modifier.weight(1f))
                        DatoHeroe("Vencidas", vencidas.size.toString(), Modifier.weight(1f))
                    }
                }
            }
            item {
                Seccion("Resumen general") {
                    Row {
                        Dato("Tareas completadas", completadas.size.toString(), Modifier.weight(1f))
                        Dato("Eventos", eventosPeriodo.size.toString(), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row {
                        Dato("Pendientes acumuladas", pendientes.size.toString(), Modifier.weight(1f))
                        Dato("Vencidas", vencidas.size.toString(), Modifier.weight(1f),
                            if (vencidas.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row {
                        Dato("Entrenamientos", entrenosP.size.toString(), Modifier.weight(1f))
                        Dato("Publicaciones", publicadas.size.toString(), Modifier.weight(1f))
                    }
                }
            }
            item {
                val ing = movs.ingresos(); val gas = movs.gastos()
                Seccion("Finanzas") {
                    Row {
                        Dato("Ingresos", Fmt.dinero(ing), Modifier.weight(1f), Tonos.ingreso())
                        Dato("Gastos", Fmt.dinero(gas), Modifier.weight(1f), Tonos.gasto())
                        Dato("Balance", Fmt.dinero(ing - gas), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(comparacion("Gastos", gas, movsAnt.gastos()), style = MaterialTheme.typography.bodySmall)
                    Text(comparacion("Ingresos", ing, movsAnt.ingresos()), style = MaterialTheme.typography.bodySmall)
                    Text("Ahorro acumulado: ${Fmt.dinero(metas.sumOf { it.ahorrado })}", style = MaterialTheme.typography.bodySmall)
                    if (tipo == "Año") {
                        Spacer(Modifier.height(10.dp))
                        Subtitulo("Evolución mensual (gastos)")
                        val anio = Fmt.dia(p.desde).year
                        val porMes = (1..12).map { mm ->
                            val ym = YearMonth.of(anio, mm)
                            ym to movimientos.entre(ym.atDay(1).toEpochDay(), ym.atEndOfMonth().toEpochDay())
                        }
                        val maxG = porMes.maxOf { it.second.gastos() }.takeIf { it > 0 } ?: 1.0
                        porMes.filter { it.second.isNotEmpty() }.forEach { (ym, lista) ->
                            BarraValor(
                                Fmt.mesSolo(ym),
                                "${Fmt.dinero(lista.gastos())} · ingresos ${Fmt.dinero(lista.ingresos())}",
                                (lista.gastos() / maxG).toFloat(),
                                Tonos.gasto()
                            )
                        }
                    }
                }
            }
            if (movs.any { it.tipo == "Gasto" }) item {
                PorCategoria("Gastos por categoría", movs.filter { it.tipo == "Gasto" }, Tonos.gasto())
            }
            item {
                Seccion("Hábitos") {
                    if (habitosStats.isEmpty()) Vacio("Sin hábitos activos.")
                    habitosStats.forEach { (h, hechos, prop) ->
                        BarraValor(h.nombre, "$hechos días · ${(prop * 100).toInt()}%", prop)
                    }
                }
            }
            item {
                Seccion("Objetivos y proyectos") {
                    val enProgreso = objetivos.filter { it.estado == "En progreso" }
                    if (enProgreso.isEmpty() && objetivosLogrados.isEmpty() && proyectos.none { it.estado == "Activo" }) Vacio("Sin objetivos ni proyectos activos.")
                    enProgreso.forEach { o -> BarraValor(o.titulo, "${(progresoObjetivo(o, tareas) * 100).toInt()}%", progresoObjetivo(o, tareas)) }
                    proyectos.filter { it.estado == "Activo" }.forEach { pr ->
                        val av = progresoProyecto(pr, tareas)
                        BarraValor("Proyecto: ${pr.nombre}", "${(av * 100).toInt()}%", av, MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            if (objetivosLogrados.isNotEmpty() || proyectosTerminados.isNotEmpty() || cursosTerminados.isNotEmpty()) item {
                Seccion(if (tipo == "Año") "Principales logros" else "Logros del periodo") {
                    objetivosLogrados.forEach { Text("• Objetivo logrado: ${it.titulo}", style = MaterialTheme.typography.bodyMedium) }
                    proyectosTerminados.forEach { Text("• Proyecto terminado: ${it.nombre}", style = MaterialTheme.typography.bodyMedium) }
                    cursosTerminados.forEach { Text("• Aprendizaje: ${it.nombre} (${it.tipo})", style = MaterialTheme.typography.bodyMedium) }
                    Text("• ${completadas.size} tareas completadas", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (tipo == "Semana" && desplazamiento == 0) item {
                Seccion("Actividades que debo reprogramar") {
                    if (vencidas.isEmpty()) Vacio("Nada vencido. ¡Bien!")
                    vencidas.take(10).forEach {
                        Text("• ${it.titulo} (venció ${Fmt.corta(it.fechaLimite ?: hoy)})", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            val sig = p.siguiente
            if (sig != null && desplazamiento == 0 && tipo != "Semana") item {
                    val evs = eventos.filter { it.estado != "Cancelado" && it.importancia == "Alta" }
                        .mapNotNull { e -> e.proximaOcurrencia(sig.desde)?.takeIf { it <= sig.hasta }?.let { e to it } }
                        .sortedBy { it.second }
                    val pagos = recordatorios.filter { it.activo && it.proximaFecha in sig.desde..sig.hasta }
                    val metasObj = objetivos.filter { it.estado != "Logrado" && (it.fechaObjetivo ?: -1L) in sig.desde..sig.hasta }
                    Seccion(if (tipo == "Año") "Objetivos y fechas para el siguiente año" else "Fechas importantes del siguiente mes") {
                        if (evs.isEmpty() && pagos.isEmpty() && metasObj.isEmpty()) Vacio("Nada registrado todavía.")
                        evs.take(10).forEach { (e, d) -> Text("• ${Fmt.corta(d)} · ${e.titulo}", style = MaterialTheme.typography.bodyMedium) }
                        pagos.take(10).forEach { Text("• ${Fmt.corta(it.proximaFecha)} · ${it.titulo}", style = MaterialTheme.typography.bodyMedium) }
                        metasObj.forEach { Text("• Meta: ${it.titulo} (${Fmt.corta(it.fechaObjetivo ?: sig.desde)})", style = MaterialTheme.typography.bodyMedium) }
                    }
            }
            item {
                Seccion("Aspectos a mejorar") {
                    if (mejoras.isEmpty()) Vacio("Todo en orden en este periodo.")
                    mejoras.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
            item {
                Text(
                    "El reporte diario es la pantalla Hoy. Periodo de $dias días.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
