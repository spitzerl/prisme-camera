package dev.spitzerl.prisme.ui.gallery

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.data.ExifEdit
import dev.spitzerl.prisme.data.GalleryItem
import dev.spitzerl.prisme.data.PhotoBitmapCache
import dev.spitzerl.prisme.data.PhotoExif
import dev.spitzerl.prisme.data.PhotoStore
import dev.spitzerl.prisme.data.PhotoWriteResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PhotoExifScreen(
    photoStore: PhotoStore,
    item: GalleryItem,
    onClose: () -> Unit,
    onError: (String) -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var exif by remember(item.uri) { mutableStateOf<PhotoExif?>(null) }
    var loading by remember(item.uri) { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var showStripConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var date by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var lens by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }

    val saveFailed = stringResource(R.string.gallery_exif_save_failed)
    val cancelled = stringResource(R.string.gallery_write_cancelled)
    val invalidCoordinates = stringResource(R.string.gallery_exif_invalid_coordinates)

    LaunchedEffect(item.uri) {
        loading = true
        exif = withContext(Dispatchers.IO) {
            runCatching { photoStore.readExif(item.uri) }.getOrNull()
        }
        loading = false
    }
    LaunchedEffect(exif) {
        val data = exif
        if (data != null) {
            date = data.dateTimeOriginal.orEmpty()
            make = data.make.orEmpty()
            model = data.model.orEmpty()
            lens = data.lensModel.orEmpty()
            artist = data.artist.orEmpty()
            description = data.description.orEmpty()
            latitude = data.latitude?.toString().orEmpty()
            longitude = data.longitude?.toString().orEmpty()
        }
    }

    val consentLauncher = rememberConsentLauncher(
        onApproved = {
            val action = pendingAction
            pendingAction = null
            if (action != null) action() else saving = false
        },
        onCancelled = {
            pendingAction = null
            saving = false
            onError(cancelled)
        },
    )

    fun runWrite(operation: suspend () -> PhotoWriteResult, onDone: () -> Unit) {
        saving = true
        scope.launch {
            when (val result = operation()) {
                PhotoWriteResult.Success -> {
                    PhotoBitmapCache.invalidate(item.uri)
                    saving = false
                    onDone()
                }

                is PhotoWriteResult.NeedsConsent -> {
                    pendingAction = { runWrite(operation, onDone) }
                    consentLauncher(result.intentSender)
                }

                is PhotoWriteResult.Failure -> {
                    saving = false
                    onError(result.message ?: saveFailed)
                }
            }
        }
    }

    fun buildEdit(clearLocation: Boolean = false): ExifEdit? {
        val latText = latitude.trim()
        val lonText = longitude.trim()
        val latValue = if (clearLocation || latText.isEmpty()) null else latText.toDoubleOrNull()
        val lonValue = if (clearLocation || lonText.isEmpty()) null else lonText.toDoubleOrNull()
        val latValid = clearLocation || latText.isEmpty() || latValue != null
        val lonValid = clearLocation || lonText.isEmpty() || lonValue != null
        val paired = (latValue == null) == (lonValue == null)
        if (!latValid || !lonValid || !paired || (latValue != null && (latValue < -90 || latValue > 90)) ||
            (lonValue != null && (lonValue < -180 || lonValue > 180))
        ) {
            validationError = invalidCoordinates
            return null
        }
        val lat = latValue?.takeIf { !clearLocation && latText.isNotEmpty() }
        val lon = lonValue?.takeIf { !clearLocation && lonText.isNotEmpty() }
        validationError = null
        return ExifEdit(
            dateTimeOriginal = date.trim().takeIf { it.isNotEmpty() },
            make = make.trim().takeIf { it.isNotEmpty() },
            model = model.trim().takeIf { it.isNotEmpty() },
            lensModel = lens.trim().takeIf { it.isNotEmpty() },
            artist = artist.trim().takeIf { it.isNotEmpty() },
            description = description.trim().takeIf { it.isNotEmpty() },
            latitude = if (clearLocation) null else lat,
            longitude = if (clearLocation) null else lon,
        )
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
                        text = stringResource(R.string.gallery_exif_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            val edit = buildEdit() ?: return@TextButton
                            runWrite({ photoStore.writeExif(item.uri, edit) }, onSaved)
                        },
                        enabled = !loading && !saving,
                    ) {
                        Text(stringResource(R.string.gallery_exif_save))
                    }
                }

                if (loading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (exif?.hasAnyMetadata == true) {
                                stringResource(R.string.gallery_exif_metadata_present)
                            } else {
                                stringResource(R.string.gallery_exif_no_metadata)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ExifField(
                            label = stringResource(R.string.gallery_exif_field_date),
                            value = date,
                            placeholder = "yyyy:MM:dd HH:mm:ss",
                            onChange = { date = it },
                            enabled = !saving,
                        )
                        ExifField(
                            label = stringResource(R.string.gallery_exif_field_make),
                            value = make,
                            onChange = { make = it },
                            enabled = !saving,
                        )
                        ExifField(
                            label = stringResource(R.string.gallery_exif_field_model),
                            value = model,
                            onChange = { model = it },
                            enabled = !saving,
                        )
                        ExifField(
                            label = stringResource(R.string.gallery_exif_field_lens),
                            value = lens,
                            onChange = { lens = it },
                            enabled = !saving,
                        )
                        ExifField(
                            label = stringResource(R.string.gallery_exif_field_artist),
                            value = artist,
                            onChange = { artist = it },
                            enabled = !saving,
                        )
                        ExifField(
                            label = stringResource(R.string.gallery_exif_field_description),
                            value = description,
                            onChange = { description = it },
                            enabled = !saving,
                        )
                        ExifField(
                            label = stringResource(R.string.gallery_exif_field_latitude),
                            value = latitude,
                            keyboardType = KeyboardType.Decimal,
                            onChange = { latitude = it },
                            enabled = !saving,
                        )
                        ExifField(
                            label = stringResource(R.string.gallery_exif_field_longitude),
                            value = longitude,
                            keyboardType = KeyboardType.Decimal,
                            onChange = { longitude = it },
                            enabled = !saving,
                        )

                        validationError?.let { message ->
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                        Spacer(Modifier.size(4.dp))
                        OutlinedButton(
                            onClick = {
                                val edit = buildEdit(clearLocation = true) ?: return@OutlinedButton
                                runWrite({ photoStore.writeExif(item.uri, edit) }, onSaved)
                            },
                            enabled = !saving && (latitude.isNotBlank() || longitude.isNotBlank() || exif?.hasLocation == true),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.gallery_exif_remove_location))
                        }
                        OutlinedButton(
                            onClick = { showStripConfirm = true },
                            enabled = !saving,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.gallery_exif_strip_all))
                        }
                        Spacer(Modifier.size(16.dp))
                    }
                }
            }

            if (saving) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)),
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

    if (showStripConfirm) {
        AlertDialog(
            onDismissRequest = { showStripConfirm = false },
            title = { Text(stringResource(R.string.gallery_exif_strip_title)) },
            text = { Text(stringResource(R.string.gallery_exif_strip_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showStripConfirm = false
                    runWrite({ photoStore.stripMetadata(item.uri) }, onSaved)
                }) {
                    Text(
                        text = stringResource(R.string.gallery_exif_strip_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showStripConfirm = false }) {
                    Text(stringResource(R.string.reset_cancel))
                }
            },
        )
    }
}

@Composable
private fun ExifField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
    )
}
