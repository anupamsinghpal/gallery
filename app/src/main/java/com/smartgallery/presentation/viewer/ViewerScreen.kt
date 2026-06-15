package com.smartgallery.presentation.viewer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.awaitEachGesture
import androidx.compose.ui.input.pointer.awaitFirstDown
import androidx.compose.ui.input.pointer.awaitPointerEvent
import androidx.compose.ui.input.pointer.calculatePan
import androidx.compose.ui.input.pointer.calculateZoom
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.smartgallery.R
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.domain.model.MediaMetadata
import com.smartgallery.presentation.theme.OverlayDark
import com.smartgallery.presentation.theme.Primary
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ViewerScreen(
    onBackClick: () -> Unit,
    viewModel: ViewerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var deleteCandidate by remember { mutableStateOf<MediaItem?>(null) }
    var showAgeCorrectionDialog by remember { mutableStateOf(false) }
    var showEmotionCorrectionDialog by remember { mutableStateOf(false) }

    // Track zoom state per page (key = page index)
    val zoomStates = remember { mutableMapOf<Int, ZoomState>() }
    
    fun getZoomState(pageIndex: Int): ZoomState {
        return zoomStates.getOrPut(pageIndex) { ZoomState() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when {
            uiState.isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Primary,
                )
            }
            uiState.error != null -> {
                Text(
                    text = uiState.error!!,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                )
            }
            uiState.hasItems -> {
                // HorizontalPager for swipe left/right navigation
                val pagerState = rememberPagerState(
                    initialPage = uiState.initialIndex.coerceIn(0, (uiState.mediaItems.size - 1).coerceAtLeast(0)),
                    pageCount = { uiState.mediaItems.size }
                )

                // Track if current page is zoomed
                val currentZoomState = getZoomState(pagerState.currentPage)
                val isCurrentPageZoomed = currentZoomState.scale > 1.1f

                // Sync pager with viewModel
                LaunchedEffect(pagerState.currentPage) {
                    if (pagerState.currentPage != uiState.currentIndex) {
                        viewModel.onPageChanged(pagerState.currentPage)
                    }
                }

                // Reset zoom when settling on a new page
                LaunchedEffect(pagerState.settledPage) {
                    // Reset zoom states for non-visible pages to save memory
                    zoomStates.keys.filter { 
                        kotlin.math.abs(it - pagerState.settledPage) > 1 
                    }.forEach { 
                        zoomStates.remove(it) 
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    key = { index -> uiState.mediaItems.getOrNull(index)?.id ?: index },
                    beyondViewportPageCount = 1, // Preload 1 page on each side
                    userScrollEnabled = !isCurrentPageZoomed, // Disable swipe when current page is zoomed
                ) { pageIndex ->
                    val pageMediaItem = uiState.mediaItems.getOrNull(pageIndex)
                    val pageZoomState = getZoomState(pageIndex)
                    
                    if (pageMediaItem != null) {
                        MediaViewer(
                            mediaItem = pageMediaItem,
                            isVideoPlaying = uiState.isVideoPlaying && pageIndex == pagerState.currentPage,
                            onPlayPauseToggle = { viewModel.setVideoPlaying(!uiState.isVideoPlaying) },
                            onTap = { viewModel.toggleControlsVisibility() },
                            zoomState = pageZoomState,
                            isCurrentPage = pageIndex == pagerState.currentPage,
                        )
                    }
                }

                val currentMediaItem = uiState.currentMediaItem

                // Top bar overlay
                AnimatedVisibility(
                    visible = uiState.showControls && currentMediaItem != null,
                    enter = fadeIn() + slideInVertically { -it },
                    exit = fadeOut() + slideOutVertically { -it },
                ) {
                    currentMediaItem?.let { mediaItem ->
                        ViewerTopBar(
                            mediaItem = mediaItem,
                            currentIndex = uiState.currentIndex,
                            totalCount = uiState.totalCount,
                            onBackClick = onBackClick,
                            onInfoClick = {
                                scope.launch {
                                    viewModel.setBottomSheetExpanded(true)
                                    sheetState.show()
                                }
                            },
                            onShareClick = {
                                shareMedia(context, mediaItem)
                            },
                            onDeleteClick = {
                                deleteCandidate = mediaItem
                            },
                        )
                    }
                }

                // Bottom bar overlay with quick info
                AnimatedVisibility(
                    visible = uiState.showControls && !uiState.isBottomSheetExpanded && currentMediaItem != null,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    currentMediaItem?.let { mediaItem ->
                        ViewerBottomInfo(
                            mediaItem = mediaItem,
                            currentIndex = uiState.currentIndex,
                            totalCount = uiState.totalCount,
                            onSwipeUp = {
                                scope.launch {
                                    viewModel.setBottomSheetExpanded(true)
                                    sheetState.show()
                                }
                            },
                        )
                    }
                }
            }
        }

        // Metadata bottom sheet
        if (uiState.isBottomSheetExpanded) {
            MetadataBottomSheet(
                mediaItem = uiState.currentMediaItem,
                metadata = uiState.metadata,
                sheetState = sheetState,
                onDismiss = {
                    scope.launch {
                        sheetState.hide()
                        viewModel.setBottomSheetExpanded(false)
                    }
                },
                onAgeCorrect = {
                    showAgeCorrectionDialog = true
                },
                onEmotionCorrect = {
                    showEmotionCorrectionDialog = true
                },
            )
        }

        if (deleteCandidate != null) {
            AlertDialog(
                onDismissRequest = { deleteCandidate = null },
                title = { Text("Delete media") },
                text = {
                    Text("Are you sure you want to delete this item from device storage?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val candidate = deleteCandidate
                            deleteCandidate = null
                            if (candidate != null) {
                                val deleted = deleteMedia(context, candidate)
                                if (deleted) {
                                    viewModel.onMediaDeleted(candidate.id)
                                    Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Unable to delete item", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { deleteCandidate = null }) {
                        Text("Cancel")
                    }
                },
            )
        }

        if (showAgeCorrectionDialog) {
            AgeCorrectionDialog(
                onConfirm = { correctedAge ->
                    showAgeCorrectionDialog = false
                    Toast.makeText(context, "Age saved as $correctedAge", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showAgeCorrectionDialog = false },
            )
        }

        if (showEmotionCorrectionDialog) {
            EmotionCorrectionDialog(
                onConfirm = { correctedEmotion ->
                    showEmotionCorrectionDialog = false
                    Toast.makeText(context, "Emotion saved as $correctedEmotion", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showEmotionCorrectionDialog = false },
            )
        }

/**
 * State holder for zoom/pan state of an image
 */
class ZoomState {
    var scale by mutableFloatStateOf(1f)
    var offsetX by mutableFloatStateOf(0f)
    var offsetY by mutableFloatStateOf(0f)
    
    fun reset() {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }
}

@Composable
private fun MediaViewer(
    mediaItem: MediaItem,
    isVideoPlaying: Boolean,
    onPlayPauseToggle: () -> Unit,
    onTap: () -> Unit,
    zoomState: ZoomState,
    isCurrentPage: Boolean,
) {
    if (mediaItem.isVideo) {
        VideoPlayer(
            mediaItem = mediaItem,
            isPlaying = isVideoPlaying && isCurrentPage,
            onPlayPauseToggle = onPlayPauseToggle,
            onTap = onTap,
        )
    } else {
        ZoomableImage(
            mediaItem = mediaItem,
            onTap = onTap,
            zoomState = zoomState,
            isCurrentPage = isCurrentPage,
        )
    }
}

@Composable
private fun ZoomableImage(
    mediaItem: MediaItem,
    onTap: () -> Unit,
    zoomState: ZoomState,
    isCurrentPage: Boolean,
) {
    // Animated scale and offset for smooth transitions
    val animatedScale by animateFloatAsState(
        targetValue = zoomState.scale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )
    
    val animatedOffsetX by animateFloatAsState(
        targetValue = zoomState.offsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "offsetX"
    )
    
    val animatedOffsetY by animateFloatAsState(
        targetValue = zoomState.offsetY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "offsetY"
    )

    // Reset zoom when becoming non-current page
    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage && zoomState.scale > 1f) {
            zoomState.reset()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(mediaItem.id) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { _ ->
                        if (zoomState.scale > 1f) {
                            zoomState.reset()
                        } else {
                            zoomState.scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(mediaItem.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)

                    do {
                        val event = awaitPointerEvent(pass = PointerEventPass.Main)
                        val activePointers = event.changes.count { it.pressed }

                        // Only consume drag when zoomed or multi-touch is active.
                        // This keeps horizontal one-finger swipes available for pager navigation.
                        val shouldHandleTransform = activePointers > 1 || zoomState.scale > 1f
                        if (!shouldHandleTransform) {
                            continue
                        }

                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()

                        val newScale = (zoomState.scale * zoom).coerceIn(1f, 5f)
                        zoomState.scale = newScale

                        if (newScale > 1f) {
                            val maxOffset = 500f * (newScale - 1)
                            zoomState.offsetX = (zoomState.offsetX + pan.x).coerceIn(-maxOffset, maxOffset)
                            zoomState.offsetY = (zoomState.offsetY + pan.y).coerceIn(-maxOffset, maxOffset)
                        } else {
                            zoomState.offsetX = 0f
                            zoomState.offsetY = 0f
                        }

                        event.changes.forEach { change ->
                            if (change.positionChanged()) {
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(mediaItem.uri)
                .crossfade(300)
                .build(),
            contentDescription = mediaItem.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = animatedScale,
                    scaleY = animatedScale,
                    translationX = animatedOffsetX,
                    translationY = animatedOffsetY,
                ),
        )
    }
}

@Composable
private fun VideoPlayer(
    mediaItem: MediaItem,
    isPlaying: Boolean,
    onPlayPauseToggle: () -> Unit,
    onTap: () -> Unit,
) {
    val context = LocalContext.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(ExoMediaItem.fromUri(mediaItem.uri))
            prepare()
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            exoPlayer.play()
        } else {
            exoPlayer.pause()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Play/Pause overlay button
        IconButton(
            onClick = onPlayPauseToggle,
            modifier = Modifier
                .size(64.dp)
                .background(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(32.dp),
                ),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewerTopBar(
    mediaItem: MediaItem,
    currentIndex: Int,
    totalCount: Int,
    onBackClick: () -> Unit,
    onInfoClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(OverlayDark, Color.Transparent),
                )
            )
            .statusBarsPadding(),
    ) {
        TopAppBar(
            title = {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = mediaItem.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        // Page indicator badge
                        Text(
                            text = "${currentIndex + 1}/$totalCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .background(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a")
                    Text(
                        text = (mediaItem.dateTaken ?: mediaItem.dateAdded).format(dateFormatter),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White,
                    )
                }
            },
            actions = {
                IconButton(onClick = onInfoClick) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = stringResource(R.string.cd_show_metadata),
                        tint = Color.White,
                    )
                }
                IconButton(onClick = onShareClick) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.viewer_share),
                        tint = Color.White,
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.viewer_delete),
                        tint = Color.White,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun ViewerBottomInfo(
    mediaItem: MediaItem,
    currentIndex: Int,
    totalCount: Int,
    onSwipeUp: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, OverlayDark),
                )
            )
            .padding(
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onSwipeUp() })
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Drag handle hint
            Box(
                modifier = Modifier
                    .size(width = 32.dp, height = 4.dp)
                    .background(
                        color = Color.White.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(2.dp),
                    ),
            )

            // Page indicator dots (for small counts) or text indicator
            if (totalCount <= 10) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    repeat(totalCount) { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(if (index == currentIndex) 8.dp else 6.dp)
                                .background(
                                    color = if (index == currentIndex) 
                                        Primary 
                                    else 
                                        Color.White.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(50),
                                ),
                        )
                    }
                }
            }

            Text(
                text = "Swipe up for details",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp),
            )

            // Quick info row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                QuickInfoItem(
                    label = "Size",
                    value = mediaItem.formattedSize,
                )
                QuickInfoItem(
                    label = "Dimensions",
                    value = mediaItem.formattedDimensions,
                )
                if (mediaItem.isVideo && mediaItem.formattedDuration != null) {
                    QuickInfoItem(
                        label = "Duration",
                        value = mediaItem.formattedDuration!!,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickInfoItem(
    label: String,
    value: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.6f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetadataBottomSheet(
    mediaItem: MediaItem?,
    metadata: MediaMetadata?,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onAgeCorrect: () -> Unit,
    onEmotionCorrect: () -> Unit,
) {
    val context = LocalContext.current
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.viewer_metadata),
                    style = MaterialTheme.typography.headlineSmall,
                )
                
                // Copy metadata button
                Button(
                    onClick = {
                        copyMetadataToClipboard(context, mediaItem, metadata)
                    },
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.viewer_copy_metadata),
                        modifier = Modifier
                            .size(18.dp)
                            .padding(end = 4.dp),
                    )
                    Text(text = "Copy")
                }
            }

            if (mediaItem != null) {
                // File info section
                MetadataSectionTitle("File Information")

                MetadataRow(
                    label = stringResource(R.string.metadata_filename),
                    value = mediaItem.displayName,
                )
                MetadataRow(
                    label = stringResource(R.string.metadata_file_size),
                    value = mediaItem.formattedSize,
                )
                MetadataRow(
                    label = stringResource(R.string.metadata_dimensions),
                    value = mediaItem.formattedDimensions,
                )

                val dateFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy 'at' h:mm:ss a")
                MetadataRow(
                    label = stringResource(R.string.metadata_date_taken),
                    value = (mediaItem.dateTaken ?: mediaItem.dateAdded).format(dateFormatter),
                )

                if (mediaItem.isVideo && mediaItem.formattedDuration != null) {
                    MetadataRow(
                        label = "Duration",
                        value = mediaItem.formattedDuration!!,
                    )
                }

                // EXIF section (images only)
                if (metadata != null && metadata.hasExifData) {
                    Spacer(modifier = Modifier.height(24.dp))
                    MetadataSectionTitle("Camera Information")

                    metadata.cameraModel?.let {
                        MetadataRow(
                            label = stringResource(R.string.metadata_camera),
                            value = it,
                        )
                    }

                    metadata.iso?.let {
                        MetadataRow(
                            label = stringResource(R.string.metadata_iso),
                            value = it.toString(),
                        )
                    }

                    metadata.formattedExposure?.let {
                        MetadataRow(
                            label = stringResource(R.string.metadata_exposure),
                            value = it,
                        )
                    }

                    metadata.formattedAperture?.let {
                        MetadataRow(
                            label = stringResource(R.string.metadata_aperture),
                            value = it,
                        )
                    }

                    metadata.formattedFocalLength?.let {
                        MetadataRow(
                            label = stringResource(R.string.metadata_focal_length),
                            value = it,
                        )
                    }

                    metadata.flash?.let {
                        MetadataRow(
                            label = "Flash",
                            value = if (it) "Fired" else "Did not fire",
                        )
                    }

                    metadata.whiteBalance?.let {
                        MetadataRow(
                            label = "White Balance",
                            value = it,
                        )
                    }
                }

                // AI Predictions section (mock for now - will be populated in Iteration 5)
                if (!mediaItem.isVideo) {
                    Spacer(modifier = Modifier.height(24.dp))
                    MetadataSectionTitle("AI Insights (Preview)")
                    
                    Text(
                        text = "Detected faces will show age and emotion predictions here",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    
                    // Example prediction chips (mock data)
                    PredictionChipsRow(
                        age = 28,
                        emotion = "Happy",
                        onAgeCorrect = onAgeCorrect,
                        onEmotionCorrect = onEmotionCorrect,
                    )
                }

                // Location section
                val hasLocation = (mediaItem.hasLocation) || 
                    (metadata?.latitude != null && metadata.longitude != null)

                if (hasLocation) {
                    Spacer(modifier = Modifier.height(24.dp))
                    MetadataSectionTitle("Location")

                    val lat = mediaItem.latitude ?: metadata?.latitude
                    val lng = mediaItem.longitude ?: metadata?.longitude

                    if (lat != null && lng != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.padding(start = 8.dp)) {
                                Text(
                                    text = String.format("%.6f, %.6f", lat, lng),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "Tap to view on map (Iteration 2)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Mini map preview card
                        MiniMapPreviewCard(latitude = lat, longitude = lng)
                    }
                }
            }
        }
    }
}

