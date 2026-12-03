package com.kevs.task

import android.app.Application
import com.kevs.task.notify.Notificador
import com.kevs.task.notify.ResumenWorker

class KevsApplication : Application() {
    lateinit var ajustes: Ajustes
        private set

    override fun onCreate() {
        super.onCreate()
        ajustes = Ajustes(this)
        Notificador.crearCanal(this)
        ResumenWorker.programar(this, ajustes.horaResumen, reemplazar = false)
    }
}
