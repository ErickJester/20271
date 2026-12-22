package com.example.textoavoz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.util.Locale

private val IDIOMAS = listOf(
    "Inglés" to "en",
    "Francés" to "fr",
    "Alemán" to "de",
    "Italiano" to "it",
    "Español" to "es"
)

class IdiomasActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                val voz = rememberVoz()
                var texto by rememberSaveable { mutableStateOf("") }
                var ultimo by rememberSaveable { mutableStateOf("es") }

                Pantalla("Cinco idiomas") {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        label = { Text("Escribir en el idioma que se va a escuchar") }
                    )
                    IDIOMAS.forEach { (nombre, codigo) ->
                        Button(
                            onClick = {
                                ultimo = codigo
                                voz.hablar(texto, Locale(codigo))
                            },
                            enabled = texto.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(nombre)
                        }
                    }
                    OutlinedButton(
                        onClick = { voz.grabar(texto, Locale(ultimo)) },
                        enabled = texto.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar audio")
                    }
                }
            }
        }
    }
}
