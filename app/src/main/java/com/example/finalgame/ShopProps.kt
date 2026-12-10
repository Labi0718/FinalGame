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

private fun DrawScope.silhouette(color: Long, vararg corners: Pair<Int, Int>) {
    val shape = Path()
    corners.forEachIndexed { i, (x, y) ->
        val px = round(x * size.width / 64)
        val py = round(y * size.height / 64)
        if (i == 0) shape.moveTo(px, py) else shape.lineTo(px, py)
    }
    shape.close()
    drawPath(shape, Color(color))
}

@Composable
internal fun PerspectiveTable(modifier: Modifier) {
    Canvas(modifier) {
        drawRect(Color(0xFF56303A))
        silhouette(0xFFBA7950, 2 to 0, 62 to 0, 64 to 38, 0 to 38)
        plank(0, 37, 64, 5, 0xFFE9A362)
        plank(0, 43, 64, 6, 0xFF9D583C)
        plank(0, 56, 64, 3, 0xFF804637)
        for (x in 1 until 61 step 6) {
            plank(x, 10 + x % 9, 4, 2, 0xFFC58B56)
            plank(x + 1, 24 + x % 6, 3, 2, 0xFF9D5C43)
        }
    }
}

@Composable
internal fun JarShelf(modifier: Modifier) {
    Canvas(modifier) {
        drawRect(Color(0xFF38232C))
        plank(0, 0, 64, 5, 0xFF825039)
        plank(0, 6, 5, 58, 0xFF9A603E)
        plank(59, 6, 5, 58, 0xFF9A603E)
        for (y in listOf(29, 58)) {
            plank(4, y, 56, 3, 0xFFC48752)
            plank(4, y + 3, 56, 3, 0xFF6D4135)
        }
    }
}

@Composable
internal fun JarGlass(modifier: Modifier, empty: Boolean = false) {
    Canvas(modifier) {
        silhouette(
            if (empty) 0x604B415D else 0xAA594B71,
            17 to 12, 47 to 12, 47 to 17, 56 to 25, 56 to 56, 48 to 62,
            16 to 62, 8 to 56, 8 to 25, 17 to 17,
        )
        plank(14, 7, 36, 8, if (empty) 0xFF694838 else 0xFFBD8051)
        plank(16, 7, 32, 2, if (empty) 0xFF815A40 else 0xFFF0A962)
        val glass = if (empty) 0xFF645069 else 0xFFB8A5C6
        plank(11, 25, 4, 28, glass)
        plank(49, 26, 3, 27, glass)
        plank(17, 55, 31, 3, glass)
    }
}

@Composable
internal fun WorkshopVessel(selected: Boolean, index: Int, modifier: Modifier) {
    Canvas(modifier) {
        silhouette(
            if (selected) 0xFFFFCC80 else 0xFF17111E,
            10 to 5, 54 to 5, 62 to 13, 61 to 41, 55 to 54, 45 to 59,
            19 to 59, 9 to 54, 3 to 41, 2 to 13,
        )
        silhouette(
            0xFF483449, 12 to 7, 52 to 7, 59 to 15, 58 to 41, 51 to 54,
            42 to 57, 22 to 57, 13 to 54, 6 to 41, 5 to 15,
        )
        silhouette(
            0xFF987388, 11 to 5, 53 to 5, 59 to 12, 54 to 20, 10 to 20, 5 to 12,
        )
        silhouette(
            0xFF241931, 13 to 7, 51 to 7, 55 to 12, 50 to 17, 14 to 17, 9 to 12,
        )
        plank(14, 12, 36, 4, if (index == 0) 0xFFAB55D9 else 0xFF59B693)
        plank(14, 54, 6, 8, 0xFF2D202C)
        plank(44, 54, 6, 8, 0xFF2D202C)
        plank(24, 58, 16, 4, 0xFFCB7B4D)
    }
}

@Composable
internal fun VesselBubbles(index: Int, modifier: Modifier) {
    Canvas(modifier) {
            val light = if (index == 0) 0xFFE9ABFF else 0xFFA3FCD5
            plank(13, 3, 3, 3, light)
            plank(31, 0, 4, 4, light)
            plank(48, 3, 2, 2, light)
    }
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