package org.example.project.viewmodel

import org.example.project.model.Photo
import org.example.project.similar.SimilarPhotoMatch

/** Слот фото на экране "похожие" */
enum class SimilarPhotoSlot {
    First,
    Second
}

/**
 * Состояние экрана "похожие"
 *
 * first/second - выбранные фото, match - результат сравнения
 */
data class SimilarPhotoState(
    val first: Photo? = null,
    val second: Photo? = null,
    val isComparing: Boolean = false,
    val match: SimilarPhotoMatch? = null,
    val errorMessage: String? = null
) {
    val canCompare: Boolean get() = first != null && second != null && !isComparing
}
