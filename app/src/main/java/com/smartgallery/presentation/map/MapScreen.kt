package com.smartgallery.presentation.map

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.smartgallery.domain.model.LocationGroup
import com.smartgallery.domain.model.MediaItem
import com.smartgallery.presentation.theme.Primary
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MapScreen(
    onMediaClick: (Long, Int) -> Unit,
    viewModel: MapViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(uiState.cameraLatitude, uiState.cameraLongitude),
            uiState.cameraZoom,
        )
    }

    // Determine if we should show Snapchat-style cluster bubbles
    val showClusterBubbles by remember(uiState.visibleItemCount, cameraPositionState.position.zoom) {
        derivedStateOf {
            uiState.visibleItemCount > 10 && cameraPositionState.position.zoom < 12f
        }
    }

    // State for expanded cluster
    var expandedCluster by remember { mutableStateOf<LocationGroup?>(null) }

    // Update camera when state changes
    LaunchedEffect(uiState.cameraLatitude, uiState.cameraLongitude, uiState.cameraZoom) {
        if (uiState.cameraLatitude != 0.0 && uiState.cameraLongitude != 0.0) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(uiState.cameraLatitude, uiState.cameraLongitude),
                    uiState.cameraZoom,
                ),
                durationMs = 500,
            )
        }
    }

    // Track camera movement and update bounds
    LaunchedEffect(cameraPositionState.isMoving) {
        if (!cameraPositionState.isMoving) {
            val projection = cameraPositionState.projection
            val bounds = projection?.visibleRegion?.latLngBounds
            if (bounds != null) {
                viewModel.onBoundsChanged(
                    minLat = bounds.southwest.latitude,
                    maxLat = bounds.northeast.latitude,
                    minLng = bounds.southwest.longitude,
                    maxLng = bounds.northeast.longitude,
                    zoom = cameraPositionState.position.zoom,
                )
            }
            viewModel.onCameraPositionChanged(
                latitude = cameraPositionState.position.target.latitude,
                longitude = cameraPositionState.position.target.longitude,
                zoom = cameraPositionState.position.zoom,
            )
        }
    }

    // Close expanded cluster when camera moves
    LaunchedEffect(cameraPositionState.isMoving) {
        if (cameraPositionState.isMoving && expandedCluster != null) {
            expandedCluster = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> {
                LoadingState()
            }
            uiState.error != null -> {
                ErrorState(error = uiState.error!!)
            }
            uiState.locationGroups.isEmpty() -> {
                EmptyState()
            }
            else -> {
                // Map
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(
                        mapType = MapType.NORMAL,
                        isMyLocationEnabled = false,
                    ),
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = false,
                        myLocationButtonEnabled = false,
                        compassEnabled = true,
                    ),
                ) {
                    // Location markers (only show when not in bubble mode)
                    if (!showClusterBubbles) {
                        uiState.visibleGroups.forEach { group ->
                            LocationMarker(
                                group = group,
                                isSelected = uiState.selectedGroup?.id == group.id,
                                showClusterMode = uiState.showClusterMode,
                                onClick = {
                                    viewModel.selectGroup(group)
                                },
                            )
                        }
                    }
                }

                // Snapchat-style cluster bubbles overlay (when zoomed out with many items)
                AnimatedVisibility(
                    visible = showClusterBubbles,
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 100.dp),
                ) {
                    SnapchatClusterBubbles(
                        groups = uiState.visibleGroups,
                        expandedCluster = expandedCluster,
                        onClusterClick = { group ->
                            expandedCluster = if (expandedCluster?.id == group.id) null else group
                        },
                        onMediaClick = { mediaId ->
                            onMediaClick(mediaId, 0)
                        },
                        onZoomToCluster = { group ->
                            scope.launch {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(
                                        LatLng(group.centerLatitude, group.centerLongitude),
                                        15f,
                                    ),
                                    durationMs = 500,
                                )
                            }
                            expandedCluster = null
                        },
                    )
                }

                // Draggable bottom sheet (hide when showing cluster bubbles)
                AnimatedVisibility(
                    visible = !showClusterBubbles,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    DraggableBottomSheet(
                        groups = uiState.visibleGroups,
                        selectedGroup = uiState.selectedGroup,
                        visibleCount = uiState.visibleItemCount,
                        isPeeking = uiState.isSheetPeeking,
                        onGroupClick = { group ->
                            viewModel.selectGroup(group)
                        },
                        onMediaClick = { mediaId ->
                            onMediaClick(mediaId, 0)
                        },
                        onExpandToggle = { expanded ->
                            viewModel.setSheetPeek(expanded)
                        },
                    )
                }

                // Zoom level indicator with cluster mode hint
                ZoomIndicatorEnhanced(
                    zoom = cameraPositionState.position.zoom,
                    visibleCount = uiState.visibleItemCount,
                    isClusterMode = showClusterBubbles,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LocationMarker(
    group: LocationGroup,
    isSelected: Boolean,
    showClusterMode: Boolean,
    onClick: () -> Unit,
) {
    val position = LatLng(group.latitude, group.longitude)

    if (showClusterMode && group.itemCount > 1) {
        // Cluster bubble marker
        Marker(
            state = MarkerState(position = position),
            title = "${group.itemCount} photos",
            snippet = "Tap to view",
            onClick = {
                onClick()
                true
            },
        )
    } else {
        // Individual marker
        Marker(
            state = MarkerState(position = position),
            title = if (group.itemCount == 1) "1 photo" else "${group.itemCount} photos",
            onClick = {
                onClick()
                true
            },
        )
    }
}

@Composable
private fun DraggableBottomSheet(
    groups: List<LocationGroup>,
    selectedGroup: LocationGroup?,
    visibleCount: Int,
    isPeeking: Boolean,
    onGroupClick: (LocationGroup) -> Unit,
    onMediaClick: (Long) -> Unit,
    onExpandToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val sheetHeight = 350.dp
    val peekHeight = 150.dp
    val hiddenOffset = with(density) { sheetHeight.toPx() }
    val peekOffset = with(density) { (sheetHeight - peekHeight).toPx() }

    var offsetY by remember { mutableFloatStateOf(if (isPeeking) peekOffset else 0f) }
    var isExpanded by remember { mutableStateOf(!isPeeking) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(sheetHeight)
            .offset { IntOffset(0, offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        // Snap to expanded, peek, or hidden
                        offsetY = when {
                            offsetY < peekOffset / 2 -> {
                                isExpanded = true
                                onExpandToggle(true)
                                0f
                            }
                            offsetY < hiddenOffset - peekOffset / 2 -> {
                                isExpanded = false
                                onExpandToggle(true)
                                peekOffset
                            }
                            else -> {
                                isExpanded = false
                                onExpandToggle(false)
                                hiddenOffset
                            }
                        }
                    },
                    onVerticalDrag = { _, dragAmount ->
                        offsetY = (offsetY + dragAmount).coerceIn(0f, hiddenOffset)
                    },
                )
            },
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            // Drag handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        isExpanded = !isExpanded
                        offsetY = if (isExpanded) 0f else peekOffset
                        onExpandToggle(isExpanded)
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(2.dp),
                            ),
                    )
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "$visibleCount photos in view",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Content
            if (selectedGroup != null) {
                // Show selected group details
                SelectedGroupContent(
                    group = selectedGroup,
                    onMediaClick = onMediaClick,
                )
            } else {
                // Show all visible groups
                LocationGroupsList(
                    groups = groups,
                    onGroupClick = onGroupClick,
                    onMediaClick = onMediaClick,
                )
            }
        }
    }
}

