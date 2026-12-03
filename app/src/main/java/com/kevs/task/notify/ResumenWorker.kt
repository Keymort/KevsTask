package com.kevs.task.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kevs.task.Ajustes
import com.kevs.task.data.AppDatabase
import com.kevs.task.data.completada
import com.kevs.task.data.ocurreEn
import com.kevs.task.data.vencida
import com.kevs.task.util.Fmt
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Una vez al día envía el resumen: eventos, tareas, vencidas y pagos. */
class ResumenWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        Notificador.reprogramar(ctx)
        if (!Ajustes(ctx).resumenActivo) return Result.success()

        val dao = AppDatabase.get(ctx).dao()
        val hoy = Fmt.hoy()
        val eventos = dao.eventosLista()
            .filter { it.estado != "Cancelado" && it.ocurreEn(hoy) }
            .sortedBy { it.horaInicio ?: -1 }
        val pendientes = dao.tareasLista().filter { !it.completada }
        val vencidas = pendientes.filter { it.vencida(hoy) }
        val deHoy = pendientes.filter { !it.vencida(hoy) && (it.fechaLimite == hoy || it.fechaPlaneada == hoy) }
        val pagos = dao.recordatoriosLista().filter { it.activo && it.proximaFecha <= hoy }

        if (eventos.isEmpty() && vencidas.isEmpty() && deHoy.isEmpty() && pagos.isEmpty()) return Result.success()

        val lineas = buildList {
            eventos.take(4).forEach { e ->
                add("• ${e.horaInicio?.let { Fmt.hora(it) } ?: "Todo el día"}  ${e.titulo}")
            }
            if (deHoy.isNotEmpty()) add("• ${deHoy.size} tarea(s) para hoy")
            if (vencidas.isNotEmpty()) add("• ${vencidas.size} tarea(s) vencida(s)")
            pagos.take(3).forEach { add("• Pendiente: ${it.titulo}") }
        }
        Notificador.mostrar(ctx, 1, "Tu día en Kevs Task", lineas.joinToString("\n"))
        return Result.success()
    }

    companion object {
        private const val NOMBRE = "resumen_diario"

        fun programar(ctx: Context, horaMin: Int, reemplazar: Boolean) {
            val ahora = LocalDateTime.now()
            var objetivo = ahora.toLocalDate().atTime(horaMin / 60, horaMin % 60)
            if (!objetivo.isAfter(ahora)) objetivo = objetivo.plusDays(1)
            val retraso = Duration.between(ahora, objetivo).toMillis()
            val req = PeriodicWorkRequestBuilder<ResumenWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(retraso, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                NOMBRE,
                if (reemplazar) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
