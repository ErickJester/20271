package com.example.otrosfiltros

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.provider.MediaStore
import java.io.IOException
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import android.graphics.Color as AndroidColor

object FilterEngine {

    suspend fun apply(source: Bitmap, effect: ImageEffect, amount: Float): Bitmap {
        currentCoroutineContext().ensureActive()
        if (effect == ImageEffect.ORIGINAL || amount == 0f) return source
        return when (effect) {
            ImageEffect.ORIGINAL -> source
            ImageEffect.BW -> matrixFilter(source, ColorMatrix().apply { setSaturation(1f - amount) })
            ImageEffect.CONTRAST -> {
                val contrast = 1f + amount
                val offset = 128f * (1f - contrast)
                matrixFilter(source, escala(contrast, offset))
            }
            ImageEffect.EXPOSURE -> matrixFilter(source, escala(2.0.pow(amount.toDouble()).toFloat(), 0f))
            ImageEffect.HUE -> hsvFilter(source, amount, true)
            ImageEffect.SATURATED -> matrixFilter(source, ColorMatrix().apply { setSaturation(1f + amount) })
            ImageEffect.SHARPEN -> sharpen(source, amount)
            ImageEffect.VIBRANCE -> hsvFilter(source, amount, false)
            ImageEffect.VIGNETTE -> vignette(source, amount)
            ImageEffect.WHITE_BORDER -> whiteBorder(source, amount)
        }
    }

    private fun escala(factor: Float, offset: Float) = ColorMatrix(
        floatArrayOf(
            factor, 0f, 0f, 0f, offset,
            0f, factor, 0f, 0f, offset,
            0f, 0f, factor, 0f, offset,
            0f, 0f, 0f, 1f, 0f
        )
    )

    private fun matrixFilter(source: Bitmap, matrix: ColorMatrix): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        Canvas(result).drawBitmap(source, 0f, 0f, paint)
        return result
    }

    private suspend fun hsvFilter(source: Bitmap, amount: Float, rotateHue: Boolean): Bitmap {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        val hsv = FloatArray(3)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        for (y in 0 until height) {
            currentCoroutineContext().ensureActive()
            for (x in 0 until width) {
                val index = y * width + x
                val color = pixels[index]
                AndroidColor.colorToHSV(color, hsv)
                if (rotateHue) {
                    hsv[0] = (hsv[0] + 180f * amount) % 360f
                } else {
                    val saturation = hsv[1]
                    hsv[1] = (saturation * (1f + amount * (1f - saturation))).coerceIn(0f, 1f)
                }
                pixels[index] = AndroidColor.HSVToColor(AndroidColor.alpha(color), hsv)
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private suspend fun sharpen(source: Bitmap, amount: Float): Bitmap {
        val width = source.width
        val height = source.height
        val input = IntArray(width * height)
        source.getPixels(input, 0, width, 0, 0, width, height)
        val output = input.copyOf()

        fun channel(center: Int, top: Int, bottom: Int, left: Int, right: Int): Int =
            (center * (1f + 4f * amount) - amount * (top + bottom + left + right))
                .roundToInt()
                .coerceIn(0, 255)

        for (y in 1 until height - 1) {
            currentCoroutineContext().ensureActive()
            for (x in 1 until width - 1) {
                val index = y * width + x
                val center = input[index]
                val top = input[index - width]
                val bottom = input[index + width]
                val left = input[index - 1]
                val right = input[index + 1]
                output[index] = AndroidColor.argb(
                    AndroidColor.alpha(center),
                    channel(
                        AndroidColor.red(center), AndroidColor.red(top), AndroidColor.red(bottom),
                        AndroidColor.red(left), AndroidColor.red(right)
                    ),
                    channel(
                        AndroidColor.green(center), AndroidColor.green(top), AndroidColor.green(bottom),
                        AndroidColor.green(left), AndroidColor.green(right)
                    ),
                    channel(
                        AndroidColor.blue(center), AndroidColor.blue(top), AndroidColor.blue(bottom),
                        AndroidColor.blue(left), AndroidColor.blue(right)
                    )
                )
            }
        }
        return Bitmap.createBitmap(output, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun vignette(source: Bitmap, amount: Float): Bitmap {
        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val centerX = source.width / 2f
        val centerY = source.height / 2f
        val radius = sqrt(centerX * centerX + centerY * centerY)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                centerX,
                centerY,
                radius,
                intArrayOf(
                    AndroidColor.TRANSPARENT,
                    AndroidColor.TRANSPARENT,
                    AndroidColor.argb((210f * amount).roundToInt(), 0, 0, 0)
                ),
                floatArrayOf(0f, 0.4f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        Canvas(result).drawRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), paint)
        return result
    }

    private fun whiteBorder(source: Bitmap, amount: Float): Bitmap {
        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = Paint.Style.FILL
        }
        val width = source.width.toFloat()
        val height = source.height.toFloat()
        val border = min(width, height) * 0.08f * amount
        canvas.drawRect(0f, 0f, width, border, paint)
        canvas.drawRect(0f, height - border, width, height, paint)
        canvas.drawRect(0f, border, border, height - border, paint)
        canvas.drawRect(width - border, border, width, height - border, paint)
        return result
    }
}

object ImageFiles {

    private const val MAX_IMAGE_SIZE = 1800

    fun decode(source: ImageDecoder.Source): Bitmap {
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
            val width = info.size.width
            val height = info.size.height
            val scale = min(1f, MAX_IMAGE_SIZE.toFloat() / maxOf(width, height).toFloat())
            decoder.setTargetSize(
                (width * scale).roundToInt().coerceAtLeast(1),
                (height * scale).roundToInt().coerceAtLeast(1)
            )
        }
        return if (decoded.config == Bitmap.Config.ARGB_8888) {
            decoded
        } else {
            decoded.copy(Bitmap.Config.ARGB_8888, false)
        }
    }

    fun save(context: Context, bitmap: Bitmap): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "imagen_filtrada_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FiltrosCompose")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values)
            ?: throw IOException("No se pudo crear el archivo.")
        try {
            val stream = resolver.openOutputStream(uri)
                ?: throw IOException("No se pudo abrir el archivo.")
            stream.use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw IOException("No se pudo codificar la imagen.")
                }
            }
            val published = resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                null,
                null
            )
            if (published == 0) throw IOException("No se pudo publicar la imagen.")
            return uri
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }
}