@Composable
private fun SelectedGroupContent(
    group: LocationGroup,
    onMediaClick: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "${group.itemCount} photos at this location",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(group.mediaItems, key = { it.id }) { mediaItem ->
                MediaThumbnail(
                    mediaItem = mediaItem,
                    onClick = { onMediaClick(mediaItem.id) },
                    modifier = Modifier.size(100.dp),
                )
            }
        }
    }
}

@Composable
private fun LocationGroupsList(
    groups: List<LocationGroup>,
    onGroupClick: (LocationGroup) -> Unit,
    onMediaClick: (Long) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(groups, key = { it.id }) { group ->
            LocationGroupCard(
                group = group,
                onClick = { onGroupClick(group) },
                onMediaClick = onMediaClick,
            )
        }
    }
}

@Composable
private fun LocationGroupCard(
    group: LocationGroup,
    onClick: () -> Unit,
    onMediaClick: (Long) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Thumbnails (up to 3)
            Row(
                horizontalArrangement = Arrangement.spacedBy((-16).dp),
            ) {
                group.thumbnailItems.forEachIndexed { index, mediaItem ->
                    MediaThumbnail(
                        mediaItem = mediaItem,
                        onClick = { onMediaClick(mediaItem.id) },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }

                // "+N" badge
                if (group.hasMore) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Primary.copy(alpha = 0.9f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+${group.remainingCount}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Info
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "${group.itemCount} photos",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = String.format("%.4f, %.4f", group.latitude, group.longitude),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = "View on map",
                tint = Primary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun MediaThumbnail(
    mediaItem: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(mediaItem.uri)
            .crossfade(true)
            .size(200)
            .build(),
        contentDescription = mediaItem.displayName,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
    )
}

@Composable
private fun ZoomIndicatorEnhanced(
    zoom: Float,
    visibleCount: Int,
    isClusterMode: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isClusterMode) 
                Primary.copy(alpha = 0.9f) 
            else 
                MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isClusterMode) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = if (isClusterMode) Color.White else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = " ${String.format("%.1f", zoom)}x",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isClusterMode) Color.White else MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "$visibleCount photos",
                style = MaterialTheme.typography.labelSmall,
                color = if (isClusterMode) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isClusterMode) {
                Text(
                    text = "Cluster View",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                )
            }
        }
    }
}

