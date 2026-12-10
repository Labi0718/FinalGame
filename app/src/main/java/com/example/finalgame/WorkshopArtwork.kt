package com.example.finalgame

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
internal fun CauldronIcon() {
    Canvas(Modifier.size(48.dp)) {
        val pixel = size.width / 12
        drawRect(PanelBorder, Offset(pixel, 3 * pixel), Size(10 * pixel, 2 * pixel))
        drawRect(PanelBorder, Offset(2 * pixel, 5 * pixel), Size(8 * pixel, 4 * pixel))
        drawRect(PanelBorder, Offset(3 * pixel, 9 * pixel), Size(6 * pixel, pixel))
        drawRect(Gold, Offset(2 * pixel, 3 * pixel), Size(8 * pixel, pixel))
    }
}

@Composable
internal fun IngredientIcon(ingredient: Ingredient) {
    Box(Modifier.size(10.dp).background(ingredientIconColor(ingredient)))
}

private fun ingredientIconColor(ingredient: Ingredient): Color = when (ingredient) {
    Ingredient.RED_HERB -> Color(0xFFE5838E)
    Ingredient.PURIFIED_WATER -> Color(0xFF91DCF3)
    Ingredient.BLUE_MUSHROOM -> Color(0xFF8999F2)
    Ingredient.MANA_CRYSTAL -> Color(0xFFD3A2F1)
    Ingredient.IRON_ORE -> Color(0xFFB8AAC3)
}
