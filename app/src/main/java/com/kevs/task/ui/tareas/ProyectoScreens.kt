package com.kevs.task.ui.tareas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel

@Composable
fun ProyectoDialogo(inicial: Proyecto, onGuardar: (Proyecto) -> Unit, onBorrar: (Proyecto) -> Unit, onDismiss: () -> Unit) {
    var nombre by remember { mutableStateOf(inicial.nombre) }
    var objetivo by remember { mutableStateOf(inicial.objetivo) }
    var descripcion by remember { mutableStateOf(inicial.descripcion) }
    var categoria by remember { mutableStateOf(inicial.categoria) }
    var inicio by remember { mutableStateOf<Long?>(inicial.fechaInicio) }
    var meta by remember { mutableStateOf(inicial.fechaObjetivo) }
    var recursos by remember { mutableStateOf(inicial.recursos) }
    var presupuesto by remember { mutableStateOf(inicial.presupuesto?.toString() ?: "") }
    var estado by remember { mutableStateOf(inicial.estado) }

    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nuevo proyecto" else "Editar proyecto",
        onDismiss = onDismiss,
        puedeGuardar = nombre.isNotBlank(),
        onGuardar = {
            onGuardar(
                inicial.copy(
                    nombre = nombre.trim(), objetivo = objetivo.trim(), descripcion = descripcion.trim(),
                    categoria = categoria, fechaInicio = inicio ?: Fmt.hoy(), fechaObjetivo = meta,
                    recursos = recursos.trim(), presupuesto = Fmt.numero(presupuesto), estado = estado
                )
            )
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(nombre, { nombre = it }, "Nombre")
        Campo(objetivo, { objetivo = it }, "Objetivo", unaLinea = false)
        Campo(descripcion, { descripcion = it }, "Descripción", unaLinea = false)
        OpcionSelector("Categoría", Cat.categorias, categoria, { categoria = it })
        CampoFecha("Fecha de inicio", inicio, { inicio = it })
        CampoFecha("Fecha objetivo de finalización", meta, { meta = it }, opcional = true)
        Campo(recursos, { recursos = it }, "Recursos necesarios", unaLinea = false)
        Campo(presupuesto, { presupuesto = it }, "Presupuesto (opcional)", numerico = true, prefijo = "$ ")
        OpcionSelector("Estado", Cat.estadosProyecto, estado, { estado = it })
    }
}

/** Pantalla genérica de detalle con lista de actividades ligadas (proyectos y objetivos). */
@Composable
fun DetalleConTareas(
    titulo: String,
    subtitulo: String,
    onBack: () -> Unit,
    onEditar: () -> Unit,
    tareas: List<Tarea>,
    hoy: Long,
    onToggle: (Tarea) -> Unit,
    onEditarTarea: (Tarea) -> Unit,
    onNuevaTarea: () -> Unit,
    resumen: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Encabezado(titulo, subtitulo, onBack = onBack) {
            IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, "Editar") }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item { Seccion("Resumen", contenido = resumen) }
            item {
                Seccion("Actividades", accion = "Agregar", onAccion = onNuevaTarea) {
                    val pendientes = tareas.filter { !it.completada }.sortedWith(compareBy({ it.prioridad }, { it.fechaLimite ?: Long.MAX_VALUE }))
                    val hechas = tareas.filter { it.completada }
                    if (tareas.isEmpty()) Vacio("Divide esto en tareas pequeñas y concretas.")
                    pendientes.forEach { t -> TareaFila(t, hoy, { onToggle(t) }, { onEditarTarea(t) }) }
                    if (hechas.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Subtitulo("Completadas (${hechas.size})")
                        hechas.forEach { t -> TareaFila(t, hoy, { onToggle(t) }, { onEditarTarea(t) }) }
                    }
                }
            }
            item {
                TextButton(onClick = onNuevaTarea) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Agregar actividad")
                }
            }
        }
    }
}

@Composable
fun ProyectoDetalleScreen(id: Long, vm: KevsViewModel, onBack: () -> Unit) {
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val tareas by vm.tareas.collectAsStateWithLifecycle()
    val objetivos by vm.objetivos.collectAsStateWithLifecycle()
    val p = proyectos.find { it.id == id }
    var editar by remember { mutableStateOf(false) }
    var tarea by remember { mutableStateOf<Tarea?>(null) }
    val hoy = Fmt.hoy()

    if (p == null) {
        Column(Modifier.fillMaxSize()) {
            Encabezado("Proyecto", onBack = onBack)
            Box(Modifier.padding(20.dp)) { Vacio("Este proyecto ya no existe.") }
        }
        return
    }
    val ligadas = tareas.filter { it.proyectoId == p.id }
    val avance = progresoProyecto(p, tareas)

    DetalleConTareas(
        titulo = p.nombre,
        subtitulo = p.estado,
        onBack = onBack,
        onEditar = { editar = true },
        tareas = ligadas,
        hoy = hoy,
        onToggle = { vm.alternarTarea(it) },
        onEditarTarea = { tarea = it },
        onNuevaTarea = { tarea = Tarea(titulo = "", fechaRegistro = hoy, categoria = p.categoria, proyectoId = p.id) }
    ) {
        Progreso(avance)
        Text(
            "${(avance * 100).toInt()}% completado · ${ligadas.count { it.completada }}/${ligadas.size} actividades",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
        )
        LineaInfo("Objetivo", p.objetivo)
        LineaInfo("Descripción", p.descripcion)
        LineaInfo("Inicio", Fmt.larga(p.fechaInicio))
        LineaInfo("Fecha objetivo", p.fechaObjetivo?.let { Fmt.larga(it) } ?: "")
        LineaInfo("Recursos", p.recursos)
        LineaInfo("Presupuesto", p.presupuesto?.let { Fmt.dinero(it) } ?: "")
        LineaInfo("Categoría", p.categoria)
        p.fechaTerminado?.let { LineaInfo("Terminado", Fmt.larga(it)) }
    }

    if (editar) ProyectoDialogo(p, { vm.guardar(it) }, { vm.borrar(it); onBack() }, { editar = false })
    tarea?.let { t -> TareaDialogo(t, proyectos, objetivos, { vm.guardar(it) }, { vm.borrar(it) }, { tarea = null }) }
}
