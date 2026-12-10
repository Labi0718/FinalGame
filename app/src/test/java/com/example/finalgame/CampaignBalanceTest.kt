package com.example.finalgame

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CampaignBalanceTest {
    @Test
    fun seededCampaignsCanClearAllStagesWithInteractionTime() {
        val profiles = listOf(
            InputProfile(400L, 800L, 0L),
            InputProfile(650L, 1_000L, 5_400L),
        )
        for (profile in profiles) {
            for (seed in listOf(7, 23, 71)) {
                var wallet = 0
                var upgrades = WorkshopUpgrades()
                val results = mutableListOf<StageResult>()
                for (rules in StageRules.all) {
                    val result = simulateStage(rules, upgrades, profile, seed)
                    results += result
                    wallet += result.gold
                    val upgrade = purchaseOrder.firstOrNull { type ->
                        upgrades.nextCost(type)?.let { it <= wallet } == true
                    }
                    if (upgrade != null && rules.number < StageRules.all.size) {
                        wallet -= checkNotNull(upgrades.nextCost(upgrade))
                        upgrades = upgrades.withNextLevel(upgrade)
                    }
                }
                println("tapMs=${profile.tapMs} readMs=${profile.readMs} hesitationMs=${profile.hesitationMs} seed=$seed gold=${results.map { it.gold }} " +
                    "sales=${results.map { it.sold }} minQuality=${results.map { it.minQuality }}")
                assertEquals(5, results.size)
                for ((rules, result) in StageRules.all.zip(results)) {
                    assertTrue("seed $seed, $profile, stage ${rules.number}: ${result.gold}", result.gold >= rules.targetGold)
                }
            }
        }
    }

    @Test
    fun runStatisticsRemainSeparateFromWalletAndHandleEmptyOrders() {
        val empty = RunStatistics()
        assertEquals(0, empty.successRate)
        assertEquals(0, empty.averageQuality)
        val statistics = empty.recordSale(48, 95).recordSale(30, 100).copy(missedOrders = 1)
        assertEquals(78, statistics.earnedGold)
        assertEquals(67, statistics.successRate)
        assertEquals(98, statistics.averageQuality)
        val state = GameUiState(gold = 180, phase = GamePhase.STAGE_CLEARED, statistics = statistics)
        val bought = state.purchaseUpgrade(UpgradeType.CAULDRON, 0) as UpgradePurchase.Bought
        assertEquals(80, bought.state.gold)
        assertEquals(statistics, bought.state.statistics)
    }

    private fun simulateStage(
        rules: StageRules,
        upgrades: WorkshopUpgrades,
        profile: InputProfile,
        seed: Int,
    ): StageResult {
        val random = Random(seed * 31 + rules.number)
        val orders = mutableListOf<SimOrder>()
        val batches = mutableListOf<SimBatch>()
        var nextArrival = StageRules.FIRST_CUSTOMER_DELAY_MS
        var playerFreeAt = 0L
        var orderId = 0
        var gold = 0
        var sold = 0
        var minQuality = 100
        var plannedSale: PlannedSale? = null

        for (now in 0L until rules.durationMs step 100L) {
            orders.removeAll { it.expiresAt <= now }
            val sale = plannedSale
            if (sale != null && now >= sale.at) {
                plannedSale = null
                val batch = sale.batch
                if (orders.remove(batch.order)) {
                    val quality = PotionFreshness(batch.finishedAt, upgrades.qualityHoldMs()).qualityAt(sale.at)
                    gold += upgrades.salePrice(batch.order.potion.price, quality)
                    minQuality = minOf(minQuality, quality)
                    sold++
                    batches.remove(batch)
                }
            }
            if (now >= nextArrival) {
                if (orders.size < 3) {
                    val potion = PotionType.entries.random(random)
                    orders += SimOrder(++orderId, potion, now + upgrades.customerPatienceMs())
                }
                nextArrival += rules.spawnIntervalMs
            }
            if (now < playerFreeAt) continue
            val ready = batches.firstOrNull { it.finishedAt <= now && it.order in orders }
            val hesitation = if (sold % 4 == 2) profile.hesitationMs else 0L
            val saleAt = now + profile.tapMs * 2 + hesitation
            if (ready != null && saleAt < minOf(ready.order.expiresAt, rules.durationMs)) {
                plannedSale = PlannedSale(ready, saleAt)
                playerFreeAt = saleAt
                continue
            }
            val abandoned = batches.firstOrNull { it.order !in orders }
            if (abandoned != null) {
                batches.remove(abandoned)
                playerFreeAt = now + profile.tapMs
                continue
            }
            if (batches.size >= 2) continue
            val order = orders.firstOrNull { order -> batches.none { it.order == order } } ?: continue
            val recipe = PotionRecipe.entries.first { it.potion == order.potion }
            val startAt = now + profile.readMs + profile.tapMs * 4
            val finishAt = startAt + upgrades.brewingDurationMs(recipe.durationMs)
            if (finishAt + profile.tapMs * 2 >= minOf(order.expiresAt, rules.durationMs)) continue
            batches += SimBatch(order, finishAt)
            playerFreeAt = startAt
        }
        return StageResult(gold, sold, minQuality)
    }

    private data class InputProfile(val tapMs: Long, val readMs: Long, val hesitationMs: Long)
    private data class SimOrder(val id: Int, val potion: PotionType, val expiresAt: Long)
    private data class SimBatch(val order: SimOrder, val finishedAt: Long)
    private data class PlannedSale(val batch: SimBatch, val at: Long)
    private data class StageResult(val gold: Int, val sold: Int, val minQuality: Int)

    private companion object {
        val purchaseOrder = listOf(UpgradeType.CAULDRON, UpgradeType.SALES, UpgradeType.SERVICE, UpgradeType.PRESERVATION)
    }
}
