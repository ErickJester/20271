package com.example.proyecto_parcial2.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.proyecto_parcial2.PUNTOS_GRAFICA
import com.example.proyecto_parcial2.datos.Configuracion
import com.example.proyecto_parcial2.datos.EvaluacionSensor
import com.example.proyecto_parcial2.datos.Lectura
import com.example.proyecto_parcial2.datos.RangoSensor
import com.example.proyecto_parcial2.datos.TipoSensor
import com.example.proyecto_parcial2.datos.evaluarSensores
import com.example.proyecto_parcial2.datos.formatoPorcentaje
import com.example.proyecto_parcial2.ui.theme.ColorMagnetico
import com.example.proyecto_parcial2.ui.theme.ColorRpm
import com.example.proyecto_parcial2.ui.theme.ColorTemperatura
import com.example.proyecto_parcial2.ui.theme.ColorVoltaje
import com.example.proyecto_parcial2.ui.theme.ProyectoParcial2Theme
import kotlin.math.sin


fun TipoSensor.icono(): ImageVector = when (this) {
    TipoSensor.RPM -> Icons.Filled.Speed
    TipoSensor.VOLTAJE -> Icons.Filled.Bolt
    TipoSensor.TEMPERATURA -> Icons.Filled.Thermostat
    TipoSensor.MAGNETICO -> Icons.Filled.Explore
}

fun TipoSensor.colorAcento(): Color = when (this) {
    TipoSensor.RPM -> ColorRpm
    TipoSensor.VOLTAJE -> ColorVoltaje
    TipoSensor.TEMPERATURA -> ColorTemperatura
    TipoSensor.MAGNETICO -> ColorMagnetico
}


@Composable
fun TarjetaSensor(
    evaluacion: EvaluacionSensor,
    historial: List<Float>,
    modifier: Modifier = Modifier
) {
    val tipo = evaluacion.tipo
    val acento = tipo.colorAcento()
    val valor = evaluacion.valor

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(acento.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tipo.icono(), contentDescription = null, tint = acento)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tipo.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${tipo.formatear(evaluacion.rango.minimo)} a " +
                            "${tipo.formatear(evaluacion.rango.maximo)} ${tipo.unidad}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (valor != null) tipo.formatear(valor) else "--",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tipo.unidad,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Spacer(Modifier.weight(1f))
                if (valor != null) {
                    Text(
                        text = formatoPorcentaje(evaluacion.porcentaje),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (evaluacion.porcentaje / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = acento,
                trackColor = acento.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Round
            )

            GraficaSensor(
                puntos = historial,
                rango = evaluacion.rango,
                color = acento,
                tipo = tipo,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}


@Composable
fun GraficaSensor(
    puntos: List<Float>,
    rango: RangoSensor,
    color: Color,
    tipo: TipoSensor,
    modifier: Modifier = Modifier
) {
    val colorRejilla = MaterialTheme.colorScheme.outlineVariant
    val colorEtiqueta = MaterialTheme.colorScheme.onSurfaceVariant
    val validos = puntos.filter { !it.isNaN() }
    val ejeMin = minOf(rango.minimo, validos.minOrNull() ?: rango.minimo)
    val ejeMax = maxOf(rango.maximo, validos.maxOrNull() ?: rango.maximo)
    val amplitudEje = (ejeMax - ejeMin).takeIf { it > 0f } ?: 1f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp)
        ) {
            val ancho = size.width
            val alto = size.height
            val grosorRejilla = 1.dp.toPx()

            for (i in 0..4) {
                val y = alto * i / 4f
                drawLine(colorRejilla, Offset(0f, y), Offset(ancho, y), grosorRejilla)
            }

            fun yDe(valor: Float): Float =
                alto - ((valor - ejeMin) / amplitudEje).coerceIn(0f, 1f) * alto

            if (validos.size < 2) return@Canvas

            val pasoX = ancho / (PUNTOS_GRAFICA - 1)
            val desplazamiento = (PUNTOS_GRAFICA - puntos.size) * pasoX
            val linea = Path()
            val relleno = Path()
            var tramoAbierto = false
            var ultimoX = 0f
            var ultimoY = 0f

            fun cerrarRelleno() {
                relleno.lineTo(ultimoX, alto)
                relleno.close()
            }

            puntos.forEachIndexed { i, valor ->
                if (valor.isNaN()) {
                    if (tramoAbierto) cerrarRelleno()
                    tramoAbierto = false
                    return@forEachIndexed
                }
                val x = desplazamiento + i * pasoX
                val y = yDe(valor)
                if (!tramoAbierto) {
                    linea.moveTo(x, y)
                    relleno.moveTo(x, alto)
                    relleno.lineTo(x, y)
                    tramoAbierto = true
                } else {
                    linea.lineTo(x, y)
                    relleno.lineTo(x, y)
                }
                ultimoX = x
                ultimoY = y
            }
            if (tramoAbierto) cerrarRelleno()

            drawPath(
                path = relleno,
                brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent))
            )
            drawPath(
                path = linea,
                color = color,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            if (!puntos.last().isNaN()) {
                drawCircle(color, radius = 4.dp.toPx(), center = Offset(ultimoX, ultimoY))
            }
        }

        Text(
            text = "${tipo.formatear(ejeMax)} ${tipo.unidad}",
            style = MaterialTheme.typography.labelSmall,
            color = colorEtiqueta,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
        Text(
            text = tipo.formatear(ejeMin),
            style = MaterialTheme.typography.labelSmall,
            color = colorEtiqueta,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 360)
@Composable
private fun VistaPreviaTarjeta() {
    val lectura = Lectura(rpm = 18450f, volts = 2.41f, temperatura = 35.2f, temperaturaAmbiente = 24f, gauss = 31f)
    val evaluacion = evaluarSensores(lectura, Configuracion()).first()
    val historial = List(PUNTOS_GRAFICA) { i -> 15000f + 3500f * sin(i / 8f) }
    ProyectoParcial2Theme {
        TarjetaSensor(
            evaluacion = evaluacion,
            historial = historial,
            modifier = Modifier.fillMaxSize().padding(12.dp)
        )
    }
}
