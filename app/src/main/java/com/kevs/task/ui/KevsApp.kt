package com.kevs.task.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kevs.task.Ajustes
import com.kevs.task.data.*
import com.kevs.task.notify.Notificador
import com.kevs.task.ui.agenda.AgendaScreen
import com.kevs.task.ui.agenda.EventoDialogo
import com.kevs.task.ui.agenda.RecordatorioDialogo
import com.kevs.task.ui.finanzas.FinanzasScreen
import com.kevs.task.ui.finanzas.MovimientoDialogo
import com.kevs.task.ui.hoy.HoyScreen
import com.kevs.task.ui.mas.*
import com.kevs.task.ui.tareas.ProyectoDetalleScreen
import com.kevs.task.ui.tareas.TareaDialogo
import com.kevs.task.ui.tareas.TareasScreen
import com.kevs.task.ui.theme.Area
import com.kevs.task.ui.theme.Estilo
import com.kevs.task.ui.theme.KevsTheme
import com.kevs.task.ui.theme.Paletas
import com.kevs.task.util.Fmt
import com.kevs.task.vm.KevsViewModel

private data class Pestana(val ruta: String, val titulo: String, val icono: ImageVector)

private val pestanas = listOf(
    Pestana("hoy", "Hoy", Icons.Outlined.Today),
    Pestana("agenda", "Agenda", Icons.Outlined.CalendarMonth),
    Pestana("tareas", "Tareas", Icons.Outlined.TaskAlt),
    Pestana("finanzas", "Finanzas", Icons.Outlined.AccountBalanceWallet),
    Pestana("mas", "Más", Icons.Outlined.Apps)
)

private val rutasMas = setOf("habitos", "objetivos", "objetivo/{id}", "estudios", "salud", "ideas", "reportes", "ajustes")

private val opcionesRapidas = listOf(
    "Tarea" to Icons.Outlined.TaskAlt,
    "Evento" to Icons.Outlined.Event,
    "Recordatorio o pago" to Icons.Outlined.Payments,
    "Gasto" to Icons.Outlined.ShoppingCart,
    "Ingreso" to Icons.Outlined.Savings,
    "Idea" to Icons.Outlined.Lightbulb,
    "Entrenamiento" to Icons.Outlined.FitnessCenter
)

private fun areaDe(ruta: String?): Area = when (ruta) {
    null, "hoy" -> Area.Hoy
    "agenda" -> Area.Agenda
    "tareas", "proyecto/{id}" -> Area.Tareas
    "finanzas" -> Area.Finanzas
    else -> Area.Mas
}

