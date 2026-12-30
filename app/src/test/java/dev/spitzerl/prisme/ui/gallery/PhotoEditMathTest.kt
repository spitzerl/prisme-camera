package dev.spitzerl.prisme.ui.gallery

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoEditMathTest {

    @Test
    fun originalKeepsDimensions() {
        assertEquals(4000 to 3000, cropSizeForRatio(4000, 3000, CropRatioOption.ORIGINAL))
    }

    @Test
    fun landscapeCropsWidthForSquare() {
        assertEquals(3000 to 3000, cropSizeForRatio(4000, 3000, CropRatioOption.SQUARE))
    }

    @Test
    fun portraitKeepsPortraitOrientationForWideRatios() {
        // 3000x4000 portrait, 16:9 becomes 9:16 -> 2250x4000.
        assertEquals(2250 to 4000, cropSizeForRatio(3000, 4000, CropRatioOption.SIXTEEN_NINE))
    }

    @Test
    fun fourThreeCropsWideImage() {
        assertEquals(3333 to 2500, cropSizeForRatio(4000, 2500, CropRatioOption.FOUR_THREE))
    }

    @Test
    fun alreadyMatchingRatioIsUnchanged() {
        assertEquals(1200 to 900, cropSizeForRatio(1200, 900, CropRatioOption.FOUR_THREE))
    }
}
