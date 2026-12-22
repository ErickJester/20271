package com.example.controlinteligente

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val UUID_SERIE = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
private const val MUESTRAS = 60

class ControlViewModel(aplicacion: Application) : AndroidViewModel(aplicacion) {

    private val preferencias = aplicacion.getSharedPreferences("control", Context.MODE_PRIVATE)
    private val modelo = File(aplicacion.filesDir, "gemma.litertlm")

    var configuracion by mutableStateOf(leerConfiguracion(preferencias))
        private set
    var lecturas by mutableStateOf<Map<Sensor, Float>>(emptyMap())
        private set
    var historial by mutableStateOf<Map<Sensor, List<Float>>>(emptyMap())
        private set
    var estadoBluetooth by mutableStateOf("Sin conexión")
        private set
    var estadoModelo by mutableStateOf(
        if (modelo.exists()) "Modelo disponible" else "Falta cargar el modelo (botón +)"
    )
        private set
    var respuesta by mutableStateOf("")
        private set
    var ocupado by mutableStateOf(false)
        private set

    private var conexion: Job? = null
    private var enlace: BluetoothSocket? = null
    private var motor: Engine? = null

    fun guardar(nueva: Configuracion) {
        configuracion = nueva
        guardarConfiguracion(preferencias, nueva)
        enviarPalas()
    }

    @SuppressLint("MissingPermission")
    fun dispositivos(): List<BluetoothDevice> {
        val administrador = getApplication<Application>()
            .getSystemService(BluetoothManager::class.java)
        return administrador?.adapter?.bondedDevices?.toList() ?: emptyList()
    }

    @SuppressLint("MissingPermission")
    fun conectar(dispositivo: BluetoothDevice) {
        desconectar()
        estadoBluetooth = "Conectando..."
        conexion = viewModelScope.launch(Dispatchers.IO) {
            var socket: BluetoothSocket? = null
            try {
                socket = dispositivo.createRfcommSocketToServiceRecord(UUID_SERIE)
                enlace = socket
                socket.connect()
                ensureActive()
                withContext(Dispatchers.Main) { estadoBluetooth = "Conectado a ${dispositivo.name}" }
                enviarPalas()
                socket.inputStream.bufferedReader().use { lector ->
                    while (true) {
                        val linea = lector.readLine() ?: break
                        val valores = interpretarLinea(linea) ?: continue
                        withContext(Dispatchers.Main) { recibir(valores) }
                    }
                }
                withContext(Dispatchers.Main) { estadoBluetooth = "Sin conexión" }
            } catch (e: IOException) {
                ensureActive()
                withContext(Dispatchers.Main) { estadoBluetooth = "No se pudo conectar" }
            } finally {
                socket?.close()
            }
        }
    }

    fun desconectar() {
        conexion?.cancel()
        enlace?.close()
        enlace = null
        estadoBluetooth = "Sin conexión"
    }

    private fun enviarPalas() {
        val socket = enlace ?: return
        val palas = configuracion.palas
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (socket.isConnected) socket.outputStream.write("$palas\n".toByteArray())
            } catch (e: IOException) {
                withContext(Dispatchers.Main) { estadoBluetooth = "Conexión perdida" }
            }
        }
    }

    private fun recibir(valores: Map<Sensor, Float>) {
        lecturas = valores
        historial = Sensor.values().associateWith {
            (historial[it].orEmpty() + valores.getValue(it)).takeLast(MUESTRAS)
        }
    }

    fun cargarModelo(uri: Uri) {
        if (ocupado) return
        ocupado = true
        estadoModelo = "Copiando modelo, puede tardar varios minutos..."
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    motor?.close()
                    motor = null
                    val temporal = File(modelo.path + ".tmp")
                    val entrada = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: throw IOException("No se pudo abrir el archivo")
                    entrada.use { origen ->
                        temporal.outputStream().use { destino -> origen.copyTo(destino) }
                    }
                    modelo.delete()
                    if (!temporal.renameTo(modelo)) throw IOException("No se pudo guardar el modelo")
                }
                estadoModelo = "Modelo disponible"
            } catch (e: Exception) {
                estadoModelo = "Error al copiar: ${e.message}"
            } finally {
                ocupado = false
            }
        }
    }

    fun consultar(instruccion: String) {
        if (ocupado) return
        if (!modelo.exists()) {
            respuesta = "Primero carga el modelo Gemma 4 con el botón +."
            return
        }
        ocupado = true
        respuesta = ""
        val mensaje = construirMensaje(instruccion)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.Default) {
                    val activo = motor ?: iniciarMotor()
                    activo.createConversation().use { conversacion ->
                        conversacion.sendMessageAsync(mensaje).collect { parte ->
                            withContext(Dispatchers.Main) { respuesta += parte.toString() }
                        }
                    }
                }
                estadoModelo = "Modelo listo"
            } catch (e: Exception) {
                respuesta = "Error de Gemma: ${e.message}"
            } finally {
                ocupado = false
            }
        }
    }

    private suspend fun iniciarMotor(): Engine {
        withContext(Dispatchers.Main) { estadoModelo = "Inicializando el modelo..." }
        val nuevo = Engine(
            EngineConfig(
                modelPath = modelo.absolutePath,
                backend = Backend.CPU(),
                cacheDir = getApplication<Application>().cacheDir.absolutePath
            )
        )
        nuevo.initialize()
        motor = nuevo
        return nuevo
    }

    private fun construirMensaje(instruccion: String): String {
        val medidas = Sensor.values().joinToString("\n") { sensor ->
            val rango = configuracion.rangos.getValue(sensor)
            "- ${sensor.nombre}: ${formatear(sensor, lecturas[sensor])} " +
                    "(rango de ${rango.minimo} a ${rango.maximo} ${sensor.unidad})"
        }
        val pedido = instruccion.ifBlank { "Evalúa el estado del sistema." }
        return "Eres el asistente de un sistema de control. Lecturas actuales:\n$medidas\n" +
                "Instrucción del usuario: $pedido\n" +
                "Responde en español, en máximo cuatro frases, e indica una decisión concreta. " +
                "Si un valor aparece como -- no hay lectura de ese sensor."
    }

    override fun onCleared() {
        desconectar()
        if (!ocupado) motor?.close()
    }
}
