package com.example.finalgame

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StageSaleTest {
    @Test
    fun saleConsumesOnlySelectedBatchAndOrderAndAwardsGoldOnce() {
        val state = shop(PotionType.MANA)
        val sold = state.sell(1) as SaleResult.Sold

        assertEquals(42L, sold.batchId)
        assertEquals(40, sold.gold)
        assertEquals(160, sold.state.gold)
        assertEquals(50, sold.state.stage.earnedGold)
        assertEquals(1, sold.state.stage.sales)
        assertEquals(listOf(2L), sold.state.customers.map { it.id })
        assertEquals(CauldronContents.Idle, sold.state.cauldrons[CauldronId.ONE])
        assertEquals(state.cauldrons[CauldronId.TWO], sold.state.cauldrons[CauldronId.TWO])
        assertEquals(SaleResult.Rejected(SaleRejection.ORDER_UNAVAILABLE), sold.state.sell(1))
        assertEquals(SaleResult.Rejected(SaleRejection.NO_FINISHED_POTION), sold.state.sell(2))
    }

    @Test
    fun mismatchedExpiredAndInactiveSalesAreRejected() {
        val state = shop(PotionType.HEALING)
        assertEquals(SaleResult.Rejected(SaleRejection.POTION_MISMATCH), state.sell(1))
        val expired = state.customers.first().copy(remainingPatienceMs = 0L)
        assertEquals(
            SaleResult.Rejected(SaleRejection.ORDER_UNAVAILABLE),
            state.copy(customers = listOf(expired)).sell(1),
        )
        assertEquals(
            SaleResult.Rejected(SaleRejection.STAGE_INACTIVE),
            state.copy(phase = GamePhase.PAUSED).sell(1),
        )
        assertEquals(
            SaleResult.Rejected(SaleRejection.STAGE_INACTIVE),
            state.copy(stage = state.stage.copy(remainingMs = 0L)).sell(1),
        )
    }

    @Test
    fun stageOutcomeUsesStageEarningsAndRecognizesFinalStage() {
        for (rules in StageRules.all) {
            val state = GameUiState(gold = 1_000, stage = StageProgress(rules))
            assertEquals(GamePhase.GAME_OVER, state.stage.deadlineResult())
            val targetMet = state.stage.copy(earnedGold = rules.targetGold)
            val expected = if (rules.number == 5) GamePhase.GAME_CLEARED else GamePhase.STAGE_CLEARED
            assertEquals(expected, targetMet.deadlineResult())
        }
    }

    @Test
    fun configuredGoalsAreWithinEarliestPossibleSaleCapacity() {
        assertEquals(listOf(1, 2, 3, 4, 5), StageRules.all.map { it.number })
        for (rules in StageRules.all) {
            val firstSaleMs = StageRules.FIRST_CUSTOMER_DELAY_MS + PotionRecipe.HEALING.durationMs
            val saleCount = 1 + (rules.durationMs - firstSaleMs - 1) / rules.spawnIntervalMs
            assertTrue("stage ${rules.number}", saleCount * PotionType.HEALING.price >= rules.targetGold)
        }
    }

    private fun shop(selectedPotion: PotionType) = GameUiState(
        phase = GamePhase.RUNNING,
        stage = StageProgress(earnedGold = 10),
        gold = 120,
        selectedCauldron = CauldronId.ONE,
        cauldrons = mapOf(
            CauldronId.ONE to CauldronContents.Finished(selectedPotion, batchId = 42),
            CauldronId.TWO to CauldronContents.Finished(PotionType.DEFENSE, batchId = 43),
        ),
        customers = listOf(
            Customer(id = 1, order = Order(PotionType.MANA), arrivalTimeMs = 0),
            Customer(id = 2, order = Order(PotionType.MANA), arrivalTimeMs = 0),
        ),
    )
}
