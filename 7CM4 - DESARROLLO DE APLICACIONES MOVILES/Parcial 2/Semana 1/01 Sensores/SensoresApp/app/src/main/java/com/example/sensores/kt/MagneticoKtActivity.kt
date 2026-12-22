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

// Sensor de campo magnético en Kotlin.
class MagneticoKtActivity : Activity(), SensorEventListener {
    private lateinit var sm: SensorManager
    private var s: Sensor? = null
    private lateinit var tv: TextView
    private var x = 0.0
    private var y = 0.0
    private var z = 0.0
    private var a = 0.0
    private var bM = 0.0
    private var n = 0
    private val mfeM = SensorManager.MAGNETIC_FIELD_EARTH_MAX.toDouble()
    private val mfem = SensorManager.MAGNETIC_FIELD_EARTH_MIN.toDouble()
    private val h = Handler(Looper.getMainLooper())

    private val refresco = object : Runnable {
        override fun run() {
            n++
            tv.text = "B en X: %.2f µT\nB en Y: %.2f µT\nB en Z: %.2f µT\n\nB módulo: %.2f µT\n".format(x, y, z, a) +
                "Campo máximo: %.2f µT\n\nCampo de la Tierra mínimo y máximo:\n%.1f µT - %.1f µT\n\n".format(bM, mfem, mfeM) +
                "Actualizaciones: $n (cada 200 ms)"
            h.postDelayed(this, 200)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_datos)
        findViewById<TextView>(R.id.tvTitulo).text = "*** Sensor Magnético ***"
        tv = findViewById(R.id.tvDatos)
        sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        s = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (s == null) tv.text = "Este dispositivo no tiene sensor de campo magnético."
    }

    override fun onResume() {
        super.onResume()
        s?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            h.post(refresco)
        }
    }

    override fun onPause() {
        super.onPause()
        sm.unregisterListener(this)
        h.removeCallbacks(refresco)
    }

    override fun onSensorChanged(e: SensorEvent) {
        x = e.values[0].toDouble()
        y = e.values[1].toDouble()
        z = e.values[2].toDouble()
        a = sqrt(x * x + y * y + z * z)
        if (a > bM) bM = a
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
