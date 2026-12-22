package com.example.paralelepipedo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.paralelepipedo.ui.theme.ParalelepipedoTheme
import kotlinx.coroutines.delay

@Composable
fun PantallaResultados(
    volumen: Double,
    area: Double,
    modifier: Modifier = Modifier,
    onOtro: () -> Unit = {}
) {
    var bloqueada by rememberSaveable { mutableStateOf(false) }
    var segundos by rememberSaveable { mutableIntStateOf(5) }

    LaunchedEffect(bloqueada) {
        if (bloqueada) {
            while (segundos > 0) {
                delay(1000)
                segundos--
            }
            onOtro()
        }
    }

    BackHandler(enabled = bloqueada) {}

    Column(
        modifier = modifier
            .fillMaxSize()
            .alpha(if (bloqueada) 0.4f else 1f)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Titulo()
        Resultado("Volumen:", volumen)
        Resultado("Área:", area)
        Button(
            onClick = { bloqueada = true },
            enabled = !bloqueada,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (bloqueada) "Espera $segundos s" else "Otro cálculo")
        }
    }
}

@Composable
fun Resultado(etiqueta: String, valor: Double) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = etiqueta,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .border(1.dp, MaterialTheme.colorScheme.outline)
                .padding(14.dp)
        )
        Text(
            text = "%.2f".format(valor),
            fontSize = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .border(1.dp, MaterialTheme.colorScheme.outline)
                .padding(14.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaResultadosPreview() {
    ParalelepipedoTheme {
        PantallaResultados(volumen = 6.0, area = 22.0)
    }
}
