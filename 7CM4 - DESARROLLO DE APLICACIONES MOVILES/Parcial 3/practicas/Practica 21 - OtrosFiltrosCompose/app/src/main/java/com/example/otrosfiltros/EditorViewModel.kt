package com.example.otrosfiltros

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ImageEffect(val title: String) {
    ORIGINAL("Original"),
    BW("Blanco y negro"),
    CONTRAST("Contraste"),
    EXPOSURE("Exposición"),
    HUE("Tono"),
    SATURATED("Saturación"),
    SHARPEN("Nitidez"),
    VIBRANCE("Vivacidad"),
    VIGNETTE("Viñeta"),
    WHITE_BORDER("Borde blanco")
}

data class EditorState(
    val preview: Bitmap? = null,
    val effect: ImageEffect = ImageEffect.ORIGINAL,
    val intensity: Float = 0.6f,
    val busy: Boolean = true,
    val status: String = "Preparando editor...",
    val message: String? = null
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.applicationContext
    private var original: Bitmap? = null
    private val _state = MutableStateFlow(EditorState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val sample = withContext(Dispatchers.IO) {
                    val exists = app.assets.list("")?.contains("sample_image.jpg") == true
                    if (exists) {
                        ImageFiles.decode(ImageDecoder.createSource(app.assets, "sample_image.jpg"))
                    } else {
                        null
                    }
                }
                original = sample
                _state.value = EditorState(preview = sample, busy = false, status = "")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = EditorState(
                    busy = false,
                    status = "",
                    message = "No se pudo cargar la imagen de muestra."
                )
            }
        }
    }

    fun openImage(uri: Uri) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, status = "Cargando imagen...", message = null)
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    ImageFiles.decode(ImageDecoder.createSource(app.contentResolver, uri))
                }
                original = bitmap
                _state.value = EditorState(preview = bitmap, busy = false, status = "")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "No se pudo abrir la imagen seleccionada.")
            } finally {
                _state.value = _state.value.copy(busy = false, status = "")
            }
        }
    }

    fun applyEffect(effect: ImageEffect, intensity: Float = _state.value.intensity) {
        val source = original ?: return
        if (_state.value.busy) return
        val amount = intensity.coerceIn(0f, 1f)
        _state.value = _state.value.copy(
            busy = true,
            status = "Aplicando ${effect.title.lowercase()}...",
            message = null
        )
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    FilterEngine.apply(source, effect, amount)
                }
                _state.value = _state.value.copy(preview = result, effect = effect, intensity = amount)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "No se pudo aplicar el filtro.")
            } finally {
                _state.value = _state.value.copy(busy = false, status = "")
            }
        }
    }

    fun saveImage() {
        val bitmap = _state.value.preview ?: return
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, status = "Guardando imagen...", message = null)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { ImageFiles.save(app, bitmap) }
                _state.value = _state.value.copy(message = "Imagen guardada en Pictures/FiltrosCompose.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "No se pudo guardar la imagen.")
            } finally {
                _state.value = _state.value.copy(busy = false, status = "")
            }
        }
    }

    fun clearMessage(message: String) {
        if (_state.value.message == message) {
            _state.value = _state.value.copy(message = null)
        }
    }
}
