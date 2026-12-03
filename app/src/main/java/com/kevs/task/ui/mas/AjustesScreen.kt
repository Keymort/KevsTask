package com.kevs.task.ui.mas

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.kevs.task.ui.theme.Area
import com.kevs.task.ui.theme.Paletas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kevs.task.Ajustes
import com.kevs.task.Respaldo
import com.kevs.task.notify.Notificador
import com.kevs.task.notify.ResumenWorker
import com.kevs.task.ui.*
import com.kevs.task.util.Fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.system.exitProcess

@Composable
fun AjustesScreen(ajustes: Ajustes, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var nombre by remember { mutableStateOf(ajustes.nombre) }
    var archivoRestaurar by remember { mutableStateOf<android.net.Uri?>(null) }
    var restaurado by remember { mutableStateOf(false) }
    var permiso by remember { mutableStateOf(Notificador.puedeNotificar(ctx)) }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permiso = it }

    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { Respaldo.exportar(ctx, uri) }
            Toast.makeText(ctx, if (ok) "Respaldo guardado" else "No se pudo guardar el respaldo", Toast.LENGTH_SHORT).show()
        }
    }
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        archivoRestaurar = uri
    }

    Column(Modifier.fillMaxSize()) {
        Encabezado("Ajustes y respaldo", onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Seccion("Perfil") {
                Campo(nombre, {
                    nombre = it
                    ajustes.cambiarNombre(it.trim())
                }, "Tu nombre (para el saludo)")
            }
            Seccion("Apariencia") {
                Subtitulo("Paleta de colores")
                Spacer(Modifier.height(6.dp))
                Paletas.forEachIndexed { i, p ->
                    val activa = ajustes.paleta == i
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                if (activa) 2.dp else 1.dp,
                                if (activa) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { ajustes.cambiarPaleta(i) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(p.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Area.entries.forEach { a ->
                            Box(Modifier.padding(start = 4.dp).size(20.dp).clip(CircleShape).background(p.color(a)))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Interruptor("Color distinto en cada sección", ajustes.colorPorSeccion) { ajustes.cambiarColorPorSeccion(it) }
                Subtitulo("Modo")
                ChipsSelector(listOf("Sistema", "Claro", "Oscuro"), ajustes.tema, { ajustes.cambiarTema(it) })
            }
            Seccion("Avisos") {
                if (!permiso && Build.VERSION.SDK_INT >= 33) {
                    Text(
                        "Las notificaciones están desactivadas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = { pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Permitir notificaciones") }
                }
                Interruptor("Resumen diario", ajustes.resumenActivo) { ajustes.cambiarResumen(it) }
                if (ajustes.resumenActivo) {
                    CampoHora("Hora del resumen", ajustes.horaResumen, { h ->
                        if (h != null) {
                            ajustes.cambiarHoraResumen(h)
                            ResumenWorker.programar(ctx, h, reemplazar = true)
                        }
                    }, opcional = false)
                }
                Text(
                    "Los eventos con hora te avisan con anticipación y los pagos el día que vencen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Seccion("Carga de trabajo") {
                Contador(
                    "Tareas máximas por día",
                    ajustes.limiteTareas.toString(),
                    onMenos = { if (ajustes.limiteTareas > 1) ajustes.cambiarLimiteTareas(ajustes.limiteTareas - 1) },
                    onMas = { if (ajustes.limiteTareas < 20) ajustes.cambiarLimiteTareas(ajustes.limiteTareas + 1) }
                )
                Contador(
                    "Tiempo disponible por día",
                    Fmt.duracion(ajustes.minutosDia),
                    onMenos = { if (ajustes.minutosDia > 30) ajustes.cambiarMinutosDia(ajustes.minutosDia - 30) },
                    onMas = { if (ajustes.minutosDia < 720) ajustes.cambiarMinutosDia(ajustes.minutosDia + 30) }
                )
                Text(
                    "Se usan para avisarte si un día está sobrecargado y para el plan sugerido de la semana.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Seccion("Respaldo") {
                Text(
                    "Tus datos se guardan solo en este teléfono. Guarda un respaldo de vez en cuando (por ejemplo en Google Drive) para no perderlos si cambias de celular.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { exportar.launch("kevs_task_respaldo_${LocalDate.now()}.db") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Backup, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Exportar respaldo")
                }
                OutlinedButton(onClick = { importar.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Restore, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Restaurar respaldo")
                }
            }
            Text(
                "Kevs Task 1.1",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    archivoRestaurar?.let { uri ->
        Confirmar(
            titulo = "Restaurar respaldo",
            texto = "Se reemplazarán todos los datos actuales por los del archivo. ¿Continuar?",
            textoConfirmar = "Restaurar",
            onConfirmar = {
                archivoRestaurar = null
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { Respaldo.importar(ctx, uri) }
                    if (ok) restaurado = true
                    else Toast.makeText(ctx, "El archivo no es un respaldo válido", Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { archivoRestaurar = null }
        )
    }
    if (restaurado) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Datos restaurados") },
            text = { Text("La app se cerrará. Vuelve a abrirla para ver tus datos.") },
            confirmButton = {
                TextButton(onClick = {
                    (ctx as? Activity)?.finishAffinity()
                    exitProcess(0)
                }) { Text("Cerrar app") }
            }
        )
    }
}

@Composable
private fun Contador(etiqueta: String, valor: String, onMenos: () -> Unit, onMas: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(etiqueta, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        OutlinedIconButtonTexto("−", onMenos)
        Text(valor, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 10.dp))
        OutlinedIconButtonTexto("+", onMas)
    }
}

@Composable
private fun OutlinedIconButtonTexto(texto: String, onClick: () -> Unit) {
    OutlinedIconButton(onClick = onClick, modifier = Modifier.size(36.dp)) { Text(texto, style = MaterialTheme.typography.titleMedium) }
}
