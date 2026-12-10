package com.example.finalgame

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

@Composable
internal fun PixelArt(
    @DrawableRes image: Int,
    modifier: Modifier,
    fill: Float = 1f,
    colorFilter: ColorFilter? = null,
) {
    val bitmap = ImageBitmap.imageResource(image)
    Canvas(modifier) { drawPixelArt(bitmap, fill, colorFilter) }
}

internal fun visibleFillWidth(width: Int, fraction: Float): Int =
    (width * fraction.coerceIn(0f, 1f)).roundToInt()

private fun DrawScope.drawPixelArt(bitmap: ImageBitmap, fraction: Float, colorFilter: ColorFilter?) {
    val scale = minOf(size.width / bitmap.width, size.height / bitmap.height)
    val width = (bitmap.width * scale).roundToInt()
    val height = (bitmap.height * scale).roundToInt()
    val visibleWidth = visibleFillWidth(width, fraction)
    if (visibleWidth == 0 || height == 0) return
    val left = ((size.width - width) / 2).roundToInt()
    val top = ((size.height - height) / 2).roundToInt()
    clipRect(left = left.toFloat(), right = (left + visibleWidth).toFloat()) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset(left, top),
            dstSize = IntSize(width, height),
            colorFilter = colorFilter,
            filterQuality = FilterQuality.None,
        )
    }
}

@Composable
internal fun PixelIngredient(ingredient: Ingredient, modifier: Modifier) {
    val image = when (ingredient) {
        Ingredient.RED_HERB -> R.drawable.workshop_herb
        Ingredient.PURIFIED_WATER -> R.drawable.workshop_water
        Ingredient.BLUE_MUSHROOM -> R.drawable.workshop_mushroom
        Ingredient.MANA_CRYSTAL -> R.drawable.workshop_crystal
        Ingredient.IRON_ORE -> R.drawable.workshop_ore
    }
    PixelArt(image, modifier)
}

@Composable
internal fun PixelPotion(potion: PotionType, modifier: Modifier) {
    val image = when (potion) {
        PotionType.HEALING -> R.drawable.workshop_potion_heal
        PotionType.MANA -> R.drawable.workshop_potion_mana
        PotionType.DEFENSE -> R.drawable.workshop_potion_defense
    }
    PixelArt(image, modifier)
}
