package com.example.filtrosimagen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build

fun cargarImagen(context: Context, uri: Uri): Bitmap {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val fuente = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(fuente) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize(reduccion(info.size.width, info.size.height))
        }
    }
    val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, opciones)
    }
    opciones.inSampleSize = reduccion(opciones.outWidth, opciones.outHeight)
    opciones.inJustDecodeBounds = false
    val imagen = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, opciones)
    }
    return requireNotNull(imagen)
}

private fun reduccion(ancho: Int, alto: Int): Int = (maxOf(ancho, alto) / 1280).coerceAtLeast(1)
