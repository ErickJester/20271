package com.example.proyecto_parcial2

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.proyecto_parcial2.ui.PantallaControl
import com.example.proyecto_parcial2.ui.theme.ProyectoParcial2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            ProyectoParcial2Theme {
                PantallaControl(onSalir = { finish() })
            }
        }
    }
}
