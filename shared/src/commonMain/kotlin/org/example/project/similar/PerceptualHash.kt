package org.example.project.similar

/**
 * 64-битный перцептивный хеш изображения
 *
 * Два похожих изображения дают близкие хеши: расстояние Хэмминга между
 * ними мало. Хеш устойчив к небольшим изменениям яркости, сжатию JPEG
 * и незначительному масштабированию
 */
data class PerceptualHash(val bits: Long) {

    /**
     * Сколько бит отличается. 0 - изображения идентичны по этому хешу.
     */
    fun hammingDistance(other: PerceptualHash): Int =
        (bits xor other.bits).countOneBits()

    /**
     * Схожесть в диапазоне 0..1, где 1 - полное совпадение
     */
    fun similarity(other: PerceptualHash): Float =
        1f - hammingDistance(other).toFloat() / BIT_COUNT

    companion object {
        const val BIT_COUNT = Long.SIZE_BITS
    }
}

/**
 * Вычисление перцептивных хешей из массива grayscale-пикселей
 *
 * Пиксели — это яркость 0..255, упакованная построчно:
 * gray[y * width + x]
 */
object PerceptualHashCalculator {

    const val AVERAGE_HASH_SIDE = 8
    const val DIFFERENCE_HASH_WIDTH = 9
    const val DIFFERENCE_HASH_HEIGHT = 8

    /**
     * Average hash (aHash)
     *
     * Изображение уменьшается до 8x8, считается средняя яркость,
     * и каждый бит = "пиксель ярче среднего". Хорошо ловит общую
     * композицию и освещённость
     *
     * @param gray 64 значения яркости (8x8).
     */
    fun averageHash(gray: IntArray): PerceptualHash {
        val size = AVERAGE_HASH_SIDE * AVERAGE_HASH_SIDE
        require(gray.size == size) { "aHash ожидает $size пикселей, получено ${gray.size}" }

        var sum = 0L
        for (value in gray) sum += value
        val mean = sum.toDouble() / size

        var bits = 0L
        for (index in 0 ..< size) {
            if (gray[index] >= mean) {
                bits = bits or (1L shl index) // 1L СДВИГ_ВЛЕВО index
            }
        }
        return PerceptualHash(bits)
    }

    /**
     * Difference hash (dHash)
     *
     * Изображение уменьшается до 9x8, и каждый бит = "левый пиксель
     * ярче правого". Хорошо ловит структуру и градиенты, устойчив
     * к изменению общей яркости
     *
     * @param gray 72 значения яркости (9x8)
     */
    fun differenceHash(gray: IntArray): PerceptualHash {
        val width = DIFFERENCE_HASH_WIDTH
        val height = DIFFERENCE_HASH_HEIGHT
        val size = width * height
        require(gray.size == size) { "dHash ожидает $size пикселей, получено ${gray.size}" }

        var bits = 0L
        var bitIndex = 0
        for (y in 0 ..< height) {
            val rowStart = y * width
            for (x in 0 ..< width - 1) {
                if (gray[rowStart + x] > gray[rowStart + x + 1]) {
                    bits = bits or (1L shl bitIndex)
                }
                bitIndex++
            }
        }
        return PerceptualHash(bits)
    }
}
