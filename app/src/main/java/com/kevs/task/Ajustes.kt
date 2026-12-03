package com.kevs.task

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Preferencias del usuario guardadas en el teléfono. */
class Ajustes(context: Context) {
    private val sp = context.getSharedPreferences("kevs_ajustes", Context.MODE_PRIVATE)

    var nombre by mutableStateOf(sp.getString("nombre", "Kevin") ?: "Kevin")
        private set
    var tema by mutableStateOf(sp.getString("tema", "Sistema") ?: "Sistema")
        private set
    var paleta by mutableIntStateOf(sp.getInt("paleta", 0))
        private set
    var colorPorSeccion by mutableStateOf(sp.getBoolean("colorSeccion", true))
        private set
    var resumenActivo by mutableStateOf(sp.getBoolean("resumen", true))
        private set
    var horaResumen by mutableIntStateOf(sp.getInt("horaResumen", 7 * 60 + 30))
        private set
    var limiteTareas by mutableIntStateOf(sp.getInt("limiteTareas", 6))
        private set
    var minutosDia by mutableIntStateOf(sp.getInt("minutosDia", 180))
        private set

    fun cambiarNombre(v: String) { nombre = v; sp.edit().putString("nombre", v).apply() }
    fun cambiarTema(v: String) { tema = v; sp.edit().putString("tema", v).apply() }
    fun cambiarPaleta(v: Int) { paleta = v; sp.edit().putInt("paleta", v).apply() }
    fun cambiarColorPorSeccion(v: Boolean) { colorPorSeccion = v; sp.edit().putBoolean("colorSeccion", v).apply() }
    fun cambiarResumen(v: Boolean) { resumenActivo = v; sp.edit().putBoolean("resumen", v).apply() }
    fun cambiarHoraResumen(v: Int) { horaResumen = v; sp.edit().putInt("horaResumen", v).apply() }
    fun cambiarLimiteTareas(v: Int) { limiteTareas = v; sp.edit().putInt("limiteTareas", v).apply() }
    fun cambiarMinutosDia(v: Int) { minutosDia = v; sp.edit().putInt("minutosDia", v).apply() }
}
