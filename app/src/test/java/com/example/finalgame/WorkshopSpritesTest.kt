package com.example.finalgame

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkshopSpritesTest {
    @Test
    fun progressClipsWithoutChangingTheFullImageWidth() {
        for (width in listOf(142, 36)) {
            assertEquals(width, visibleFillWidth(width, 1f))
            assertEquals(width / 2, visibleFillWidth(width, 0.5f))
            assertEquals(0, visibleFillWidth(width, 0f))
            assertEquals(width, visibleFillWidth(width, 1.4f))
            assertEquals(0, visibleFillWidth(width, -0.1f))
        }
    }
}
