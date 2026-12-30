@file:OptIn(ExperimentalMaterial3Api::class)

package dev.spitzerl.prisme.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.settings.QuickBarButton
import dev.spitzerl.prisme.settings.moved
import dev.spitzerl.prisme.ui.components.SecondaryScreenHeader

@Composable
fun QuickBarScreen(
    isVideo: Boolean,
    buttons: List<QuickBarButton>,
    onUpdateButtons: (List<QuickBarButton>) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val items = remember {
        mutableStateListOf<QuickBarButton>().apply { addAll(buttons) }
    }
    var draggingButton by remember { mutableStateOf<QuickBarButton?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val dragStartOrder = remember { mutableStateListOf<QuickBarButton>() }
    var rowHeightPx by remember { mutableFloatStateOf(0f) }
    var showAddSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val spacingPx = with(LocalDensity.current) { 8.dp.toPx() }

    LaunchedEffect(buttons) {
        if (draggingButton == null && items.toList() != buttons) {
            items.clear()
            items.addAll(buttons)
        }
    }

    fun persist() {
        onUpdateButtons(items.toList())
    }

    fun replaceWith(next: List<QuickBarButton>) {
        items.clear()
        items.addAll(next)
    }

    fun move(from: Int, to: Int) {
        replaceWith(items.toList().moved(from, to))
        persist()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SecondaryScreenHeader(
                title = stringResource(
                    if (isVideo) R.string.quick_bar_video_title else R.string.quick_bar_photo_title,
                ),
                subtitle = stringResource(R.string.quick_bar_subtitle),
                onBack = onBack,
            )
            if (items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.quick_bar_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.quick_bar_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items = items,
                        key = { _, button -> button.name },
                        contentType = { _, _ -> "quick_bar_row" },
                    ) { index, button ->
                        val dragLabel = stringResource(R.string.quick_bar_drag_cd, button.title())
                        val moveUpLabel = stringResource(R.string.quick_bar_move_up)
                        val moveDownLabel = stringResource(R.string.quick_bar_move_down)
                        val dragging = draggingButton == button
                        QuickBarRow(
                            button = button,
                            dragging = dragging,
                            dragOffset = if (dragging) dragOffset else 0f,
                            onHeightMeasured = { rowHeightPx = it.toFloat() },
                            handleModifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .pointerInput(button) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingButton = button
                                            dragOffset = 0f
                                            dragStartOrder.clear()
                                            dragStartOrder.addAll(items)
                                        },
                                        onDragEnd = {
                                            if (draggingButton != null) {
                                                draggingButton = null
                                                dragOffset = 0f
                                                persist()
                                            }
                                        },
                                        onDragCancel = {
                                            draggingButton = null
                                            dragOffset = 0f
                                            replaceWith(dragStartOrder)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (draggingButton != button) return@detectDragGestures
                                            val slot = rowHeightPx + spacingPx
                                            if (slot <= 0f) return@detectDragGestures
                                            dragOffset += dragAmount.y
                                            var current = items.indexOf(button)
                                            while (dragOffset > slot / 2f && current in 0 until items.lastIndex) {
                                                replaceWith(items.toList().moved(current, current + 1))
                                                dragOffset -= slot
                                                current += 1
                                            }
                                            while (dragOffset < -slot / 2f && current > 0) {
                                                replaceWith(items.toList().moved(current, current - 1))
                                                dragOffset += slot
                                                current -= 1
                                            }
                                        },
                                    )
                                }
                                .semantics {
                                    contentDescription = dragLabel
                                    customActions = buildList {
                                        if (index > 0) {
                                            add(
                                                CustomAccessibilityAction(moveUpLabel) {
                                                    move(index, index - 1)
                                                    true
                                                },
                                            )
                                        }
                                        if (index < items.lastIndex) {
                                            add(
                                                CustomAccessibilityAction(moveDownLabel) {
                                                    move(index, index + 1)
                                                    true
                                                },
                                            )
                                        }
                                    }
                                },
                            onRemove = {
                                replaceWith(items.toList().filterNot { it == button })
                                persist()
                            },
                            modifier = Modifier.zIndex(if (dragging) 1f else 0f),
                        )
                    }
                }
            }
            Button(
                onClick = { showAddSheet = true },
                enabled = QuickBarButton.entries.any { it.appliesTo(isVideo) && it !in items },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.quick_bar_add),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            AddButtonsSheet(
                available = QuickBarButton.entries.filter { it.appliesTo(isVideo) && it !in items },
                onAdd = { button ->
                    items.add(button)
                    persist()
                },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            )
        }
    }
}

@Composable
private fun QuickBarRow(
    button: QuickBarButton,
    dragging: Boolean,
    dragOffset: Float,
    onHeightMeasured: (Int) -> Unit,
    handleModifier: Modifier,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    Surface(
        shape = shape,
        color = if (dragging) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        tonalElevation = if (dragging) 6.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { onHeightMeasured(it.size.height) }
            .graphicsLayer {
                translationY = dragOffset
                val scale = if (dragging) 1.02f else 1f
                scaleX = scale
                scaleY = scale
                shadowElevation = if (dragging) 18.dp.toPx() else 0f
                this.shape = shape
                clip = true
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = handleModifier,
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = button.icon(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = button.title(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = button.modeLabel(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.quick_bar_remove_cd, button.title()),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AddButtonsSheet(
    modifier: Modifier = Modifier,
    available: List<QuickBarButton>,
    onAdd: (QuickBarButton) -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.quick_bar_add_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
        )
        if (available.isEmpty()) {
            Text(
                text = stringResource(R.string.quick_bar_all_added),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp),
            )
        } else {
            available.forEach { button ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onAdd(button) }
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = button.icon(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = button.title(),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = button.modeLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

private fun QuickBarButton.icon(): ImageVector = when (this) {
    QuickBarButton.RATIO -> Icons.Rounded.AspectRatio
    QuickBarButton.FLASH -> Icons.Rounded.FlashOn
    QuickBarButton.TIMER -> Icons.Rounded.Timer
    QuickBarButton.HDR -> Icons.Rounded.HdrOn
    QuickBarButton.PRIVACY -> Icons.Rounded.VisibilityOff
    QuickBarButton.STABILIZATION -> Icons.Rounded.CenterFocusStrong
    QuickBarButton.AUDIO -> Icons.Rounded.Mic
    QuickBarButton.QUALITY -> Icons.Rounded.HighQuality
}

@Composable
private fun QuickBarButton.title(): String = stringResource(
    when (this) {
        QuickBarButton.RATIO -> R.string.quick_bar_button_ratio
        QuickBarButton.FLASH -> R.string.quick_bar_button_flash
        QuickBarButton.TIMER -> R.string.quick_bar_button_timer
        QuickBarButton.HDR -> R.string.quick_bar_button_hdr
        QuickBarButton.PRIVACY -> R.string.quick_bar_button_privacy
        QuickBarButton.STABILIZATION -> R.string.quick_bar_button_stabilization
        QuickBarButton.AUDIO -> R.string.quick_bar_button_audio
        QuickBarButton.QUALITY -> R.string.quick_bar_button_quality
    },
)

@Composable
private fun QuickBarButton.modeLabel(): String = stringResource(
    if (video) R.string.quick_bar_mode_video else R.string.quick_bar_mode_photo,
)
