package dev.spitzerl.prisme.ui.components

import androidx.annotation.StringRes
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.settings.PhotoRatio

@StringRes
fun PhotoRatio.labelRes(): Int = when (this) {
    PhotoRatio.FOUR_THREE -> R.string.ratio_four_three
    PhotoRatio.SQUARE -> R.string.ratio_square
    PhotoRatio.SIXTEEN_NINE -> R.string.ratio_sixteen_nine
    PhotoRatio.FULL -> R.string.ratio_full
}

fun PhotoRatio.next(): PhotoRatio = when (this) {
    PhotoRatio.FOUR_THREE -> PhotoRatio.SQUARE
    PhotoRatio.SQUARE -> PhotoRatio.SIXTEEN_NINE
    PhotoRatio.SIXTEEN_NINE -> PhotoRatio.FULL
    PhotoRatio.FULL -> PhotoRatio.FOUR_THREE
}
