package com.kevs.task.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Acceso a datos: consultas (Flow se actualiza solo) y operaciones de guardado/borrado. */
@Dao
interface KevsDao {

    // ---------- Eventos ----------
    @Query("SELECT * FROM eventos ORDER BY fecha, horaInicio")
    fun eventos(): Flow<List<Evento>>

    @Query("SELECT * FROM eventos")
    suspend fun eventosLista(): List<Evento>

    @Upsert suspend fun guardarEvento(e: Evento)
    @Delete suspend fun borrarEvento(e: Evento)

    // ---------- Tareas ----------
    @Query("SELECT * FROM tareas ORDER BY prioridad, fechaLimite")
    fun tareas(): Flow<List<Tarea>>

    @Query("SELECT * FROM tareas")
    suspend fun tareasLista(): List<Tarea>

    @Upsert suspend fun guardarTarea(t: Tarea)
    @Upsert suspend fun guardarTareas(t: List<Tarea>)
    @Delete suspend fun borrarTarea(t: Tarea)

    @Query("UPDATE tareas SET proyectoId = NULL WHERE proyectoId = :id")
    suspend fun desligarProyecto(id: Long)

    @Query("UPDATE tareas SET objetivoId = NULL WHERE objetivoId = :id")
    suspend fun desligarObjetivo(id: Long)

    // ---------- Proyectos ----------
    @Query("SELECT * FROM proyectos ORDER BY fechaInicio DESC")
    fun proyectos(): Flow<List<Proyecto>>

    @Upsert suspend fun guardarProyecto(p: Proyecto)
    @Delete suspend fun borrarProyecto(p: Proyecto)

    // ---------- Objetivos ----------
    @Query("SELECT * FROM objetivos ORDER BY fechaObjetivo")
    fun objetivos(): Flow<List<Objetivo>>

    @Upsert suspend fun guardarObjetivo(o: Objetivo)
    @Delete suspend fun borrarObjetivo(o: Objetivo)

    // ---------- Finanzas ----------
    @Query("SELECT * FROM movimientos ORDER BY fecha DESC, id DESC")
    fun movimientos(): Flow<List<Movimiento>>

    @Upsert suspend fun guardarMovimiento(m: Movimiento)
    @Delete suspend fun borrarMovimiento(m: Movimiento)

    @Query("SELECT * FROM metas_ahorro ORDER BY id")
    fun metas(): Flow<List<MetaAhorro>>

    @Upsert suspend fun guardarMeta(m: MetaAhorro)
    @Delete suspend fun borrarMeta(m: MetaAhorro)

    // ---------- Recordatorios y pagos ----------
    @Query("SELECT * FROM recordatorios ORDER BY proximaFecha, hora")
    fun recordatorios(): Flow<List<Recordatorio>>

    @Query("SELECT * FROM recordatorios")
    suspend fun recordatoriosLista(): List<Recordatorio>

    @Upsert suspend fun guardarRecordatorio(r: Recordatorio)
    @Delete suspend fun borrarRecordatorio(r: Recordatorio)

    // ---------- Hábitos ----------
    @Query("SELECT * FROM habitos ORDER BY id")
    fun habitos(): Flow<List<Habito>>

    @Upsert suspend fun guardarHabito(h: Habito)
    @Delete suspend fun borrarHabito(h: Habito)

    @Query("SELECT * FROM registros_habito")
    fun registrosHabito(): Flow<List<RegistroHabito>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun marcarHabito(r: RegistroHabito)

    @Delete suspend fun desmarcarHabito(r: RegistroHabito)

    @Query("DELETE FROM registros_habito WHERE habitoId = :id")
    suspend fun borrarRegistrosDe(id: Long)

    // ---------- Estudios ----------
    @Query("SELECT * FROM cursos ORDER BY id DESC")
    fun cursos(): Flow<List<Curso>>

    @Upsert suspend fun guardarCurso(c: Curso)
    @Delete suspend fun borrarCurso(c: Curso)

    // ---------- Ideas y contenido ----------
    @Query("SELECT * FROM ideas ORDER BY creada DESC, id DESC")
    fun ideas(): Flow<List<Idea>>

    @Upsert suspend fun guardarIdea(i: Idea)
    @Delete suspend fun borrarIdea(i: Idea)

    // ---------- Salud ----------
    @Query("SELECT * FROM rutinas ORDER BY id")
    fun rutinas(): Flow<List<Rutina>>

    @Upsert suspend fun guardarRutina(r: Rutina)
    @Delete suspend fun borrarRutina(r: Rutina)

    @Query("SELECT * FROM entrenamientos ORDER BY fecha DESC, id DESC")
    fun entrenamientos(): Flow<List<Entrenamiento>>

    @Upsert suspend fun guardarEntrenamiento(e: Entrenamiento)
    @Delete suspend fun borrarEntrenamiento(e: Entrenamiento)

    @Query("SELECT * FROM pesos ORDER BY fecha DESC, id DESC")
    fun pesos(): Flow<List<RegistroPeso>>

    @Upsert suspend fun guardarPeso(p: RegistroPeso)
    @Delete suspend fun borrarPeso(p: RegistroPeso)
}