/** Raíz: tema con el color del área actual (animado) y la paleta elegida. */
@Composable
fun KevsRaiz(ajustes: Ajustes) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val ruta = entrada?.destination?.route
    val paleta = Paletas.getOrElse(ajustes.paleta) { Paletas[0] }
    val objetivo = if (ajustes.colorPorSeccion) paleta.color(areaDe(ruta)) else paleta.hoy
    val semilla by animateColorAsState(objetivo, animationSpec = tween(450), label = "semilla")
    val oscuro = when (ajustes.tema) {
        "Claro" -> false
        "Oscuro" -> true
        else -> isSystemInDarkTheme()
    }
    KevsTheme(semilla, Estilo(oscuro, paleta)) {
        KevsApp(nav, ruta, ajustes)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KevsApp(nav: NavHostController, ruta: String?, ajustes: Ajustes) {
    val vm: KevsViewModel = viewModel()
    val ctx = LocalContext.current

    var hojaRapida by remember { mutableStateOf(false) }
    var rapido by remember { mutableStateOf<String?>(null) }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.reprogramarAlarmas()
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && !Notificador.puedeNotificar(ctx)) {
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        vm.reprogramarAlarmas()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                pestanas.forEach { p ->
                    val activa = ruta == p.ruta ||
                        (p.ruta == "mas" && ruta in rutasMas) ||
                        (p.ruta == "tareas" && ruta == "proyecto/{id}")
                    NavigationBarItem(
                        selected = activa,
                        onClick = {
                            nav.navigate(p.ruta) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(p.icono, p.titulo) },
                        label = { Text(p.titulo, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            if (ruta in pestanas.map { it.ruta }) {
                FloatingActionButton(
                    onClick = { hojaRapida = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Filled.Add, "Registrar") }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = "hoy", modifier = Modifier.padding(padding)) {
            composable("hoy") { HoyScreen(vm, ajustes) { nav.navigate(it) { launchSingleTop = true } } }
            composable("agenda") { AgendaScreen(vm) }
            composable("tareas") { TareasScreen(vm, ajustes) { id -> nav.navigate("proyecto/$id") } }
            composable("finanzas") { FinanzasScreen(vm) }
            composable("mas") { MasScreen { nav.navigate(it) } }
            composable("habitos") { HabitosScreen(vm) { nav.popBackStack() } }
            composable("objetivos") { ObjetivosScreen(vm, { nav.popBackStack() }) { id -> nav.navigate("objetivo/$id") } }
            composable("estudios") { EstudiosScreen(vm) { nav.popBackStack() } }
            composable("salud") { SaludScreen(vm) { nav.popBackStack() } }
            composable("ideas") { IdeasScreen(vm) { nav.popBackStack() } }
            composable("reportes") { ReportesScreen(vm) { nav.popBackStack() } }
            composable("ajustes") { AjustesScreen(ajustes) { nav.popBackStack() } }
            composable("proyecto/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                ProyectoDetalleScreen(e.arguments?.getLong("id") ?: 0L, vm) { nav.popBackStack() }
            }
            composable("objetivo/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                ObjetivoDetalleScreen(e.arguments?.getLong("id") ?: 0L, vm) { nav.popBackStack() }
            }
        }
    }

    // ----- Registro rápido -----
    if (hojaRapida) {
        ModalBottomSheet(onDismissRequest = { hojaRapida = false }) {
            Text(
                "Registrar",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            opcionesRapidas.forEach { (nombre, icono) ->
                ListItem(
                    headlineContent = { Text(nombre) },
                    leadingContent = { IconoCirculo(icono) },
                    colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    modifier = Modifier.clickable { rapido = nombre; hojaRapida = false }
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    val hoy = Fmt.hoy()
    when (rapido) {
        "Tarea" -> {
            val proyectos by vm.proyectos.collectAsStateWithLifecycle()
            val objetivos by vm.objetivos.collectAsStateWithLifecycle()
            TareaDialogo(Tarea(titulo = "", fechaRegistro = hoy), proyectos, objetivos, { vm.guardar(it) }, {}, { rapido = null })
        }
        "Evento" -> {
            val eventos by vm.eventos.collectAsStateWithLifecycle()
            EventoDialogo(Evento(titulo = "", fecha = hoy), eventos, { vm.guardar(it) }, {}, { rapido = null })
        }
        "Recordatorio o pago" -> RecordatorioDialogo(Recordatorio(titulo = "", proximaFecha = hoy), { vm.guardar(it) }, {}, { rapido = null })
        "Gasto", "Ingreso" -> {
            val tipo = rapido ?: "Gasto"
            MovimientoDialogo(
                Movimiento(
                    fecha = hoy, concepto = "", cantidad = 0.0, tipo = tipo,
                    categoria = if (tipo == "Gasto") Cat.gastos.first() else Cat.ingresos.first()
                ),
                { vm.guardar(it) }, {}, { rapido = null }
            )
        }
        "Idea" -> IdeaDialogo(Idea(titulo = "", creada = hoy), { vm.guardar(it) }, {}, { rapido = null })
        "Entrenamiento" -> {
            val rutinas by vm.rutinas.collectAsStateWithLifecycle()
            EntrenamientoDialogo(Entrenamiento(fecha = hoy), rutinas, { vm.guardar(it) }, {}, { rapido = null })
        }
    }
}
