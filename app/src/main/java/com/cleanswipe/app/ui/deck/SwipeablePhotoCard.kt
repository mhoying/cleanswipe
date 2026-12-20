package com.cleanswipe.app.ui.deck

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.cleanswipe.app.domain.model.BucketClassifier
import com.cleanswipe.app.domain.model.PhotoItem
import com.cleanswipe.app.ui.theme.KeepGreen
import com.cleanswipe.app.ui.theme.TrashRed
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SwipeablePhotoCard(
    photo: PhotoItem,
    onSwipeRight: () -> Unit,
    onSwipeLeft: () -> Unit,
    onTapInspect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val swipeThresholdPx = screenWidthPx * 0.28f

    val offsetX = remember(photo.id) { Animatable(0f) }
    val offsetY = remember(photo.id) { Animatable(0f) }

    val progress = (offsetX.value / swipeThresholdPx).coerceIn(-1f, 1f)
    val rotationDeg = progress * 12f

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier
            .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
            .rotate(rotationDeg)
            .pointerInput(photo.id) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch {
                            when {
                                offsetX.value > swipeThresholdPx -> {
                                    offsetX.animateTo(
                                        targetValue = screenWidthPx * 1.4f,
                                        animationSpec = tween(durationMillis = 180)
                                    )
                                    onSwipeRight()
                                }
                                offsetX.value < -swipeThresholdPx -> {
                                    offsetX.animateTo(
                                        targetValue = -screenWidthPx * 1.4f,
                                        animationSpec = tween(durationMillis = 180)
                                    )
                                    onSwipeLeft()
                                }
                                else -> {
                                    launch {
                                        offsetX.animateTo(
                                            0f,
                                            spring(stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                    launch {
                                        offsetY.animateTo(
                                            0f,
                                            spring(stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            launch { offsetX.animateTo(0f, spring()) }
                            launch { offsetY.animateTo(0f, spring()) }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetX.snapTo(offsetX.value + dragAmount.x)
                            offsetY.snapTo(offsetY.value + dragAmount.y * 0.35f)
                        }
                    }
                )
            }
            .clickable(onClick = onTapInspect)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AsyncImage(
                model = photo.contentUri,
                contentDescription = photo.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            // KEEP Stamp (Swipe Right)
            if (progress > 0.1f) {
                SwipeStamp(
                    label = "KEEP",
                    color = KeepGreen,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(24.dp)
                        .alpha(abs(progress))
                        .rotate(-12f)
                )
            }

            // TRASH Stamp (Swipe Left)
            if (progress < -0.1f) {
                SwipeStamp(
                    label = "TRASH",
                    color = TrashRed,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(24.dp)
                        .alpha(abs(progress))
                        .rotate(12f)
                )
            }

            // Metadata Pill
            MetadataPill(
                photo = photo,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun SwipeStamp(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(3.dp, color),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MetadataPill(
    photo: PhotoItem,
    modifier: Modifier = Modifier
) {
    val dateText = remember(photo.dateTakenMs) {
        val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
        Instant.ofEpochMilli(photo.dateTakenMs)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }
    val sizeText = remember(photo.sizeBytes) { BucketClassifier.formatBytes(photo.sizeBytes) }
    val dimsText = if (photo.width > 0 && photo.height > 0) " · ${photo.width}×${photo.height}" else ""

    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.62f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$dateText · $sizeText$dimsText",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    }
}
