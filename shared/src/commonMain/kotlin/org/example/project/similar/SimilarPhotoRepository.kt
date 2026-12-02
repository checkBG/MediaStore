package org.example.project.similar

import org.example.project.model.Photo

/**
 * Интерфейс анализа изображений для поиска похожих фото
 */
interface SimilarPhotoRepository {

    /**
     * Построить подпись изображения: два перцептивных хеша и цветовую
     * гистограмму. Возвращает null, если файл не удалось прочитать
     */
    suspend fun analyze(photo: Photo): ImageSignature?

    /**
     * Сравнить две фотографии
     * Возвращает null, если хотя бы одну не удалось прочитать
     */
    suspend fun compare(
        first: Photo,
        second: Photo,
        threshold: Float = SimilarPhotoMatcher.DEFAULT_THRESHOLD
    ): SimilarPhotoMatch? {
        val firstSignature = analyze(first) ?: return null
        val secondSignature = analyze(second) ?: return null
        return SimilarPhotoMatcher.compare(
            firstPhotoId = first.id,
            secondPhotoId = second.id,
            first = firstSignature,
            second = secondSignature,
            threshold = threshold
        )
    }
}
