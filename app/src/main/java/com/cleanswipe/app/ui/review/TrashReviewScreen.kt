package com.cleanswipe.app.ui.review

import android.app.Activity
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.cleanswipe.app.domain.model.BucketClassifier
import com.cleanswipe.app.domain.model.PhotoItem
import com.cleanswipe.app.ui.deck.SwipeDeckViewModel
import com.cleanswipe.app.ui.theme.KeepGreen
import com.cleanswipe.app.ui.theme.TrashRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashReviewScreen(
    viewModel: SwipeDeckViewModel,
    onNavigateBack: () -> Unit,
    onFinishToHome: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pendingBatches by remember { mutableStateOf<List<List<PhotoItem>>>(emptyList()) }
    var activeBatch by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && activeBatch.isNotEmpty()) {
            viewModel.onTrashBatchConfirmed(activeBatch)
            activeBatch = emptyList()
            pendingBatches = pendingBatches.drop(1)
        } else {
            activeBatch = emptyList()
            pendingBatches = emptyList()
        }
    }

    // Single source of truth for launching each sequential trash batch
    androidx.compose.runtime.LaunchedEffect(pendingBatches) {
        val next = pendingBatches.firstOrNull()
        if (next != null && activeBatch.isEmpty()) {
            activeBatch = next
            val pendingIntent = MediaStore.createTrashRequest(
                context.contentResolver,
                next.map { Uri.parse(it.contentUri) },
                true
            )
            trashLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review Trash (${state.stagedCount})") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            if (state.stagedForTrash.isNotEmpty()) {
                Surface(tonalElevation = 4.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${state.stagedCount} photos selected",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = BucketClassifier.formatBytes(state.stagedBytes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Moved to Android's 30-day Trash (recoverable). Tap any photo above to keep it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val batches = BucketClassifier.chunkForTrashRequest(state.stagedForTrash)
                                if (batches.isNotEmpty()) {
                                    pendingBatches = batches
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TrashRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Move to Trash")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val summary = state.lastTrashSummary
        when {
            state.stagedForTrash.isEmpty() && summary != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = KeepGreen,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Freed ${BucketClassifier.formatBytes(summary.bytesFreed)}!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${summary.photosTrashed} photos moved to Android's 30-day Trash.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            viewModel.clearTrashSummary()
                            if (state.remainingQueue.isEmpty()) {
                                onFinishToHome()
                            } else {
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (state.remainingQueue.isEmpty()) "Back to Buckets" else "Continue Swiping")
                    }
                }
            }
            state.stagedForTrash.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No photos staged for Trash.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    items(state.stagedForTrash, key = { it.id }) { photo ->
                        StagedPhotoTile(
                            photo = photo,
                            onRescue = { viewModel.rescueFromTrash(photo) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StagedPhotoTile(
    photo: PhotoItem,
    onRescue: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onRescue)
    ) {
        AsyncImage(
            model = photo.contentUri,
            contentDescription = photo.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Restore,
                contentDescription = "Rescue photo",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
        ) {
            Text(
                text = BucketClassifier.formatBytes(photo.sizeBytes),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}
