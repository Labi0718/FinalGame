package com.example.finalgame

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkshopProgressTest {
    @Test
    fun freshnessUsesWholeSecondsAfterHoldAndStopsAtThirtyPercent() {
        val freshness = PotionFreshness(finishedAtMs = 1_000L)
        assertEquals(100, freshness.qualityAt(1_000L))
        assertEquals(100, freshness.qualityAt(6_999L))
        assertEquals(7_000L, freshness.nextDecreaseAt(6_999L))
        assertEquals(95, freshness.qualityAt(7_000L))
        assertEquals(90, freshness.qualityAt(8_000L))
        assertEquals(35, freshness.qualityAt(19_999L))
        assertEquals(30, freshness.qualityAt(20_000L))
        assertEquals(30, freshness.qualityAt(60_000L))
        assertNull(freshness.nextDecreaseAt(20_000L))
    }

    @Test
    fun qualityGradesUseInclusiveLowerBoundaries() {
        assertEquals(QualityGrade.EXCELLENT, QualityGrade.forPercent(90))
        assertEquals(QualityGrade.SUPERIOR, QualityGrade.forPercent(89))
        assertEquals(QualityGrade.SUPERIOR, QualityGrade.forPercent(70))
        assertEquals(QualityGrade.STANDARD, QualityGrade.forPercent(69))
        assertEquals(QualityGrade.STANDARD, QualityGrade.forPercent(50))
        assertEquals(QualityGrade.LOW, QualityGrade.forPercent(49))
        assertEquals(QualityGrade.LOW, QualityGrade.forPercent(30))
    }

    @Test
    fun effectsApplyAdditivelyToBaseValuesAndPriceRoundsOnlyOnce() {
        var upgrades = WorkshopUpgrades()
        repeat(3) {
            for (type in UpgradeType.entries) upgrades = upgrades.withNextLevel(type)
        }
        assertEquals(2_800L, upgrades.brewingDurationMs(4_000L))
        assertEquals(45_000L, upgrades.customerPatienceMs())
        assertEquals(14_000L, upgrades.qualityHoldMs())
        assertEquals(37, upgrades.salePrice(30, 95))
        assertEquals(29, WorkshopUpgrades().salePrice(30, 95))
        assertEquals(20, upgrades.salePrice(50, 30))
    }

    @Test
    fun priceUsesQualityAndOnlyUpgradesActiveInTheStage() {
        val pending = WorkshopUpgrades().withNextLevel(UpgradeType.SALES)
        val state = GameUiState(
            phase = GamePhase.RUNNING,
            workshopUpgrades = pending,
            activeUpgrades = WorkshopUpgrades(),
            selectedCauldron = CauldronId.ONE,
            cauldrons = mapOf(CauldronId.ONE to CauldronContents.Finished(PotionType.HEALING, 4L, quality = 95)),
            customers = listOf(Customer(1L, Order(PotionType.HEALING), 0L)),
        )
        assertEquals(29, (state.sell(1L) as SaleResult.Sold).gold)
        assertEquals(31, (state.copy(activeUpgrades = pending).sell(1L) as SaleResult.Sold).gold)
    }

    @Test
    fun shopPreservesEarnedGoldAndRejectsStaleTapsAndMaxLevel() {
        val stage = StageProgress(earnedGold = 150)
        var state = GameUiState(stage = stage, gold = 650, phase = GamePhase.STAGE_CLEARED)
        val type = UpgradeType.CAULDRON
        for (level in 0..2) {
            val bought = state.purchaseUpgrade(type, level) as UpgradePurchase.Bought
            assertEquals(100 * (level + 1), bought.cost)
            state = bought.state
            assertEquals(level + 1, state.workshopUpgrades.level(type))
            assertEquals(0, state.activeUpgrades.level(type))
            assertEquals(stage, state.stage)
            if (level < 2) {
                assertEquals(UpgradePurchase.Rejected(UpgradeRejection.STALE_LEVEL), state.purchaseUpgrade(type, level))
            }
        }
        assertEquals(50, state.gold)
        assertEquals(UpgradePurchase.Rejected(UpgradeRejection.MAX_LEVEL), state.purchaseUpgrade(type, 3))
        assertEquals(UpgradePurchase.Rejected(UpgradeRejection.INSUFFICIENT_GOLD), state.purchaseUpgrade(UpgradeType.SERVICE, 0))
        assertEquals(
            UpgradePurchase.Rejected(UpgradeRejection.SHOP_CLOSED),
            state.copy(phase = GamePhase.RUNNING).purchaseUpgrade(UpgradeType.SERVICE, 0),
        )
    }
}
