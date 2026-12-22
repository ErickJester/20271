package com.example.proyecto_parcial2.datos

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONException
import org.json.JSONObject
import java.net.URI
import java.util.Locale

class ConexionEsp32(context: Context, private val scope: CoroutineScope) {

    enum class Estado { DESCONECTADO, CONECTANDO, CONECTADO }

    private val _estado = MutableStateFlow(Estado.DESCONECTADO)
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    private val _lecturas = MutableSharedFlow<Lectura>(extraBufferCapacity = 16)
    val lecturas: SharedFlow<Lectura> = _lecturas.asSharedFlow()

    private val _confirmaciones = MutableSharedFlow<Float>(extraBufferCapacity = 4)
    val confirmaciones: SharedFlow<Float> = _confirmaciones.asSharedFlow()

    var alConectar: (() -> Unit)? = null

    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private var callbackRed: ConnectivityManager.NetworkCallback? = null

    @Volatile private var cliente: WebSocketClient? = null
    @Volatile private var deseaConectado = false
    private var uri: URI? = null
    private var reconexion: Job? = null

    fun conectar(ip: String, puerto: Int) {
        deseaConectado = true
        uri = URI("ws://$ip:$puerto")
        vincularWifi()
        abrir()
    }

    fun desconectar() {
        deseaConectado = false
        reconexion?.cancel()
        val anterior = cliente
        cliente = null
        runCatching { anterior?.close() }
        desvincularWifi()
        _estado.value = Estado.DESCONECTADO
    }

    fun enviarConfiguracion(config: Configuracion): Boolean {
        val c = cliente ?: return false
        if (!c.isOpen) return false
        val factor = String.format(Locale.US, "%.3f", config.factorVoltaje)
        val rpmMax = config.rango(TipoSensor.RPM).maximo.toInt()
        val json = "{\"tipo\":\"config\",\"factorVolt\":$factor,\"aspas\":${config.numAspas},\"rpmMax\":$rpmMax}"
        return runCatching { c.send(json) }.isSuccess
    }

    private fun abrir() {
        val destino = uri ?: return
        val anterior = cliente
        cliente = null
        runCatching { anterior?.close() }
        _estado.value = Estado.CONECTANDO

        val nuevo = object : WebSocketClient(destino) {
            override fun onOpen(handshakedata: ServerHandshake?) {
                if (this !== cliente) return
                _estado.value = Estado.CONECTADO
                alConectar?.invoke()
            }

            override fun onMessage(message: String?) {
                if (this !== cliente || message == null) return
                procesar(message)
            }

            override fun onClose(code: Int, reason: String?, remote: Boolean) {
                if (this === cliente) alPerderConexion()
            }

            override fun onError(ex: Exception?) {
                ex?.printStackTrace()
                if (this === cliente) alPerderConexion()
            }
        }
        nuevo.connectionLostTimeout = 5
        cliente = nuevo
        nuevo.connect()
    }

    private fun alPerderConexion() {
        if (!deseaConectado) {
            _estado.value = Estado.DESCONECTADO
            return
        }
        _estado.value = Estado.CONECTANDO
        if (reconexion?.isActive == true) return
        reconexion = scope.launch {
            delay(3000)
            if (deseaConectado) abrir()
        }
    }

    private fun procesar(texto: String) {
        try {
            val json = JSONObject(texto)
            when {
                json.optString("tipo") == "ack" ->
                    _confirmaciones.tryEmit(json.optDouble("factorVolt", 1.0).toFloat())

                json.has("rpm") -> {
                    fun temperatura(clave: String): Float? =
                        json.optDouble(clave, -999.0).takeIf { !it.isNaN() && it > -900.0 }?.toFloat()
                    _lecturas.tryEmit(
                        Lectura(
                            rpm = json.optDouble("rpm", 0.0).toFloat(),
                            volts = json.optDouble("volts", 0.0).toFloat(),
                            temperatura = temperatura("temp"),
                            temperaturaAmbiente = temperatura("tempAmb"),
                            gauss = json.optDouble("gauss", 0.0).toFloat()
                        )
                    )
                }
            }
        } catch (e: JSONException) {
        }
    }

    private fun vincularWifi() {
        val connectivity = connectivity ?: return
        if (callbackRed != null) return
        val solicitud = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                connectivity.bindProcessToNetwork(network)
            }

            override fun onLost(network: Network) {
                connectivity.bindProcessToNetwork(null)
            }
        }
        runCatching {
            connectivity.registerNetworkCallback(solicitud, callback)
            callbackRed = callback
        }
    }

    private fun desvincularWifi() {
        val callback = callbackRed ?: return
        callbackRed = null
        runCatching { connectivity?.unregisterNetworkCallback(callback) }
        runCatching { connectivity?.bindProcessToNetwork(null) }
    }
}
