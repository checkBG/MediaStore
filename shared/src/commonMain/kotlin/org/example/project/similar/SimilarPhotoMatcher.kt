package org.example.project.similar

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Результат сравнения двух фотографий
 */
data class SimilarPhotoMatch(
    val firstPhotoId: Long,
    val secondPhotoId: Long,
    val averageHashDistance: Int,
    val differenceHashDistance: Int,
    val averageHashSimilarity: Float,
    val differenceHashSimilarity: Float,
    val colorSimilarity: Float,
    val overallSimilarity: Float,
    val threshold: Float
) {
    /** Итоговый вердикт: считать ли фото похожими */
    val isSimilar: Boolean get() = overallSimilarity >= threshold

    /** Итоговая схожесть в процентах для отображения */
    val percent: Int get() = (overallSimilarity * 100f).roundToInt()
}

/**
 * Сравнение подписей изображений
 *
 * Итоговая схожесть - взвешенная сумма:
 * - dHash (структура/градиенты) - 45%
 * - aHash (общая композиция/яркость) - 35%
 * - цветовая гистограмма - 20%
 *
 * Порог 0.80: при нём фото считаются похожими. Значение подобрано так,
 * чтобы одинаковые/пережатые снимки проходили, а просто похожие по
 * сюжету разные кадры - нет
 */
object SimilarPhotoMatcher {

    const val DEFAULT_THRESHOLD = 0.80f

    private const val AVERAGE_HASH_WEIGHT = 0.35f
    private const val DIFFERENCE_HASH_WEIGHT = 0.45f
    private const val COLOR_WEIGHT = 0.20f

    fun compare(
        firstPhotoId: Long,
        secondPhotoId: Long,
        first: ImageSignature,
        second: ImageSignature,
        threshold: Float = DEFAULT_THRESHOLD
    ): SimilarPhotoMatch {
        val averageHashSimilarity = first.averageHash.similarity(second.averageHash)
        val differenceHashSimilarity =
            first.differenceHash.similarity(second.differenceHash)
        val colorSimilarity = histogramIntersection(
            first.colorHistogram,
            second.colorHistogram
        )

        val overall = (
                averageHashSimilarity * AVERAGE_HASH_WEIGHT +
                        differenceHashSimilarity * DIFFERENCE_HASH_WEIGHT +
                        colorSimilarity * COLOR_WEIGHT
                ).coerceIn(0f, 1f)

        return SimilarPhotoMatch(
            firstPhotoId = firstPhotoId,
            secondPhotoId = secondPhotoId,
            averageHashDistance = first.averageHash.hammingDistance(second.averageHash),
            differenceHashDistance =
                first.differenceHash.hammingDistance(second.differenceHash),
            averageHashSimilarity = averageHashSimilarity,
            differenceHashSimilarity = differenceHashSimilarity,
            colorSimilarity = colorSimilarity,
            overallSimilarity = overall,
            threshold = threshold
        )
    }

    /**
     * Пересечение гистограмм: сумма минимумов по каждому бинy
     * Для нормализованных гистограмм результат лежит в 0..1
     */
    private fun histogramIntersection(first: List<Float>, second: List<Float>): Float {
        if (first.isEmpty() || second.isEmpty()) return 0f

        val size = min(first.size, second.size)
        var intersection = 0f
        for (index in 0 ..< size) {
            intersection += min(first[index], second[index])
        }
        return intersection.coerceIn(0f, 1f)
    }
}
