package com.example.finalgame

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

@Composable
internal fun PixelArt(@DrawableRes image: Int, modifier: Modifier) {
    val bitmap = ImageBitmap.imageResource(image)
    Canvas(modifier) { drawPixelArt(bitmap) }
}

private fun DrawScope.drawPixelArt(bitmap: ImageBitmap) {
    val scale = minOf(size.width / bitmap.width, size.height / bitmap.height)
    val width = (bitmap.width * scale).roundToInt()
    val height = (bitmap.height * scale).roundToInt()
    if (width == 0 || height == 0) return
    drawImage(
        image = bitmap,
        dstOffset = IntOffset(((size.width - width) / 2).roundToInt(), ((size.height - height) / 2).roundToInt()),
        dstSize = IntSize(width, height),
        filterQuality = FilterQuality.None,
    )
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
