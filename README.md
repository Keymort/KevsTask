# Kevs Task

Agenda maestra personal para Android: organiza tareas, calendario, finanzas, hábitos, proyectos, objetivos, estudios, salud e ideas desde un solo lugar.

## Cómo abrirla

1. Descomprime el .zip.
2. En Android Studio: **File › Open** y elige la carpeta `KevsTask`.
3. Espera a que termine el *Gradle Sync* (la primera vez descarga librerías).
4. Conecta tu celular (con depuración USB) o usa un emulador y presiona **Run ▶**.

Requisitos: Android 8.0 o superior (minSdk 26).

## Pantallas

| Pestaña | Qué hace |
|---|---|
| **Hoy** | Reporte diario: agenda, prioridades, vencidas, pagos próximos, hábitos, entrenamiento, fechas que se aproximan y finanzas del mes. Avisa si el día está sobrecargado. |
| **Agenda** | Calendario mensual con eventos, recordatorios, tareas y publicaciones del día. Pestaña de pagos y recordatorios (únicos o recurrentes). Detecta choques de horario. |
| **Tareas** | Tareas con prioridad, fecha límite o "algún día", estado e historial. **Organizar semana** reparte los pendientes según tu tiempo disponible. Proyectos con actividades y % de avance. |
| **Finanzas** | Ingresos y gastos por mes, gastos por categoría, comparación con el mes anterior y metas de ahorro con ritmo necesario. |
| **Más** | Hábitos, Objetivos (corto/mediano/largo plazo), Estudios y trabajo, Salud y gimnasio, Ideas y contenido, Reportes (semanal, mensual y anual) y Ajustes. |

El botón **+** registra rápido una tarea, evento, pago, gasto, ingreso, idea o entrenamiento.

## Apariencia (versión 1.1)

- Estilo renovado como Kevs Wallet: tarjetas principales con degradado, pestañas tipo píldora, íconos en círculos de color y gráficas de dona.
- **7 paletas de colores** (Índigo, Esmeralda, Menta y turquesa, Océano, Atardecer, Bosque y Formal).
- Cada sección (Hoy, Agenda, Tareas, Finanzas, Más) tiene su propio color con transición animada; se puede desactivar.
- Modo claro, oscuro o según el sistema. Todo en **Más › Ajustes y respaldo**.

## Notificaciones

- Eventos con hora: aviso con la anticipación elegida.
- Recordatorios y pagos: aviso el día que vencen (a las 09:00 o a la hora indicada).
- Resumen diario a la hora que elijas en Ajustes.

## Respaldo

Los datos se guardan solo en el teléfono (Room / SQLite). En **Más › Ajustes y respaldo** puedes exportar un archivo de respaldo y restaurarlo después.

## Arquitectura

Kotlin · Jetpack Compose (Material 3) · MVVM (`KevsViewModel`) · Room · Navigation Compose · WorkManager.

```
com.kevs.task
├── data/      Modelos (tablas), DAO, base de datos, catálogos y lógica (fechas, conflictos, plan)
├── vm/        KevsViewModel
├── notify/    Notificaciones, alarmas y resumen diario
├── ui/        Pantallas: hoy, agenda, tareas, finanzas, mas, theme y componentes
└── util/      Formatos de fecha, hora y dinero (es-MX)
```
