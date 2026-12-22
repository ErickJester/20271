package com.example.paralelepipedo

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.paralelepipedo.ui.theme.ParalelepipedoTheme

@Composable
fun PantallaVectores(modifier: Modifier = Modifier, onCalcular: (List<Double>) -> Unit = {}) {
    val context = LocalContext.current
    var valores by rememberSaveable { mutableStateOf(List(9) { "" }) }
    val ejes = listOf("x", "y", "z")
    val formato = Regex("-?\\d*\\.?\\d*")

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Titulo()

        for (fila in 0..2) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "V${fila + 1}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(36.dp)
                )
                for (columna in 0..2) {
                    val posicion = fila * 3 + columna
                    OutlinedTextField(
                        value = valores[posicion],
                        onValueChange = { nuevo ->
                            val texto = nuevo.replace(',', '.')
                            if (formato.matches(texto)) {
                                valores = valores.toMutableList().also { it[posicion] = texto }
                            }
                        },
                        placeholder = { Text("${ejes[columna]}${fila + 1}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = if (posicion < 8) ImeAction.Next else ImeAction.Done
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Button(
            onClick = {
                val numeros = valores.mapNotNull { it.toDoubleOrNull() }
                if (numeros.size == 9) {
                    onCalcular(numeros)
                } else {
                    Toast.makeText(context, "Completa los 9 valores", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("CALCULAR")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaVectoresPreview() {
    ParalelepipedoTheme {
        PantallaVectores()
    }
}
