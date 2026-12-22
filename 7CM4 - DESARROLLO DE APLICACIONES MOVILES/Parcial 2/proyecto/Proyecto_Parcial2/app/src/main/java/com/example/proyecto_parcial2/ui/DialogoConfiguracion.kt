package com.example.proyecto_parcial2.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.proyecto_parcial2.datos.Configuracion
import com.example.proyecto_parcial2.datos.RangoSensor
import com.example.proyecto_parcial2.datos.TipoSensor
import com.example.proyecto_parcial2.ia.MotorGemma
import com.example.proyecto_parcial2.ia.Prompts
import java.io.File
import java.util.Locale

@Composable
fun DialogoConfiguracion(
    config: Configuracion,
    estadoModelo: MotorGemma.Estado,
    progresoCopia: Float?,
    onSeleccionarModelo: (Uri) -> Unit,
    onGuardar: (Configuracion) -> Unit,
    onCerrar: () -> Unit
) {
    var ip by remember { mutableStateOf(config.ip) }
    var puerto by remember { mutableStateOf(config.puerto.toString()) }
    var factor by remember { mutableStateOf(numeroATexto(config.factorVoltaje)) }
    var aspas by remember { mutableStateOf(config.numAspas.toString()) }
    val minimos = remember {
        mutableStateMapOf<TipoSensor, String>().apply {
            TipoSensor.entries.forEach { put(it, numeroATexto(config.rango(it).minimo)) }
        }
    }
    val maximos = remember {
        mutableStateMapOf<TipoSensor, String>().apply {
            TipoSensor.entries.forEach { put(it, numeroATexto(config.rango(it).maximo)) }
        }
    }
    var margen by remember { mutableStateOf(numeroATexto(config.margenAlerta)) }
    var prompt by remember { mutableStateOf(config.prompt) }
    var usarGpu by remember { mutableStateOf(config.usarGpu) }
    var error by remember { mutableStateOf<String?>(null) }

    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSeleccionarModelo(uri)
    }

    fun construir(): Configuracion? {
        val numeroPuerto = puerto.trim().toIntOrNull()
        if (ip.isBlank() || numeroPuerto == null || numeroPuerto !in 1..65535) {
            error = "IP o puerto inválido"
            return null
        }
        val numeroFactor = textoANumero(factor)
        if (numeroFactor == null || numeroFactor <= 0f) {
            error = "Factor de voltaje inválido"
            return null
        }
        val numeroAspas = aspas.trim().toIntOrNull()
        if (numeroAspas == null || numeroAspas !in 1..20) {
            error = "Número de aspas inválido (1 a 20)"
            return null
        }
        val rangos = mutableMapOf<TipoSensor, RangoSensor>()
        for (tipo in TipoSensor.entries) {
            val minimo = textoANumero(minimos[tipo])
            val maximo = textoANumero(maximos[tipo])
            if (minimo == null || maximo == null || maximo <= minimo) {
                error = "Rango inválido: ${tipo.nombre}"
                return null
            }
            val inferior = tipo.limiteInferior
            val superior = tipo.limiteSuperior
            if ((inferior != null && minimo < inferior) || (superior != null && maximo > superior)) {
                error = "${tipo.nombre}: de ${numeroATexto(inferior ?: minimo)} a ${numeroATexto(superior ?: maximo)} ${tipo.unidad}"
                return null
            }
            rangos[tipo] = RangoSensor(minimo, maximo)
        }
        val margenNumero = textoANumero(margen)
        if (margenNumero == null || margenNumero <= 0f || margenNumero >= 50f) {
            error = "Margen inválido (1 a 49 %)"
            return null
        }
        if (prompt.isBlank()) {
            error = "Prompt vacío"
            return null
        }
        return config.copy(
            ip = ip.trim(),
            puerto = numeroPuerto,
            factorVoltaje = numeroFactor,
            numAspas = numeroAspas,
            rangos = rangos,
            margenAlerta = margenNumero,
            prompt = prompt.trim(),
            usarGpu = usarGpu
        )
    }

    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 860.dp)
                .fillMaxHeight(0.92f)
        ) {
            Column {
                Text(
                    "Configuración",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Seccion("ESP32", Icons.Filled.Wifi) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = ip,
                                onValueChange = { ip = it; error = null },
                                label = { Text("IP") },
                                singleLine = true,
                                modifier = Modifier.weight(2f)
                            )
                            OutlinedTextField(
                                value = puerto,
                                onValueChange = { puerto = it; error = null },
                                label = { Text("Puerto") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Seccion("Mediciones", Icons.Filled.Tune) {
                        TipoSensor.entries.forEach { tipo ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(tipo.icono(), contentDescription = null, tint = tipo.colorAcento())
                                Text(
                                    "${tipo.nombre} (${tipo.unidad})",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1.3f)
                                )
                                CampoNumero("Mínimo", minimos[tipo].orEmpty(), Modifier.weight(1f)) {
                                    minimos[tipo] = it; error = null
                                }
                                CampoNumero("Máximo", maximos[tipo].orEmpty(), Modifier.weight(1f)) {
                                    maximos[tipo] = it; error = null
                                }
                                when (tipo) {
                                    TipoSensor.VOLTAJE -> CampoNumero("Factor", factor, Modifier.weight(1f)) {
                                        factor = it; error = null
                                    }
                                    TipoSensor.RPM -> CampoNumero("Aspas", aspas, Modifier.weight(1f)) {
                                        aspas = it; error = null
                                    }
                                    else -> Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CampoNumero("Margen de alerta (%)", margen, Modifier.weight(1f)) {
                                margen = it; error = null
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = {
                                TipoSensor.entries.forEach {
                                    minimos[it] = numeroATexto(it.minimoDefecto)
                                    maximos[it] = numeroATexto(it.maximoDefecto)
                                }
                                margen = "10"
                                factor = "1"
                                aspas = "3"
                            }) { Text("Restaurar") }
                        }
                    }

                    Seccion("Prompt", Icons.Filled.AutoAwesome) {
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it; error = null },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            minLines = 8,
                            maxLines = 16
                        )
                        TextButton(onClick = { prompt = Prompts.SISTEMA_PREDETERMINADO }) {
                            Text("Restaurar")
                        }
                    }

                    Seccion("Modelo", Icons.Filled.Memory) {
                        Text(
                            text = (config.rutaModelo?.let { File(it).name } ?: "Sin modelo") +
                                when (estadoModelo) {
                                    is MotorGemma.Estado.Listo -> " · ${estadoModelo.backend}"
                                    is MotorGemma.Estado.Cargando -> " · cargando…"
                                    is MotorGemma.Estado.Error -> " · error"
                                    MotorGemma.Estado.SinModelo -> ""
                                },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (estadoModelo is MotorGemma.Estado.Error) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface
                        )
                        if (progresoCopia != null) {
                            LinearProgressIndicator(
                                progress = { progresoCopia },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Copiando… ${(progresoCopia * 100).toInt()} %",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { selector.launch(arrayOf("*/*")) },
                                enabled = progresoCopia == null
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Seleccionar .litertlm")
                            }
                            Spacer(Modifier.weight(1f))
                            Text("GPU", style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.width(12.dp))
                            Switch(checked = usarGpu, onCheckedChange = { usarGpu = it })
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onCerrar) { Text("Cancelar") }
                    Button(onClick = { construir()?.let(onGuardar) }) { Text("Guardar") }
                }
            }
        }
    }
}

@Composable
private fun Seccion(titulo: String, icono: ImageVector, contenido: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        contenido()
    }
}

@Composable
private fun CampoNumero(etiqueta: String, valor: String, modifier: Modifier, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
        modifier = modifier
    )
}

private fun numeroATexto(valor: Float): String =
    if (valor % 1f == 0f) valor.toLong().toString() else String.format(Locale.US, "%s", valor)

private fun textoANumero(texto: String?): Float? =
    texto?.trim()?.replace(",", "")?.toFloatOrNull()
