package com.example.sensores.kt

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import com.example.sensores.R
import kotlin.math.sqrt

// Acelerómetro en Kotlin: mismos cálculos que la versión Java.
class AcelerometroKtActivity : Activity(), SensorEventListener {
    private lateinit var sm: SensorManager
    private var s: Sensor? = null
    private lateinit var tv: TextView
    private var x = 0.0
    private var y = 0.0
    private var z = 0.0
    private var a = 0.0
    private var m = 0.0
    private var n = 0
    private val g = SensorManager.STANDARD_GRAVITY.toDouble()
    private val h = Handler(Looper.getMainLooper())

    private val refresco = object : Runnable {
        override fun run() {
            n++
            tv.text = "En X: %.3f m/s²\nEn Y: %.3f m/s²\nEn Z: %.3f m/s²\n\nMódulo (|A|): %.3f m/s²\n".format(x, y, z, a) +
                "Aceleración máxima: %.3f m/s²\nGravedad estándar: %.5f m/s²\n\n".format(m, g) +
                "Actualizaciones: $n (cada 100 ms)"
            h.postDelayed(this, 100)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_datos)
        findViewById<TextView>(R.id.tvTitulo).text = "*** Acelerómetro ***"
        tv = findViewById(R.id.tvDatos)
        sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (s == null) tv.text = "Este dispositivo no tiene acelerómetro."
    }

    override fun onResume() {
        super.onResume()
        s?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            h.post(refresco)
        }
    }

    override fun onPause() {
        super.onPause()
        sm.unregisterListener(this)
        h.removeCallbacks(refresco)
    }

    override fun onSensorChanged(se: SensorEvent) {
        x = se.values[0].toDouble()
        y = se.values[1].toDouble()
        z = se.values[2].toDouble()
        a = sqrt(x * x + y * y + z * z)
        if (a > m) m = a
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
