package com.example.proyecto_parcial2.datos

import com.example.proyecto_parcial2.ia.Prompts
import java.util.Locale
import kotlin.math.abs

enum class TipoSensor(
    val nombre: String,
    val unidad: String,
    val minimoDefecto: Float,
    val maximoDefecto: Float,
    private val decimales: Int,
    val alertaEnMinimo: Boolean,
    val limiteInferior: Float? = null,
    val limiteSuperior: Float? = null
) {
    RPM("RPM", "rpm", 0f, 7000f, 0, alertaEnMinimo = false),
    VOLTAJE("Voltaje", "V", 0f, 3.3f, 2, alertaEnMinimo = true),
    TEMPERATURA("Temperatura", "°C", 15f, 42f, 1, alertaEnMinimo = true),
    MAGNETICO("Campo magnético", "mT", -90f, 90f, 1, alertaEnMinimo = true, limiteInferior = -90f, limiteSuperior = 90f);

    fun formatear(valor: Float): String =
        String.format(Locale.US, "%,.${decimales}f", valor)
}

data class RangoSensor(val minimo: Float, val maximo: Float) {
    val amplitud: Float get() = (maximo - minimo).takeIf { it > 0f } ?: 1f
}

data class Configuracion(
    val ip: String = "192.168.4.1",
    val puerto: Int = 81,
    val factorVoltaje: Float = 1f,
    val numAspas: Int = 3,
    val rangos: Map<TipoSensor, RangoSensor> =
        TipoSensor.entries.associateWith { RangoSensor(it.minimoDefecto, it.maximoDefecto) },
    val margenAlerta: Float = 10f,
    val prompt: String = Prompts.SISTEMA_PREDETERMINADO,
    val rutaModelo: String? = null,
    val usarGpu: Boolean = true
) {
    fun rango(tipo: TipoSensor): RangoSensor =
        rangos[tipo] ?: RangoSensor(tipo.minimoDefecto, tipo.maximoDefecto)
}

data class Lectura(
    val rpm: Float,
    val volts: Float,
    val temperatura: Float?,
    val temperaturaAmbiente: Float?,
    val gauss: Float,
    val instante: Long = System.currentTimeMillis()
) {
    val militesla: Float get() = gauss / 10f

    fun valor(tipo: TipoSensor): Float? = when (tipo) {
        TipoSensor.RPM -> rpm
        TipoSensor.VOLTAJE -> volts
        TipoSensor.TEMPERATURA -> temperatura
        TipoSensor.MAGNETICO -> militesla
    }
}

enum class Nivel(val etiquetaUi: String, val etiquetaIa: String) {
    SIN_DATO("Sin lectura", "SIN LECTURA"),
    NORMAL("Normal", "NORMAL"),
    PRECAUCION("Elevado", "NORMAL (cerca del margen)"),
    CERCA_LIMITE("Cerca del límite", "CERCA DEL LÍMITE"),
    FUERA_RANGO("Fuera de rango", "FUERA DE RANGO")
}

data class EvaluacionSensor(
    val tipo: TipoSensor,
    val valor: Float?,
    val rango: RangoSensor,
    val porcentaje: Float,
    val umbralMaximo: Float,
    val umbralMinimo: Float?,
    val nivel: Nivel
) {
    val enAlerta: Boolean get() = nivel == Nivel.CERCA_LIMITE || nivel == Nivel.FUERA_RANGO

    val limiteCercano: Float
        get() {
            val v = valor ?: return rango.maximo
            if (!tipo.alertaEnMinimo) return rango.maximo
            return if (v >= (rango.minimo + rango.maximo) / 2f) rango.maximo else rango.minimo
        }

    val esLimiteMaximo: Boolean get() = limiteCercano == rango.maximo

    val distanciaAlLimite: Float get() = abs(limiteCercano - (valor ?: 0f))
}

fun evaluarSensores(lectura: Lectura?, config: Configuracion): List<EvaluacionSensor> =
    TipoSensor.entries.map { tipo ->
        val rango = config.rango(tipo)
        val margen = rango.amplitud * config.margenAlerta / 100f
        val umbralMaximo = rango.maximo - margen
        val umbralMinimo = if (tipo.alertaEnMinimo) rango.minimo + margen else null
        val valor = lectura?.valor(tipo)
        if (valor == null) {
            EvaluacionSensor(tipo, null, rango, 0f, umbralMaximo, umbralMinimo, Nivel.SIN_DATO)
        } else {
            val porcentaje = (valor - rango.minimo) / rango.amplitud * 100f
            val cercaMinimo = umbralMinimo != null && valor <= umbralMinimo
            val elevadoMinimo = umbralMinimo != null && valor <= umbralMinimo + margen
            val nivel = when {
                valor > rango.maximo || valor < rango.minimo -> Nivel.FUERA_RANGO
                valor >= umbralMaximo || cercaMinimo -> Nivel.CERCA_LIMITE
                valor >= umbralMaximo - margen || elevadoMinimo -> Nivel.PRECAUCION
                else -> Nivel.NORMAL
            }
            EvaluacionSensor(tipo, valor, rango, porcentaje, umbralMaximo, umbralMinimo, nivel)
        }
    }

fun formatoPorcentaje(valor: Float): String = String.format(Locale.US, "%.1f %%", valor)
