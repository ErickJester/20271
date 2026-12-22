package com.example.guiaparcial1

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.Toast

class ValoresActivity : Activity() {

    private lateinit var iteraciones: List<CheckBox>
    private lateinit var colores: List<CheckBox>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_valores)

        iteraciones = listOf(
            findViewById(R.id.cbIter1000),
            findViewById(R.id.cbIter10000),
            findViewById(R.id.cbIter100000)
        )
        colores = listOf(
            findViewById(R.id.cbRojo),
            findViewById(R.id.cbAzul),
            findViewById(R.id.cbAmarillo)
        )
        soloUno(iteraciones)
        soloUno(colores)

        findViewById<Button>(R.id.btnAceptar).setOnClickListener {
            val iter = iteraciones.firstOrNull { it.isChecked }
            val color = colores.firstOrNull { it.isChecked }
            if (iter == null || color == null) {
                Toast.makeText(this, R.string.elige_valores, Toast.LENGTH_SHORT).show()
            } else {
                val intent = Intent(this, ResultadoActivity::class.java)
                intent.putExtra("iteraciones", iter.text.toString().toInt())
                intent.putExtra("color", color.text.toString())
                startActivity(intent)
            }
        }
    }

    private fun soloUno(grupo: List<CheckBox>) {
        for (cb in grupo) {
            cb.setOnCheckedChangeListener { vista, marcado ->
                if (marcado) {
                    for (otro in grupo) if (otro !== vista) otro.isChecked = false
                }
            }
        }
    }
}
