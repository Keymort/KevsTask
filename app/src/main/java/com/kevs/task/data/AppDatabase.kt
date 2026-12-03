package com.kevs.task.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Evento::class, Tarea::class, Proyecto::class, Objetivo::class,
        Movimiento::class, MetaAhorro::class, Recordatorio::class,
        Habito::class, RegistroHabito::class, Curso::class, Idea::class,
        Rutina::class, Entrenamiento::class, RegistroPeso::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): KevsDao

    companion object {
        const val NOMBRE = "kevs_task.db"

        @Volatile
        private var INSTANCIA: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCIA ?: synchronized(this) {
                INSTANCIA ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NOMBRE
                )
                    // Un solo archivo de base de datos: facilita el respaldo.
                    .setJournalMode(JournalMode.TRUNCATE)
                    .build()
                    .also { INSTANCIA = it }
            }

        fun cerrar() {
            synchronized(this) {
                INSTANCIA?.close()
                INSTANCIA = null
            }
        }
    }
}
