package com.kevs.task

import android.content.Context
import android.net.Uri
import com.kevs.task.data.AppDatabase
import java.io.File

/** Exporta o restaura la base de datos completa en un archivo. */
object Respaldo {

    fun exportar(ctx: Context, destino: Uri): Boolean = try {
        val db = AppDatabase.get(ctx)
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
        val archivo = ctx.getDatabasePath(AppDatabase.NOMBRE)
        ctx.contentResolver.openOutputStream(destino)?.use { salida ->
            archivo.inputStream().use { it.copyTo(salida) }
        }
        true
    } catch (_: Exception) {
        false
    }

    fun importar(ctx: Context, origen: Uri): Boolean = try {
        val bytes = ctx.contentResolver.openInputStream(origen)?.use { it.readBytes() }
        if (bytes == null || bytes.size < 16 || String(bytes, 0, 15, Charsets.US_ASCII) != "SQLite format 3") {
            false
        } else {
            AppDatabase.cerrar()
            val archivo = ctx.getDatabasePath(AppDatabase.NOMBRE)
            archivo.writeBytes(bytes)
            listOf("-wal", "-shm", "-journal").forEach { File(archivo.path + it).delete() }
            true
        }
    } catch (_: Exception) {
        false
    }
}
