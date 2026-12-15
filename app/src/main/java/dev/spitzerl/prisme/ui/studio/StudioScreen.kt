@file:OptIn(ExperimentalMaterial3Api::class)

package dev.spitzerl.prisme.ui.studio

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.core.AppContainer
import dev.spitzerl.prisme.imaging.FilterId
import dev.spitzerl.prisme.settings.AppSettings
import dev.spitzerl.prisme.ui.camera.FilterSelectionStrip
import dev.spitzerl.prisme.ui.components.PrismeMark
import dev.spitzerl.prisme.ui.components.SecondaryScreenHeader
import dev.spitzerl.prisme.ui.components.labelRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StudioScreen(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenCamera: () -> Unit,
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var loading by remember { mutableStateOf(true) }
    var sourceUri by remember { mutableStateOf<Uri?>(null) }
    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableStateOf(0) }
    var chosenUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFilter by rememberSaveable { mutableStateOf(FilterId.NONE) }
    var intensity by remember { mutableFloatStateOf(settings.defaultFilterIntensity.coerceIn(0f, 1f)) }
    var originalPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var filteredPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var comparing by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) chosenUri = uri
    }
    val openPhotoPicker: () -> Unit = {
        pickPhotoLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    BackHandler(onBack = onBack)

    LaunchedEffect(reloadNonce, chosenUri) {
        loading = true
        loadFailed = false
        sourceBitmap = null
        originalPreview = null
        filteredPreview = null
        val uri = chosenUri ?: runCatching { container.photoStore.latestPhoto() }.getOrNull()
        sourceUri = uri
        if (uri != null) {
            val bitmap = runCatching {
                withContext(Dispatchers.IO) { container.photoStore.loadBitmap(uri, maxDimension = PREVIEW_MAX_DIMENSION) }
            }.getOrNull()
            if (bitmap == null) {
                loadFailed = true
            } else {
                sourceBitmap = bitmap
                val image = bitmap.asImageBitmap()
                originalPreview = image
                filteredPreview = image
            }
        }
        loading = false
    }

    LaunchedEffect(sourceBitmap, selectedFilter, intensity) {
        val source = sourceBitmap ?: return@LaunchedEffect
        if (selectedFilter == FilterId.NONE || intensity <= 0f) {
            filteredPreview = originalPreview ?: source.asImageBitmap()
            return@LaunchedEffect
        }
        delay(70)
        val rendered = withContext(Dispatchers.Default) {
            container.photoProcessor.renderForExport(source, selectedFilter, intensity)
        }
        filteredPreview = rendered.asImageBitmap()
    }

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun saveCopy() {
        val uri = sourceUri ?: return
        if (saving || originalPreview == null) return
        saving = true
        val filter = selectedFilter
        val level = intensity
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.Default) {
                    val full = container.photoStore.loadBitmap(uri, maxDimension = EXPORT_MAX_DIMENSION)
                        ?: error("Image source illisible")
                    val rendered = container.photoProcessor.renderForExport(full, filter, level)
                    container.photoProcessor.encodeJpeg(rendered)
                }
                container.photoStore.saveJpeg(bytes, edited = true)
                showMessage(resources.getString(R.string.studio_saved))
            } catch (error: Exception) {
                showMessage(resources.getString(R.string.studio_save_error, error.message ?: "erreur inconnue"))
            } finally {
                saving = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SecondaryScreenHeader(
                title = stringResource(R.string.studio_title),
                subtitle = stringResource(R.string.studio_subtitle),
                onBack = onBack,
            )

            when {
                loading -> StudioLoading()
                sourceUri == null -> StudioEmpty(onOpenCamera = onOpenCamera, onPickPhoto = openPhotoPicker)
                loadFailed -> StudioLoadError(onRetry = { reloadNonce += 1 })
                else -> StudioEditor(
                    isPickedPhoto = chosenUri != null,
                    onPickPhoto = openPhotoPicker,
                    originalPreview = originalPreview,
                    filteredPreview = filteredPreview,
                    selectedFilter = selectedFilter,
                    intensity = intensity,
                    comparing = comparing,
                    saving = saving,
                    onSelectFilter = { id -> selectedFilter = id },
                    onIntensityChange = { intensity = it.coerceIn(0f, 1f) },
                    onComparingChange = { comparing = it },
                    onSave = ::saveCopy,
                )
            }
        }
    }
}

