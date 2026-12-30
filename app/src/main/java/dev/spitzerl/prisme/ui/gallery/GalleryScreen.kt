@file:OptIn(ExperimentalMaterial3Api::class)

package dev.spitzerl.prisme.ui.gallery

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.data.DocumentTreeStorage
import dev.spitzerl.prisme.data.GalleryItem
import dev.spitzerl.prisme.data.PhotoBitmapCache
import dev.spitzerl.prisme.data.PhotoStorageKind
import dev.spitzerl.prisme.data.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val PAGE_SIZE = 60

/**
 * Full-screen gallery for the configured photo folder. Lists every image in
 * the folder (MediaStore scoped until READ_MEDIA_IMAGES is granted, or the
 * whole SAF tree) and exposes retouch, EXIF, share and delete actions.
 */
@Composable
fun GalleryScreen(
    photoStore: PhotoStore,
    photoFolderUri: String?,
    onDismiss: () -> Unit,
    onMediaChanged: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var items by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(false) }
    var reloadTrigger by remember { mutableIntStateOf(0) }
    var revision by remember { mutableIntStateOf(0) }

    var viewerOpen by remember { mutableStateOf(false) }
    var viewerStartIndex by remember { mutableIntStateOf(0) }
    var editorItem by remember { mutableStateOf<GalleryItem?>(null) }
    var exifItem by remember { mutableStateOf<GalleryItem?>(null) }

    var fullAccess by remember { mutableStateOf(hasFullMediaAccess(context)) }
    var partialAccess by remember { mutableStateOf(hasVisualSelectionAccess(context)) }
    val permissionPrefs = remember {
        context.getSharedPreferences("prisme_gallery", Context.MODE_PRIVATE)
    }
    var permissionRequested by remember {
        mutableStateOf(permissionPrefs.getBoolean("media_access_prompted", false))
    }

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        fullAccess = hasFullMediaAccess(context)
        partialAccess = hasVisualSelectionAccess(context)
        reloadTrigger += 1
    }

    LaunchedEffect(photoFolderUri) {
        if (photoFolderUri == null && !fullAccess && !permissionRequested) {
            permissionRequested = true
            permissionPrefs.edit().putBoolean("media_access_prompted", true).apply()
            permissionLauncher.launch(mediaPermissions())
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, photoFolderUri) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val newFull = hasFullMediaAccess(context)
                val newPartial = hasVisualSelectionAccess(context)
                if (newFull != fullAccess || newPartial != partialAccess) {
                    fullAccess = newFull
                    partialAccess = newPartial
                    reloadTrigger += 1
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val defaultFolderName = stringResource(R.string.gallery_default_folder_name)
    val customFolderFallback = stringResource(R.string.gallery_custom_folder_fallback)
    val shareChooserTitle = stringResource(R.string.gallery_share_chooser)
    val folderLabel by produceState(
        initialValue = defaultFolderName,
        key1 = photoFolderUri,
        key2 = defaultFolderName,
    ) {
        value = if (photoFolderUri == null) {
            defaultFolderName
        } else {
            withContext(Dispatchers.IO) {
                DocumentTreeStorage.folderName(context, photoFolderUri.toUri())
            } ?: customFolderFallback
        }
    }

    LaunchedEffect(photoFolderUri, reloadTrigger) {
        loading = items.isEmpty()
        failed = false
        val result = withContext(Dispatchers.IO) {
            runCatching { photoStore.galleryItems(photoFolderUri, offset = 0, limit = PAGE_SIZE) }
        }
        result.onSuccess { loaded ->
            items = loaded
            hasMore = loaded.size == PAGE_SIZE
            failed = false
        }.onFailure {
            failed = true
            hasMore = false
        }
        loading = false
    }

    fun loadMore() {
        if (loadingMore || !hasMore || loading) return
        loadingMore = true
        val offset = items.size
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { photoStore.galleryItems(photoFolderUri, offset = offset, limit = PAGE_SIZE) }
            }
            result.onSuccess { more ->
                val known = items.map { it.uri }.toSet()
                items = items + more.filterNot { it.uri in known }
                hasMore = more.size == PAGE_SIZE
            }.onFailure {
                hasMore = false
            }
            loadingMore = false
        }
    }

    fun removeItem(target: GalleryItem) {
        items = items.filterNot { it.uri == target.uri }
        PhotoBitmapCache.invalidate(target.uri)
        revision += 1
        onMediaChanged()
        if (items.isEmpty()) viewerOpen = false
    }

    var pendingDelete by remember { mutableStateOf<GalleryItem?>(null) }
    var pendingSystemDelete by remember { mutableStateOf<GalleryItem?>(null) }
    val deleteConsentLauncher = rememberConsentLauncher(
        onApproved = {
            val target = pendingSystemDelete
            pendingSystemDelete = null
            if (target != null) {
                removeItem(target)
                showMessage(resources.getString(R.string.gallery_deleted))
            }
        },
        onCancelled = { pendingSystemDelete = null },
    )

    fun requestDelete(target: GalleryItem) {
        if (target.storage == PhotoStorageKind.MEDIA_STORE && !target.ownedByApp) {
            runCatching {
                MediaStore.createDeleteRequest(context.contentResolver, listOf(target.uri))
            }.onSuccess { pendingIntent ->
                pendingSystemDelete = target
                deleteConsentLauncher(pendingIntent.intentSender)
            }.onFailure {
                showMessage(resources.getString(R.string.gallery_delete_failed))
            }
        } else {
            scope.launch {
                val deleted = withContext(Dispatchers.IO) { photoStore.deletePhoto(target.uri) }
                if (deleted) {
                    removeItem(target)
                    showMessage(resources.getString(R.string.gallery_deleted))
                } else {
                    showMessage(resources.getString(R.string.gallery_delete_failed))
                }
            }
        }
    }

    fun sharePhoto(item: GalleryItem) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType ?: "image/*"
            putExtra(Intent.EXTRA_STREAM, item.uri)
            clipData = ClipData.newUri(context.contentResolver, "photo", item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(send, shareChooserTitle))
        }.onFailure {
            showMessage(resources.getString(R.string.gallery_share_failed))
        }
    }

    val onContentChanged: () -> Unit = {
        revision += 1
        reloadTrigger += 1
        onMediaChanged()
    }

    Dialog(
        onDismissRequest = {
            when {
                editorItem != null -> editorItem = null
                exifItem != null -> exifItem = null
                viewerOpen -> viewerOpen = false
                else -> onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    editorItem != null -> PhotoEditorScreen(
                        photoStore = photoStore,
                        item = editorItem!!,
                        folderUri = photoFolderUri,
                        onClose = { editorItem = null },
                        onError = showMessage,
                        onSaved = {
                            editorItem = null
                            viewerOpen = false
                            onContentChanged()
                        },
                    )

                    exifItem != null -> PhotoExifScreen(
                        photoStore = photoStore,
                        item = exifItem!!,
                        onClose = { exifItem = null },
                        onError = showMessage,
                        onSaved = {
                            exifItem = null
                            viewerOpen = false
                            onContentChanged()
                        },
                    )

                    viewerOpen && items.isNotEmpty() -> PhotoViewer(
                        photoStore = photoStore,
                        items = items,
                        initialPage = viewerStartIndex,
                        revision = revision,
                        onClose = { viewerOpen = false },
                        onEdit = { editorItem = it },
                        onExif = { exifItem = it },
                        onShare = ::sharePhoto,
                        onDelete = { pendingDelete = it },
                    )

                    else -> Column(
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
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                )
                            }
                            Column(modifier = Modifier.padding(start = 4.dp)) {
                                Text(
                                    text = stringResource(R.string.gallery_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                Text(
                                    text = stringResource(R.string.gallery_subtitle_folder, folderLabel),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (photoFolderUri == null && !fullAccess) {
                            PermissionBanner(
                                partial = partialAccess,
                                onGrant = { permissionLauncher.launch(mediaPermissions()) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }

                        when {
                            loading && items.isEmpty() -> GalleryLoading()

                            failed && items.isEmpty() -> GalleryMessage(
                                title = stringResource(R.string.gallery_error_title),
                                body = stringResource(R.string.gallery_error_body),
                                actionLabel = stringResource(R.string.camera_retry),
                                onAction = { reloadTrigger += 1 },
                            )

                            items.isEmpty() -> GalleryMessage(
                                title = stringResource(R.string.gallery_empty_title),
                                body = if (photoFolderUri == null && !fullAccess) {
                                    stringResource(R.string.gallery_empty_body_restricted)
                                } else {
                                    stringResource(R.string.gallery_empty_body)
                                },
                                showIcon = true,
                            )

                            else -> GalleryGrid(
                                photoStore = photoStore,
                                items = items,
                                revision = revision,
                                hasMore = hasMore,
                                loadingMore = loadingMore,
                                onLoadMore = ::loadMore,
                                onOpen = { index ->
                                    viewerStartIndex = index
                                    viewerOpen = true
                                },
                            )
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(16.dp),
                )
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.gallery_delete_title)) },
            text = { Text(stringResource(R.string.gallery_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    requestDelete(target)
                }) {
                    Text(
                        text = stringResource(R.string.gallery_action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.reset_cancel))
                }
            },
        )
    }
}

@Composable
private fun PermissionBanner(
    partial: Boolean,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (partial) {
                    stringResource(R.string.gallery_permission_partial)
                } else {
                    stringResource(R.string.gallery_permission_banner)
                },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onGrant) {
                Text(
                    text = if (partial) {
                        stringResource(R.string.gallery_permission_manage_selection)
                    } else {
                        stringResource(R.string.gallery_permission_grant)
                    },
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.GalleryGrid(
    photoStore: PhotoStore,
    items: List<GalleryItem>,
    revision: Int,
    hasMore: Boolean,
    loadingMore: Boolean,
    onLoadMore: () -> Unit,
    onOpen: (Int) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val today = remember { LocalDate.now() }
    val dayFormatter = remember { DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault()) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        state = gridState,
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
    ) {
        var lastDay: LocalDate? = null
        items.forEachIndexed { index, item ->
            val day = Instant.ofEpochMilli(item.dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            if (day != lastDay) {
                lastDay = day
                item(
                    key = "header-$day",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    Text(
                        text = when (day) {
                            today -> stringResource(R.string.gallery_today)
                            today.minusDays(1) -> stringResource(R.string.gallery_yesterday)
                            else -> day.format(dayFormatter)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }
            }
            item(key = "photo-${item.uri}") {
                GalleryTile(
                    photoStore = photoStore,
                    uri = item.uri,
                    index = index,
                    revision = revision,
                    onClick = { onOpen(index) },
                )
            }
        }
        if (hasMore) {
            item(
                key = "loader",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                LaunchedEffect(items.size) { onLoadMore() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (loadingMore) CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.GalleryLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.gallery_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ColumnScope.GalleryMessage(
    title: String,
    body: String,
    showIcon: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (showIcon) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun GalleryTile(
    photoStore: PhotoStore,
    uri: Uri,
    index: Int,
    revision: Int,
    onClick: () -> Unit,
) {
    val description = stringResource(R.string.cd_gallery_photo, index + 1)
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uri, key2 = revision) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                PhotoBitmapCache.load(photoStore, uri, maxDimension = 360)?.asImageBitmap()
            }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

private fun hasFullMediaAccess(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
        PackageManager.PERMISSION_GRANTED

private fun hasVisualSelectionAccess(context: Context): Boolean =
    Build.VERSION.SDK_INT >= 34 &&
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        ) == PackageManager.PERMISSION_GRANTED

private fun mediaPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= 34) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
    } else {
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    }
