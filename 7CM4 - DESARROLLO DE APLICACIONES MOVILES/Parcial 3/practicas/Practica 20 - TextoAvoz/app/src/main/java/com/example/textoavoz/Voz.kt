package com.example.textoavoz

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale

class Voz(private val context: Context) : TextToSpeech.OnInitListener {

    private var lista = false
    private val motor: TextToSpeech = TextToSpeech(context.applicationContext, this)
    private var porGuardar: File? = null

    override fun onInit(status: Int) {
        lista = status == TextToSpeech.SUCCESS
        if (!lista) {
            avisar("No se pudo inicializar el motor de voz")
            return
        }
        motor.setSpeechRate(1.0f)
        motor.setPitch(1.0f)
        motor.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}

            override fun onDone(id: String?) {
                if (id == "grabar") publicar()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                avisar("Error al generar la voz")
            }
        })
    }

    private fun preparar(texto: String, idioma: Locale): Boolean {
        if (!lista) {
            avisar("El motor de voz todavía no está listo")
            return false
        }
        if (texto.isBlank()) {
            avisar("Escribe un texto antes de continuar")
            return false
        }
        val resultado = motor.setLanguage(idioma)
        if (resultado == TextToSpeech.LANG_MISSING_DATA ||
            resultado == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            avisar("Idioma no disponible en este dispositivo")
            return false
        }
        return true
    }

    fun hablar(texto: String, idioma: Locale) {
        if (preparar(texto, idioma)) {
            motor.speak(texto.trim(), TextToSpeech.QUEUE_FLUSH, null, "hablar")
        }
    }

    fun grabar(texto: String, idioma: Locale) {
        if (!preparar(texto, idioma)) return
        val archivo = File(context.cacheDir, "voz_${idioma.language}_${System.currentTimeMillis()}.wav")
        porGuardar = archivo
        motor.synthesizeToFile(texto.trim(), null, archivo, "grabar")
    }

    private fun publicar() {
        val archivo = porGuardar ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val valores = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, archivo.name)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/x-wav")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/TextoAvoz")
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, valores
                ) ?: return avisar("No se pudo guardar el audio")
                context.contentResolver.openOutputStream(uri)?.use { salida ->
                    archivo.inputStream().use { it.copyTo(salida) }
                }
                avisar("Audio guardado en Music/TextoAvoz")
            } else {
                val destino = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), archivo.name)
                archivo.copyTo(destino, overwrite = true)
                avisar("Audio guardado en ${destino.path}")
            }
        } catch (e: java.io.IOException) {
            avisar("No se pudo guardar el audio")
        }
    }

    private fun avisar(mensaje: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, mensaje, Toast.LENGTH_SHORT).show()
        }
    }

    fun cerrar() {
        motor.stop()
        motor.shutdown()
    }
}

@Composable
fun rememberVoz(): Voz {
    val context = LocalContext.current
    val voz = remember { Voz(context) }
    DisposableEffect(voz) {
        onDispose { voz.cerrar() }
    }
    return voz
}

@Composable
fun Pantalla(titulo: String, contenido: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Scaffold(modifier = Modifier.fillMaxSize()) { interior ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(interior)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Angel Frausto Robles",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = titulo,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFC107))
                    .padding(12.dp),
                color = Color.Black,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            contenido()
        }
    }
}
