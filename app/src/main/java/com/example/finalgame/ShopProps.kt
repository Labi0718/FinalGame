package com.example.finalgame

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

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
