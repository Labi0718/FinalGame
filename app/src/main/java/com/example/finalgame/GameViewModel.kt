package com.example.finalgame

import android.os.SystemClock
import android.util.Log
import androidx.annotation.MainThread
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal enum class PotionType(@get:StringRes val nameRes: Int, val price: Int) {
    HEALING(R.string.potion_healing, 30),
    MANA(R.string.potion_mana, 40),
    DEFENSE(R.string.potion_defense, 50),
}

internal data class Order(val potion: PotionType)

internal const val CUSTOMER_PATIENCE_MS = 30_000L

internal data class Customer(
    val id: Long,
    val order: Order,
    val arrivalTimeMs: Long,
    val remainingPatienceMs: Long = CUSTOMER_PATIENCE_MS,
)

internal enum class GamePhase {
    RUNNING, PAUSED, STAGE_CLEARED, GAME_OVER, GAME_CLEARED, ENDED;

    val isPlaying: Boolean get() = this == RUNNING || this == PAUSED
}

internal data class GameUiState(
    val stage: StageProgress = StageProgress(),
    val gold: Int = 0,
    val customers: List<Customer> = emptyList(),
    val phase: GamePhase = GamePhase.PAUSED,
    val selectedCauldron: CauldronId? = null,
    val saleRejection: SaleRejection? = null,
    val cauldrons: Map<CauldronId, CauldronContents> = CauldronId.entries.associateWith { CauldronContents.Idle },
)

internal class GameViewModel : ViewModel() {
    private companion object {
        const val TAG = "AlchemistGame"
        const val STAGE_TIMER_REFRESH_MS = 100L
        const val PATIENCE_REFRESH_MS = 100L
        const val BREWING_REFRESH_MS = 100L
        const val MAX_CUSTOMERS = 3
    }

    private val mutableState = MutableStateFlow(GameUiState())
    val state = mutableState.asStateFlow()

    private var spawnJob: Job? = null
    private var patienceJob: Job? = null
    private var stageTimerJob: Job? = null
    private val brewingJobs = mutableMapOf<CauldronId, Job>()
    private val gameEnded = CompletableDeferred<Unit>()
    private var foreground = false
    private var pausedByPlayer = false
    private var accumulatedPlayMs = 0L
    private var activeSinceMs: Long? = null
    private var stageRunId = 1L
    private var stageAnnounced = false
    private var stageDeadlineMs = StageRules.all.first().durationMs
    private var nextSpawnAtMs = StageRules.FIRST_CUSTOMER_DELAY_MS
    private var nextCustomerId = 1L
    private var nextBatchId = 1L

    @MainThread
    fun setForeground(isForeground: Boolean) {
        if (foreground == isForeground) return
        foreground = isForeground
        updateRunningState(if (isForeground) "screen active" else "screen stopped/background")
    }

    @MainThread
    fun togglePause() {
        if (!foreground || !mutableState.value.phase.isPlaying || gameEnded.isCompleted) return
        pausedByPlayer = !pausedByPlayer
        updateRunningState(if (pausedByPlayer) "pause button" else "resume button")
    }

    @MainThread
    fun endGame() {
        if (gameEnded.isCompleted) return
        val current = mutableState.value
        val remainingMs = (stageDeadlineMs - playTimeMs()).coerceAtLeast(0L)
        freezeClock()
        cancelStageTimer("game exit")
        if (stageAnnounced && current.phase.isPlaying) {
            Log.d(TAG, "STAGE_END stage=${current.stage.rules.number} run=$stageRunId reason=game exit remainingMs=$remainingMs")
        }
        mutableState.value = GameUiState(
            phase = GamePhase.ENDED,
            stage = current.stage,
            gold = current.gold,
        )
        gameEnded.complete(Unit)
    }

