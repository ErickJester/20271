package com.example.controlinteligente

import android.content.SharedPreferences

enum class Sensor(
    val nombre: String,
    val unidad: String,
    val minimo: Float,
    val maximo: Float
) {
    RPM("RPMs", "rpm", 0f, 20000f),
    VOLTAJE("Volts", "V", 0f, 20f),
    TEMPERATURA("Temperatura", "°C", 0f, 100f),
    MAGNETICO("Magnético", "mT", 0f, 10f)
}

data class Rango(val minimo: Float, val maximo: Float)

data class Configuracion(
    val rangos: Map<Sensor, Rango>,
    val palas: Int
)

fun leerConfiguracion(datos: SharedPreferences) = Configuracion(
    rangos = Sensor.values().associateWith {
        Rango(
            datos.getFloat("${it.name}_min", it.minimo),
            datos.getFloat("${it.name}_max", it.maximo)
        )
    },
    palas = datos.getInt("palas", 2)
)

fun guardarConfiguracion(datos: SharedPreferences, configuracion: Configuracion) {
    val editor = datos.edit()
    configuracion.rangos.forEach { (sensor, rango) ->
        editor.putFloat("${sensor.name}_min", rango.minimo)
        editor.putFloat("${sensor.name}_max", rango.maximo)
    }
    editor.putInt("palas", configuracion.palas)
    editor.apply()
}

fun interpretarLinea(linea: String): Map<Sensor, Float>? {
    val partes = linea.trim().split(",")
    if (partes.size != 4) return null
    val valores = partes.map { it.toFloatOrNull() ?: return null }
    return Sensor.values().associateWith { valores[it.ordinal] }
}

fun formatear(sensor: Sensor, valor: Float?): String = when {
    valor == null || valor.isNaN() -> "--"
    sensor == Sensor.RPM -> "%,.0f %s".format(valor, sensor.unidad)
    else -> "%.2f %s".format(valor, sensor.unidad)
}
