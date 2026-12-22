package com.example.proyecto_parcial2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyecto_parcial2.ControlViewModel
import com.example.proyecto_parcial2.Telemetria
import com.example.proyecto_parcial2.datos.ConexionEsp32
import com.example.proyecto_parcial2.datos.EvaluacionSensor
import com.example.proyecto_parcial2.datos.evaluarSensores
import com.example.proyecto_parcial2.ui.theme.VerdeEstado
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaControl(
    onSalir: () -> Unit,
    vm: ControlViewModel = viewModel()
) {
    val config by vm.config.collectAsStateWithLifecycle()
    val conexion by vm.estadoConexion.collectAsStateWithLifecycle()
    val telemetria by vm.telemetria.collectAsStateWithLifecycle()
    val estadoGemma by vm.estadoGemma.collectAsStateWithLifecycle()
    val chat by vm.chat.collectAsStateWithLifecycle()
    val progresoCopia by vm.progresoCopia.collectAsStateWithLifecycle()
    var mostrarConfiguracion by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.avisos.collect { snackbar.showSnackbar(it) } }

    val evaluaciones = remember(telemetria.ultima, config) { evaluarSensores(telemetria.ultima, config) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    Icon(
                        Icons.Filled.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 8.dp)
                            .size(32.dp)
                    )
                },
                title = { Text("Sistema de Control Inteligente", fontWeight = FontWeight.Bold) },
                actions = {
                    ChipConexion(
                        estado = conexion,
                        onClick = {
                            if (conexion == ConexionEsp32.Estado.DESCONECTADO) vm.conectar() else vm.desconectar()
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                    FilledTonalButton(onClick = { mostrarConfiguracion = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Configurar")
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onSalir) {
                        Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Salir")
                    }
                    Spacer(Modifier.width(16.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { relleno ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .consumeWindowInsets(relleno)
                .imePadding()
        ) {
            val horizontal = maxWidth >= 840.dp
            val panelGemma = @Composable { modificador: Modifier ->
                PanelGemma(
                    estadoModelo = estadoGemma,
                    chat = chat,
                    onAnalizar = vm::analizar,
                    onEnviar = vm::enviarMensaje,
                    onDetener = vm::detener,
                    onNuevaConversacion = vm::nuevaConversacion,
                    onAbrirConfiguracion = { mostrarConfiguracion = true },
                    modifier = modificador
                )
            }
            if (horizontal) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PanelSensores(
                        evaluaciones = evaluaciones,
                        telemetria = telemetria,
                        compacto = false,
                        modifier = Modifier
                            .weight(1.35f)
                            .fillMaxHeight()
                    )
                    panelGemma(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PanelSensores(
                        evaluaciones = evaluaciones,
                        telemetria = telemetria,
                        compacto = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    panelGemma(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }

    if (mostrarConfiguracion) {
        DialogoConfiguracion(
            config = config,
            estadoModelo = estadoGemma,
            progresoCopia = progresoCopia,
            onSeleccionarModelo = vm::seleccionarModelo,
            onGuardar = {
                vm.guardarConfiguracion(it)
                mostrarConfiguracion = false
            },
            onCerrar = { mostrarConfiguracion = false }
        )
    }
}

@Composable
private fun PanelSensores(
    evaluaciones: List<EvaluacionSensor>,
    telemetria: Telemetria,
    compacto: Boolean,
    modifier: Modifier = Modifier
) {
    val formatoHora = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Sensores",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            val ultima = telemetria.ultima
            Text(
                text = when {
                    ultima == null -> "Sin datos"
                    telemetria.vigente -> formatoHora.format(Date(ultima.instante))
                    else -> "Sin datos desde ${formatoHora.format(Date(ultima.instante))}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (ultima != null && !telemetria.vigente) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        evaluaciones.chunked(2).forEach { fila ->
            Row(
                modifier = if (compacto) {
                    Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                },
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                fila.forEach { evaluacion ->
                    TarjetaSensor(
                        evaluacion = evaluacion,
                        historial = telemetria.historial[evaluacion.tipo].orEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun ChipConexion(estado: ConexionEsp32.Estado, onClick: () -> Unit) {
    val (icono, texto, color) = when (estado) {
        ConexionEsp32.Estado.CONECTADO -> Triple(Icons.Filled.Wifi, "Conectado", VerdeEstado)
        ConexionEsp32.Estado.CONECTANDO -> Triple(Icons.Filled.Wifi, "Conectando…", MaterialTheme.colorScheme.tertiary)
        ConexionEsp32.Estado.DESCONECTADO -> Triple(Icons.Filled.WifiOff, "Desconectado", MaterialTheme.colorScheme.error)
    }
    AssistChip(
        onClick = onClick,
        label = { Text(texto) },
        leadingIcon = {
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(AssistChipDefaults.IconSize))
        }
    )
}
