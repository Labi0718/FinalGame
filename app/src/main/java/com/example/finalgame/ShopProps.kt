package com.example.finalgame

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.round

private fun DrawScope.plank(x: Int, y: Int, w: Int, h: Int, color: Long) {
    val left = round(x * size.width / 64)
    val top = round(y * size.height / 64)
    val right = round((x + w) * size.width / 64)
    val bottom = round((y + h) * size.height / 64)
    drawRect(Color(color), Offset(left, top), Size(right - left, bottom - top))
}

@Composable
internal fun CoinFigure(modifier: Modifier) {
    Canvas(modifier) {
        for ((x, y) in listOf(8 to 39, 28 to 34, 17 to 20)) {
            plank(x, y, 26, 12, 0xFFA35B2C)
            plank(x + 3, y - 2, 20, 7, 0xFFFFC74C)
            plank(x + 4, y, 18, 2, 0xFFFFE8A0)
        }
    }
}

@Composable
internal fun OrderTail(outline: Color, modifier: Modifier) {
    Canvas(modifier) {
        val tip = Path().apply {
            moveTo(size.width * 0.1f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width * 0.1f, size.height)
            close()
        }
        drawPath(tip, outline)
        val fill = Path().apply {
            moveTo(size.width * 0.3f, 0f)
            lineTo(size.width * 0.78f, 0f)
            lineTo(size.width * 0.28f, size.height * 0.72f)
            close()
        }
        drawPath(fill, Color(0xFFFFE1BC))
    }
}

@Composable
internal fun WorkshopWallExtension(modifier: Modifier) {
    Canvas(modifier) {
        val tile = 36.dp.toPx()
        drawRect(Color(0xFF281B32))
        for (column in 0..(size.width / tile).toInt()) {
            drawRect(Color(0xFF302037), Offset(column * tile, 0f), Size(tile * 0.14f, size.height))
        }
        drawRect(Color(0xFF302332), Offset(0f, size.height * 0.58f), Size(size.width, size.height * 0.42f))
    }
}