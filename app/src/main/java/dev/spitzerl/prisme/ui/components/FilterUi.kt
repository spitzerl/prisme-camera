package dev.spitzerl.prisme.ui.components

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.imaging.FilterId

@StringRes
fun FilterId.labelRes(): Int = when (this) {
    FilterId.NONE -> R.string.filter_none
    FilterId.SOLAIRE -> R.string.filter_solaire
    FilterId.ARGENT -> R.string.filter_argent
    FilterId.BOREAL -> R.string.filter_boreal
    FilterId.FILM -> R.string.filter_film
    FilterId.PRISME -> R.string.filter_prisme
}

@StringRes
fun FilterId.descriptionRes(): Int = when (this) {
    FilterId.NONE -> R.string.filter_none_desc
    FilterId.SOLAIRE -> R.string.filter_solaire_desc
    FilterId.ARGENT -> R.string.filter_argent_desc
    FilterId.BOREAL -> R.string.filter_boreal_desc
    FilterId.FILM -> R.string.filter_film_desc
    FilterId.PRISME -> R.string.filter_prisme_desc
}

/** Three-colour signature used for preview swatches in the filter pickers. */
fun FilterId.swatchColors(): List<Color> = when (this) {
    FilterId.NONE -> listOf(Color(0xFFD9E0DA), Color(0xFF8C9790), Color(0xFF38423C))
    FilterId.SOLAIRE -> listOf(Color(0xFFFFE2A8), Color(0xFFE89A4A), Color(0xFF6B3513))
    FilterId.ARGENT -> listOf(Color(0xFFE9EEF0), Color(0xFF8B9499), Color(0xFF14181B))
    FilterId.BOREAL -> listOf(Color(0xFFBFE9E6), Color(0xFF3D8C93), Color(0xFF17324A))
    FilterId.FILM -> listOf(Color(0xFFF3D7A6), Color(0xFF4F8B84), Color(0xFF9C4A2B))
    FilterId.PRISME -> listOf(Color(0xFF8EF0D0), Color(0xFF7C6DF2), Color(0xFFE05AB8))
}
