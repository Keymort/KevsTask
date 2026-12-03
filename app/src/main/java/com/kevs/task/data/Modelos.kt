package com.kevs.task.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/*
 * Modelos (tablas) de la base de datos local.
 * Las fechas se guardan como "epochDay" (días desde 1970-01-01) para que sea fácil
 * compararlas, y las horas como minutos desde las 00:00 (ej. 13:30 = 810).
 */

@Entity(tableName = "eventos")
data class Evento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val fecha: Long,
    val horaInicio: Int? = null,
    val horaFin: Int? = null,
    val ubicacion: String = "",
    val tipo: String = "Evento",
    val categoria: String = "Personal",
    val descripcion: String = "",
    val importancia: String = "Media",
    val estado: String = "Confirmado",      // Confirmado, Por decidir, Realizado, Cancelado
    val repetirAnual: Boolean = false,      // Útil para cumpleaños y aniversarios
    val avisoMin: Int = 30                  // Minutos antes para la notificación (-1 = sin aviso)
)

@Entity(tableName = "tareas")
data class Tarea(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val descripcion: String = "",
    val categoria: String = "Personal",
    val fechaRegistro: Long,
    val fechaLimite: Long? = null,          // null = actividad para "algún día"
    val fechaPlaneada: Long? = null,        // Día en que planeo hacerla
    val prioridad: Int = 2,                 // 0 urgente, 1 alta, 2 media, 3 baja
    val minutosEstimados: Int? = null,
    val estado: String = "Pendiente",       // Pendiente, En proceso, Pospuesta, Completada
    val proyectoId: Long? = null,
    val objetivoId: Long? = null,
    val fechaCompletada: Long? = null
)

@Entity(tableName = "proyectos")
data class Proyecto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val objetivo: String = "",
    val descripcion: String = "",
    val categoria: String = "Proyectos",
    val fechaInicio: Long,
    val fechaObjetivo: Long? = null,
    val recursos: String = "",
    val presupuesto: Double? = null,
    val estado: String = "Activo",          // Planeación, Activo, En pausa, Terminado
    val fechaTerminado: Long? = null
)

@Entity(tableName = "objetivos")
data class Objetivo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val descripcion: String = "",
    val motivo: String = "",
    val plazo: String = "Corto",            // Corto, Mediano, Largo
    val categoria: String = "Personal",
    val fechaObjetivo: Long? = null,
    val acciones: String = "",
    val indicador: String = "",
    val progreso: Int = 0,                  // Avance manual (0-100)
    val estado: String = "En progreso",     // En progreso, Pausado, Logrado
    val fechaLogro: Long? = null
)

@Entity(tableName = "movimientos")
data class Movimiento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val concepto: String,
    val cantidad: Double,
    val tipo: String,                       // Ingreso o Gasto
    val categoria: String,
    val metodoPago: String = ""
)

@Entity(tableName = "metas_ahorro")
data class MetaAhorro(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val objetivo: Double,
    val ahorrado: Double = 0.0,
    val fechaMeta: Long? = null
)

@Entity(tableName = "recordatorios")
data class Recordatorio(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val proximaFecha: Long,
    val hora: Int? = null,
    val monto: Double? = null,
    val categoria: String = "Pago de servicio",
    val recurrencia: String = "Única",      // Única, Semanal, Mensual, Anual
    val activo: Boolean = true,
    val notas: String = "",
    val ultimaVez: Long? = null
)

@Entity(tableName = "habitos")
data class Habito(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val metaSemanal: Int = 7,               // Días por semana
    val activo: Boolean = true,
    val creado: Long
)

@Entity(tableName = "registros_habito", primaryKeys = ["habitoId", "fecha"])
data class RegistroHabito(
    val habitoId: Long,
    val fecha: Long
)

@Entity(tableName = "cursos")
data class Curso(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val tipo: String = "Curso",
    val plataforma: String = "",
    val estado: String = "Quiero hacer",    // Quiero hacer, En proceso, Terminado
    val progreso: Int = 0,
    val fechaInicio: Long? = null,
    val fechaFin: Long? = null,
    val notas: String = ""
)

@Entity(tableName = "ideas")
data class Idea(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val descripcion: String = "",
    val tipo: String = "Publicación",
    val etapa: String = "Idea",
    val red: String = "",
    val fechaProgramada: Long? = null,
    val creada: Long
)

@Entity(tableName = "rutinas")
data class Rutina(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val dias: String = "",                  // Días ISO separados por coma: 1=lunes ... 7=domingo
    val ejercicios: String = ""
)

@Entity(tableName = "entrenamientos")
data class Entrenamiento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val tipo: String = "Gimnasio",
    val rutina: String = "",
    val duracionMin: Int? = null,
    val intensidad: String = "Media",
    val notas: String = ""
)

@Entity(tableName = "pesos")
data class RegistroPeso(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val peso: Double,
    val notas: String = ""
)
