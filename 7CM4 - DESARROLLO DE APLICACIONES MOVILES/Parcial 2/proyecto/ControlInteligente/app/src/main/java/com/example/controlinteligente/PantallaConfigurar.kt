package com.example.controlinteligente

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@SuppressLint("MissingPermission")
@Composable
fun PantallaConfigurar(vm: ControlViewModel, modifier: Modifier = Modifier, onVolver: () -> Unit) {
    val context = LocalContext.current
    var textos by rememberSaveable {
        mutableStateOf(
            Sensor.values().flatMap {
                val rango = vm.configuracion.rangos.getValue(it)
                listOf(rango.minimo.toString(), rango.maximo.toString())
            }
        )
    }
    var palas by rememberSaveable { mutableStateOf(vm.configuracion.palas) }
    var dispositivos by remember { mutableStateOf(emptyList<BluetoothDevice>()) }

    fun avisar(mensaje: String) {
        Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
    }

    fun buscar() {
        dispositivos = vm.dispositivos()
        if (dispositivos.isEmpty()) {
            avisar("Enciende el Bluetooth y vincula el HC-05")
        }
    }

    val permiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) buscar() else avisar("Se necesita el permiso de Bluetooth")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Configuración", style = MaterialTheme.typography.headlineMedium)

        Button(
            onClick = {
                val falta = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) !=
                        PackageManager.PERMISSION_GRANTED
                if (falta) permiso.launch(Manifest.permission.BLUETOOTH_CONNECT) else buscar()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ver dispositivos vinculados")
        }
        dispositivos.forEach { dispositivo ->
            OutlinedButton(
                onClick = { vm.conectar(dispositivo) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${dispositivo.name} (${dispositivo.address})")
            }
        }
        Text(vm.estadoBluetooth)
        OutlinedButton(onClick = { vm.desconectar() }) {
            Text("Desconectar")
        }

        Sensor.values().forEach { sensor ->
            Text("${sensor.nombre} (${sensor.unidad})", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("Mínimo", "Máximo").forEachIndexed { lado, etiqueta ->
                    val posicion = sensor.ordinal * 2 + lado
                    OutlinedTextField(
                        value = textos[posicion],
                        onValueChange = { nuevo ->
                            textos = textos.toMutableList().also { it[posicion] = nuevo }
                        },
                        label = { Text(etiqueta) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Palas de la hélice:")
            listOf(2, 3).forEach { opcion ->
                FilterChip(
                    selected = palas == opcion,
                    onClick = { palas = opcion },
                    label = { Text("$opcion") }
                )
            }
        }

        Button(
            onClick = {
                val rangos = Sensor.values().associateWith { sensor ->
                    val minimo = textos[sensor.ordinal * 2].toFloatOrNull()
                    val maximo = textos[sensor.ordinal * 2 + 1].toFloatOrNull()
                    if (minimo != null && maximo != null && minimo < maximo) {
                        Rango(minimo, maximo)
                    } else {
                        null
                    }
                }
                if (rangos.values.any { it == null }) {
                    avisar("Revisa que cada mínimo sea menor que su máximo")
                } else {
                    vm.guardar(Configuracion(rangos.mapValues { it.value!! }, palas))
                    onVolver()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar y volver")
        }
    }
}
