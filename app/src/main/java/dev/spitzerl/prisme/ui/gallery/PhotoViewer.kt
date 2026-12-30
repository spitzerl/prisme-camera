package dev.spitzerl.prisme.ui.gallery

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.data.GalleryItem
import dev.spitzerl.prisme.data.PhotoBitmapCache
import dev.spitzerl.prisme.data.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PhotoViewer(
    photoStore: PhotoStore,
    items: List<GalleryItem>,
    initialPage: Int,
    revision: Int,
    onClose: () -> Unit,
    onEdit: (GalleryItem) -> Unit,
    onExif: (GalleryItem) -> Unit,
    onShare: (GalleryItem) -> Unit,
    onDelete: (GalleryItem) -> Unit,
) {
    if (items.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, items.lastIndex),
        pageCount = { items.size },
    )
    var zoomed by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage) { zoomed = false }
    LaunchedEffect(items.size) {
        if (items.isEmpty()) onClose()
        else if (pagerState.currentPage > items.lastIndex) pagerState.scrollToPage(items.lastIndex)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !zoomed,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items.getOrNull(page) ?: return@HorizontalPager
            ZoomablePhoto(
                photoStore = photoStore,
                item = item,
                revision = revision,
                onZoomChanged = { zoomed = it },
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_photo),
                    tint = Color.White,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.gallery_position, pagerState.currentPage + 1, items.size),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.weight(1f))
            // Keeps the counter visually centred.
            Spacer(Modifier.size(48.dp))
        }

        val currentItem = items.getOrNull(pagerState.currentPage)
        if (currentItem != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.62f),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ViewerAction(
                        icon = Icons.Rounded.Edit,
                        label = stringResource(R.string.gallery_action_edit),
                        onClick = { onEdit(currentItem) },
                    )
                    ViewerAction(
                        icon = Icons.Rounded.Info,
                        label = stringResource(R.string.gallery_action_exif),
                        onClick = { onExif(currentItem) },
                    )
                    ViewerAction(
                        icon = Icons.Rounded.Share,
                        label = stringResource(R.string.gallery_action_share),
                        onClick = { onShare(currentItem) },
                    )
                    ViewerAction(
                        icon = Icons.Rounded.Delete,
                        label = stringResource(R.string.gallery_action_delete),
                        tint = Color(0xFFFFB4AB),
                        onClick = { onDelete(currentItem) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.size(4.dp))
        Text(
            text = label,
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

@Composable
private fun ZoomablePhoto(
    photoStore: PhotoStore,
    item: GalleryItem,
    revision: Int,
    onZoomChanged: (Boolean) -> Unit,
) {
    var bitmap by remember(item.uri, revision) { mutableStateOf<ImageBitmap?>(null) }
    var loading by remember(item.uri, revision) { mutableStateOf(true) }
    var failed by remember(item.uri, revision) { mutableStateOf(false) }

    LaunchedEffect(item.uri, revision) {
        loading = true
        failed = false
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                PhotoBitmapCache.load(photoStore, item.uri, maxDimension = 2048)?.asImageBitmap()
            }.getOrNull()
        }
        bitmap = loaded
        failed = loaded == null
        loading = false
    }

    var scale by remember(item.uri) { mutableFloatStateOf(1f) }
    var offset by remember(item.uri) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapPosition by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(scale) { onZoomChanged(scale > 1.02f) }
    DisposableEffect(item.uri) {
        onDispose { onZoomChanged(false) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(item.uri) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var moved = false
                    var multiTouch = false
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) multiTouch = true
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (pressedCount >= 2 || scale > 1f) {
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            if (newScale != scale) {
                                scale = newScale
                                if (newScale <= 1f) offset = Offset.Zero
                            }
                            if (scale > 1f) {
                                val maxX = containerSize.width * (scale - 1f) / 2f
                                val maxY = containerSize.height * (scale - 1f) / 2f
                                offset = Offset(
                                    x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + pan.y).coerceIn(-maxY, maxY),
                                )
                                event.changes.forEach { change ->
                                    if (change.position != change.previousPosition) change.consume()
                                }
                            }
                        }
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null && (change.position - down.position).getDistance() > 14f) {
                            moved = true
                        }
                    } while (event.changes.any { it.pressed })

                    if (!moved && !multiTouch && bitmap != null) {
                        val now = System.currentTimeMillis()
                        val isDoubleTap = now - lastTapTime < 320L &&
                            (down.position - lastTapPosition).getDistance() < 90f
                        if (isDoubleTap) {
                            if (scale > 1f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.5f
                            }
                            lastTapTime = 0L
                            onZoomChanged(scale > 1.02f)
                        } else {
                            lastTapTime = now
                            lastTapPosition = down.position
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            bitmap != null -> Image(
                bitmap = bitmap!!,
                contentDescription = stringResource(R.string.cd_photo_preview),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )

            loading -> CircularProgressIndicator(color = Color.White)

            else -> Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.size(12.dp))
                Text(
                    text = stringResource(R.string.gallery_photo_unavailable),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
