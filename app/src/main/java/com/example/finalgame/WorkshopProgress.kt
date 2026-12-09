package com.example.finalgame

import androidx.annotation.StringRes

internal data class PotionFreshness(
    val finishedAtMs: Long,
    val holdMs: Long = BASE_QUALITY_HOLD_MS,
) {
    fun qualityAt(nowMs: Long): Int {
        val ageAfterHold = (nowMs - finishedAtMs - holdMs).coerceAtLeast(0L)
        val steps = (ageAfterHold / QUALITY_STEP_MS).coerceAtMost(MAX_STEPS)
        return FULL_QUALITY - steps.toInt() * QUALITY_LOSS
    }

    fun nextDecreaseAt(nowMs: Long): Long? {
        val quality = qualityAt(nowMs)
        if (quality == MIN_QUALITY) return null
        val steps = (FULL_QUALITY - quality) / QUALITY_LOSS
        return finishedAtMs + holdMs + (steps + 1) * QUALITY_STEP_MS
    }

    companion object {
        const val FULL_QUALITY = 100
        const val MIN_QUALITY = 30
        const val BASE_QUALITY_HOLD_MS = 5_000L
        private const val QUALITY_STEP_MS = 1_000L
        private const val QUALITY_LOSS = 5
        private const val MAX_STEPS = ((FULL_QUALITY - MIN_QUALITY) / QUALITY_LOSS).toLong()
    }
}

internal enum class QualityGrade(@get:StringRes val nameRes: Int) {
    EXCELLENT(R.string.quality_excellent),
    SUPERIOR(R.string.quality_superior),
    STANDARD(R.string.quality_standard),
    LOW(R.string.quality_low),
    ;

    companion object {
        fun forPercent(quality: Int): QualityGrade = when {
            quality >= 90 -> EXCELLENT
            quality >= 70 -> SUPERIOR
            quality >= 50 -> STANDARD
            else -> LOW
        }
    }
}

internal enum class UpgradeType(
    @get:StringRes val nameRes: Int,
    @get:StringRes val descriptionRes: Int,
    @get:StringRes val effectRes: Int,
    val baseCost: Int,
    val effectPerLevel: Int,
) {
    CAULDRON(R.string.upgrade_cauldron, R.string.upgrade_cauldron_description, R.string.upgrade_cauldron_effect, 100, 10),
    SERVICE(R.string.upgrade_service, R.string.upgrade_service_description, R.string.upgrade_service_effect, 80, 5),
    PRESERVATION(R.string.upgrade_preservation, R.string.upgrade_preservation_description, R.string.upgrade_preservation_effect, 100, 3),
    SALES(R.string.upgrade_sales, R.string.upgrade_sales_description, R.string.upgrade_sales_effect, 120, 10),
    ;

    companion object {
        const val MAX_LEVEL = 3
    }
}

internal data class WorkshopUpgrades(private val levels: Map<UpgradeType, Int> = emptyMap()) {
    fun level(type: UpgradeType): Int = levels[type] ?: 0

    fun nextCost(type: UpgradeType): Int? {
        val next = level(type) + 1
        return if (next <= UpgradeType.MAX_LEVEL) type.baseCost * next else null
    }

    fun withNextLevel(type: UpgradeType): WorkshopUpgrades =
        copy(levels = levels + (type to (level(type) + 1)))

    fun brewingDurationMs(baseMs: Long): Long =
        baseMs * (100 - effect(UpgradeType.CAULDRON)) / 100

    fun customerPatienceMs(): Long = CUSTOMER_PATIENCE_MS + effect(UpgradeType.SERVICE) * 1_000L

    fun qualityHoldMs(): Long = PotionFreshness.BASE_QUALITY_HOLD_MS + effect(UpgradeType.PRESERVATION) * 1_000L

    fun salePrice(basePrice: Int, quality: Int): Int {
        val numerator = basePrice * quality * (100 + effect(UpgradeType.SALES))
        return (numerator + 5_000) / 10_000
    }

    private fun effect(type: UpgradeType): Int = level(type) * type.effectPerLevel
}

internal enum class UpgradeRejection { SHOP_CLOSED, STALE_LEVEL, MAX_LEVEL, INSUFFICIENT_GOLD }

internal sealed interface UpgradePurchase {
    data class Rejected(val reason: UpgradeRejection) : UpgradePurchase
    data class Bought(val state: GameUiState, val level: Int, val cost: Int) : UpgradePurchase
}

internal fun GameUiState.purchaseUpgrade(type: UpgradeType, shownLevel: Int): UpgradePurchase {
    if (phase != GamePhase.STAGE_CLEARED) return UpgradePurchase.Rejected(UpgradeRejection.SHOP_CLOSED)
    val level = workshopUpgrades.level(type)
    val cost = workshopUpgrades.nextCost(type) ?: return UpgradePurchase.Rejected(UpgradeRejection.MAX_LEVEL)
    if (shownLevel != level) return UpgradePurchase.Rejected(UpgradeRejection.STALE_LEVEL)
    if (gold < cost) return UpgradePurchase.Rejected(UpgradeRejection.INSUFFICIENT_GOLD)
    return UpgradePurchase.Bought(
        state = copy(gold = gold - cost, workshopUpgrades = workshopUpgrades.withNextLevel(type)),
        level = level + 1,
        cost = cost,
    )
}
