package com.example.composeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val NOMBRE = "Vanesa Rodríguez Verdín Sandoval"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Navegacion(Modifier.padding(innerPadding))
                }
            }
        }
    }
}

// Estado que dice qué pantalla se ve: 0 = menú, 1 a 6 = ejercicio.
@Composable
fun Navegacion(modifier: Modifier = Modifier) {
    var pantalla by remember { mutableIntStateOf(0) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Etiqueta con el nombre: se muestra en el menú y en cada ejercicio.
        Text(text = NOMBRE, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        if (pantalla == 0) {
            Menu { pantalla = it }
        } else {
            when (pantalla) {
                1 -> Ejercicio1()
                2 -> Ejercicio2()
                3 -> Ejercicio3()
                4 -> Ejercicio4()
                5 -> Ejercicio5()
                6 -> Ejercicio6()
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = { pantalla = 0 }) { Text("Volver al menú") }
        }
    }
}

@Composable
fun Menu(alElegir: (Int) -> Unit) {
    Text("Compose: ejercicios", fontSize = 22.sp)
    Spacer(Modifier.height(12.dp))
    val titulos = listOf(
        "Ejercicio 1: Hola ESCOM",
        "Ejercicio 2: varias líneas de texto",
        "Ejercicio 3: texto con estilo",
        "Ejercicio 4: AnnotatedString",
        "Ejercicio 5: TextField",
        "Ejercicio 6: Button"
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        titulos.forEachIndexed { i, titulo ->
            Button(onClick = { alElegir(i + 1) }, modifier = Modifier.fillMaxWidth()) { Text(titulo) }
        }
    }
}

// Ejercicio 1: el texto más simple.
@Composable
fun Ejercicio1() {
    Text(text = "Hola ESCOM!")
}

// Ejercicio 2: el salto de línea \n separa el texto en varias líneas.
@Composable
fun Ejercicio2() {
    Text(text = "Instituto\nPolitécnico\nNacional")
}

// Ejercicio 3: color, tamaño y grosor de la letra. Además, otros atributos de Text.
@Composable
fun Ejercicio3() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Instituto\nPolitécnico\nNacional",
            color = Color.Blue,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Otro tipo de estilo: cursiva y subrayado",
            fontStyle = FontStyle.Italic,
            textDecoration = TextDecoration.Underline,
            letterSpacing = 1.sp
        )
    }
}

// Ejercicio 4: buildAnnotatedString da estilo solo a una parte de la línea.
@Composable
fun Ejercicio4() {
    Text(
        text = buildAnnotatedString {
            append("ESCOM está en el ")
            withStyle(style = SpanStyle(color = Color.Red, fontWeight = FontWeight.Bold)) {
                append("Instituto Politécnico Nacional")
            }
        }
    )
}

// Ejercicio 5: TextField. "textState" guarda el texto y se actualiza en onValueChange.
@Composable
fun Ejercicio5() {
    var textState by remember { mutableStateOf("Algún título") }
    Column {
        TextField(
            value = textState,
            onValueChange = { newValue -> textState = newValue },
            label = { Text("Ingresar datos") }
        )
        Spacer(Modifier.height(8.dp))
        Text("Texto escrito: $textState")
    }
}

// Ejercicio 6: un Button con un Text adentro, y una acción en onClick.
@Composable
fun Ejercicio6() {
    var mensaje by remember { mutableStateOf("") }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(onClick = { mensaje = "Botón Aceptar pulsado" }) {
            Text(text = "Aceptar")
        }
        Spacer(Modifier.height(8.dp))
        Text(mensaje)
    }
}
