package com.example.proyecto_parcial2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.proyecto_parcial2.Autor
import com.example.proyecto_parcial2.ChatUi
import com.example.proyecto_parcial2.MensajeChat
import com.example.proyecto_parcial2.ia.MotorGemma
import com.example.proyecto_parcial2.ui.theme.RojoAceptar

@Composable
fun PanelGemma(
    estadoModelo: MotorGemma.Estado,
    chat: ChatUi,
    onAnalizar: () -> Unit,
    onEnviar: (String) -> Unit,
    onDetener: () -> Unit,
    onNuevaConversacion: () -> Unit,
    onAbrirConfiguracion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listo = estadoModelo is MotorGemma.Estado.Listo
    var decision by rememberSaveable { mutableStateOf("") }

    fun enviar() {
        if (decision.isBlank() || !listo || chat.generando) return
        onEnviar(decision)
        decision = ""
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "AI Gemma 4",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = textoEstado(estadoModelo),
                        style = MaterialTheme.typography.bodySmall,
                        color = when (estadoModelo) {
                            is MotorGemma.Estado.Error -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2
                    )
                }
                IconButton(onClick = onNuevaConversacion, enabled = listo && !chat.generando) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Nueva conversación")
                }
            }
            if (estadoModelo is MotorGemma.Estado.Cargando) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (chat.mensajes.isEmpty()) {
                    EstadoVacio(estadoModelo, onAbrirConfiguracion, Modifier.align(Alignment.Center))
                } else {
                    ListaMensajes(chat.mensajes)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAnalizar,
                    enabled = listo && !chat.generando,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Insights, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Analizar sensores")
                }
                if (chat.generando) {
                    OutlinedButton(onClick = onDetener, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Detener")
                    }
                }
            }

            OutlinedTextField(
                value = decision,
                onValueChange = { decision = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Digite o Ingrese su decisión...") },
                enabled = listo,
                maxLines = 4,
                shape = MaterialTheme.shapes.extraLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { enviar() }),
                trailingIcon = {
                    FilledIconButton(
                        onClick = { enviar() },
                        enabled = listo && !chat.generando && decision.isNotBlank(),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = RojoAceptar,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Aceptar decisión")
                    }
                }
            )
        }
    }
}

@Composable
private fun ListaMensajes(mensajes: List<MensajeChat>) {
    val estadoLista = rememberLazyListState()
    LaunchedEffect(mensajes.size) { estadoLista.animateScrollToItem(0) }
    LazyColumn(
        state = estadoLista,
        reverseLayout = true,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(mensajes.asReversed(), key = { it.id }) { BurbujaMensaje(it) }
    }
}

@Composable
private fun BurbujaMensaje(mensaje: MensajeChat) {
    val esUsuario = mensaje.autor == Autor.USUARIO
    val esquema = MaterialTheme.colorScheme
    val (fondo, texto) = when (mensaje.autor) {
        Autor.USUARIO -> esquema.primaryContainer to esquema.onPrimaryContainer
        Autor.GEMMA -> esquema.surfaceContainerHighest to esquema.onSurface
        Autor.SISTEMA -> esquema.tertiaryContainer to esquema.onTertiaryContainer
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (esUsuario) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = fondo,
            contentColor = texto,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (esUsuario) 18.dp else 4.dp,
                bottomEnd = if (esUsuario) 4.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (mensaje.enCurso && mensaje.texto.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Pensando…", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    SelectionContainer {
                        Text(markdownSimple(mensaje.texto), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun EstadoVacio(
    estado: MotorGemma.Estado,
    onAbrirConfiguracion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sinModelo = estado is MotorGemma.Estado.SinModelo || estado is MotorGemma.Estado.Error
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (estado is MotorGemma.Estado.Error) Icons.Filled.ErrorOutline else Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(40.dp)
        )
        if (sinModelo) {
            FilledTonalButton(onClick = onAbrirConfiguracion) { Text("Cargar modelo") }
        }
    }
}

private fun textoEstado(estado: MotorGemma.Estado): String = when (estado) {
    MotorGemma.Estado.SinModelo -> "Sin modelo"
    is MotorGemma.Estado.Cargando -> estado.detalle
    is MotorGemma.Estado.Listo -> "Gemma 4 E2B · ${estado.backend}"
    is MotorGemma.Estado.Error -> "Error: ${estado.mensaje}"
}

fun markdownSimple(texto: String): AnnotatedString = buildAnnotatedString {
    val lineas = texto.lines()
    lineas.forEachIndexed { indice, cruda ->
        val sinSangria = cruda.trimStart()
        when {
            sinSangria.startsWith("#") -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                agregarConNegritas(sinSangria.trimStart('#').trim())
            }
            sinSangria.startsWith("* ") || sinSangria.startsWith("- ") -> {
                append(" ".repeat(cruda.length - sinSangria.length))
                append("• ")
                agregarConNegritas(sinSangria.substring(2))
            }
            else -> agregarConNegritas(cruda)
        }
        if (indice < lineas.lastIndex) append('\n')
    }
}

private fun AnnotatedString.Builder.agregarConNegritas(linea: String) {
    linea.split("**").forEachIndexed { i, parte ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(parte) }
        else append(parte)
    }
}
