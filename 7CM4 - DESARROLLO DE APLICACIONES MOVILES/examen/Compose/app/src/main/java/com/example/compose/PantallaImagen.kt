package com.example.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.compose.ui.theme.ComposeTheme

@Composable
fun PantallaImagen(modifier: Modifier = Modifier) {
    val robot = painterResource(R.drawable.robot_android)
    val color = MaterialTheme.colorScheme.onBackground
    var x by rememberSaveable { mutableFloatStateOf(0f) }
    var y by rememberSaveable { mutableFloatStateOf(0f) }
    var angulo by rememberSaveable { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Encabezado()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(Unit) {
                    detectTapGestures { punto ->
                        x = punto.x - size.width / 2f
                        y = punto.y - size.height / 2f
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, arrastre, _, giro ->
                        x += arrastre.x
                        y += arrastre.y
                        angulo += giro
                    }
                }
        ) {
            val lado = 180.dp.toPx()
            translate(
                left = (size.width - lado) / 2 + x,
                top = (size.height - lado) / 2 + y
            ) {
                rotate(degrees = angulo, pivot = Offset(lado / 2, lado / 2)) {
                    with(robot) {
                        draw(size = Size(lado, lado), colorFilter = ColorFilter.tint(color))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaImagenPreview() {
    ComposeTheme {
        PantallaImagen()
    }
}
