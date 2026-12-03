package com.kevs.task.ui.mas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel
import java.util.Locale

@Composable
fun SaludScreen(vm: KevsViewModel, onBack: () -> Unit) {
    val rutinas by vm.rutinas.collectAsStateWithLifecycle()
    val entrenos by vm.entrenamientos.collectAsStateWithLifecycle()
    val pesos by vm.pesos.collectAsStateWithLifecycle()
    val hoy = Fmt.hoy()
    var pestana by rememberSaveable { mutableStateOf("Registro") }
    var rutina by remember { mutableStateOf<Rutina?>(null) }
    var entreno by remember { mutableStateOf<Entrenamiento?>(null) }
    var peso by remember { mutableStateOf<RegistroPeso?>(null) }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Salud y gimnasio", onBack = onBack) {
            IconButton(onClick = {
                when (pestana) {
                    "Rutinas" -> rutina = Rutina(nombre = "")
                    "Peso" -> peso = RegistroPeso(fecha = hoy, peso = 0.0)
                    else -> entreno = Entrenamiento(fecha = hoy)
                }
            }) { Icon(Icons.Filled.Add, "Agregar") }
        }
        Pestanas(listOf("Registro", "Rutinas", "Peso"), pestana) { pestana = it }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (pestana) {
                "Registro" -> {
                    val lunes = lunesDe(hoy)
                    val semana = entrenos.filter { it.fecha in lunes..(lunes + 6) && it.tipo != "Descanso" }
                    val planeados = rutinas.sumOf { it.diasLista().size }
                    item {
                        TarjetaHeroe("Entrenamientos esta semana", "${semana.size}" + if (planeados > 0) " de $planeados" else "") {
                            if (planeados > 0) {
                                Spacer(Modifier.height(10.dp))
                                ProgresoHeroe(semana.size.toFloat() / planeados)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row {
                                DatoHeroe("Tiempo", Fmt.duracion(semana.sumOf { it.duracionMin ?: 0 }), Modifier.weight(1f))
                                DatoHeroe("Descansos", entrenos.count { it.fecha in lunes..(lunes + 6) && it.tipo == "Descanso" }.toString(), Modifier.weight(1f))
                                DatoHeroe("Rutinas", rutinas.size.toString(), Modifier.weight(1f))
                            }
                        }
                    }
                    val hoyToca = rutinas.filter { Fmt.dia(hoy).dayOfWeek.value in it.diasLista() }
                    if (hoyToca.isNotEmpty()) item {
                        Seccion("Hoy toca") {
                            hoyToca.forEach { r ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(r.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    if (entrenos.any { it.fecha == hoy && it.rutina == r.nombre }) {
                                        Etiqueta("Registrado", MaterialTheme.colorScheme.primary)
                                    } else {
                                        TextButton(onClick = { entreno = Entrenamiento(fecha = hoy, rutina = r.nombre) }) { Text("Registrar") }
                                    }
                                }
                            }
                        }
                    }
                    if (entrenos.isEmpty()) item { Vacio("Registra tus entrenamientos, días de descanso y recuperación.") }
                    items(entrenos.take(60), key = { it.id }) { e ->
                        Tarjeta(onClick = { entreno = e }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(e.rutina.ifBlank { e.tipo }, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        listOfNotNull(
                                            Fmt.relativa(e.fecha),
                                            e.tipo.takeIf { e.rutina.isNotBlank() },
                                            e.duracionMin?.let { Fmt.duracion(it) },
                                            "Intensidad ${e.intensidad.lowercase()}".takeIf { e.tipo != "Descanso" }
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (e.notas.isNotBlank()) Text(e.notas, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                            }
                        }
                    }
                }
                "Rutinas" -> {
                    if (rutinas.isEmpty()) item { Vacio("Crea tus rutinas de gimnasio y asígnales días de la semana.") }
                    items(rutinas, key = { it.id }) { r ->
                        Tarjeta(onClick = { rutina = r }) {
                            Text(r.nombre, style = MaterialTheme.typography.titleMedium)
                            val dias = r.diasLista().sorted().joinToString(", ") { Cat.diasLargos[it - 1] }
                            Text(dias.ifBlank { "Sin días asignados" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            if (r.ejercicios.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(r.ejercicios, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                else -> {
                    val orden = pesos.sortedBy { it.fecha }
                    if (orden.size >= 2) item {
                        Tarjeta {
                            val cambio = orden.last().peso - orden.first().peso
                            Row {
                                Dato("Actual", "${kg(orden.last().peso)} kg", Modifier.weight(1f))
                                Dato("Cambio total", (if (cambio > 0) "+" else "") + "${kg(cambio)} kg", Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(12.dp))
                            GraficaLinea(orden.takeLast(20).map { it.peso.toFloat() })
                        }
                    }
                    if (pesos.isEmpty()) item { Vacio("Registra tu peso para ver tu evolución.") }
                    items(pesos, key = { it.id }) { p ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { peso = p }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(Fmt.larga(p.fecha), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text("${kg(p.peso)} kg", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    rutina?.let { r -> RutinaDialogo(r, { vm.guardar(it) }, { vm.borrar(it) }, { rutina = null }) }
    entreno?.let { e -> EntrenamientoDialogo(e, rutinas, { vm.guardar(it) }, { vm.borrar(it) }, { entreno = null }) }
    peso?.let { p -> PesoDialogo(p, { vm.guardar(it) }, { vm.borrar(it) }, { peso = null }) }
}

private fun kg(x: Double) = String.format(Locale.US, "%.1f", x)

@Composable
private fun GraficaLinea(valores: List<Float>) {
    val color = MaterialTheme.colorScheme.primary
    val guia = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        val min = valores.min()
        val max = valores.max()
        val rango = (max - min).takeIf { it > 0f } ?: 1f
        val paso = if (valores.size > 1) size.width / (valores.size - 1) else 0f
        drawLine(guia, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
        val path = Path()
        valores.forEachIndexed { i, v ->
            val x = i * paso
            val y = size.height - ((v - min) / rango) * (size.height * 0.85f) - size.height * 0.075f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color, radius = 5f, center = Offset(x, y))
        }
        drawPath(path, color, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }
}

@Composable
private fun RutinaDialogo(inicial: Rutina, onGuardar: (Rutina) -> Unit, onBorrar: (Rutina) -> Unit, onDismiss: () -> Unit) {
    var nombre by remember { mutableStateOf(inicial.nombre) }
    var dias by remember { mutableStateOf(inicial.diasLista().toSet()) }
    var ejercicios by remember { mutableStateOf(inicial.ejercicios) }
    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nueva rutina" else "Editar rutina",
        onDismiss = onDismiss,
        puedeGuardar = nombre.isNotBlank(),
        onGuardar = {
            onGuardar(inicial.copy(nombre = nombre.trim(), dias = dias.sorted().joinToString(","), ejercicios = ejercicios.trim()))
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(nombre, { nombre = it }, "Nombre (ej. Pecho y tríceps)")
        Subtitulo("Días")
        SelectorDias(dias) { dias = it }
        Campo(ejercicios, { ejercicios = it }, "Ejercicios (uno por línea)", unaLinea = false)
    }
}

@Composable
fun EntrenamientoDialogo(
    inicial: Entrenamiento,
    rutinas: List<Rutina>,
    onGuardar: (Entrenamiento) -> Unit,
    onBorrar: (Entrenamiento) -> Unit,
    onDismiss: () -> Unit
) {
    var fecha by remember { mutableStateOf<Long?>(inicial.fecha) }
    var tipo by remember { mutableStateOf(inicial.tipo) }
    var rutina by remember { mutableStateOf(inicial.rutina) }
    var duracion by remember { mutableStateOf(inicial.duracionMin?.toString() ?: "") }
    var intensidad by remember { mutableStateOf(inicial.intensidad) }
    var notas by remember { mutableStateOf(inicial.notas) }
    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Registrar entrenamiento" else "Editar entrenamiento",
        onDismiss = onDismiss,
        onGuardar = {
            onGuardar(
                inicial.copy(
                    fecha = fecha ?: Fmt.hoy(), tipo = tipo, rutina = rutina,
                    duracionMin = duracion.toIntOrNull(), intensidad = intensidad, notas = notas.trim()
                )
            )
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        CampoFecha("Fecha", fecha, { fecha = it })
        OpcionSelector("Tipo", Cat.tiposEntreno, tipo, { tipo = it })
        if (tipo == "Gimnasio" && rutinas.isNotEmpty()) {
            OpcionSelector("Rutina", listOf("Libre") + rutinas.map { it.nombre }, rutina.ifBlank { "Libre" }, {
                rutina = if (it == "Libre") "" else it
            })
        }
        if (tipo != "Descanso") {
            Campo(duracion, { v -> duracion = v.filter { it.isDigit() } }, "Duración (minutos)", numerico = true)
            Subtitulo("Intensidad")
            ChipsSelector(Cat.intensidades, intensidad, { intensidad = it })
        }
        Campo(notas, { notas = it }, "Notas (rendimiento, cargas, sensaciones)", unaLinea = false)
    }
}

@Composable
private fun PesoDialogo(inicial: RegistroPeso, onGuardar: (RegistroPeso) -> Unit, onBorrar: (RegistroPeso) -> Unit, onDismiss: () -> Unit) {
    var fecha by remember { mutableStateOf<Long?>(inicial.fecha) }
    var valor by remember { mutableStateOf(if (inicial.peso > 0) inicial.peso.toString() else "") }
    var notas by remember { mutableStateOf(inicial.notas) }
    val num = Fmt.numero(valor)
    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Registrar peso" else "Editar registro",
        onDismiss = onDismiss,
        puedeGuardar = num != null && num > 0,
        onGuardar = { onGuardar(inicial.copy(fecha = fecha ?: Fmt.hoy(), peso = num ?: 0.0, notas = notas.trim())); onDismiss() },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        CampoFecha("Fecha", fecha, { fecha = it })
        Campo(valor, { valor = it }, "Peso (kg)", numerico = true)
        Campo(notas, { notas = it }, "Notas", unaLinea = false)
    }
}