    @MainThread
    fun sellPotion(customerId: Long) {
        val nowMs = playTimeMs()
        finishStageAtDeadline(nowMs)
        if (mutableState.value.phase == GamePhase.RUNNING) refreshPatience(nowMs)
        val current = mutableState.value
        val stageNumber = current.stage.rules.number
        when (val result = current.sell(customerId)) {
            is SaleResult.Sold -> {
                mutableState.value = result.state
                Log.d(
                    TAG,
                    "POTION_SOLD stage=$stageNumber orderId=$customerId cauldron=${result.cauldron.number} " +
                        "batchId=${result.batchId} goldDelta=${result.gold} totalGold=${result.state.gold} " +
                        "stageGold=${result.state.stage.earnedGold} remainingMs=${stageDeadlineMs - nowMs}",
                )
            }
            is SaleResult.Rejected -> {
                val batch = (current.cauldrons[current.selectedCauldron] as? CauldronContents.Finished)?.batchId
                Log.d(TAG, "SALE_REJECTED stage=$stageNumber orderId=$customerId batchId=$batch reason=${result.reason}")
                if (current.phase == GamePhase.RUNNING) {
                    mutableState.value = current.copy(saleRejection = result.reason)
                }
            }
        }
    }

    @MainThread
    fun nextStage() {
        val current = mutableState.value
        if (current.phase != GamePhase.STAGE_CLEARED) return
        val rules = StageRules.all[current.stage.rules.number]
        beginStage(rules, current.gold)
    }

    @MainThread
    fun restartGame() {
        val current = mutableState.value
        if (current.phase == GamePhase.ENDED) return
        Log.d(TAG, "GAME_RESTART stage=${current.stage.rules.number} run=$stageRunId")
        if (stageAnnounced && current.phase.isPlaying) {
            Log.d(TAG, "STAGE_END stage=${current.stage.rules.number} run=$stageRunId reason=game restart")
        }
        beginStage(StageRules.all.first(), gold = 0)
    }

    private fun beginStage(rules: StageRules, gold: Int) {
        freezeClock()
        cancelStageJobs("stage transition")
        stageRunId++
        stageAnnounced = false
        pausedByPlayer = false
        stageDeadlineMs = accumulatedPlayMs + rules.durationMs
        nextSpawnAtMs = accumulatedPlayMs + StageRules.FIRST_CUSTOMER_DELAY_MS
        mutableState.value = GameUiState(stage = StageProgress(rules), gold = gold)
        updateRunningState("new stage")
    }

    private fun startStageTimer() {
        if (stageTimerJob?.isActive == true) return
        val runId = stageRunId
        val number = mutableState.value.stage.rules.number
        stageTimerJob = viewModelScope.launch {
            Log.d(TAG, "STAGE_TIMER_START stage=$number run=$runId remainingMs=${stageDeadlineMs - playTimeMs()}")
            while (isCurrentRun(runId)) {
                val nowMs = playTimeMs()
                if (finishStageAtDeadline(nowMs)) return@launch
                val remainingMs = stageDeadlineMs - nowMs
                val current = mutableState.value
                mutableState.value = current.copy(stage = current.stage.copy(remainingMs = remainingMs))
                if (!waitUnlessEnded(minOf(remainingMs, STAGE_TIMER_REFRESH_MS))) return@launch
            }
        }
    }

    private fun cancelStageTimer(reason: String) {
        val timer = stageTimerJob
        stageTimerJob = null
        if (timer?.isActive != true) return
        val remainingMs = (stageDeadlineMs - playTimeMs()).coerceAtLeast(0L)
        Log.d(
            TAG,
            "STAGE_TIMER_CANCEL stage=${mutableState.value.stage.rules.number} run=$stageRunId " +
                "reason=$reason remainingMs=$remainingMs",
        )
        timer.cancel(CancellationException(reason))
    }

    private fun cancelStageJobs(reason: String) {
        cancelStageTimer(reason)
        spawnJob?.cancel(CancellationException(reason))
        patienceJob?.cancel(CancellationException(reason))
        brewingJobs.values.forEach { it.cancel(CancellationException(reason)) }
        brewingJobs.clear()
    }

