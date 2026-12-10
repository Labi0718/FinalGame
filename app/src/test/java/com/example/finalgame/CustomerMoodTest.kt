package com.example.finalgame

import org.junit.Assert.assertEquals
import org.junit.Test

class CustomerMoodTest {
    @Test
    fun comparesTheExactPatienceRatioIncludingUpgradedLimits() {
        for (limit in listOf(30_000L, 35_000L, 45_000L)) {
            val sixtyPercent = limit * 60 / 100
            val thirtyPercent = limit * 30 / 100
            val cases = mapOf(
                limit to CustomerMood.NORMAL,
                sixtyPercent + 1 to CustomerMood.NORMAL,
                sixtyPercent to CustomerMood.IMPATIENT,
                thirtyPercent + 1 to CustomerMood.IMPATIENT,
                thirtyPercent to CustomerMood.ANGRY,
                1L to CustomerMood.ANGRY,
                0L to CustomerMood.LEAVING,
            )
            for ((remaining, expected) in cases) {
                assertEquals("remaining=$remaining limit=$limit", expected, CustomerMood.fromPatience(remaining, limit))
            }
        }
    }
}
