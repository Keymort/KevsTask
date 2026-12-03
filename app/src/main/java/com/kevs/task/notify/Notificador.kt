package com.kevs.task.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kevs.task.MainActivity
import com.kevs.task.R
import com.kevs.task.data.AppDatabase
import com.kevs.task.data.proximaOcurrencia
import com.kevs.task.util.Fmt
import java.time.LocalDate
import java.time.ZoneId

/**
 * Notificaciones reales: programa alarmas para eventos con hora y para
 * recordatorios/pagos. Se vuelve a programar cada vez que cambian los datos.
 */
object Notificador {
    private const val CANAL = "kevs_recordatorios"
    private const val EXTRA_TITULO = "titulo"
    private const val EXTRA_TEXTO = "texto"
    private const val EXTRA_ID = "id"

    fun crearCanal(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val canal = NotificationChannel(CANAL, "Recordatorios", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Eventos, pagos y resumen del día"
        }
        nm.createNotificationChannel(canal)
    }

    fun puedeNotificar(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // El permiso se revisa con puedeNotificar()
    fun mostrar(ctx: Context, id: Int, titulo: String, texto: String) {
        if (!puedeNotificar(ctx)) return
        val abrir = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (_: SecurityException) {
        }
    }

    private fun pendiente(ctx: Context, codigo: Int, titulo: String = "", texto: String = ""): PendingIntent {
        val intent = Intent(ctx, AlarmaReceiver::class.java)
            .putExtra(EXTRA_TITULO, titulo)
            .putExtra(EXTRA_TEXTO, texto)
            .putExtra(EXTRA_ID, codigo)
        return PendingIntent.getBroadcast(
            ctx, codigo, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    /** Cancela las alarmas anteriores y programa las de los próximos 30 días. */
    suspend fun reprogramar(ctx: Context) {
        val app = ctx.applicationContext
        val dao = AppDatabase.get(app).dao()
        val am = app.getSystemService(AlarmManager::class.java)
        val prefs = app.getSharedPreferences("kevs_alarmas", Context.MODE_PRIVATE)

        prefs.getStringSet("codigos", emptySet())?.forEach { c ->
            c.toIntOrNull()?.let { am.cancel(pendiente(app, it)) }
        }

        val nuevos = mutableSetOf<String>()
        val ahora = System.currentTimeMillis()
        val hoy = Fmt.hoy()
        val zona = ZoneId.systemDefault()

        fun programar(codigo: Int, dia: Long, minutos: Int, titulo: String, texto: String) {
            val cuando = LocalDate.ofEpochDay(dia).atStartOfDay(zona)
                .plusMinutes(minutos.toLong()).toInstant().toEpochMilli()
            if (cuando <= ahora) return
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendiente(app, codigo, titulo, texto))
            nuevos += codigo.toString()
        }

        dao.eventosLista()
            .filter { it.estado != "Cancelado" && it.estado != "Realizado" && it.avisoMin >= 0 }
            .forEach { e ->
                val inicio = e.horaInicio ?: return@forEach
                val dia = e.proximaOcurrencia(hoy) ?: return@forEach
                if (dia > hoy + 30) return@forEach
                val texto = buildString {
                    append(Fmt.relativa(dia)).append(" a las ").append(Fmt.hora(inicio))
                    if (e.ubicacion.isNotBlank()) append(" · ").append(e.ubicacion)
                }
                programar("E${e.id}".hashCode(), dia, inicio - e.avisoMin, e.titulo, texto)
            }

        dao.recordatoriosLista()
            .filter { it.activo && it.proximaFecha >= hoy && it.proximaFecha <= hoy + 30 }
            .forEach { r ->
                val texto = buildString {
                    append(r.categoria)
                    r.monto?.let { append(" · ").append(Fmt.dinero(it)) }
                }
                programar("R${r.id}".hashCode(), r.proximaFecha, r.hora ?: (9 * 60), r.titulo, texto)
            }

        prefs.edit().putStringSet("codigos", nuevos).apply()
    }

    internal fun desdeIntent(ctx: Context, intent: Intent) {
        val titulo = intent.getStringExtra(EXTRA_TITULO) ?: return
        val texto = intent.getStringExtra(EXTRA_TEXTO) ?: ""
        mostrar(ctx, intent.getIntExtra(EXTRA_ID, 2), titulo, texto)
    }
}
