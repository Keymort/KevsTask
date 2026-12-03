package com.kevs.task.data

import java.time.LocalDate

/* Reglas de negocio de la app (fechas, conflictos, avances y plan sugerido). */

// ---------- Tareas ----------
val Tarea.completada: Boolean get() = estado == "Completada"

fun Tarea.vencida(hoy: Long): Boolean = !completada && (fechaLimite ?: Long.MAX_VALUE) < hoy

/** Día de referencia para ordenar: el día planeado, si no, la fecha límite. */
val Tarea.fechaClave: Long? get() = fechaPlaneada ?: fechaLimite

// ---------- Eventos ----------
fun Evento.ocurreEn(dia: Long): Boolean {
    if (!repetirAnual) return fecha == dia
    if (dia < fecha) return false
    val a = LocalDate.ofEpochDay(fecha)
    val b = LocalDate.ofEpochDay(dia)
    return a.month == b.month && a.dayOfMonth == b.dayOfMonth
}

/** Próxima fecha (desde `desde`, inclusive) en la que ocurre el evento. */
fun Evento.proximaOcurrencia(desde: Long): Long? {
    if (!repetirAnual) return if (fecha >= desde) fecha else null
    if (desde <= fecha) return fecha
    val base = LocalDate.ofEpochDay(fecha)
    val d = LocalDate.ofEpochDay(desde)
    var c = base.withYear(d.year)
    if (c.isBefore(d)) c = base.withYear(d.year + 1)
    return c.toEpochDay()
}

/** Eventos del mismo día cuyo horario se cruza con el evento indicado. */
fun conflictos(e: Evento, todos: List<Evento>): List<Evento> {
    val ini = e.horaInicio ?: return emptyList()
    val fin = e.horaFin ?: (ini + 60)
    return todos.filter { o ->
        if (o.id == e.id || o.estado == "Cancelado" || !o.ocurreEn(e.fecha)) return@filter false
        val oi = o.horaInicio ?: return@filter false
        val of = o.horaFin ?: (oi + 60)
        ini < of && oi < fin
    }
}

// ---------- Recordatorios ----------
fun Recordatorio.ocurreEn(dia: Long): Boolean {
    if (!activo || dia < proximaFecha) return false
    val p = LocalDate.ofEpochDay(proximaFecha)
    val d = LocalDate.ofEpochDay(dia)
    return when (recurrencia) {
        "Semanal" -> (dia - proximaFecha) % 7 == 0L
        "Mensual" -> d.dayOfMonth == minOf(p.dayOfMonth, d.lengthOfMonth())
        "Anual" -> d.month == p.month && d.dayOfMonth == minOf(p.dayOfMonth, d.lengthOfMonth())
        else -> dia == proximaFecha
    }
}

fun Recordatorio.siguienteFecha(): Long? = when (recurrencia) {
    "Semanal" -> proximaFecha + 7
    "Mensual" -> LocalDate.ofEpochDay(proximaFecha).plusMonths(1).toEpochDay()
    "Anual" -> LocalDate.ofEpochDay(proximaFecha).plusYears(1).toEpochDay()
    else -> null
}

// ---------- Rutinas ----------
fun Rutina.diasLista(): List<Int> = dias.split(",").mapNotNull { it.trim().toIntOrNull() }

// ---------- Avances ----------
fun progresoDeTareas(tareas: List<Tarea>): Float? =
    if (tareas.isEmpty()) null else tareas.count { it.completada }.toFloat() / tareas.size

fun progresoProyecto(p: Proyecto, tareas: List<Tarea>): Float {
    val ligadas = tareas.filter { it.proyectoId == p.id }
    return progresoDeTareas(ligadas) ?: if (p.estado == "Terminado") 1f else 0f
}

fun progresoObjetivo(o: Objetivo, tareas: List<Tarea>): Float {
    if (o.estado == "Logrado") return 1f
    val ligadas = tareas.filter { it.objetivoId == o.id }
    return progresoDeTareas(ligadas) ?: (o.progreso / 100f)
}

// ---------- Plan sugerido para la semana ----------
data class Propuesta(val tarea: Tarea, val dia: Long)

/**
 * Reparte las tareas pendientes en los próximos [dias] días sin pasar de
 * [minutosPorDia]. Primero las vencidas, luego por prioridad y fecha límite.
 * Las tareas sin fecha solo entran si son urgentes o de prioridad alta.
 */
fun planSugerido(tareas: List<Tarea>, hoy: Long, minutosPorDia: Int, dias: Int = 7): List<Propuesta> {
    val candidatas = tareas
        .filter { !it.completada && it.estado != "Pospuesta" }
        .filter { it.fechaLimite != null || it.prioridad <= 1 }
        .sortedWith(
            compareBy<Tarea>(
                { if (it.vencida(hoy)) 0 else 1 },
                { it.prioridad },
                { it.fechaLimite ?: Long.MAX_VALUE }
            )
        )
    val carga = IntArray(dias)
    return candidatas.map { t ->
        val duracion = t.minutosEstimados ?: 30
        val ultimoDia = t.fechaLimite?.let { (it - hoy).coerceIn(0L, (dias - 1).toLong()).toInt() } ?: (dias - 1)
        var elegido = -1
        for (i in 0..ultimoDia) {
            if (carga[i] + duracion <= minutosPorDia) { elegido = i; break }
        }
        if (elegido == -1) elegido = (0..ultimoDia).minByOrNull { carga[it] } ?: 0
        carga[elegido] += duracion
        Propuesta(t, hoy + elegido)
    }
}
