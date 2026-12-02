package org.example.project

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import org.example.project.model.Photo
import org.example.project.similar.SimilarPhotoMatch
import org.example.project.viewmodel.MediaViewModel
import org.example.project.viewmodel.SimilarPhotoSlot

/**
 * Экран сравнения двух фото по перцептивным хешам
 *
 * Пользователь выбирает два снимка из медиатеки, приложение считает
 * aHash/dHash и цветовую гистограмму, затем показывает итоговый
 * процент схожести
 */
@Composable
fun SimilarPhoto(
    viewModel: MediaViewModel,
    padding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val similar = state.similarPhoto

    var pickerSlot by remember { mutableStateOf<SimilarPhotoSlot?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PhotoSlot(
                title = "Фото №1",
                photo = similar.first,
                modifier = Modifier.weight(1f),
                onPick = { pickerSlot = SimilarPhotoSlot.First },
                onClear = { viewModel.clearSimilarPhoto(SimilarPhotoSlot.First) }
            )
            PhotoSlot(
                title = "Фото №2",
                photo = similar.second,
                modifier = Modifier.weight(1f),
                onPick = { pickerSlot = SimilarPhotoSlot.Second },
                onClear = { viewModel.clearSimilarPhoto(SimilarPhotoSlot.Second) }
            )
        }

        Button(
            onClick = { viewModel.compareSimilarPhotos() },
            enabled = similar.canCompare,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (similar.isComparing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Сравнение…")
            } else {
                Text("Сравнить")
            }
        }

        similar.errorMessage?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        similar.match?.let { match ->
            SimilarityResultCard(match = match)
            TextButton(
                onClick = { viewModel.clearSimilarResult() },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Сбросить результат")
            }
        }
    }

    pickerSlot?.let { slot ->
        PhotoPickerDialog(
            photos = state.photos,
            title = if (slot == SimilarPhotoSlot.First) "Фото №1" else "Фото №2",
            onDismiss = { pickerSlot = null },
            onSelect = { photo ->
                viewModel.selectSimilarPhoto(slot, photo)
                pickerSlot = null
            }
        )
    }
}

@Composable
private fun PhotoSlot(
    title: String,
    photo: Photo?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(onClick = onPick),
            contentAlignment = Alignment.Center
        ) {
            if (photo != null) {
                AsyncImage(
                    model = photo.uri,
                    contentDescription = photo.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Выбрать",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (photo != null) {
            Text(
                text = photo.displayName,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onPick,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Заменить")
                }
                TextButton(onClick = onClear) {
                    Text("Убрать")
                }
            }
        }
    }
}

@Composable
private fun SimilarityResultCard(match: SimilarPhotoMatch) {
    val verdictColor = if (match.isSimilar) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (match.isSimilar) "Фотографии похожи" else "Фотографии не похожи",
                style = MaterialTheme.typography.titleMedium,
                color = verdictColor
            )
            Text(
                text = "Совпадение: ${match.percent}%",
                style = MaterialTheme.typography.headlineMedium
            )
            LinearProgressIndicator(
                progress = { match.overallSimilarity },
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            MetricRow(
                label = "Структура (dHash)",
                similarity = match.differenceHashSimilarity,
                detail = "отличий ${match.differenceHashDistance} из 64"
            )
            MetricRow(
                label = "Яркость (aHash)",
                similarity = match.averageHashSimilarity,
                detail = "отличий ${match.averageHashDistance} из 64"
            )
            MetricRow(
                label = "Цвет (гистограмма)",
                similarity = match.colorSimilarity
            )

            Text(
                text = "Порог похожести: ${(match.threshold * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MetricRow(
    label: String,
    similarity: Float,
    detail: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${(similarity * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium
            )
            detail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
