package com.example.paralelepipedo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.paralelepipedo.ui.theme.ParalelepipedoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParalelepipedoTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = { NombreAlumno() }
                ) { innerPadding ->
                    var datos by rememberSaveable { mutableStateOf<List<Double>?>(null) }
                    val actuales = datos

                    if (actuales == null) {
                        PantallaVectores(
                            modifier = Modifier.padding(innerPadding),
                            onCalcular = { datos = it }
                        )
                    } else {
                        BackHandler { datos = null }
                        PantallaResultados(
                            volumen = volumen(actuales),
                            area = area(actuales),
                            modifier = Modifier.padding(innerPadding),
                            onOtro = { datos = null }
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
fun Titulo() {
    Text(
        text = "Paralelepípedo",
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline)
            .padding(12.dp)
    )
}
