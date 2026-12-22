package com.example.textoavoz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.Locale

private val LENGUAS = listOf("es" to "Español", "en" to "Inglés", "fr" to "Francés")

class TraductorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                val voz = rememberVoz()
                var texto by rememberSaveable { mutableStateOf("") }
                var origen by rememberSaveable { mutableStateOf("es") }
                var destino by rememberSaveable { mutableStateOf("en") }
                var traduccion by rememberSaveable { mutableStateOf("") }
                var estado by rememberSaveable { mutableStateOf("") }

                Pantalla("Traductor") {
                    Selector("De:", origen) { origen = it }
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Texto a traducir") },
                        minLines = 3
                    )
                    Selector("A:", destino) { destino = it }
                    Button(
                        onClick = {
                            traducir(texto, origen, destino, { estado = it }) { traduccion = it }
                        },
                        enabled = texto.isNotBlank() && origen != destino,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Traducir")
                    }
                    Text(estado)
                    Text(
                        text = traduccion,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { voz.hablar(traduccion, Locale(destino)) },
                            enabled = traduccion.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Escuchar")
                        }
                        OutlinedButton(
                            onClick = { voz.grabar(traduccion, Locale(destino)) },
                            enabled = traduccion.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Guardar audio")
                        }
                    }
                }
            }
        }
    }

    private fun traducir(
        texto: String,
        origen: String,
        destino: String,
        estado: (String) -> Unit,
        resultado: (String) -> Unit
    ) {
        val traductor = Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(origen)
                .setTargetLanguage(destino)
                .build()
        )
        estado("Preparando el idioma (la primera vez requiere internet)...")
        traductor.downloadModelIfNeeded()
            .onSuccessTask { traductor.translate(texto) }
            .addOnSuccessListener {
                resultado(it)
                estado("")
            }
            .addOnFailureListener { estado("No se pudo traducir: ${it.message}") }
            .addOnCompleteListener { traductor.close() }
    }
}

@Composable
private fun Selector(etiqueta: String, actual: String, alElegir: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(etiqueta)
        LENGUAS.forEach { (codigo, nombre) ->
            FilterChip(
                selected = actual == codigo,
                onClick = { alElegir(codigo) },
                label = { Text(nombre) }
            )
        }
    }
}
