package com.kevs.task.data

/** Listas de opciones que usa toda la app. */
object Cat {
    val categorias = listOf(
        "Personal", "Estudios", "Trabajo", "Finanzas", "Salud", "Hábitos",
        "Proyectos", "Contenido", "Pagos", "Objetivos", "Social y familia"
    )

    val tiposEvento = listOf(
        "Evento", "Examen", "Entrega", "Cita", "Entrevista", "Reunión",
        "Cumpleaños", "Viaje", "Trámite", "Otro"
    )
    val estadosEvento = listOf("Confirmado", "Por decidir", "Realizado", "Cancelado")
    val importancias = listOf("Alta", "Media", "Baja")
    val avisos = listOf(-1 to "Sin aviso", 0 to "A la hora", 15 to "15 min", 30 to "30 min", 60 to "1 hora", 1440 to "1 día")

    val prioridades = listOf("Urgente", "Alta", "Media", "Baja")
    val estadosTarea = listOf("Pendiente", "En proceso", "Pospuesta", "Completada")

    val tiposMovimiento = listOf("Gasto", "Ingreso")
    val ingresos = listOf("Sueldo", "Trabajo adicional", "Freelance", "Emprendimiento", "Otros ingresos")
    val gastos = listOf(
        "Alimentación", "Transporte", "Educación", "Entretenimiento", "Salud",
        "Gimnasio y deporte", "Suscripciones", "Servicios", "Compras personales", "Otros"
    )
    val metodosPago = listOf("—", "Efectivo", "Débito", "Crédito", "Transferencia", "Otro")

    val categoriasRecordatorio = listOf(
        "Pago de servicio", "Suscripción", "Trámite", "Documento", "Compra",
        "Depósito", "Cita", "Vencimiento", "Otro"
    )
    val recurrencias = listOf("Única", "Semanal", "Mensual", "Anual")

    val tiposCurso = listOf(
        "Universidad", "Curso", "Certificación", "Idioma", "Habilidad técnica",
        "Preparación de entrevistas", "Búsqueda de empleo"
    )
    val estadosCurso = listOf("En proceso", "Quiero hacer", "Terminado")

    val estadosProyecto = listOf("Planeación", "Activo", "En pausa", "Terminado")

    val plazos = listOf("Corto", "Mediano", "Largo")
    val descripcionPlazo = mapOf(
        "Corto" to "Próximos días o meses",
        "Mediano" to "Próximos 6 a 12 meses",
        "Largo" to "Más de un año"
    )
    val estadosObjetivo = listOf("En progreso", "Pausado", "Logrado")

    val tiposIdea = listOf("Publicación", "Video", "Guion", "Negocio", "Monetización", "Otro")
    val etapasIdea = listOf("Idea", "Guion", "Grabación", "Edición", "Programada", "Publicada", "Descartada")

    val tiposEntreno = listOf("Gimnasio", "Cardio", "Estiramiento", "Otro deporte", "Descanso")
    val intensidades = listOf("Baja", "Media", "Alta")

    val diasCortos = listOf("L", "M", "M", "J", "V", "S", "D")
    val diasLargos = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")

    /** Categoría de gasto sugerida al pagar un recordatorio. */
    fun gastoDeRecordatorio(categoria: String): String = when (categoria) {
        "Suscripción" -> "Suscripciones"
        "Pago de servicio" -> "Servicios"
        "Compra" -> "Compras personales"
        else -> "Otros"
    }
}
