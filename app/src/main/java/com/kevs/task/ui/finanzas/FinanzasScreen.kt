package com.kevs.task.ui.finanzas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kevs.task.data.*
import com.kevs.task.ui.*
import com.kevs.task.ui.theme.Tonos
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Movimientos de un rango de días [desde, hasta]. */
fun List<Movimiento>.entre(desde: Long, hasta: Long) = filter { it.fecha in desde..hasta }
fun List<Movimiento>.ingresos() = filter { it.tipo == "Ingreso" }.sumOf { it.cantidad }
fun List<Movimiento>.gastos() = filter { it.tipo == "Gasto" }.sumOf { it.cantidad }

@Composable
fun FinanzasScreen(vm: KevsViewModel) {
    val movimientos by vm.movimientos.collectAsStateWithLifecycle()
    val metas by vm.metas.collectAsStateWithLifecycle()
    var pestana by rememberSaveable { mutableStateOf("Resumen") }
    var mesTexto by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val mes = YearMonth.parse(mesTexto)
    var editando by remember { mutableStateOf<Movimiento?>(null) }
    var meta by remember { mutableStateOf<MetaAhorro?>(null) }
    var abono by remember { mutableStateOf<MetaAhorro?>(null) }

    val delMes = movimientos.entre(mes.atDay(1).toEpochDay(), mes.atEndOfMonth().toEpochDay())
    val anterior = mes.minusMonths(1)
    val delAnterior = movimientos.entre(anterior.atDay(1).toEpochDay(), anterior.atEndOfMonth().toEpochDay())
    val nuevoMov: (String) -> Unit = { tipo ->
        val dia = if (mes == YearMonth.now()) Fmt.hoy() else mes.atDay(1).toEpochDay()
        editando = Movimiento(fecha = dia, concepto = "", cantidad = 0.0, tipo = tipo,
            categoria = if (tipo == "Gasto") Cat.gastos.first() else Cat.ingresos.first())
    }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Finanzas", Fmt.mes(mes)) {
            IconButton(onClick = { mesTexto = mes.minusMonths(1).toString() }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mes anterior")
            }
            IconButton(onClick = { mesTexto = mes.plusMonths(1).toString() }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Mes siguiente")
            }
        }
        Pestanas(listOf("Resumen", "Movimientos", "Ahorro"), pestana) { pestana = it }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (pestana) {
                "Resumen" -> {
                    item { ResumenMes(delMes, delAnterior, Fmt.mesSolo(anterior), metas) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { nuevoMov("Gasto") }, modifier = Modifier.weight(1f)) { Text("+ Gasto") }
                            OutlinedButton(onClick = { nuevoMov("Ingreso") }, modifier = Modifier.weight(1f)) { Text("+ Ingreso") }
                        }
                    }
                    item { PorCategoria("Gastos por categoría", delMes.filter { it.tipo == "Gasto" }, Tonos.gasto()) }
                    item { PorCategoria("Ingresos por categoría", delMes.filter { it.tipo == "Ingreso" }, Tonos.ingreso()) }
                }
                "Movimientos" -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { nuevoMov("Gasto") }, modifier = Modifier.weight(1f)) { Text("+ Gasto") }
                            OutlinedButton(onClick = { nuevoMov("Ingreso") }, modifier = Modifier.weight(1f)) { Text("+ Ingreso") }
                        }
                    }
                    if (delMes.isEmpty()) item { Vacio("Sin movimientos en ${Fmt.mesSolo(mes).lowercase()}.") }
                    delMes.groupBy { it.fecha }.toSortedMap(compareByDescending<Long> { it }).forEach { (dia, lista) ->
                        item(key = "d$dia") {
                            Seccion(Fmt.larga(dia)) {
                                lista.forEach { m -> MovimientoFila(m) { editando = m } }
                            }
                        }
                    }
                }
                else -> {
                    val total = metas.sumOf { it.ahorrado }
                    item {
                        TarjetaHeroe("Ahorro acumulado", Fmt.dinero(total), subtitulo = "${metas.size} metas de ahorro") {
                            Spacer(Modifier.height(12.dp))
                            FilledTonalButton(onClick = { meta = MetaAhorro(nombre = "", objetivo = 0.0) }) {
                                Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Nueva meta")
                            }
                        }
                    }
                    if (metas.isEmpty()) item { Vacio("Crea una meta de ahorro (fondo de emergencia, viaje, equipo…).") }
                    items(metas, key = { it.id }) { m -> MetaTarjeta(m, onEditar = { meta = m }, onAbonar = { abono = m }) }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    editando?.let { m -> MovimientoDialogo(m, { vm.guardar(it) }, { vm.borrar(it) }, { editando = null }) }
    meta?.let { m -> MetaDialogo(m, { vm.guardar(it) }, { vm.borrar(it) }, { meta = null }) }
    abono?.let { m -> AbonoDialogo(m, { cantidad -> vm.abonar(m, cantidad) }, { abono = null }) }
}