@Composable
private fun StudioLoading() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.studio_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StudioEmpty(onOpenCamera: () -> Unit, onPickPhoto: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(118.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            PrismeMark(modifier = Modifier.size(66.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.studio_empty_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.studio_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onPickPhoto,
            shape = CircleShape,
            modifier = Modifier.height(52.dp),
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.studio_pick), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onOpenCamera) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.studio_empty_cta), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StudioLoadError(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.studio_load_error),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(onClick = onRetry, shape = CircleShape) {
            Text(stringResource(R.string.camera_retry))
        }
    }
}

@Composable
private fun StudioEditor(
    isPickedPhoto: Boolean,
    onPickPhoto: () -> Unit,
    originalPreview: ImageBitmap?,
    filteredPreview: ImageBitmap?,
    selectedFilter: FilterId,
    intensity: Float,
    comparing: Boolean,
    saving: Boolean,
    onSelectFilter: (FilterId) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onComparingChange: (Boolean) -> Unit,
    onSave: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFF0B0F0D),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val displayed = if (comparing) originalPreview else filteredPreview
                if (displayed != null) {
                    Image(
                        bitmap = displayed,
                        contentDescription = stringResource(
                            if (comparing) R.string.studio_original_cd else R.string.studio_preview_cd,
                        ),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(24.dp)),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                ) {
                    Text(
                        text = if (comparing) {
                            stringResource(R.string.studio_compare_hint)
                        } else if (isPickedPhoto) {
                            stringResource(R.string.studio_picked)
                        } else {
                            stringResource(R.string.studio_latest)
                        },
                        color = Color(0xFFF4F7F2),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                if (!comparing && selectedFilter != FilterId.NONE) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp),
                    ) {
                        Text(
                            text = stringResource(selectedFilter.labelRes()),
                            color = Color(0xFFF4F7F2),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                PickAnotherPhotoButton(
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp),
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        FilterSelectionStrip(
            selected = selectedFilter,
            onSelect = onSelectFilter,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            itemSize = 54.dp,
        )
        Spacer(Modifier.height(4.dp))

        Column(modifier = Modifier.padding(horizontal = 22.dp)) {
            if (selectedFilter != FilterId.NONE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.filter_intensity),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.filter_intensity_percent, (intensity * 100f).toInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                val intensityState = rememberSliderState(intensity, 0, 0f..1f)
                LaunchedEffect(intensity) {
                    if (intensityState.value != intensity) intensityState.value = intensity
                }
                Slider(
                    state = intensityState,
                    onValueChange = onIntensityChange,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Spacer(Modifier.height(10.dp))
            }

            Button(
                onClick = onSave,
                enabled = !saving,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.studio_saving), fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.studio_save), fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            ComparePill(
                comparing = comparing,
                onComparingChange = onComparingChange,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.studio_export_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PickAnotherPhotoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.studio_pick_other)
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.6f),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = Color(0xFFF4F7F2),
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun ComparePill(
    comparing: Boolean,
    onComparingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.studio_compare)
    val backgroundColor = if (comparing) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val foreground = if (comparing) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = CircleShape,
        color = backgroundColor,
        modifier = modifier
            .height(46.dp)
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .then(
                Modifier.androidxPointerPress { pressed -> onComparingChange(pressed) },
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Compare,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = foreground,
            )
        }
    }
}

private fun Modifier.androidxPointerPress(onPressChange: (Boolean) -> Unit): Modifier =
    pointerInputPress(onPressChange)

private fun Modifier.pointerInputPress(onPressChange: (Boolean) -> Unit): Modifier =
    this.then(
        Modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    onPressChange(true)
                    try {
                        tryAwaitRelease()
                    } finally {
                        onPressChange(false)
                    }
                },
            )
        },
    )

private const val PREVIEW_MAX_DIMENSION = 1280

// Keeps a 50 MP picker import near 12 MP instead of allocating 50 MP bitmaps.
private const val EXPORT_MAX_DIMENSION = 5000
