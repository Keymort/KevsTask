package com.kevs.task.ui.mas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel

@Composable
fun IdeasScreen(vm: KevsViewModel, onBack: () -> Unit) {
    val ideas by vm.ideas.collectAsStateWithLifecycle()
    val hoy = Fmt.hoy()
    var rapida by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf("Activas") }
    var editando by remember { mutableStateOf<Idea?>(null) }

    val cerradas = setOf("Publicada", "Descartada")
    val lista = when (filtro) {
        "Activas" -> ideas.filter { it.etapa !in cerradas }
        else -> ideas.filter { it.etapa == filtro }
    }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Ideas y contenido", "${ideas.count { it.etapa !in cerradas }} activas · ${ideas.count { it.etapa == "Publicada" }} publicadas", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = rapida,
                        onValueChange = { rapida = it },
                        placeholder = { Text("Anota una idea rápida…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            vm.guardar(Idea(titulo = rapida.trim(), creada = hoy))
                            rapida = ""
                        },
                        enabled = rapida.isNotBlank()
                    ) { Icon(Icons.AutoMirrored.Filled.Send, "Guardar idea") }
                }
            }
            item { ChipsSelector(listOf("Activas") + Cat.etapasIdea, filtro, { filtro = it }) }
            if (lista.isEmpty()) item { Vacio("Nada por aquí.") }
            items(lista, key = { it.id }) { i ->
                val siguiente = Cat.etapasIdea.getOrNull(Cat.etapasIdea.indexOf(i.etapa) + 1)
                Tarjeta(onClick = { editando = i }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoCirculo(Icons.Outlined.Lightbulb, if (i.etapa == "Publicada") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(i.titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Etiqueta(i.etapa, if (i.etapa == "Publicada") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                    }
                    if (i.descripcion.isNotBlank()) {
                        Text(i.descripcion, style = MaterialTheme.typography.bodySmall, maxLines = 3, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            listOfNotNull(
                                i.tipo,
                                i.red.ifBlank { null },
                                i.fechaProgramada?.let { "Programada ${Fmt.corta(it)}" }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (siguiente != null && i.etapa !in cerradas && siguiente != "Descartada") {
                            TextButton(onClick = { vm.guardar(i.copy(etapa = siguiente)) }) { Text("Pasar a $siguiente") }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    editando?.let { i -> IdeaDialogo(i, { vm.guardar(it) }, { vm.borrar(it) }, { editando = null }) }
}

@Composable
fun IdeaDialogo(inicial: Idea, onGuardar: (Idea) -> Unit, onBorrar: (Idea) -> Unit, onDismiss: () -> Unit) {
    var titulo by remember { mutableStateOf(inicial.titulo) }
    var descripcion by remember { mutableStateOf(inicial.descripcion) }
    var tipo by remember { mutableStateOf(inicial.tipo) }
    var etapa by remember { mutableStateOf(inicial.etapa) }
    var red by remember { mutableStateOf(inicial.red) }
    var fecha by remember { mutableStateOf(inicial.fechaProgramada) }
    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nueva idea" else "Editar idea",
        onDismiss = onDismiss,
        puedeGuardar = titulo.isNotBlank(),
        onGuardar = {
            onGuardar(inicial.copy(titulo = titulo.trim(), descripcion = descripcion.trim(), tipo = tipo, etapa = etapa, red = red.trim(), fechaProgramada = fecha))
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(titulo, { titulo = it }, "Idea")
        Campo(descripcion, { descripcion = it }, "Detalles, guion o notas", unaLinea = false)
        OpcionSelector("Tipo", Cat.tiposIdea, tipo, { tipo = it })
        OpcionSelector("Etapa", Cat.etapasIdea, etapa, { etapa = it })
        Campo(red, { red = it }, "Red social (opcional)")
        CampoFecha("Fecha de publicación", fecha, { fecha = it }, opcional = true)
    }
}
