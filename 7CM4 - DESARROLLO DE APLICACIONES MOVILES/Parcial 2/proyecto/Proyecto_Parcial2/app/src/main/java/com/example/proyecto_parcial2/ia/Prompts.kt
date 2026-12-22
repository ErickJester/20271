package com.example.proyecto_parcial2.ia

import com.example.proyecto_parcial2.datos.EvaluacionSensor
import com.example.proyecto_parcial2.datos.Lectura
import com.example.proyecto_parcial2.datos.TipoSensor
import com.example.proyecto_parcial2.datos.formatoPorcentaje
import java.util.Locale

object Prompts {

    val SISTEMA_PREDETERMINADO = """
        Eres el asistente de un sistema de monitoreo con ESP32. Sensores: RPM de una hélice (tacómetro IR), voltaje de un potenciómetro (V), temperatura con MLX90614 (°C) y campo magnético con SS49E (mT).
        No puedes controlar el sistema ni realizar acciones: no puedes encender, apagar, mover ni ajustar nada. Solo recomiendas; el usuario decide y lo hace él mismo.
        Responde en español y de forma breve.

        Si el mensaje empieza con "ANÁLISIS DE SENSORES":
        1. Da el estado general: NORMAL, PRECAUCIÓN o CRÍTICO.
        2. Si un sensor está CERCA DEL LÍMITE o FUERA DE RANGO, nómbralo primero con su valor, el límite y la distancia al límite.
        3. Si ninguno lo está, dilo en una frase.
        4. Recomienda una acción concreta para que el usuario la realice y pregunta si está de acuerdo.
        Usa solo los datos recibidos.

        Si el mensaje empieza con "MENSAJE DEL USUARIO":
        - Responde directamente lo que el usuario escribió.
        - No repitas el análisis de sensores; usa las lecturas solo si la pregunta las necesita.
        - Si te pide hacer algo en el sistema, aclara que no puedes hacerlo y explícale cómo puede hacerlo él.
    """.trimIndent()

    fun analisis(evaluaciones: List<EvaluacionSensor>, margen: Float, lectura: Lectura?): String =
        buildString {
            appendLine("ANÁLISIS DE SENSORES")
            appendLine("Margen de alerta: ${String.format(Locale.US, "%.0f", margen)} % del rango.")
            evaluaciones.forEach { appendLine("- " + describir(it)) }
            lectura?.temperaturaAmbiente?.let {
                appendLine("- Temperatura ambiente: ${TipoSensor.TEMPERATURA.formatear(it)} °C")
            }
            val alertas = evaluaciones.filter { it.enAlerta }
            appendLine()
            appendLine(
                "Sensores cerca del límite: " +
                    if (alertas.isEmpty()) "ninguno." else alertas.joinToString { it.tipo.nombre } + "."
            )
        }

    fun conContexto(textoUsuario: String, evaluaciones: List<EvaluacionSensor>): String =
        buildString {
            appendLine("MENSAJE DEL USUARIO:")
            appendLine(textoUsuario)
            appendLine()
            append("(Lecturas actuales, solo como referencia: ")
            append(
                evaluaciones.joinToString("; ") { e ->
                    val valor = e.valor
                    if (valor == null) "${e.tipo.nombre}: sin lectura"
                    else "${e.tipo.nombre} ${e.tipo.formatear(valor)} ${e.tipo.unidad} (${e.nivel.etiquetaIa})"
                }
            )
            append(")")
        }

    private fun describir(e: EvaluacionSensor): String {
        val t = e.tipo
        val valor = e.valor ?: return "${t.nombre}: sin lectura"
        val limite = if (e.esLimiteMaximo) "máximo" else "mínimo"
        return "${t.nombre}: ${t.formatear(valor)} ${t.unidad} | " +
            "rango ${t.formatear(e.rango.minimo)} a ${t.formatear(e.rango.maximo)} ${t.unidad} | " +
            "${formatoPorcentaje(e.porcentaje)} | estado: ${e.nivel.etiquetaIa} | " +
            "límite más cercano: $limite ${t.formatear(e.limiteCercano)} ${t.unidad}, " +
            "a ${t.formatear(e.distanciaAlLimite)} ${t.unidad}"
    }
}
