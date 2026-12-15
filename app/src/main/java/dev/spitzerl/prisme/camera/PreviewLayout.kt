package dev.spitzerl.prisme.camera

import dev.spitzerl.prisme.settings.PhotoRatio

data class PreviewFrame(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/**
 * Places the viewfinder inside the space left between the top and bottom bars.
 * 4:3 and 1:1 therefore sit on pure black bars, while 16:9 fills the width and
 * may extend under the translucent controls.
 */
object PreviewLayout {
    fun frame(
        screenWidth: Float,
        screenHeight: Float,
        topBarBottom: Float,
        bottomBarTop: Float,
        ratio: PhotoRatio,
    ): PreviewFrame {
        if (screenWidth <= 0f || screenHeight <= 0f) return PreviewFrame(0f, 0f, 0f, 0f)
        if (ratio == PhotoRatio.FULL) return PreviewFrame(0f, 0f, screenWidth, screenHeight)
        val aspect = ratio.widthOverHeight

        if (ratio == PhotoRatio.SIXTEEN_NINE) {
            var width = screenWidth
            var height = width / aspect
            if (height > screenHeight) {
                height = screenHeight
                width = height * aspect
            }
            return PreviewFrame(
                left = (screenWidth - width) / 2f,
                top = (screenHeight - height) / 2f,
                width = width,
                height = height,
            )
        }

        val availableTop = topBarBottom.coerceIn(0f, screenHeight)
        val availableBottom = if (bottomBarTop > availableTop) bottomBarTop.coerceAtMost(screenHeight) else screenHeight
        val availableHeight = (availableBottom - availableTop).coerceAtLeast(1f)

        var width = screenWidth
        var height = width / aspect
        if (height > availableHeight) {
            height = availableHeight
            width = height * aspect
        }
        return PreviewFrame(
            left = (screenWidth - width) / 2f,
            top = availableTop + (availableHeight - height) / 2f,
            width = width,
            height = height,
        )
    }
}