/**
 * Snapchat-style cluster bubbles shown when zoomed out with many items
 */
@Composable
private fun SnapchatClusterBubbles(
    groups: List<LocationGroup>,
    expandedCluster: LocationGroup?,
    onClusterClick: (LocationGroup) -> Unit,
    onMediaClick: (Long) -> Unit,
    onZoomToCluster: (LocationGroup) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        // Expanded cluster photo strip (if any)
        AnimatedVisibility(
            visible = expandedCluster != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
        ) {
            expandedCluster?.let { cluster ->
                ExpandedClusterStrip(
                    group = cluster,
                    onMediaClick = onMediaClick,
                    onZoomClick = { onZoomToCluster(cluster) },
                    onClose = { onClusterClick(cluster) },
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Bubble row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
        ) {
            items(groups.take(8), key = { it.id }) { group ->
                ClusterBubble(
                    group = group,
                    isExpanded = expandedCluster?.id == group.id,
                    onClick = { onClusterClick(group) },
                )
            }
            
            // "More" indicator if there are more groups
            if (groups.size > 8) {
                item {
                    MoreClustersBubble(
                        count = groups.size - 8,
                    )
                }
            }
        }
    }
}

/**
 * Individual cluster bubble (Snapchat-style)
 */
@Composable
private fun ClusterBubble(
    group: LocationGroup,
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (isExpanded) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "bubble_scale"
    )

    val elevation by animateDpAsState(
        targetValue = if (isExpanded) 12.dp else 4.dp,
        label = "bubble_elevation"
    )

    Box(
        modifier = Modifier
            .size(72.dp)
            .shadow(elevation, CircleShape)
            .clip(CircleShape)
            .background(Color.White)
            .border(
                width = if (isExpanded) 3.dp else 2.dp,
                color = if (isExpanded) Primary else Color.White,
                shape = CircleShape,
            )
            .clickable { onClick() }
            .then(
                Modifier.graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Background thumbnail
        val coverItem = group.mediaItems.firstOrNull()
        if (coverItem != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(coverItem.uri)
                    .crossfade(true)
                    .size(200)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Count overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${group.itemCount}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }

        // Selection indicator
        if (isExpanded) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 4.dp)
                    .size(8.dp)
                    .background(Primary, CircleShape),
            )
        }
    }
}

/**
 * "More clusters" bubble
 */
@Composable
private fun MoreClustersBubble(count: Int) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "+$count",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "more",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}

/**
 * Expanded cluster photo strip
 */
@Composable
private fun ExpandedClusterStrip(
    group: LocationGroup,
    onMediaClick: (Long) -> Unit,
    onZoomClick: () -> Unit,
    onClose: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "${group.itemCount} photos",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                )
                // Zoom to cluster button
                IconButton(
                    onClick = onZoomClick,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Zoom to location",
                        tint = Primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                // Close button
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Photo strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(group.mediaItems.take(10), key = { it.id }) { mediaItem ->
                    MediaThumbnail(
                        mediaItem = mediaItem,
                        onClick = { onMediaClick(mediaItem.id) },
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
                
                // "View all" if more items
                if (group.itemCount > 10) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Primary.copy(alpha = 0.1f))
                                .clickable { onZoomClick() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "+${group.itemCount - 10}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Primary,
                                )
                                Text(
                                    text = "more",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Primary.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(color = Primary)
            Text(
                text = "Loading photos with location...",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun ErrorState(error: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error,
            )
            Text(
                text = "Error loading map",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "No photos with location",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = "Photos with GPS data will appear on the map",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

