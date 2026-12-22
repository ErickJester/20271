package com.example.sensores.kt

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.ListView
import android.widget.SimpleAdapter
import android.widget.TextView
import android.widget.Toast
import com.example.sensores.R

// Ejercicio 2: la lista de sensores con ListView, escrita en Kotlin.
class ListaSensoresKtActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_sensores)

        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensores = sm.getSensorList(Sensor.TYPE_ALL)
        findViewById<TextView>(R.id.tvConteo).text = "Sensores detectados: ${sensores.size}"

        // Una lista de mapas: cada mapa es una fila con nombre y detalle.
        val filas = sensores.map { s ->
            mapOf(
                "nombre" to s.name,
                "detalle" to "Tipo ${s.type}  |  ${s.vendor}\nPotencia: ${s.power} mA  |  " +
                    "Resolución: ${s.resolution}  |  Rango: ${s.maximumRange}"
            )
        }
        val lv = findViewById<ListView>(R.id.lvSensores)
        lv.adapter = SimpleAdapter(
            this, filas, android.R.layout.simple_list_item_2,
            arrayOf("nombre", "detalle"), intArrayOf(android.R.id.text1, android.R.id.text2)
        )
        lv.setOnItemClickListener { _, _, i, _ ->
            Toast.makeText(this, "Seleccionado: ${sensores[i].name}", Toast.LENGTH_SHORT).show()
        }
    }
}
