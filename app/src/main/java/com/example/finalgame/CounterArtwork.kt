package com.example.finalgame

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.round

private fun DrawScope.pixels(color: Long, x: Int, y: Int, w: Int, h: Int, columns: Int = 32, rows: Int = 32) {
    val left = round(x * size.width / columns)
    val top = round(y * size.height / rows)
    val right = round((x + w) * size.width / columns)
    val bottom = round((y + h) * size.height / rows)
    drawRect(Color(color), Offset(left, top), Size(right - left, bottom - top))
}

@Composable
internal fun RoomBackdrop(modifier: Modifier) {
    Canvas(modifier) {
        drawRect(Color(0xFF241A32))
        for (x in 0 until 32 step 3) pixels(0xFF342443, x, 4, 1, 16)
        pixels(0xFF392840, 0, 18, 32, 14)
        pixels(0xFF503851, 11, 5, 10, 10)
        pixels(0xFF242743, 12, 6, 8, 8)
        pixels(0xFFE4BEE7, 17, 7, 2, 2)
        pixels(0xFF242743, 18, 7, 1, 1)
        pixels(0xFF644338, 15, 6, 1, 8)
        pixels(0xFF644338, 12, 10, 8, 1)
    }
}

@Composable
internal fun WoodenFixture(modifier: Modifier) {
    Canvas(modifier) {
        drawRect(Color(0xFF513041))
        pixels(0xFF78503E, 0, 1, 32, 6)
        pixels(0xFFAD7952, 0, 0, 32, 1)
        for (x in 1 until 32 step 4) pixels(0xFF644039, x, 8, 1, 21)
        pixels(0xFF81563F, 0, 27, 32, 4)
    }
}

@Composable
internal fun CustomerFigure(slot: Int, mood: CustomerMood, modifier: Modifier) {
    val coat = when (slot) {
        0 -> 0xFF7259A4
        1 -> 0xFF426C74
        else -> 0xFF925469
    }
    Canvas(modifier) {
        pixels(0xFF120F20, 7, 3, 18, 17)
        pixels(0xFF120F20, 2, 19, 28, 13)
        pixels(coat, 4, 20, 24, 12)
        pixels(0xFFCB927A, 10, 8, 12, 11)
        pixels(coat, 8, 4, 16, 5)
        pixels(0xFF120F20, 12, 12, 2, 2)
        pixels(0xFF120F20, 18, 12, 2, 2)
        pixels(0xFFFFD484, 15, 22, 2, 5)
        when (mood) {
            CustomerMood.NORMAL -> pixels(0xFF533342, 14, 16, 4, 1)
            CustomerMood.IMPATIENT -> {
                pixels(0xFF533342, 13, 16, 6, 1)
                pixels(0xFF7EDCF2, 21, 12, 1, 4)
            }
            CustomerMood.ANGRY, CustomerMood.LEAVING -> {
                pixels(0xFF533342, 11, 10, 3, 1)
                pixels(0xFF533342, 18, 10, 3, 1)
                pixels(0xFF533342, 14, 15, 4, 2)
            }
            CustomerMood.HAPPY -> {
                pixels(0xFF533342, 13, 15, 6, 2)
                pixels(0xFF533342, 14, 17, 4, 1)
            }
        }
    }
}

@Composable
internal fun CauldronFigure(modifier: Modifier) {
    Canvas(modifier) {
        pixels(0xFF080712, 2, 6, 28, 6)
        pixels(0xFF5F5074, 3, 7, 26, 3)
        pixels(0xFF211B31, 5, 12, 22, 12)
        pixels(0xFF48385A, 8, 24, 16, 4)
        pixels(0xFF181422, 8, 28, 4, 4)
        pixels(0xFF181422, 20, 28, 4, 4)
        pixels(0xFFFFD484, 9, 13, 2, 4)
    }
}

@Composable
internal fun BookFigure(modifier: Modifier) {
    Canvas(modifier) {
        pixels(0xFF100D1A, 0, 1, 32, 29)
        pixels(0xFFFFD484, 2, 2, 28, 26)
        pixels(0xFF813D59, 3, 2, 26, 21)
        pixels(0xFF42273A, 6, 2, 2, 21)
        pixels(0xFFFFD484, 15, 8, 7, 6)
    }
}

@Composable
internal fun PotionFigure(potion: PotionType, modifier: Modifier) {
    val liquid = when (potion) {
        PotionType.HEALING -> 0xFFE8788C
        PotionType.MANA -> 0xFF77B5EF
        PotionType.DEFENSE -> 0xFFDEB765
    }
    Canvas(modifier) {
        pixels(0xFFB47B53, 5, 1, 6, 3, 16, 16)
        pixels(0xFFD6D2EF, 6, 4, 4, 3, 16, 16)
        pixels(0xFFD6D2EF, 3, 7, 10, 8, 16, 16)
        pixels(liquid, 4, 9, 8, 5, 16, 16)
        pixels(0xFFF4ECFF, 4, 8, 1, 3, 16, 16)
    }
}

@Composable
internal fun IngredientFigure(ingredient: Ingredient, modifier: Modifier) {
    Canvas(modifier) {
        when (ingredient) {
            Ingredient.RED_HERB -> {
                pixels(0xFF87A663, 7, 4, 2, 12, 16, 16)
                pixels(0xFFD76A7F, 1, 4, 6, 4, 16, 16)
                pixels(0xFFFF9A99, 9, 1, 6, 4, 16, 16)
            }
            Ingredient.PURIFIED_WATER -> {
                pixels(0xFFBDD4E9, 3, 2, 10, 13, 16, 16)
                pixels(0xFF68B5DD, 4, 8, 8, 6, 16, 16)
            }
            Ingredient.BLUE_MUSHROOM -> {
                pixels(0xFFE0CDBC, 6, 8, 4, 7, 16, 16)
                pixels(0xFF6686D4, 3, 5, 10, 5, 16, 16)
                pixels(0xFF91ADF0, 5, 3, 6, 3, 16, 16)
            }
            Ingredient.MANA_CRYSTAL -> {
                pixels(0xFF976DD1, 4, 4, 8, 9, 16, 16)
                pixels(0xFFD8A9F7, 6, 1, 4, 13, 16, 16)
            }
            Ingredient.IRON_ORE -> {
                pixels(0xFF8C8098, 3, 6, 10, 8, 16, 16)
                pixels(0xFFB8AEC2, 5, 4, 6, 5, 16, 16)
                pixels(0xFF66576C, 6, 11, 8, 3, 16, 16)
            }
        }
    }
}
@Composable
internal fun CustomerReaction(mood: CustomerMood, modifier: Modifier) {
    Canvas(modifier) {
        when (mood) {
            CustomerMood.ANGRY -> {
                pixels(0xFFFF716E, 24, 2, 7, 7)
                pixels(0xFFF4ECFF, 27, 3, 1, 3)
                pixels(0xFFF4ECFF, 27, 7, 1, 1)
            }
            CustomerMood.HAPPY -> {
                pixels(0xFFFF80A8, 23, 2, 3, 3)
                pixels(0xFFFF80A8, 27, 2, 3, 3)
                pixels(0xFFFF80A8, 24, 4, 5, 2)
                pixels(0xFFFF80A8, 25, 6, 3, 1)
                pixels(0xFFFFD484, 4, 1, 1, 5)
                pixels(0xFFFFD484, 2, 3, 5, 1)
            }
            else -> Unit
        }
    }
}