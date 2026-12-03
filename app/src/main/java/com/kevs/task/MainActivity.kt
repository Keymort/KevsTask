package com.kevs.task

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kevs.task.ui.KevsRaiz

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val ajustes = (application as KevsApplication).ajustes
        setContent {
            KevsRaiz(ajustes)
        }
    }
}
