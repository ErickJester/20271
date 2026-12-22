package com.example.proyecto_parcial2

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_parcial2.datos.ConexionEsp32
import com.example.proyecto_parcial2.datos.Configuracion
import com.example.proyecto_parcial2.datos.Lectura
import com.example.proyecto_parcial2.datos.RepositorioConfiguracion
import com.example.proyecto_parcial2.datos.TipoSensor
import com.example.proyecto_parcial2.datos.evaluarSensores
import com.example.proyecto_parcial2.ia.MotorGemma
import com.example.proyecto_parcial2.ia.Prompts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

const val PUNTOS_GRAFICA = 60

data class Telemetria(
    val ultima: Lectura? = null,
    val historial: Map<TipoSensor, List<Float>> = TipoSensor.entries.associateWith { emptyList() },
    val vigente: Boolean = false
)

enum class Autor { USUARIO, GEMMA, SISTEMA }

data class MensajeChat(
    val id: Long,
    val autor: Autor,
    val texto: String,
    val esAnalisis: Boolean = false,
    val enCurso: Boolean = false
)

data class ChatUi(
    val mensajes: List<MensajeChat> = emptyList(),
    val generando: Boolean = false
)

class ControlViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = RepositorioConfiguracion(app)
    private val _config = MutableStateFlow(repositorio.cargar())
    val config: StateFlow<Configuracion> = _config.asStateFlow()

    private val conexion = ConexionEsp32(app, viewModelScope)
    val estadoConexion: StateFlow<ConexionEsp32.Estado> = conexion.estado

    private val _telemetria = MutableStateFlow(Telemetria())
    val telemetria: StateFlow<Telemetria> = _telemetria.asStateFlow()

    private val motor = MotorGemma(app)
    val estadoGemma: StateFlow<MotorGemma.Estado> = motor.estado

    private val _chat = MutableStateFlow(ChatUi())
    val chat: StateFlow<ChatUi> = _chat.asStateFlow()

    private val _progresoCopia = MutableStateFlow<Float?>(null)
    val progresoCopia: StateFlow<Float?> = _progresoCopia.asStateFlow()

    private val _avisos = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val avisos: SharedFlow<String> = _avisos.asSharedFlow()

    private var generacion: Job? = null
    private var siguienteId = 0L

    init {
        viewModelScope.launch { conexion.lecturas.collect { agregarLectura(it) } }
        viewModelScope.launch {
            conexion.confirmaciones.collect { _avisos.emit("Configuración aplicada en el ESP32") }
        }
        conexion.alConectar = { conexion.enviarConfiguracion(_config.value) }
        viewModelScope.launch {
            while (isActive) {
                delay(1000)
                revisarVigencia()
            }
        }
        val cfg = _config.value
        cfg.rutaModelo?.let { motor.cargar(it, cfg.usarGpu, cfg.prompt) }
        conectar()
    }


    fun conectar() {
        val cfg = _config.value
        conexion.conectar(cfg.ip, cfg.puerto)
    }

    fun desconectar() {
        conexion.desconectar()
        _telemetria.update { it.copy(vigente = false) }
    }

    private fun agregarLectura(lectura: Lectura) {
        _telemetria.update { actual ->
            Telemetria(
                ultima = lectura,
                historial = TipoSensor.entries.associateWith { tipo ->
                    val anterior = actual.historial[tipo].orEmpty()
                    (anterior + (lectura.valor(tipo) ?: Float.NaN)).takeLast(PUNTOS_GRAFICA)
                },
                vigente = true
            )
        }
    }

    private fun revisarVigencia() {
        val actual = _telemetria.value
        val ultima = actual.ultima ?: return
        if (actual.vigente && System.currentTimeMillis() - ultima.instante > 3500) {
            _telemetria.update { it.copy(vigente = false) }
        }
    }


    private fun evaluacionesActuales() =
        evaluarSensores(_telemetria.value.ultima, _config.value)

    fun analizar() {
        val evaluaciones = evaluacionesActuales()
        if (_telemetria.value.ultima == null) {
            agregarMensajeSistema("Sin lecturas del ESP32.")
            return
        }
        preguntar(
            visible = "Analizar sensores",
            prompt = Prompts.analisis(evaluaciones, _config.value.margenAlerta, _telemetria.value.ultima),
            esAnalisis = true
        )
    }

    fun enviarMensaje(texto: String) {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return
        preguntar(
            visible = limpio,
            prompt = Prompts.conContexto(limpio, evaluacionesActuales()),
            esAnalisis = false
        )
    }

    fun detener() {
        motor.cancelar()
        viewModelScope.launch {
            delay(2000)
            if (_chat.value.generando) generacion?.cancel()
        }
    }

    fun nuevaConversacion() {
        if (_chat.value.generando) return
        motor.reiniciarConversacion(_config.value.prompt)
        _chat.value = ChatUi()
    }

    private fun preguntar(visible: String, prompt: String, esAnalisis: Boolean) {
        if (_chat.value.generando) return
        if (motor.estado.value !is MotorGemma.Estado.Listo) {
            agregarMensajeSistema("El modelo no está cargado.")
            return
        }
        val idPregunta = siguienteId++
        val idRespuesta = siguienteId++
        _chat.update {
            it.copy(
                mensajes = it.mensajes +
                    MensajeChat(idPregunta, Autor.USUARIO, visible, esAnalisis = esAnalisis) +
                    MensajeChat(idRespuesta, Autor.GEMMA, "", enCurso = true),
                generando = true
            )
        }
        generacion = viewModelScope.launch {
            try {
                motor.enviar(prompt).collect { trozo ->
                    actualizarMensaje(idRespuesta) { it.copy(texto = it.texto + trozo) }
                }
            } catch (e: CancellationException) {
                actualizarMensaje(idRespuesta) { it.copy(texto = it.texto + "\n\n(detenido)") }
            } catch (e: Throwable) {
                actualizarMensaje(idRespuesta) { it.copy(texto = it.texto + "\n\n[Error: ${e.message}]") }
            } finally {
                actualizarMensaje(idRespuesta) {
                    it.copy(enCurso = false, texto = it.texto.ifBlank { "(sin respuesta)" })
                }
                _chat.update { it.copy(generando = false) }
            }
        }
    }

    private fun actualizarMensaje(id: Long, cambio: (MensajeChat) -> MensajeChat) {
        _chat.update { chat ->
            chat.copy(mensajes = chat.mensajes.map { if (it.id == id) cambio(it) else it })
        }
    }

    private fun agregarMensajeSistema(texto: String) {
        _chat.update { it.copy(mensajes = it.mensajes + MensajeChat(siguienteId++, Autor.SISTEMA, texto)) }
    }


    fun guardarConfiguracion(nueva: Configuracion) {
        val anterior = _config.value
        _config.value = nueva
        repositorio.guardar(nueva)

        if (anterior.ip != nueva.ip || anterior.puerto != nueva.puerto) {
            conexion.desconectar()
            conectar()
        } else if (!conexion.enviarConfiguracion(nueva)) {
            viewModelScope.launch { _avisos.emit("Se enviará al ESP32 al conectar") }
        }
        val ruta = nueva.rutaModelo
        if (ruta != null && anterior.usarGpu != nueva.usarGpu) {
            motor.cargar(ruta, nueva.usarGpu, nueva.prompt)
            _chat.value = ChatUi()
        } else if (anterior.prompt != nueva.prompt) {
            nuevaConversacion()
        }
    }

    fun seleccionarModelo(uri: Uri) {
        if (_progresoCopia.value != null) return
        viewModelScope.launch {
            _progresoCopia.value = 0f
            try {
                motor.descargar()
                val ruta = motor.copiarModelo(uri) { _progresoCopia.value = it }
                val cfg = _config.value.copy(rutaModelo = ruta)
                _config.value = cfg
                repositorio.guardar(cfg)
                _chat.value = ChatUi()
                motor.cargar(ruta, cfg.usarGpu, cfg.prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                agregarMensajeSistema("No se pudo copiar el modelo: ${e.message}")
            } finally {
                _progresoCopia.value = null
            }
        }
    }

    override fun onCleared() {
        conexion.desconectar()
        motor.cerrar()
        super.onCleared()
    }
}
