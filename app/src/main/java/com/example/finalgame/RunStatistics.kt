package com.example.finalgame

import kotlin.math.roundToInt

internal data class RunStatistics(
    val earnedGold: Int = 0,
    val sales: Int = 0,
    val missedOrders: Int = 0,
    val qualityTotal: Int = 0,
    val playedMs: Long = 0L,
) {
    val successRate: Int
        get() = if (sales + missedOrders == 0) 0 else (100.0 * sales / (sales + missedOrders)).roundToInt()

    val averageQuality: Int
        get() = if (sales == 0) 0 else (qualityTotal.toDouble() / sales).roundToInt()

    fun recordSale(gold: Int, quality: Int): RunStatistics = copy(
        earnedGold = earnedGold + gold,
        sales = sales + 1,
        qualityTotal = qualityTotal + quality,
    )
}

internal data class SaleNotice(val gold: Int, val expiresAtMs: Long)