private fun shareMedia(
    context: Context,
    mediaItem: MediaItem,
) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mediaItem.mimeType
        putExtra(Intent.EXTRA_STREAM, mediaItem.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share via"))
}

private fun deleteMedia(
    context: Context,
    mediaItem: MediaItem,
): Boolean {
    return try {
        context.contentResolver.delete(mediaItem.uri, null, null) > 0
    } catch (_: Exception) {
        false
    }
}

@Composable
private fun MetadataSectionTitle(title: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Primary,
            fontWeight = FontWeight.SemiBold,
        )
        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun MetadataRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun MiniMapPreviewCard(
    latitude: Double,
    longitude: Double,
) {
    // Static map preview using Google Static Maps API (no interactions)
    // This will show a static map image with a marker at the location
    val staticMapUrl = "https://maps.googleapis.com/maps/api/staticmap?" +
            "center=$latitude,$longitude" +
            "&zoom=14" +
            "&size=600x300" +
            "&markers=color:red%7C$latitude,$longitude" +
            "&scale=2" +
            "&key=YOUR_MAPS_API_KEY" // Will be replaced in Iteration 2

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        // For now, show placeholder with coordinates
        // In Iteration 2, we'll load the actual static map image
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = "Map Preview",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = "Tap to view full map (Iteration 2)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Copy all metadata to clipboard in formatted text.
 */
private fun copyMetadataToClipboard(
    context: Context,
    mediaItem: MediaItem?,
    metadata: MediaMetadata?,
) {
    if (mediaItem == null) return

    val dateFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy 'at' h:mm:ss a")
    
    val metadataText = buildString {
        appendLine("📸 Media Information")
        appendLine("═══════════════════")
        appendLine()
        
        // File info
        appendLine("📁 FILE")
        appendLine("Name: ${mediaItem.displayName}")
        appendLine("Size: ${mediaItem.formattedSize}")
        appendLine("Dimensions: ${mediaItem.formattedDimensions}")
        appendLine("Date: ${(mediaItem.dateTaken ?: mediaItem.dateAdded).format(dateFormatter)}")
        
        if (mediaItem.isVideo && mediaItem.formattedDuration != null) {
            appendLine("Duration: ${mediaItem.formattedDuration}")
        }
        
        // EXIF data
        if (metadata != null && metadata.hasExifData) {
            appendLine()
            appendLine("📷 CAMERA")
            metadata.cameraModel?.let { appendLine("Camera: $it") }
            metadata.iso?.let { appendLine("ISO: $it") }
            metadata.formattedExposure?.let { appendLine("Exposure: $it") }
            metadata.formattedAperture?.let { appendLine("Aperture: $it") }
            metadata.formattedFocalLength?.let { appendLine("Focal Length: $it") }
            metadata.flash?.let { 
                appendLine("Flash: ${if (it) "Fired" else "Did not fire"}") 
            }
            metadata.whiteBalance?.let { appendLine("White Balance: $it") }
        }
        
        // Location
        val lat = mediaItem.latitude ?: metadata?.latitude
        val lng = mediaItem.longitude ?: metadata?.longitude
        
        if (lat != null && lng != null) {
            appendLine()
            appendLine("📍 LOCATION")
            appendLine("Coordinates: ${String.format("%.6f, %.6f", lat, lng)}")
            appendLine("Google Maps: https://www.google.com/maps?q=$lat,$lng")
            
            metadata?.altitude?.let { 
                appendLine("Altitude: ${String.format("%.1f m", it)}")
            }
        }
    }

    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Media Metadata", metadataText)
    clipboard.setPrimaryClip(clip)

    Toast.makeText(
        context,
        context.getString(R.string.viewer_metadata_copied),
        Toast.LENGTH_SHORT
    ).show()
}

/**
 * Composable for displaying age and emotion prediction chips with correction options.
 */
@Composable
private fun PredictionChipsRow(
    age: Int?,
    emotion: String?,
    onAgeCorrect: () -> Unit,
    onEmotionCorrect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Age prediction chip
        if (age != null) {
            PredictionChip(
                label = "Age",
                value = "$age years",
                icon = Icons.Default.Check,
                onCorrectClick = onAgeCorrect,
                modifier = Modifier.weight(1f),
            )
        }
        
        // Emotion prediction chip
        if (emotion != null) {
            PredictionChip(
                label = "Emotion",
                value = emotion,
                icon = Icons.Default.Check,
                onCorrectClick = onEmotionCorrect,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Individual prediction chip with correct button.
 */
@Composable
private fun PredictionChip(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onCorrectClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp),
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        
        Spacer(modifier = Modifier.width(8.dp))
        
        // Correct button
        AssistChip(
            onClick = onCorrectClick,
            label = { Text("Correct", style = MaterialTheme.typography.labelSmall) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Correct",
                    modifier = Modifier.size(16.dp),
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        )
    }
}

// ── Task 2: Age Correction Dialog ─────────────────────────────────────────────

@Composable
private fun AgeCorrectionDialog(
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var ageText by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Correct Age") },
        text = {
            Column {
                Text(
                    text = "Enter the correct age for this person:",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                OutlinedTextField(
                    value = ageText,
                    onValueChange = {
                        ageText = it.filter { c -> c.isDigit() }.take(3)
                        isError = false
                    },
                    label = { Text("Age") },
                    isError = isError,
                    supportingText = if (isError) {
                        { Text("Please enter a valid age (1–120)") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val age = ageText.toIntOrNull()
                    if (age != null && age in 1..120) {
                        onConfirm(age)
                    } else {
                        isError = true
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

// ── Task 3: Emotion Correction Dialog ─────────────────────────────────────────

private val EMOTION_OPTIONS = listOf("Happy", "Sad", "Angry", "Surprised", "Neutral", "Fearful", "Disgusted")

@Composable
private fun EmotionCorrectionDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Correct Emotion") },
        text = {
            Column {
                Text(
                    text = "Select the correct emotion:",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                EMOTION_OPTIONS.forEach { emotion ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = emotion }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = selected == emotion,
                            onClick = { selected = emotion },
                        )
                        Text(
                            text = emotion,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { selected?.let { onConfirm(it) } },
                enabled = selected != null,
            ) { Text("Save") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

