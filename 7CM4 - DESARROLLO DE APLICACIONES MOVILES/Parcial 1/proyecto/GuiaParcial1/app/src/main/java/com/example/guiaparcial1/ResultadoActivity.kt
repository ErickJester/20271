package com.example.guiaparcial1

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView

class ResultadoActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_resultado)

        val iteraciones = intent.getIntExtra("iteraciones", 1000)
        val nombreColor = intent.getStringExtra("color") ?: "Rojo"
        val color = when (nombreColor) {
            "Azul" -> Color.BLUE
            "Amarillo" -> Color.rgb(255, 200, 0)
            else -> Color.RED
        }

        findViewById<TextView>(R.id.tvIteraciones).text = "Iteraciones: $iteraciones"
        findViewById<TextView>(R.id.tvColor).text = "Color: $nombreColor"
        findViewById<ImagenView>(R.id.imagen).configurar(iteraciones, color)

        findViewById<Button>(R.id.btnRepetir).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnSalir).setOnClickListener { finishAffinity() }
    }
}
