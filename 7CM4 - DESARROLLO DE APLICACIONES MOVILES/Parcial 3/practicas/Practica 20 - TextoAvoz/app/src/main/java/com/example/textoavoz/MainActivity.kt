package com.example.textoavoz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                val voz = rememberVoz()
                var texto by rememberSaveable { mutableStateOf("") }
                var ultimo by rememberSaveable { mutableStateOf("es") }

                Pantalla("Texto a voz") {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        label = { Text("Escribir el texto que se desea escuchar") }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                ultimo = "en"
                                voz.hablar(texto, Locale.ENGLISH)
                            },
                            enabled = texto.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Inglés")
                        }
                        Button(
                            onClick = {
                                ultimo = "es"
                                voz.hablar(texto, Locale("es", "ES"))
                            },
                            enabled = texto.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Español")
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
