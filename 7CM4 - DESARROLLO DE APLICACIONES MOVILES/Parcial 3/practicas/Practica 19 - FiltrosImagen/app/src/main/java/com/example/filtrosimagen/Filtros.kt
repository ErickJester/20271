package com.example.filtrosimagen

import android.graphics.Bitmap
import android.graphics.Color

enum class Filtro(val etiqueta: String) {
    GRISES("Filtro Grises"),
    BORROSO("Filtro Borroso"),
    INVERTIDO("Filtro Invertido"),
    SEPIA("Filtro Sepia"),
    ORIGINAL("Restablecer")
}

fun aplicarFiltro(original: Bitmap, filtro: Filtro): Bitmap {
    if (filtro == Filtro.ORIGINAL) {
        return original
    }
    if (filtro == Filtro.BORROSO) {
        return aplicarDesenfoque(original)
    }
    val ancho = original.width
    val alto = original.height
    val pixeles = IntArray(ancho * alto)
    original.getPixels(pixeles, 0, ancho, 0, 0, ancho, alto)
    for (i in pixeles.indices) {
        val pixel = pixeles[i]
        val alpha = Color.alpha(pixel)
        val rojo = Color.red(pixel)
        val verde = Color.green(pixel)
        val azul = Color.blue(pixel)
        pixeles[i] = when (filtro) {
            Filtro.GRISES -> {
                val gris = (rojo + verde + azul) / 3
                Color.argb(alpha, gris, gris, gris)
            }
            Filtro.INVERTIDO -> Color.argb(alpha, 255 - rojo, 255 - verde, 255 - azul)
            Filtro.SEPIA -> {
                val nuevoRojo = (0.393 * rojo + 0.769 * verde + 0.189 * azul).toInt().coerceIn(0, 255)
                val nuevoVerde = (0.349 * rojo + 0.686 * verde + 0.168 * azul).toInt().coerceIn(0, 255)
                val nuevoAzul = (0.272 * rojo + 0.534 * verde + 0.131 * azul).toInt().coerceIn(0, 255)
                Color.argb(alpha, nuevoRojo, nuevoVerde, nuevoAzul)
            }
            else -> pixel
        }
    }
    return Bitmap.createBitmap(pixeles, ancho, alto, Bitmap.Config.ARGB_8888)
}

private fun aplicarDesenfoque(original: Bitmap, radio: Int = 2): Bitmap {
    require(radio >= 1)
    val ancho = original.width
    val alto = original.height
    val entrada = IntArray(ancho * alto)
    val salida = IntArray(ancho * alto)
    original.getPixels(entrada, 0, ancho, 0, 0, ancho, alto)
    for (y in 0 until alto) {
        for (x in 0 until ancho) {
            var sumaAlpha = 0
            var sumaRojo = 0
            var sumaVerde = 0
            var sumaAzul = 0
            var cantidad = 0
            val inicioY = (y - radio).coerceAtLeast(0)
            val finY = (y + radio).coerceAtMost(alto - 1)
            val inicioX = (x - radio).coerceAtLeast(0)
            val finX = (x + radio).coerceAtMost(ancho - 1)
            for (vecinoY in inicioY..finY) {
                for (vecinoX in inicioX..finX) {
                    val pixel = entrada[vecinoY * ancho + vecinoX]
                    sumaAlpha += Color.alpha(pixel)
                    sumaRojo += Color.red(pixel)
                    sumaVerde += Color.green(pixel)
                    sumaAzul += Color.blue(pixel)
                    cantidad++
                }
            }
            salida[y * ancho + x] = Color.argb(
                sumaAlpha / cantidad,
                sumaRojo / cantidad,
                sumaVerde / cantidad,
                sumaAzul / cantidad
            )
        }
    }
    return Bitmap.createBitmap(salida, ancho, alto, Bitmap.Config.ARGB_8888)
}
