package com.example.proyecto_parcial2.ia

import android.content.Context
import android.net.Uri
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

class MotorGemma(private val context: Context) {

    sealed interface Estado {
        data object SinModelo : Estado
        data class Cargando(val detalle: String) : Estado
        data class Listo(val backend: String) : Estado
        data class Error(val mensaje: String) : Estado
    }

    private val hilo = Executors.newSingleThreadExecutor()
    private val despachador = hilo.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + despachador)
    private val candado = Mutex()

    private var engine: Engine? = null
    private var conversacion: Conversation? = null
    private var instruccionSistema: String = Prompts.SISTEMA_PREDETERMINADO

    private val _estado = MutableStateFlow<Estado>(Estado.SinModelo)
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    fun cargar(ruta: String, usarGpu: Boolean, instruccion: String) {
        scope.launch {
            candado.withLock {
                liberar()
                instruccionSistema = instruccion
                if (!File(ruta).exists()) {
                    _estado.value = Estado.SinModelo
                    return@withLock
                }
                val opciones = buildList<Pair<String, Backend>> {
                    if (usarGpu) add("GPU" to Backend.GPU())
                    add("CPU" to Backend.CPU())
                }
                var ultimoError: Throwable? = null
                for ((nombre, backend) in opciones) {
                    _estado.value = Estado.Cargando("Cargando modelo ($nombre)…")
                    try {
                        val nuevo = Engine(
                            EngineConfig(
                                modelPath = ruta,
                                backend = backend,
                                cacheDir = context.cacheDir.path
                            )
                        )
                        nuevo.initialize()
                        engine = nuevo
                        conversacion = nuevo.createConversation(configuracionConversacion())
                        _estado.value = Estado.Listo(nombre)
                        return@withLock
                    } catch (e: Throwable) {
                        ultimoError = e
                        liberar()
                    }
                }
                _estado.value = Estado.Error(ultimoError?.message ?: "No se pudo cargar el modelo")
            }
        }
    }

    fun enviar(mensaje: String): Flow<String> = flow {
        val conv = conversacion ?: throw IllegalStateException("El modelo Gemma no está cargado")
        conv.sendMessageAsync(mensaje).collect { trozo -> emit(trozo.toString()) }
    }.flowOn(despachador)

    fun cancelar() {
        scope.launch { runCatching { conversacion?.cancelProcess() } }
    }

    fun reiniciarConversacion(instruccion: String) {
        scope.launch {
            candado.withLock {
                instruccionSistema = instruccion
                val motor = engine ?: return@withLock
                runCatching { conversacion?.close() }
                conversacion = null
                try {
                    conversacion = motor.createConversation(configuracionConversacion())
                } catch (e: Throwable) {
                    _estado.value = Estado.Error(e.message ?: "No se pudo crear la conversación")
                }
            }
        }
    }

    suspend fun copiarModelo(uri: Uri, progreso: (Float) -> Unit): String = withContext(Dispatchers.IO) {
        val carpeta = File(context.filesDir, "modelos").apply { mkdirs() }
        val destino = File(carpeta, "gemma-4-E2B-it.litertlm")
        val temporal = File(carpeta, "gemma-4-E2B-it.litertlm.tmp")
        val resolver = context.contentResolver
        val total = runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        }.getOrNull() ?: -1L

        val entrada = resolver.openInputStream(uri) ?: throw IOException("No se pudo abrir el archivo")
        entrada.use { input ->
            temporal.outputStream().use { output ->
                val buffer = ByteArray(1 shl 20)
                var copiados = 0L
                while (true) {
                    ensureActive()
                    val leidos = input.read(buffer)
                    if (leidos < 0) break
                    output.write(buffer, 0, leidos)
                    copiados += leidos
                    if (total > 0) progreso((copiados.toFloat() / total).coerceIn(0f, 1f))
                }
            }
        }
        if (destino.exists()) destino.delete()
        if (!temporal.renameTo(destino)) throw IOException("No se pudo guardar el modelo")
        destino.absolutePath
    }

    suspend fun descargar() {
        withContext(despachador) {
            candado.withLock {
                liberar()
                _estado.value = Estado.SinModelo
            }
        }
    }

    fun cerrar() {
        scope.launch {
            candado.withLock { liberar() }
        }.invokeOnCompletion {
            scope.cancel()
            hilo.shutdown()
        }
    }

    private fun configuracionConversacion() = ConversationConfig(
        systemInstruction = Contents.of(instruccionSistema),
        samplerConfig = SamplerConfig(topK = 40, topP = 0.95, temperature = 0.4)
    )

    private fun liberar() {
        runCatching { conversacion?.close() }
        conversacion = null
        runCatching { engine?.close() }
        engine = null
    }
}