    private fun isCurrentRun(runId: Long): Boolean =
        runId == stageRunId && !gameEnded.isCompleted && mutableState.value.phase == GamePhase.RUNNING

    private fun finishStageAtDeadline(nowMs: Long): Boolean {
        val current = mutableState.value
        if (current.phase != GamePhase.RUNNING || nowMs < stageDeadlineMs) return false
        freezeClock()
        cancelStageJobs("stage deadline")
        val progress = current.stage.copy(
            remainingMs = 0L,
            missedOrders = current.stage.missedOrders + current.customers.size,
        )
        val outcome = progress.deadlineResult()
        val summary = "stage=${progress.rules.number} run=$stageRunId gold=${progress.earnedGold} " +
            "target=${progress.rules.targetGold} sales=${progress.sales} missed=${progress.missedOrders}"
        Log.d(TAG, if (outcome == GamePhase.GAME_OVER) "STAGE_FAILED $summary" else "STAGE_CLEAR $summary")
        Log.d(TAG, "STAGE_END $summary reason=deadline")
        if (outcome == GamePhase.GAME_CLEARED) Log.d(TAG, "GAME_CLEAR $summary totalGold=${current.gold}")
        mutableState.value = GameUiState(stage = progress, gold = current.gold, phase = outcome)
        return true
    }

    private fun updateRunningState(reason: String) {
        if (gameEnded.isCompleted || !mutableState.value.phase.isPlaying) return
        val shouldRun = foreground && !pausedByPlayer
        if (shouldRun == (activeSinceMs != null)) return

        if (shouldRun) {
            val isResume = stageAnnounced
            activeSinceMs = SystemClock.elapsedRealtime()
            mutableState.value = mutableState.value.copy(phase = GamePhase.RUNNING)
            if (!stageAnnounced) {
                stageAnnounced = true
                val rules = mutableState.value.stage.rules
                Log.d(TAG, "STAGE_START stage=${rules.number} run=$stageRunId durationMs=${rules.durationMs} target=${rules.targetGold}")
            }
            Log.d(TAG, if (isResume) "Game resumed: $reason" else "Game started: $reason")
            startStageTimer()
            startJobs()
            resumeBrewing(reason)
        } else {
            if (finishStageAtDeadline(playTimeMs())) return
            freezeClock()
            if (finishStageAtDeadline(accumulatedPlayMs)) return
            refreshPatience(accumulatedPlayMs)
            pauseBrewing(reason)
            val current = mutableState.value
            mutableState.value = current.copy(
                phase = GamePhase.PAUSED,
                stage = current.stage.copy(remainingMs = stageDeadlineMs - accumulatedPlayMs),
            )
            cancelStageTimer(reason)
            Log.d(TAG, "Game paused: $reason")
            spawnJob?.cancel(CancellationException(reason))
            patienceJob?.cancel(CancellationException(reason))
        }
    }

    @MainThread
    fun onBrewingAction(action: BrewingAction) {
        val current = mutableState.value
        if (current.phase != GamePhase.RUNNING || finishStageAtDeadline(playTimeMs())) return
        when (action) {
            is BrewingAction.Select -> {
                mutableState.value = current.copy(selectedCauldron = action.cauldron, saleRejection = null)
                Log.d(TAG, "Cauldron selected: id=${action.cauldron.number}")
            }
            is BrewingAction.Add -> current.selectedCauldron?.let { addIngredient(it, action.ingredient) }
            is BrewingAction.Reset -> clearCauldron(action.cauldron, "ingredients reset") {
                it is CauldronContents.Preparing
            }
            is BrewingAction.Start -> startBrewing(action.cauldron)
            is BrewingAction.Cancel -> {
                if (clearCauldron(action.cauldron, "brew cancelled: player request") {
                    it is CauldronContents.Brewing
                }) {
                    brewingJobs[action.cauldron]?.cancel(CancellationException("player request"))
                }
            }
            is BrewingAction.Discard -> clearCauldron(action.cauldron, "potion discarded") {
                it is CauldronContents.Finished
            }
        }
    }

