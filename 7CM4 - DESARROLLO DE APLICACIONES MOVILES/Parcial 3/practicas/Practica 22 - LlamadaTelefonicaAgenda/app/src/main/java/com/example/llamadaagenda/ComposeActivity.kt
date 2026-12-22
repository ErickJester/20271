package com.example.llamadaagenda

import android.Manifest
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class ComposeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PantallaPrincipal()
                }
            }
        }
    }
}

private fun mostrarMensaje(context: Context, mensaje: String) {
    Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
}

private fun abrir(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        mostrarMensaje(context, "No se pudo completar la acción")
    } catch (e: SecurityException) {
        mostrarMensaje(context, "Acceso no autorizado")
    }
}

private fun realizarLlamada(context: Context, numero: String) {
    abrir(context, Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(numero))))
}

@Composable
private fun PantallaPrincipal() {
    val context = LocalContext.current
    var numero by rememberSaveable { mutableStateOf("") }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var numeroPendiente by rememberSaveable { mutableStateOf("") }

    val permisoLlamada = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            realizarLlamada(context, numeroPendiente)
        } else {
            mostrarMensaje(context, "Acceso no autorizado")
        }
        numeroPendiente = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x0F03A9F4))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(8.dp)
    ) {
        Text(
            text = "Angel Frausto Robles",
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold
        )
        FilaEntrada(numero, { numero = it }, "...ingresar número...", KeyboardType.Phone, R.drawable.phone, "Llamar") {
            val telefono = numero.trim()
            if (telefono.isBlank()) {
                mostrarMensaje(context, "Ingresa un número de teléfono")
            } else if (context.checkSelfPermission(Manifest.permission.CALL_PHONE) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                realizarLlamada(context, telefono)
            } else {
                numeroPendiente = telefono
                permisoLlamada.launch(Manifest.permission.CALL_PHONE)
            }
        }
        FilaEntrada(busqueda, { busqueda = it }, "...buscar...", KeyboardType.Text, R.drawable.eye, "Buscar en la web") {
            abrir(context, Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, busqueda))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable { abrir(context, Intent(context, AgendaVozActivity::class.java)) },
            contentAlignment = Alignment.Center
        ) {
            Text("...Acceder a mi agenda desde aquí...")
        }
        IconButton(
            onClick = { abrir(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(Color(0x3CDC3993))
        ) {
            Icon(
                painter = painterResource(R.drawable.camera),
                contentDescription = "Abrir cámara",
                modifier = Modifier.size(24.dp),
                tint = Color.Unspecified
            )
        }
    }
}

@Composable
private fun FilaEntrada(
    valor: String,
    alCambiar: (String) -> Unit,
    sugerencia: String,
    teclado: KeyboardType,
    icono: Int,
    descripcion: String,
    alPulsar: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextField(
            value = valor,
            onValueChange = alCambiar,
            placeholder = { Text(sugerencia) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = teclado),
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = alPulsar,
            modifier = Modifier
                .size(56.dp)
                .background(Color(0x7CFFEB3B))
        ) {
            Icon(
                painter = painterResource(icono),
                contentDescription = descripcion,
                tint = Color.Unspecified
            )
        }
    }
}
