package org.example.project.similar

/**
 * "Подпись" изображения для сравнения
 *
 * Содержит два независимых перцептивных хеша и нормализованную
 * цветовую гистограмму. Считается один раз на фото, после чего
 * сравнение - это только арифметика над числами
 *
 * @param colorHistogram 64 бина (4x4x4 по каналам RGB), сумма = 1
 */
data class ImageSignature(
    val averageHash: PerceptualHash,
    val differenceHash: PerceptualHash,
    val colorHistogram: List<Float>
)
