package com.example.filtrosimagen

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                PantallaFiltros()
            }
        }
    }
}

@Composable
private fun PantallaFiltros() {
    val context = LocalContext.current
    val imagenInicial = remember(context) {
        val opciones = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        requireNotNull(
            BitmapFactory.decodeResource(context.resources, R.drawable.your_image, opciones)
        ) {
            "No se pudo cargar la imagen."
        }
    }
    var rutaImagen by rememberSaveable { mutableStateOf<String?>(null) }
    var originalBitmap by remember { mutableStateOf(imagenInicial) }
    var filtroSeleccionado by rememberSaveable { mutableStateOf(Filtro.ORIGINAL) }
    var imagenActual by remember(originalBitmap) { mutableStateOf(originalBitmap) }
    var procesando by remember { mutableStateOf(false) }

    val galeria = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            filtroSeleccionado = Filtro.ORIGINAL
            rutaImagen = uri.toString()
        }
    }

    LaunchedEffect(rutaImagen) {
        val ruta = rutaImagen ?: return@LaunchedEffect
        try {
            originalBitmap = withContext(Dispatchers.IO) {
                cargarImagen(context, Uri.parse(ruta))
            }
        } catch (e: IOException) {
            Toast.makeText(context, "No se pudo abrir la imagen", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(context, "No se pudo abrir la imagen", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(filtroSeleccionado, originalBitmap) {
        if (filtroSeleccionado == Filtro.ORIGINAL) {
            imagenActual = originalBitmap
        } else {
            procesando = true
            try {
                imagenActual = withContext(Dispatchers.Default) {
                    aplicarFiltro(originalBitmap, filtroSeleccionado)
                }
            } finally {
                procesando = false
            }
        }
    }

    val imagenCompose = remember(imagenActual) { imagenActual.asImageBitmap() }

    Scaffold(modifier = Modifier.fillMaxSize()) { paddingInterior ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingInterior)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Angel Frausto Robles",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Image(
                bitmap = imagenCompose,
                contentDescription = "Imagen con filtro",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentScale = ContentScale.Fit
            )
            if (procesando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Button(
                onClick = {
                    galeria.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !procesando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cargar de galería")
            }
            Filtro.values().forEach { filtro ->
                Button(
                    onClick = { filtroSeleccionado = filtro },
                    enabled = !procesando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(filtro.etiqueta)
                }
            }
        }
    }
}
