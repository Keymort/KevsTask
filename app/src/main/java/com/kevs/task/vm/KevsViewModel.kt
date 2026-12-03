package com.kevs.task.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kevs.task.data.*
import com.kevs.task.notify.Notificador
import com.kevs.task.util.Fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel único de la app (MVVM): expone los datos como StateFlow
 * y concentra todas las operaciones de guardado.
 */
class KevsViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).dao()

    private fun <T> Flow<List<T>>.estado(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val eventos = dao.eventos().estado()
    val tareas = dao.tareas().estado()
    val proyectos = dao.proyectos().estado()
    val objetivos = dao.objetivos().estado()
    val movimientos = dao.movimientos().estado()
    val metas = dao.metas().estado()
    val recordatorios = dao.recordatorios().estado()
    val habitos = dao.habitos().estado()
    val registrosHabito = dao.registrosHabito().estado()
    val cursos = dao.cursos().estado()
    val ideas = dao.ideas().estado()
    val rutinas = dao.rutinas().estado()
    val entrenamientos = dao.entrenamientos().estado()
    val pesos = dao.pesos().estado()

    private fun hacer(alarmas: Boolean = false, bloque: suspend KevsDao.() -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.bloque()
            if (alarmas) Notificador.reprogramar(getApplication())
        }
    }

    fun reprogramarAlarmas() {
        viewModelScope.launch(Dispatchers.IO) { Notificador.reprogramar(getApplication()) }
    }

    // ---------- Eventos ----------
    fun guardar(e: Evento) = hacer(true) { guardarEvento(e) }
    fun borrar(e: Evento) = hacer(true) { borrarEvento(e) }

    // ---------- Tareas ----------
    fun guardar(t: Tarea) = hacer { guardarTarea(t) }
    fun borrar(t: Tarea) = hacer { borrarTarea(t) }

    fun alternarTarea(t: Tarea) = hacer {
        guardarTarea(
            if (t.completada) t.copy(estado = "Pendiente", fechaCompletada = null)
            else t.copy(estado = "Completada", fechaCompletada = Fmt.hoy())
        )
    }

    fun planear(t: Tarea, dia: Long?) = hacer { guardarTarea(t.copy(fechaPlaneada = dia)) }

    /** Mueve la fecha límite (y el día planeado) de varias tareas a un nuevo día. */
    fun reprogramar(lista: List<Tarea>, dia: Long) = hacer {
        guardarTareas(lista.map { it.copy(fechaLimite = dia, fechaPlaneada = dia, estado = if (it.estado == "Pospuesta") "Pendiente" else it.estado) })
    }

    fun aplicarPlan(plan: List<Propuesta>) = hacer {
        guardarTareas(plan.map { it.tarea.copy(fechaPlaneada = it.dia) })
    }

    // ---------- Proyectos ----------
    fun guardar(p: Proyecto) = hacer {
        val terminado = p.estado == "Terminado"
        guardarProyecto(p.copy(fechaTerminado = if (terminado) (p.fechaTerminado ?: Fmt.hoy()) else null))
    }

    fun borrar(p: Proyecto) = hacer { desligarProyecto(p.id); borrarProyecto(p) }

    // ---------- Objetivos ----------
    fun guardar(o: Objetivo) = hacer {
        val logrado = o.estado == "Logrado"
        guardarObjetivo(o.copy(fechaLogro = if (logrado) (o.fechaLogro ?: Fmt.hoy()) else null))
    }

    fun borrar(o: Objetivo) = hacer { desligarObjetivo(o.id); borrarObjetivo(o) }

    // ---------- Finanzas ----------
    fun guardar(m: Movimiento) = hacer { guardarMovimiento(m) }
    fun borrar(m: Movimiento) = hacer { borrarMovimiento(m) }
    fun guardar(m: MetaAhorro) = hacer { guardarMeta(m) }
    fun borrar(m: MetaAhorro) = hacer { borrarMeta(m) }

    fun abonar(m: MetaAhorro, cantidad: Double) = hacer {
        guardarMeta(m.copy(ahorrado = (m.ahorrado + cantidad).coerceAtLeast(0.0)))
    }

    // ---------- Recordatorios y pagos ----------
    fun guardar(r: Recordatorio) = hacer(true) { guardarRecordatorio(r) }
    fun borrar(r: Recordatorio) = hacer(true) { borrarRecordatorio(r) }

    /** Marca como hecho: si es recurrente pasa a la siguiente fecha; si no, se archiva. */
    fun marcarHecho(r: Recordatorio, registrarGasto: Boolean) = hacer(true) {
        val hoy = Fmt.hoy()
        val monto = r.monto
        if (registrarGasto && monto != null) {
            guardarMovimiento(
                Movimiento(
                    fecha = hoy, concepto = r.titulo, cantidad = monto,
                    tipo = "Gasto", categoria = Cat.gastoDeRecordatorio(r.categoria)
                )
            )
        }
        val siguiente = r.siguienteFecha()
        guardarRecordatorio(
            if (siguiente != null) r.copy(proximaFecha = siguiente, ultimaVez = hoy)
            else r.copy(activo = false, ultimaVez = hoy)
        )
    }

    // ---------- Hábitos ----------
    fun guardar(h: Habito) = hacer { guardarHabito(h) }
    fun borrar(h: Habito) = hacer { borrarRegistrosDe(h.id); borrarHabito(h) }

    fun alternarHabito(habitoId: Long, dia: Long, marcado: Boolean) = hacer {
        val r = RegistroHabito(habitoId, dia)
        if (marcado) desmarcarHabito(r) else marcarHabito(r)
    }

    // ---------- Estudios ----------
    fun guardar(c: Curso) = hacer {
        val terminado = c.estado == "Terminado"
        guardarCurso(
            c.copy(
                progreso = if (terminado) 100 else c.progreso,
                fechaFin = if (terminado) (c.fechaFin ?: Fmt.hoy()) else c.fechaFin
            )
        )
    }

    fun borrar(c: Curso) = hacer { borrarCurso(c) }

    // ---------- Ideas ----------
    fun guardar(i: Idea) = hacer { guardarIdea(i) }
    fun borrar(i: Idea) = hacer { borrarIdea(i) }

    // ---------- Salud ----------
    fun guardar(r: Rutina) = hacer { guardarRutina(r) }
    fun borrar(r: Rutina) = hacer { borrarRutina(r) }
    fun guardar(e: Entrenamiento) = hacer { guardarEntrenamiento(e) }
    fun borrar(e: Entrenamiento) = hacer { borrarEntrenamiento(e) }
    fun guardar(p: RegistroPeso) = hacer { guardarPeso(p) }
    fun borrar(p: RegistroPeso) = hacer { borrarPeso(p) }
}
