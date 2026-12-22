package com.example.compose

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.compose.ui.theme.ComposeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ComposeTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = { NombreAlumno() }
                ) { innerPadding ->
                    var validado by rememberSaveable { mutableStateOf(false) }

                    if (validado) {
                        BackHandler { validado = false }
                        PantallaImagen(modifier = Modifier.padding(innerPadding))
                    } else {
                        PantallaInicio(
                            modifier = Modifier.padding(innerPadding),
                            onValida = { validado = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NombreAlumno() {
    Text(
        text = "Angel Frausto Robles",
        textAlign = TextAlign.Center,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp)
    )
}

@Composable
fun PantallaInicio(modifier: Modifier = Modifier, onValida: () -> Unit = {}) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Encabezado()
        SeccionClave(onValida)
    }
}

@Composable
fun Encabezado() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "USUARIO",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outline)
                .padding(horizontal = 32.dp, vertical = 12.dp)
        )
        Icon(
            painter = painterResource(R.drawable.mano_corazon),
            contentDescription = "Imagen de usuario",
            modifier = Modifier.size(96.dp)
        )
    }
}

@Composable
fun SeccionClave(onValida: () -> Unit) {
    val context = LocalContext.current
    val datos = remember { context.getSharedPreferences("datos", Context.MODE_PRIVATE) }
    var claveCifrada by remember { mutableStateOf(datos.getString("clave", null)) }
    var clave by rememberSaveable { mutableStateOf("") }
    var cambiando by rememberSaveable { mutableStateOf(false) }

    fun avisar(mensaje: String) {
        Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
    }

    fun guardarClave() {
        val nueva = Cifrado.cifrar(clave)
        datos.edit().putString("clave", nueva).apply()
        claveCifrada = nueva
        clave = ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (cambiando) "Nueva:" else "Clave:",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outline)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        )
        OutlinedTextField(
            value = clave,
            onValueChange = { nuevo ->
                if (nuevo.length <= 3 && nuevo.all { it.isLetterOrDigit() }) clave = nuevo
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp)
        )
    }

    if (cambiando) {
        Button(
            onClick = {
                if (clave.length < 3) {
                    avisar("La contraseña debe tener 3 caracteres")
                } else {
                    guardarClave()
                    cambiando = false
                    avisar("Nueva contraseña guardada")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 96.dp)
        ) {
            Text("Guardar nueva contraseña")
        }
    } else {
        if (claveCifrada != null) {
            Button(
                onClick = {
                    clave = ""
                    cambiando = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
            ) {
                Text("Nueva clave")
            }
        }

        Button(
            onClick = {
                val guardada = claveCifrada
                if (clave.length < 3) {
                    avisar("La contraseña debe tener 3 caracteres")
                } else if (guardada == null) {
                    guardarClave()
                    avisar("contraseña guardada.")
                } else if (Cifrado.descifrar(guardada) == clave) {
                    avisar("contraseña correcta")
                    onValida()
                } else {
                    avisar("contraseña incorrecta")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
        ) {
            Text(if (claveCifrada == null) "Guardar contraseña" else "Validar")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaInicioPreview() {
    ComposeTheme {
        PantallaInicio()
    }
}
