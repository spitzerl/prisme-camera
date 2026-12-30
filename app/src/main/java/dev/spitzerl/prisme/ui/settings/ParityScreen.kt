@file:OptIn(ExperimentalMaterial3Api::class)

package dev.spitzerl.prisme.ui.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.ui.components.PrismeMenuCard
import dev.spitzerl.prisme.ui.components.PrismeSectionHeader
import dev.spitzerl.prisme.ui.components.SecondaryScreenHeader
import dev.spitzerl.prisme.ui.components.StatusBadge

private enum class ParityStatus { AVAILABLE, PLANNED, NOT_PLANNED, OS }

private data class ParityEntry(
    @StringRes val title: Int,
    @StringRes val note: Int,
    val status: ParityStatus,
)

private data class ParityGroup(
    @StringRes val title: Int,
    val entries: List<ParityEntry>,
)

private val parityGroups = listOf(
    ParityGroup(
        R.string.parity_group_photo,
        listOf(
            ParityEntry(R.string.parity_feature_zoom, R.string.parity_feature_zoom_note, ParityStatus.AVAILABLE),
            ParityEntry(R.string.parity_feature_controls, R.string.parity_feature_controls_note, ParityStatus.AVAILABLE),
            ParityEntry(R.string.parity_feature_hdr, R.string.parity_feature_hdr_note, ParityStatus.PLANNED),
            ParityEntry(R.string.parity_feature_night, R.string.parity_feature_night_note, ParityStatus.PLANNED),
            ParityEntry(R.string.parity_feature_raw, R.string.parity_feature_raw_note, ParityStatus.PLANNED),
            ParityEntry(R.string.parity_feature_portrait, R.string.parity_feature_portrait_note, ParityStatus.PLANNED),
            ParityEntry(R.string.parity_feature_pano, R.string.parity_feature_pano_note, ParityStatus.NOT_PLANNED),
        ),
    ),
    ParityGroup(
        R.string.parity_group_gallery,
        listOf(
            ParityEntry(R.string.parity_feature_gallery, R.string.parity_feature_gallery_note, ParityStatus.AVAILABLE),
        ),
    ),
    ParityGroup(
        R.string.parity_group_video,
        listOf(
            ParityEntry(R.string.parity_feature_video_basics, R.string.parity_feature_video_basics_note, ParityStatus.AVAILABLE),
            ParityEntry(R.string.parity_feature_video_meta, R.string.parity_feature_video_meta_note, ParityStatus.PLANNED),
            ParityEntry(R.string.parity_feature_video60, R.string.parity_feature_video60_note, ParityStatus.PLANNED),
        ),
    ),
    ParityGroup(
        R.string.parity_group_privacy,
        listOf(
            ParityEntry(R.string.parity_feature_metadata, R.string.parity_feature_metadata_note, ParityStatus.AVAILABLE),
            ParityEntry(R.string.parity_feature_no_network, R.string.parity_feature_no_network_note, ParityStatus.AVAILABLE),
        ),
    ),
    ParityGroup(
        R.string.parity_group_system,
        listOf(
            ParityEntry(R.string.parity_feature_google_ai, R.string.parity_feature_google_ai_note, ParityStatus.NOT_PLANNED),
            ParityEntry(R.string.parity_feature_shortcuts, R.string.parity_feature_shortcuts_note, ParityStatus.OS),
        ),
    ),
)

@Composable
fun ParityScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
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
                title = stringResource(R.string.parity_title),
                subtitle = stringResource(R.string.parity_subtitle),
                onBack = onBack,
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                parityGroups.forEach { group ->
                    item(key = "header_${group.title}", contentType = "section_header") {
                        PrismeSectionHeader(
                            text = stringResource(group.title),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    items(
                        items = group.entries,
                        key = { it.title },
                        contentType = { "parity_row" },
                    ) { entry ->
                        PrismeMenuCard {
                            ParityRow(entry)
                        }
                    }
                }
                item(key = "footer", contentType = "footer") {
                    Text(
                        text = stringResource(R.string.parity_note_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ParityRow(entry: ParityEntry) {
    val (label, color) = when (entry.status) {
        ParityStatus.AVAILABLE -> stringResource(R.string.parity_available) to MaterialTheme.colorScheme.primary
        ParityStatus.PLANNED -> stringResource(R.string.parity_planned) to MaterialTheme.colorScheme.tertiary
        ParityStatus.NOT_PLANNED -> stringResource(R.string.parity_not_planned) to MaterialTheme.colorScheme.onSurfaceVariant
        ParityStatus.OS -> stringResource(R.string.parity_os) to MaterialTheme.colorScheme.secondary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(entry.title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(entry.note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        StatusBadge(label = label, color = color)
    }
}
