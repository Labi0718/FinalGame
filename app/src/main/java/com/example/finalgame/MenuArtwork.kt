package com.example.finalgame

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt

internal enum class MenuButtonStyle(@DrawableRes val asset: Int) {
    NORMAL(R.drawable.workshop_ui_button_normal),
    PRIMARY(R.drawable.workshop_ui_button_primary),
    DANGER(R.drawable.workshop_ui_button_danger),
}

@Composable
internal fun MenuFrame(modifier: Modifier) {
    val image = ImageBitmap.imageResource(R.drawable.workshop_ui_panel)
    Canvas(modifier) {
        val unit = minOf(1.5.dp.toPx(), size.width / 56f, size.height / 28f)
        val width = size.width.roundToInt()
        val height = size.height.roundToInt()
        val side = (12 * unit).roundToInt()
        val top = (16 * unit).roundToInt()
        val bottom = (12 * unit).roundToInt()
        val ornament = (32 * unit).roundToInt()
        val left = (width - ornament) / 2
        val right = left + ornament
        slices(image, intArrayOf(0, 12, 32, 64, 84, 96), intArrayOf(0, side, left, right, width - side, width),
            intArrayOf(0, 16), intArrayOf(0, top))
        slices(image, intArrayOf(0, 12, 84, 96), intArrayOf(0, side, width - side, width),
            intArrayOf(16, 52, 64), intArrayOf(top, height - bottom, height))
    }
}

@Composable
internal fun MenuButtonArt(style: MenuButtonStyle, modifier: Modifier) {
    val image = ImageBitmap.imageResource(style.asset)
    Canvas(modifier) {
        val height = size.height.roundToInt()
        val width = size.width.roundToInt()
        val side = minOf(width / 2, (height * 8f / 20).roundToInt())
        slices(image, intArrayOf(0, 8, 48, 56), intArrayOf(0, side, width - side, width),
            intArrayOf(0, 20), intArrayOf(0, height))
    }
}

private fun DrawScope.slices(image: ImageBitmap, sx: IntArray, dx: IntArray, sy: IntArray, dy: IntArray) {
    for (y in 0 until sy.lastIndex) {
        for (x in 0 until sx.lastIndex) {
            val w = dx[x + 1] - dx[x]
            val h = dy[y + 1] - dy[y]
            if (w <= 0 || h <= 0) continue
            drawImage(
                image, srcOffset = IntOffset(sx[x], sy[y]),
                srcSize = IntSize(sx[x + 1] - sx[x], sy[y + 1] - sy[y]),
                dstOffset = IntOffset(dx[x], dy[y]), dstSize = IntSize(w, h),
                filterQuality = FilterQuality.None,
            )
        }
    }
}

@Composable
internal fun MenuClose(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.guide_close)
    val menuSound = LocalMenuSound.current
    Box(
        modifier.size(48.dp).clickable(role = Role.Button) { menuSound(SoundCue.BUTTON); onClose() }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        PixelArt(R.drawable.workshop_ui_close, Modifier.size(25.dp))
    }
}

@Composable
internal fun MenuDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier.widthIn(max = 440.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp), contentAlignment = Alignment.Center) {
            WorkshopPanel(modifier, content)
        }
    }
}
