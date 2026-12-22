package com.example.controlinteligente

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private fun proporcion(valor: Float, rango: Rango): Float {
    val ancho = rango.maximo - rango.minimo
    if (ancho <= 0f || valor.isNaN()) return 0f
    return ((valor - rango.minimo) / ancho).coerceIn(0f, 1f)
}

@Composable
fun TarjetaSensor(sensor: Sensor, valor: Float?, historial: List<Float>, rango: Rango) {
    val color = MaterialTheme.colorScheme.primary
    val rejilla = MaterialTheme.colorScheme.outlineVariant

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = sensor.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatear(sensor, valor),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { proporcion(valor ?: rango.minimo, rango) },
                modifier = Modifier.fillMaxWidth()
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                for (i in 0..2) {
                    val y = size.height * i / 2
                    drawLine(rejilla, Offset(0f, y), Offset(size.width, y))
                }
                if (historial.size > 1) {
                    val paso = size.width / (historial.size - 1)
                    val trazo = Path()
                    historial.forEachIndexed { indice, dato ->
                        val x = indice * paso
                        val y = size.height * (1f - proporcion(dato, rango))
                        if (indice == 0) trazo.moveTo(x, y) else trazo.lineTo(x, y)
                    }
                    drawPath(trazo, color, style = Stroke(width = 2.dp.toPx()))
                }
            }
            Text(
                text = "Escala: ${rango.minimo} a ${rango.maximo} ${sensor.unidad}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
