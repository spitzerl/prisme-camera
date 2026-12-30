package dev.spitzerl.prisme.ui.gallery

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.data.GalleryItem
import dev.spitzerl.prisme.data.PhotoBitmapCache
import dev.spitzerl.prisme.data.PhotoStore
import dev.spitzerl.prisme.data.PhotoWriteResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PendingReplace(val uri: android.net.Uri, val bytes: ByteArray)

@Composable
fun PhotoEditorScreen(
    photoStore: PhotoStore,
    item: GalleryItem,
    folderUri: String?,
    onClose: () -> Unit,
    onError: (String) -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var previewSource by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember(item.uri) { mutableStateOf(false) }
    var preview by remember(item.uri) { mutableStateOf<Bitmap?>(null) }

    var rotation by remember(item.uri) { mutableIntStateOf(0) }
    var mirror by remember(item.uri) { mutableStateOf(false) }
    var crop by remember(item.uri) { mutableStateOf(CropRatioOption.ORIGINAL) }
    var brightness by remember(item.uri) { mutableFloatStateOf(0f) }
    var contrast by remember(item.uri) { mutableFloatStateOf(1f) }
    var saturation by remember(item.uri) { mutableFloatStateOf(1f) }

    var saving by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var keepMetadata by remember { mutableStateOf(false) }
    var pendingReplace by remember { mutableStateOf<PendingReplace?>(null) }

    val state = EditState(
        rotationDegrees = rotation,
        mirror = mirror,
        cropRatio = crop,
        brightness = brightness,
        contrast = contrast,
        saturation = saturation,
    )

    LaunchedEffect(item.uri) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching { photoStore.loadBitmap(item.uri, maxDimension = 768) }.getOrNull()
        }
        previewSource = loaded
        loadFailed = loaded == null
    }

    LaunchedEffect(previewSource, rotation, mirror, crop, brightness, contrast, saturation) {
        val source = previewSource ?: return@LaunchedEffect
        delay(30)
        preview = withContext(Dispatchers.Default) {
            runCatching { PhotoEditEngine.render(source, state) }.getOrNull()
        }
    }

    val saveErrorMessage = stringResource(R.string.gallery_save_failed)

    val consentLauncher = rememberConsentLauncher(
        onApproved = {
            val pending = pendingReplace
            pendingReplace = null
            if (pending != null) {
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        photoStore.writeBytes(pending.uri, pending.bytes)
                    }
                    if (result is PhotoWriteResult.Success) {
                        PhotoBitmapCache.invalidate(pending.uri)
                        saving = false
                        onSaved()
                    } else {
                        saving = false
                        onError((result as? PhotoWriteResult.Failure)?.message ?: saveErrorMessage)
                    }
                }
            }
        },
        onCancelled = {
            pendingReplace = null
            saving = false
        },
    )

    fun save(replace: Boolean) {
        if (saving) return
        saving = true
        scope.launch {
            val full = withContext(Dispatchers.IO) {
                runCatching { photoStore.loadBitmap(item.uri, maxDimension = 4096) }.getOrNull()
            }
            if (full == null) {
                saving = false
                onError(saveErrorMessage)
                return@launch
            }
            val encoded = withContext(Dispatchers.Default) {
                runCatching {
                    val rendered = PhotoEditEngine.render(full, state)
                    val bytes = PhotoEditEngine.encodeJpeg(rendered)
                    rendered.recycle()
                    if (keepMetadata) photoStore.copyMetadata(item.uri, bytes) else bytes
                }.getOrNull()
            }
            if (encoded == null) {
                saving = false
                onError(saveErrorMessage)
                return@launch
            }
            if (!replace) {
                val saved = withContext(Dispatchers.IO) {
                    runCatching { photoStore.saveJpeg(encoded, folderUri) }.getOrNull()
                }
                saving = false
                if (saved != null) onSaved() else onError(saveErrorMessage)
                return@launch
            }
            when (val result = withContext(Dispatchers.IO) { photoStore.writeBytes(item.uri, encoded) }) {
                PhotoWriteResult.Success -> {
                    PhotoBitmapCache.invalidate(item.uri)
                    saving = false
                    onSaved()
                }

                is PhotoWriteResult.NeedsConsent -> {
                    pendingReplace = PendingReplace(item.uri, encoded)
                    consentLauncher(result.intentSender)
                }

                is PhotoWriteResult.Failure -> {
                    saving = false
                    onError(result.message ?: saveErrorMessage)
                }
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose, enabled = !saving) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    Text(
                        text = stringResource(R.string.gallery_editor_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = { showSaveDialog = true },
                        enabled = previewSource != null && !saving,
                    ) {
                        Text(stringResource(R.string.gallery_editor_save))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    val currentPreview = preview
                    when {
                        loadFailed -> Text(
                            text = stringResource(R.string.gallery_photo_unavailable),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp),
                        )

                        currentPreview != null -> Image(
                            bitmap = currentPreview.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_photo_preview),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                        )

                        else -> CircularProgressIndicator(color = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EditorTool(
                            icon = Icons.AutoMirrored.Rounded.RotateLeft,
                            label = stringResource(R.string.gallery_editor_rotate_left),
                            onClick = { rotation = (rotation - 90 + 360) % 360 },
                            modifier = Modifier.weight(1f),
                        )
                        EditorTool(
                            icon = Icons.AutoMirrored.Rounded.RotateRight,
                            label = stringResource(R.string.gallery_editor_rotate_right),
                            onClick = { rotation = (rotation + 90) % 360 },
                            modifier = Modifier.weight(1f),
                        )
                        EditorTool(
                            icon = Icons.Rounded.Flip,
                            label = stringResource(R.string.gallery_editor_mirror),
                            selected = mirror,
                            onClick = { mirror = !mirror },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.size(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CropChip(
                            label = stringResource(R.string.gallery_editor_crop_original),
                            selected = crop == CropRatioOption.ORIGINAL,
                            onClick = { crop = CropRatioOption.ORIGINAL },
                        )
                        CropChip(
                            label = stringResource(R.string.ratio_square),
                            selected = crop == CropRatioOption.SQUARE,
                            onClick = { crop = CropRatioOption.SQUARE },
                        )
                        CropChip(
                            label = stringResource(R.string.ratio_four_three),
                            selected = crop == CropRatioOption.FOUR_THREE,
                            onClick = { crop = CropRatioOption.FOUR_THREE },
                        )
                        CropChip(
                            label = stringResource(R.string.ratio_sixteen_nine),
                            selected = crop == CropRatioOption.SIXTEEN_NINE,
                            onClick = { crop = CropRatioOption.SIXTEEN_NINE },
                        )
                    }

                    Spacer(Modifier.size(6.dp))
                    EditSlider(
                        label = stringResource(R.string.gallery_editor_brightness),
                        value = brightness,
                        range = -1f..1f,
                        onChange = { brightness = it },
                    )
                    EditSlider(
                        label = stringResource(R.string.gallery_editor_contrast),
                        value = contrast,
                        range = 0.5f..1.5f,
                        onChange = { contrast = it },
                    )
                    EditSlider(
                        label = stringResource(R.string.gallery_editor_saturation),
                        value = saturation,
                        range = 0f..2f,
                        onChange = { saturation = it },
                    )
                }
            }

            if (saving) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.size(12.dp))
                            Text(stringResource(R.string.gallery_saving))
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.gallery_editor_save_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.gallery_editor_save_body))
                    Spacer(Modifier.size(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.gallery_editor_keep_metadata),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = keepMetadata,
                            onCheckedChange = { keepMetadata = it },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showSaveDialog = false
                    save(replace = false)
                }) {
                    Text(stringResource(R.string.gallery_editor_save_copy))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showSaveDialog = false }) {
                        Text(stringResource(R.string.reset_cancel))
                    }
                    TextButton(onClick = {
                        showSaveDialog = false
                        save(replace = true)
                    }) {
                        Text(stringResource(R.string.gallery_editor_replace))
                    }
                }
            },
        )
    }
}

@Composable
private fun EditorTool(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.size(2.dp))
        Text(
            text = label,
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

@Composable
private fun CropChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}

@Composable
private fun EditSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.width(86.dp),
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
        )
    }
}