    private fun addIngredient(id: CauldronId, ingredient: Ingredient) {
        val ingredients = when (val contents = mutableState.value.cauldrons.getValue(id)) {
            CauldronContents.Idle -> emptyList()
            is CauldronContents.Preparing -> contents.ingredients
            else -> return
        }
        if (ingredients.size >= PotionRecipe.INGREDIENT_LIMIT) return

        val preparation = CauldronContents.Preparing(ingredients + ingredient)
        setCauldron(id, preparation)
        Log.d(TAG, "Ingredient added: id=${id.number}, ingredient=$ingredient")
        if (preparation.ingredients.size == PotionRecipe.INGREDIENT_LIMIT && preparation.recipe == null) {
            Log.d(TAG, "Invalid recipe: id=${id.number}, ingredients=${preparation.ingredients}")
        }
    }

    private fun clearCauldron(
        id: CauldronId,
        reason: String,
        canClear: (CauldronContents) -> Boolean,
    ): Boolean {
        if (!canClear(mutableState.value.cauldrons.getValue(id))) return false
        setCauldron(id, CauldronContents.Idle)
        Log.d(TAG, "Cauldron $reason: id=${id.number}")
        return true
    }

    private fun startBrewing(id: CauldronId) {
        if (brewingJobs[id]?.isActive == true) return
        val preparation = mutableState.value.cauldrons[id] as? CauldronContents.Preparing ?: return
        val recipe = preparation.recipe ?: return
        val brew = CauldronContents.Brewing(nextBatchId++, preparation, recipe, playTimeMs())
        setCauldron(id, brew)
        launchBrewing(id, brew)
    }

    private fun pauseBrewing(reason: String) {
        for ((id, contents) in mutableState.value.cauldrons) {
            if (contents !is CauldronContents.Brewing) continue
            val remainingMs = refreshBrewing(id, contents, accumulatedPlayMs)
            if (remainingMs > 0) {
                Log.d(TAG, "Brewing paused: id=${id.number}, remainingMs=$remainingMs, reason=$reason")
            }
            brewingJobs[id]?.cancel(CancellationException(reason))
        }
    }

    private fun resumeBrewing(reason: String) {
        for ((id, contents) in mutableState.value.cauldrons) {
            if (contents !is CauldronContents.Brewing) continue
            Log.d(TAG, "Brewing resumed: id=${id.number}, remainingMs=${contents.remainingMs}, reason=$reason")
            launchBrewing(id, contents)
        }
    }

    private fun launchBrewing(id: CauldronId, brew: CauldronContents.Brewing) {
        if (brewingJobs[id]?.isActive == true) return
        val runId = stageRunId
        brewingJobs[id] = viewModelScope.launch {
            val label = "id=${id.number}, batch=${brew.batchId}, potion=${brew.recipe.potion}"
            Log.d(TAG, "Brewing coroutine started: $label, remainingMs=${brew.remainingMs}")
            try {
                while (!gameEnded.isCompleted) {
                    ensureActive()
                    val current = mutableState.value.cauldrons[id] as? CauldronContents.Brewing
                    if (current?.batchId != brew.batchId || !isCurrentRun(runId)) {
                        return@launch
                    }
                    val nowMs = playTimeMs()
                    if (nowMs >= stageDeadlineMs) return@launch
                    val remainingMs = refreshBrewing(id, current, nowMs)
                    if (remainingMs == 0L) return@launch
                    if (!waitUnlessEnded(minOf(remainingMs, BREWING_REFRESH_MS))) break
                }
                Log.d(TAG, "Brewing coroutine completed: $label, reason=game ended")
            } catch (cancelled: CancellationException) {
                Log.d(TAG, "Brewing coroutine cancelled: $label, reason=${cancelled.message ?: "ViewModel scope closed"}")
                throw cancelled
            }
        }
    }

