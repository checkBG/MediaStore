package org.example.project.similar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.project.model.Photo
import kotlin.math.min
import androidx.core.graphics.scale

/**
 * Android-реализация анализа изображений
 *
 * Картинка декодируется с downsample, чтобы не держать в памяти
 * полноразмерный снимок, затем приводится к квадрату,
 * уменьшается до 8x8 и 9x8 и превращается в подпись
 */
class AndroidSimilarPhotoRepository(
    private val context: Context
) : SimilarPhotoRepository {

    override suspend fun analyze(photo: Photo): ImageSignature? = withContext(Dispatchers.IO) {
        val bitmap = decodeSampled(photo.uri) ?: return@withContext null

        try {
            buildSignature(bitmap)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            bitmap.recycle()
        }
    }

    /** Декодирует изображение с уменьшением до [MAX_DECODE_SIZE] по стороне */
    private fun decodeSampled(uri: String): Bitmap? {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }

        resolver.openInputStream(uri.toUri())?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            /** @param inSampleSize отвечает за декодирование каждого
             * N-го пикселя, считаем по степени двойки в calculateSampleSize */
            inSampleSize = calculateSampleSize(
                width = bounds.outWidth,
                height = bounds.outHeight,
                targetSize = MAX_DECODE_SIZE
            )
            /** ARGB_8888 - четыре байта на пиксель (с прозрачностью) */
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        return resolver.openInputStream(uri.toUri())?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }

    /** buildSignature собирает перцептивную подпись
     *  изображения (ImageSignature) для поиска дубликатов/похожих картинок
     * */
    private fun buildSignature(bitmap: Bitmap): ImageSignature {
        val square = centerCropSquare(bitmap)

        /** 8 на 8 */
        val averageBitmap = square.scale(
            PerceptualHashCalculator.AVERAGE_HASH_SIDE,
            PerceptualHashCalculator.AVERAGE_HASH_SIDE
        )

        /** 9 на 8 */
        val differenceBitmap = square.scale(
            PerceptualHashCalculator.DIFFERENCE_HASH_WIDTH,
            PerceptualHashCalculator.DIFFERENCE_HASH_HEIGHT
        )

        try {
            val averageGray = grayscale(averageBitmap)
            val differenceGray = grayscale(differenceBitmap)

            return ImageSignature(
                averageHash = PerceptualHashCalculator.averageHash(averageGray),
                differenceHash = PerceptualHashCalculator.differenceHash(differenceGray),
                colorHistogram = colorHistogram(square)
            )
        } finally {
            averageBitmap.recycleIfNot(square)
            differenceBitmap.recycleIfNot(square)
            square.recycleIfNot(bitmap)
        }
    }

    /** Возвращает квадратный битмап, вырезанный по центру исходного */
    private fun centerCropSquare(bitmap: Bitmap): Bitmap {
        val side = min(bitmap.width, bitmap.height)
        if (side <= 0) return bitmap

        if (bitmap.width == side && bitmap.height == side) return bitmap

        val left = (bitmap.width - side) / 2
        val top = (bitmap.height - side) / 2
        return Bitmap.createBitmap(bitmap, left, top, side, side)
    }

    /** Яркость по формуле BT.601, построчно
     * Преобразует Bitmap в IntArray
     * Формула: 0.299 * R + 0.587 * G + 0.114 * B */
    private fun grayscale(bitmap: Bitmap): IntArray {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        /** Копирует все пиксели в IntArray */
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        return IntArray(pixels.size) { index ->
            val pixel = pixels[index]

            (
                    0.299f * Color.red(pixel) +
                            0.587f * Color.green(pixel) +
                            0.114f * Color.blue(pixel)
                    ).toInt()
        }
    }

    /**
     * RGB-гистограмма 4x4x4 = 64 бина, нормализованная по числу
     * пикселей (сумма = 1). Сэмплируем уменьшенную копию, чтобы
     * не перебирать миллионы пикселей
     */
    private fun colorHistogram(bitmap: Bitmap): List<Float> {
        val binsPerChannel = 4
        val sampleSide = 64
        val sample = bitmap.scale(sampleSide, sampleSide)

        try {
            val pixels = IntArray(sampleSide * sampleSide)
            sample.getPixels(pixels, 0, sampleSide, 0, 0, sampleSide, sampleSide)

            /** это счётчики: bins[i] = сколько пикселей с цветом
             * (R-бин, G-бин, B-бин)*/
            val bins = IntArray(binsPerChannel * binsPerChannel * binsPerChannel)

            for (pixel in pixels) {
                /** Квантование:
                 * 0-63 - бин 0
                 * 64-127 - бин 1
                 * 128-191 - бин 2
                 * 192-255 - бин 3*/
                val red = Color.red(pixel) * binsPerChannel / 256
                val green = Color.green(pixel) * binsPerChannel / 256
                val blue = Color.blue(pixel) * binsPerChannel / 256
                val index = (red * binsPerChannel + green) * binsPerChannel + blue
                bins[index]++
            }

            val total = pixels.size.toFloat()
            /**
             * Нормализация гистограммы:
             * превращает абсолютные счётчики (сколько пикселей попало в бин) в доли
             * */
            return bins.map { it / total }
        } finally {
            sample.recycleIfNot(bitmap)
        }
    }


    private fun calculateSampleSize(width: Int, height: Int, targetSize: Int): Int {
        var sampleSize = 1
        var currentWidth = width
        var currentHeight = height

        while (currentWidth / 2 >= targetSize && currentHeight / 2 >= targetSize) {
            currentWidth /= 2
            currentHeight /= 2
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun Bitmap.recycleIfNot(original: Bitmap) {
        if (this !== original) recycle()
    }

    private companion object {
        const val MAX_DECODE_SIZE = 256
    }
}
