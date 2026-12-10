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