    private fun refreshBrewing(id: CauldronId, brew: CauldronContents.Brewing, nowMs: Long): Long {
        val elapsedMs = nowMs - brew.startedAtMs
        val remainingMs = (brew.recipe.durationMs - elapsedMs).coerceAtLeast(0L)
        if (remainingMs == 0L) {
            setCauldron(id, CauldronContents.Finished(brew.recipe.potion, brew.batchId))
            Log.d(TAG, "Brewing finished: id=${id.number}, batch=${brew.batchId}, potion=${brew.recipe.potion}, elapsedMs=$elapsedMs")
        } else if (remainingMs != brew.remainingMs) {
            setCauldron(id, brew.copy(remainingMs = remainingMs))
        }
        return remainingMs
    }

    private fun setCauldron(id: CauldronId, contents: CauldronContents) {
        val current = mutableState.value
        mutableState.value = current.copy(cauldrons = current.cauldrons + (id to contents))
    }

    private fun startJobs() {
        val runId = stageRunId
        if (spawnJob?.isActive != true) {
            spawnJob = launchLogged("Customer spawn") {
                while (waitUnlessEnded((nextSpawnAtMs - playTimeMs()).coerceAtLeast(0L))) {
                    val now = playTimeMs()
                    if (!isCurrentRun(runId) || now >= stageDeadlineMs) break
                    if (now < nextSpawnAtMs) continue
                    refreshPatience(now)
                    val current = mutableState.value
                    if (current.customers.size < MAX_CUSTOMERS) {
                        val customer = Customer(
                            id = nextCustomerId++,
                            order = Order(PotionType.entries.random()),
                            arrivalTimeMs = now,
                        )
                        mutableState.value = current.copy(customers = current.customers + customer)
                        Log.d(TAG, "Customer arrived: id=${customer.id}, potion=${customer.order.potion}")
                    }
                    nextSpawnAtMs = now + current.stage.rules.spawnIntervalMs
                }
            }
        }
        if (patienceJob?.isActive != true) {
            patienceJob = launchLogged("Customer patience") {
                while (waitUnlessEnded(PATIENCE_REFRESH_MS)) {
                    val now = playTimeMs()
                    if (!isCurrentRun(runId) || now >= stageDeadlineMs) break
                    refreshPatience(now)
                }
            }
        }
    }

    private suspend fun waitUnlessEnded(milliseconds: Long): Boolean {
        if (milliseconds == 0L) return !gameEnded.isCompleted
        return withTimeoutOrNull(milliseconds) { gameEnded.await() } == null
    }

    private fun launchLogged(label: String, block: suspend () -> Unit): Job = viewModelScope.launch {
        Log.d(TAG, "$label coroutine started")
        try {
            block()
            Log.d(TAG, "$label coroutine completed: ${if (gameEnded.isCompleted) "game ended" else "stage ended"}")
        } catch (cancelled: CancellationException) {
            Log.d(TAG, "$label coroutine cancelled: ${cancelled.message ?: "ViewModel scope closed"}")
            throw cancelled
        }
    }

    private fun refreshPatience(now: Long) {
        val current = mutableState.value
        if (current.customers.isEmpty()) return
        val remaining = current.customers.mapNotNull { customer ->
            val patience = CUSTOMER_PATIENCE_MS - (now - customer.arrivalTimeMs)
            if (patience <= 0L) {
                Log.d(TAG, "Customer patience expired, customer left: id=${customer.id}")
                null
            } else {
                customer.copy(remainingPatienceMs = patience)
            }
        }
        val missed = current.customers.size - remaining.size
        mutableState.value = current.copy(
            customers = remaining,
            stage = current.stage.copy(missedOrders = current.stage.missedOrders + missed),
        )
    }

    private fun playTimeMs(): Long =
        accumulatedPlayMs + (activeSinceMs?.let { SystemClock.elapsedRealtime() - it } ?: 0L)

    private fun freezeClock() {
        accumulatedPlayMs = playTimeMs()
        activeSinceMs = null
    }
}