@Composable
private fun ResumenMes(delMes: List<Movimiento>, delAnterior: List<Movimiento>, nombreAnterior: String, metas: List<MetaAhorro>) {
    val ing = delMes.ingresos()
    val gas = delMes.gastos()
    val balance = ing - gas
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TarjetaHeroe("Balance del mes", Fmt.dinero(balance)) {
            Spacer(Modifier.height(14.dp))
            Row {
                DatoHeroe("Ingresos", Fmt.dinero(ing), Modifier.weight(1f))
                DatoHeroe("Gastos", Fmt.dinero(gas), Modifier.weight(1f))
                DatoHeroe("Ahorro", Fmt.dinero(metas.sumOf { it.ahorrado }), Modifier.weight(1f))
            }
        }
        val gasAnt = delAnterior.gastos()
        val ingAnt = delAnterior.ingresos()
        if (gasAnt > 0 || ingAnt > 0) {
            Seccion("Comparado con $nombreAnterior") {
                Text(comparacion("Gastos", gas, gasAnt), style = MaterialTheme.typography.bodyMedium)
                Text(comparacion("Ingresos", ing, ingAnt), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

fun comparacion(nombre: String, actual: Double, anterior: Double): String {
    if (anterior <= 0.0) return "$nombre: sin datos del periodo anterior"
    val pct = ((actual - anterior) / anterior * 100).toInt()
    return when {
        pct > 0 -> "$nombre: +$pct% (${Fmt.dinero(anterior)} antes)"
        pct < 0 -> "$nombre: $pct% (${Fmt.dinero(anterior)} antes)"
        else -> "$nombre: igual que el periodo anterior"
    }
}

@Composable
fun PorCategoria(titulo: String, lista: List<Movimiento>, color: androidx.compose.ui.graphics.Color) {
    val total = lista.sumOf { it.cantidad }
    Seccion(titulo) {
        if (lista.isEmpty()) Vacio("Sin registros.")
        else {
            Dona(
                lista.groupBy { it.categoria }.map { (c, v) -> Rebanada(c, v.sumOf { it.cantidad }) }.sortedByDescending { it.valor },
                "Total", Fmt.compacto(total), tamano = 130.dp
            )
            Spacer(Modifier.height(12.dp))
        }
        lista.groupBy { it.categoria }
            .mapValues { (_, v) -> v.sumOf { it.cantidad } }
            .entries.sortedByDescending { it.value }
            .forEach { (cat, suma) ->
                val prop = if (total > 0) (suma / total).toFloat() else 0f
                BarraValor(cat, "${Fmt.dinero(suma)} · ${(prop * 100).toInt()}%", prop, color)
            }
    }
}

@Composable
private fun MovimientoFila(m: Movimiento, onClick: () -> Unit) {
    val ingreso = m.tipo == "Ingreso"
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoCirculo(
            if (ingreso) Icons.Outlined.Payments else Icons.Outlined.ShoppingBag,
            if (ingreso) Tonos.ingreso() else MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.concepto, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(m.categoria, m.metodoPago).filter { it.isNotBlank() && it != "—" }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            (if (ingreso) "+" else "−") + Fmt.dinero(m.cantidad),
            style = MaterialTheme.typography.titleSmall,
            color = if (ingreso) Tonos.ingreso() else Tonos.gasto()
        )
    }
}

@Composable
private fun MetaTarjeta(m: MetaAhorro, onEditar: () -> Unit, onAbonar: () -> Unit) {
    val prop = if (m.objetivo > 0) (m.ahorrado / m.objetivo).toFloat() else 0f
    val falta = (m.objetivo - m.ahorrado).coerceAtLeast(0.0)
    Tarjeta(onClick = onEditar) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoCirculo(Icons.Outlined.Savings, Tonos.ingreso())
            Spacer(Modifier.width(12.dp))
            Text(m.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${(prop * 100).toInt().coerceAtMost(100)}%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(8.dp))
        Progreso(prop, color = Tonos.ingreso())
        Spacer(Modifier.height(8.dp))
        Text(
            "${Fmt.dinero(m.ahorrado)} de ${Fmt.dinero(m.objetivo)}" + if (falta > 0) " · faltan ${Fmt.dinero(falta)}" else " · ¡Meta alcanzada!",
            style = MaterialTheme.typography.bodyMedium
        )
        m.fechaMeta?.let { fecha ->
            val meses = ChronoUnit.MONTHS.between(Fmt.dia(Fmt.hoy()).withDayOfMonth(1), Fmt.dia(fecha).withDayOfMonth(1)).coerceAtLeast(1)
            Text(
                "Meta: ${Fmt.corta(fecha)}" + if (falta > 0) " · ritmo necesario ${Fmt.dinero(falta / meses)}/mes" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onAbonar, contentPadding = PaddingValues(0.dp)) { Text("Abonar o retirar") }
    }
}

@Composable
fun MovimientoDialogo(inicial: Movimiento, onGuardar: (Movimiento) -> Unit, onBorrar: (Movimiento) -> Unit, onDismiss: () -> Unit) {
    var tipo by remember { mutableStateOf(inicial.tipo) }
    var concepto by remember { mutableStateOf(inicial.concepto) }
    var cantidad by remember { mutableStateOf(if (inicial.cantidad > 0) inicial.cantidad.toString() else "") }
    var categoria by remember { mutableStateOf(inicial.categoria) }
    var fecha by remember { mutableStateOf<Long?>(inicial.fecha) }
    var metodo by remember { mutableStateOf(inicial.metodoPago.ifBlank { "—" }) }
    val valor = Fmt.numero(cantidad)
    val categorias = if (tipo == "Gasto") Cat.gastos else Cat.ingresos

    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Registrar ${tipo.lowercase()}" else "Editar ${tipo.lowercase()}",
        onDismiss = onDismiss,
        puedeGuardar = concepto.isNotBlank() && valor != null && valor > 0,
        onGuardar = {
            onGuardar(
                inicial.copy(
                    tipo = tipo, concepto = concepto.trim(), cantidad = abs(valor ?: 0.0),
                    categoria = categoria, fecha = fecha ?: Fmt.hoy(),
                    metodoPago = if (metodo == "—") "" else metodo
                )
            )
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        ChipsSelector(Cat.tiposMovimiento, tipo, {
            tipo = it
            categoria = if (it == "Gasto") Cat.gastos.first() else Cat.ingresos.first()
        })
        Campo(cantidad, { cantidad = it }, "Cantidad", numerico = true, prefijo = "$ ")
        Campo(concepto, { concepto = it }, "Concepto")
        OpcionSelector("Categoría", categorias, if (categoria in categorias) categoria else categorias.first(), { categoria = it })
        CampoFecha("Fecha", fecha, { fecha = it })
        OpcionSelector("Método de pago (opcional)", Cat.metodosPago, metodo, { metodo = it })
    }
}

@Composable
private fun MetaDialogo(inicial: MetaAhorro, onGuardar: (MetaAhorro) -> Unit, onBorrar: (MetaAhorro) -> Unit, onDismiss: () -> Unit) {
    var nombre by remember { mutableStateOf(inicial.nombre) }
    var objetivo by remember { mutableStateOf(if (inicial.objetivo > 0) inicial.objetivo.toString() else "") }
    var ahorrado by remember { mutableStateOf(if (inicial.ahorrado > 0) inicial.ahorrado.toString() else "") }
    var fecha by remember { mutableStateOf(inicial.fechaMeta) }
    val obj = Fmt.numero(objetivo)

    FormularioDialogo(
        titulo = if (inicial.id == 0L) "Nueva meta de ahorro" else "Editar meta",
        onDismiss = onDismiss,
        puedeGuardar = nombre.isNotBlank() && obj != null && obj > 0,
        onGuardar = {
            onGuardar(inicial.copy(nombre = nombre.trim(), objetivo = obj ?: 0.0, ahorrado = Fmt.numero(ahorrado) ?: 0.0, fechaMeta = fecha))
            onDismiss()
        },
        onBorrar = if (inicial.id != 0L) ({ onBorrar(inicial); onDismiss() }) else null
    ) {
        Campo(nombre, { nombre = it }, "Objetivo de ahorro")
        Campo(objetivo, { objetivo = it }, "Cantidad objetivo", numerico = true, prefijo = "$ ")
        Campo(ahorrado, { ahorrado = it }, "Cantidad ahorrada", numerico = true, prefijo = "$ ")
        CampoFecha("Fecha estimada", fecha, { fecha = it }, opcional = true)
    }
}

@Composable
private fun AbonoDialogo(m: MetaAhorro, onAplicar: (Double) -> Unit, onDismiss: () -> Unit) {
    var cantidad by remember { mutableStateOf("") }
    var retiro by remember { mutableStateOf(false) }
    val valor = Fmt.numero(cantidad)
    FormularioDialogo(
        titulo = m.nombre,
        onDismiss = onDismiss,
        puedeGuardar = valor != null && valor > 0,
        onGuardar = {
            val v = abs(valor ?: 0.0)
            onAplicar(if (retiro) -v else v)
            onDismiss()
        }
    ) {
        ChipsSelector(listOf("Abonar", "Retirar"), if (retiro) "Retirar" else "Abonar", { retiro = it == "Retirar" })
        Campo(cantidad, { cantidad = it }, "Cantidad", numerico = true, prefijo = "$ ")
        Text("Ahorrado actualmente: ${Fmt.dinero(m.ahorrado)}", style = MaterialTheme.typography.bodySmall)
    }
}
