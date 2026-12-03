package com.kevs.task.ui.agenda

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.util.Fmt

@Composable
fun EventoFila(e: Evento, conflicto: Boolean, onClick: () -> Unit, mostrarFecha: Long? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(64.dp)) {
            if (mostrarFecha != null) {
                Text(Fmt.relativa(mostrarFecha), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            }
            Text(
                e.horaInicio?.let { Fmt.hora(it) } ?: "Todo el día",
                style = if (e.horaInicio != null) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                e.titulo,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (e.importancia == "Alta") FontWeight.SemiBold else FontWeight.Normal,
                textDecoration = if (e.estado == "Cancelado") TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val det = buildList {
                add(e.tipo)
                if (e.ubicacion.isNotBlank()) add(e.ubicacion)
                if (e.estado != "Confirmado") add(e.estado)
            }
            Text(det.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        if (conflicto) Icon(Icons.Filled.Warning, "Choque de horario", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
        if (e.importancia == "Alta" && !conflicto) Etiqueta("Importante", MaterialTheme.colorScheme.tertiary)
    }
}

@Composable
fun RecordatorioFila(r: Recordatorio, hoy: Long, onHecho: () -> Unit, onClick: () -> Unit) {
    val vencido = r.activo && r.proximaFecha < hoy
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(r.titulo, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val det = buildList {
                if (r.activo) add(Fmt.relativa(r.proximaFecha) + (r.hora?.let { " " + Fmt.hora(it) } ?: ""))
                else r.ultimaVez?.let { add("Hecho " + Fmt.corta(it)) }
                add(r.categoria)
                if (r.recurrencia != "Única") add(r.recurrencia)
            }
            Text(
                det.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = if (vencido) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        r.monto?.let {
            Text(Fmt.dinero(it), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 8.dp))
        }
        if (r.activo) TextButton(onClick = onHecho) { Text("Hecho") }
    }
}

/** Marca un recordatorio como hecho; si tiene monto, pregunta si se registra como gasto. */
@Composable
fun HechoDialogo(r: Recordatorio, onResultado: (registrarGasto: Boolean) -> Unit, onDismiss: () -> Unit) {
    val monto = r.monto
    if (monto == null) {
        LaunchedEffect(r.id) { onResultado(false); onDismiss() }
        return
    }
    Confirmar(
        titulo = "Marcar como hecho",
        texto = "¿Registrar ${Fmt.dinero(monto)} como gasto en Finanzas?" +
            if (r.recurrencia != "Única") "\n\nEl recordatorio pasará a su siguiente fecha." else "",
        textoConfirmar = "Sí, registrar",
        textoCancelar = "Solo marcar",
        onConfirmar = { onResultado(true); onDismiss() },
        onCancelar = { onResultado(false); onDismiss() },
        onDismiss = onDismiss
    )
}

@Composable
fun EventoDialogo(
    inicial: Evento,
    todos: List<Evento>,
    onGuardar: (Evento) -> Unit,
    onBorrar: (Evento) -> Unit,
    onDismiss: () -> Unit
) {
    var titulo by remember { mutableStateOf(inicial.titulo) }
    var tipo by remember { mutableStateOf(inicial.tipo) }
    var fecha by remember { mutableStateOf<Long?>(inicial.fecha) }
    var inicio by remember { mutableStateOf(inicial.horaInicio) }
    var fin by remember { mutableStateOf(inicial.horaFin) }
    var ubicacion by remember { mutableStateOf(inicial.ubicacion) }
    var categoria by remember { mutableStateOf(inicial.categoria) }
    var importancia by remember { mutableStateOf(inicial.importancia) }
    var estado by remember { mutableStateOf(inicial.estado) }
    var descripcion by remember { mutableStateOf(inicial.descripcion) }
    var anual by remember { mutableStateOf(inicial.repetirAnual) }
    var aviso by remember { mutableIntStateOf(inicial.avisoMin) }

    fun construir() = inicial.copy(
        titulo = titulo.trim(), tipo = tipo, fecha = fecha ?: Fmt.hoy(),
        horaInicio = inicio, horaFin = if (inicio == null) null else fin,
        ubicacion = ubicacion.trim(), categoria = categoria, importancia = importancia,
        estado = estado, descripcion = descripcion.trim(), repetirAnual = anual, avisoMin = aviso
    )
    val choques = conflictos(construir(), todos)

    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nuevo evento" else "Editar evento",
        onDismiss = onDismiss,
        puedeGuardar = titulo.isNotBlank(),
        onGuardar = { onGuardar(construir()); onDismiss() },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(titulo, { titulo = it }, "Nombre del evento")
        OpcionSelector("Tipo", Cat.tiposEvento, tipo, {
            tipo = it
            if (it == "Cumpleaños") { anual = true; categoria = "Social y familia" }
        })
        CampoFecha("Fecha", fecha, { fecha = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoHora("Inicio", inicio, { inicio = it }, Modifier.weight(1f))
            if (inicio != null) CampoHora("Fin", fin, { fin = it }, Modifier.weight(1f))
        }
        if (choques.isNotEmpty()) {
            Text(
                "Se cruza con: " + choques.joinToString { "${it.titulo} (${it.horaInicio?.let { h -> Fmt.hora(h) }})" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Campo(ubicacion, { ubicacion = it }, "Ubicación (opcional)")
        OpcionSelector("Categoría", Cat.categorias, categoria, { categoria = it })
        Subtitulo("Importancia")
        ChipsSelector(Cat.importancias, importancia, { importancia = it })
        Subtitulo("Estado")
        ChipsSelector(Cat.estadosEvento, estado, { estado = it })
        if (inicio != null) {
            Selector("Aviso", Cat.avisos, Cat.avisos.find { it.first == aviso } ?: Cat.avisos[3], { it.second }, { aviso = it.first })
        }
        Campo(descripcion, { descripcion = it }, "Descripción", unaLinea = false)
        Interruptor("Repetir cada año", anual) { anual = it }
    }
}

@Composable
fun RecordatorioDialogo(inicial: Recordatorio, onGuardar: (Recordatorio) -> Unit, onBorrar: (Recordatorio) -> Unit, onDismiss: () -> Unit) {
    var titulo by remember { mutableStateOf(inicial.titulo) }
    var categoria by remember { mutableStateOf(inicial.categoria) }
    var fecha by remember { mutableStateOf<Long?>(inicial.proximaFecha) }
    var hora by remember { mutableStateOf(inicial.hora) }
    var monto by remember { mutableStateOf(inicial.monto?.toString() ?: "") }
    var recurrencia by remember { mutableStateOf(inicial.recurrencia) }
    var notas by remember { mutableStateOf(inicial.notas) }
    var activo by remember { mutableStateOf(inicial.activo) }

    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nuevo recordatorio o pago" else "Editar recordatorio",
        onDismiss = onDismiss,
        puedeGuardar = titulo.isNotBlank(),
        onGuardar = {
            onGuardar(
                inicial.copy(
                    titulo = titulo.trim(), categoria = categoria, proximaFecha = fecha ?: Fmt.hoy(),
                    hora = hora, monto = Fmt.numero(monto), recurrencia = recurrencia,
                    notas = notas.trim(), activo = activo
                )
            )
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(titulo, { titulo = it }, "¿Qué hay que hacer?")
        OpcionSelector("Tipo", Cat.categoriasRecordatorio, categoria, { categoria = it })
        CampoFecha(if (inicial.id == 0L) "Fecha" else "Próxima fecha", fecha, { fecha = it })
        CampoHora("Hora del aviso (por defecto 09:00)", hora, { hora = it })
        Campo(monto, { monto = it }, "Monto (opcional)", numerico = true, prefijo = "$ ")
        Subtitulo("Se repite")
        ChipsSelector(Cat.recurrencias, recurrencia, { recurrencia = it })
        Campo(notas, { notas = it }, "Notas", unaLinea = false)
        if (inicial.id != 0L) Interruptor("Activo", activo) { activo = it }
    }
}
