package com.example.finalgame

internal data class StageRules(
    val number: Int,
    val durationMs: Long,
    val targetGold: Int,
    val spawnIntervalMs: Long,
) {
    companion object {
        const val FIRST_CUSTOMER_DELAY_MS = 2_000L

        val all = listOf(
            StageRules(1, 60_000L, 150, 8_000L),
            StageRules(2, 60_000L, 200, 7_000L),
            StageRules(3, 75_000L, 300, 6_000L),
            StageRules(4, 75_000L, 350, 5_000L),
            StageRules(5, 90_000L, 450, 4_000L),
        )
    }
}

internal data class StageProgress(
    val rules: StageRules = StageRules.all.first(),
    val remainingMs: Long = rules.durationMs,
    val earnedGold: Int = 0,
    val sales: Int = 0,
    val missedOrders: Int = 0,
) {
    fun deadlineResult(): GamePhase = when {
        earnedGold < rules.targetGold -> GamePhase.GAME_OVER
        rules.number == StageRules.all.last().number -> GamePhase.GAME_CLEARED
        else -> GamePhase.STAGE_CLEARED
    }
}

internal enum class SaleRejection {
    STAGE_INACTIVE, ORDER_UNAVAILABLE, NO_FINISHED_POTION, POTION_MISMATCH,
}

internal sealed interface SaleResult {
    data class Rejected(val reason: SaleRejection) : SaleResult
    data class Sold(
        val state: GameUiState,
        val cauldron: CauldronId,
        val batchId: Long,
        val gold: Int,
        val quality: Int,
    ) : SaleResult
}

/** Consume the order and batch in the same state transition that awards gold. */
internal fun GameUiState.sell(customerId: Long): SaleResult {
    if (phase != GamePhase.RUNNING || stage.remainingMs == 0L) {
        return SaleResult.Rejected(SaleRejection.STAGE_INACTIVE)
    }
    val customer = customers.firstOrNull { it.id == customerId && it.remainingPatienceMs > 0L }
        ?: return SaleResult.Rejected(SaleRejection.ORDER_UNAVAILABLE)
    val id = selectedCauldron ?: return SaleResult.Rejected(SaleRejection.NO_FINISHED_POTION)
    val finished = cauldrons[id] as? CauldronContents.Finished
        ?: return SaleResult.Rejected(SaleRejection.NO_FINISHED_POTION)
    if (finished.potion != customer.order.potion) {
        return SaleResult.Rejected(SaleRejection.POTION_MISMATCH)
    }
    val reward = activeUpgrades.salePrice(customer.order.potion.price, finished.quality)
    return SaleResult.Sold(
        state = copy(
            customers = customers.filterNot { it.id == customerId },
            cauldrons = cauldrons + (id to CauldronContents.Idle),
            gold = gold + reward,
            statistics = statistics.recordSale(reward, finished.quality),
            stage = stage.copy(earnedGold = stage.earnedGold + reward, sales = stage.sales + 1),
            saleRejection = null,
        ),
        cauldron = id,
        batchId = finished.batchId,
        gold = reward,
        quality = finished.quality,
    )
}
