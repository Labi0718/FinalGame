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
    val patienceLimitMs: Long = CUSTOMER_PATIENCE_MS,
    val remainingPatienceMs: Long = patienceLimitMs,
    val slot: Int = 0,
    val dialogueIndex: Int = 0,
    val appearance: CustomerAppearance = CustomerAppearance.ADVENTURER,
) {
    val mood: CustomerMood get() = CustomerMood.fromPatience(remainingPatienceMs, patienceLimitMs)
}

internal enum class GamePhase {
    STAGE_READY, RUNNING, PAUSED, STAGE_CLEARED, GAME_OVER, GAME_CLEARED, ENDED;

    val isPlaying: Boolean get() = this == RUNNING || this == PAUSED
}

internal data class GameUiState(
    val stage: StageProgress = StageProgress(),
    val gold: Int = 0,
    val customers: List<Customer> = emptyList(),
    val departures: List<CustomerDeparture> = emptyList(),
    val phase: GamePhase = GamePhase.STAGE_READY,
    val pausedByPlayer: Boolean = false,
    val statistics: RunStatistics = RunStatistics(),
    val saleNotice: SaleNotice? = null,
    val selectedCauldron: CauldronId? = null,
    val saleRejection: SaleRejection? = null,
    val workshopUpgrades: WorkshopUpgrades = WorkshopUpgrades(),
    val activeUpgrades: WorkshopUpgrades = workshopUpgrades,
    val cauldrons: Map<CauldronId, CauldronContents> = CauldronId.entries.associateWith { CauldronContents.Idle },
)

internal class GameViewModel(
    private val elapsedRealtime: () -> Long = SystemClock::elapsedRealtime,
    private val pickPotion: () -> PotionType = { PotionType.entries.random() },
) : ViewModel() {
    private companion object {
        const val TAG = "AlchemistGame"
        const val STAGE_TIMER_REFRESH_MS = 100L
        const val PATIENCE_REFRESH_MS = 100L
        const val BREWING_REFRESH_MS = 100L
        const val MAX_CUSTOMERS = 3
    }

    private val mutableState = MutableStateFlow(GameUiState())
    val state = mutableState.asStateFlow()
    var onSound: ((SoundEvent) -> Unit)? = null
    var onAudioReset: ((String) -> Unit)? = null
    var onBrewAudioCancel: ((CauldronId) -> Unit)? = null

    private fun sound(cue: SoundCue, cauldron: CauldronId? = null, batch: Long? = null) {
        onSound?.invoke(SoundEvent(cue, cauldron, batch))
    }

    private var spawnJob: Job? = null
    private var patienceJob: Job? = null
    private var stageTimerJob: Job? = null
    private val brewingJobs = mutableMapOf<CauldronId, Job>()
    private val qualityJobs = mutableMapOf<CauldronId, Job>()
    private val gameEnded = CompletableDeferred<Unit>()
    private var foreground = false
    private var guideOpen = false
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
    fun setGuideOpen(isOpen: Boolean) {
        if (guideOpen == isOpen) return
        guideOpen = isOpen
        updateRunningState(if (isOpen) "guide opened" else "guide closed")
    }

    @MainThread
    fun returnToTitle() {
        if (gameEnded.isCompleted) return
        foreground = false
        guideOpen = false
        if (stageAnnounced && mutableState.value.phase.isPlaying) {
            val number = mutableState.value.stage.rules.number
            Log.d(TAG, "STAGE_END stage=$number run=$stageRunId reason=return to title")
        }
        beginStage(StageRules.all.first(), gold = 0, upgrades = WorkshopUpgrades(),
            resetRun = true, reason = "return to title")
    }

    @MainThread
    fun startStage() {
        val current = mutableState.value
        if (!foreground || guideOpen || gameEnded.isCompleted || current.phase != GamePhase.STAGE_READY) return
        mutableState.value = current.copy(phase = GamePhase.PAUSED)
        updateRunningState("stage start button")
    }

    @MainThread
    fun togglePause() {
        val current = mutableState.value
        if (!foreground || guideOpen || !current.phase.isPlaying || gameEnded.isCompleted) return
        val paused = !current.pausedByPlayer
        mutableState.value = current.copy(pausedByPlayer = paused)
        updateRunningState(if (paused) "pause button" else "resume button")
    }

    @MainThread
    fun endGame() {
        if (gameEnded.isCompleted) return
        val current = mutableState.value
        val remainingMs = (stageDeadlineMs - playTimeMs()).coerceAtLeast(0L)
        freezeClock()
        cancelStageTimer("game exit")
        cancelAllQualityJobs("game exit")
        if (stageAnnounced && current.phase.isPlaying) {
            Log.d(TAG, "STAGE_END stage=${current.stage.rules.number} run=$stageRunId reason=game exit remainingMs=$remainingMs")
        }
        mutableState.value = GameUiState(
            phase = GamePhase.ENDED,
            stage = current.stage,
            gold = current.gold,
        )
        onAudioReset?.invoke("game exit")
        gameEnded.complete(Unit)
    }

    @MainThread
    fun sellPotion(customerId: Long) {
        val nowMs = playTimeMs()
        finishStageAtDeadline(nowMs)
        if (mutableState.value.phase == GamePhase.RUNNING) {
            refreshPatience(nowMs)
            val selected = mutableState.value.selectedCauldron
            if (selected != null) refreshQuality(selected, nowMs)
        }
        val current = mutableState.value
        val stageNumber = current.stage.rules.number
        when (val result = current.sell(customerId)) {
            is SaleResult.Sold -> {
                val customer = current.customers.first { it.id == customerId }
                mutableState.value = result.state.copy(
                    saleNotice = SaleNotice(result.gold, nowMs + 2_000L),
                    departures = current.departures + depart(customer, CustomerMood.HAPPY, nowMs),
                )
                cancelQualityJob(result.cauldron, "potion sold")
                sound(SoundCue.SOLD, result.cauldron, result.batchId)
                Log.d(
                    TAG,
                    "POTION_SOLD stage=$stageNumber orderId=$customerId cauldron=${result.cauldron.number} " +
                        "batchId=${result.batchId} quality=${result.quality} goldDelta=${result.gold} totalGold=${result.state.gold} " +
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
    fun buyUpgrade(type: UpgradeType, shownLevel: Int) {
        val current = mutableState.value
        when (val purchase = current.purchaseUpgrade(type, shownLevel)) {
            is UpgradePurchase.Bought -> {
                mutableState.value = purchase.state
                sound(SoundCue.UPGRADE)
                Log.d(
                    TAG,
                    "UPGRADE_PURCHASED stage=${current.stage.rules.number} type=$type level=${purchase.level} " +
                        "goldDelta=-${purchase.cost} totalGold=${purchase.state.gold}",
                )
            }
            is UpgradePurchase.Rejected -> Log.d(
                TAG,
                "UPGRADE_REJECTED stage=${current.stage.rules.number} type=$type reason=${purchase.reason}",
            )
        }
    }

    @MainThread
    fun nextStage() {
        val current = mutableState.value
        if (current.phase != GamePhase.STAGE_CLEARED) return
        val rules = StageRules.all[current.stage.rules.number]
        onAudioReset?.invoke("next stage")
        beginStage(rules, current.gold, current.workshopUpgrades, statistics = current.statistics)
    }

    @MainThread
    fun restartGame() {
        val current = mutableState.value
        if (current.phase == GamePhase.ENDED) return
        onAudioReset?.invoke("game restart")
        Log.d(TAG, "GAME_RESTART stage=${current.stage.rules.number} run=$stageRunId")
        if (stageAnnounced && current.phase.isPlaying) {
            Log.d(TAG, "STAGE_END stage=${current.stage.rules.number} run=$stageRunId reason=game restart")
        }
        Log.d(TAG, "UPGRADE_RESET stage=${current.stage.rules.number} run=$stageRunId")
        guideOpen = false
        beginStage(StageRules.all.first(), gold = 0, upgrades = WorkshopUpgrades(),
            resetRun = true, reason = "game restart")
    }

    private fun beginStage(
        rules: StageRules,
        gold: Int,
        upgrades: WorkshopUpgrades,
        statistics: RunStatistics = RunStatistics(),
        resetRun: Boolean = false,
        reason: String = "stage transition",
    ) {
        freezeClock()
        cancelStageJobs(reason)
        stageRunId++
        stageAnnounced = false
        if (resetRun) accumulatedPlayMs = 0L
        stageDeadlineMs = accumulatedPlayMs + rules.durationMs
        nextSpawnAtMs = accumulatedPlayMs + StageRules.FIRST_CUSTOMER_DELAY_MS
        mutableState.value = GameUiState(
            stage = StageProgress(rules),
            gold = gold,
            workshopUpgrades = upgrades,
            statistics = statistics,
        )
        Log.d(TAG, "STAGE_READY stage=${rules.number} run=$stageRunId")
        for (type in UpgradeType.entries) {
            val level = upgrades.level(type)
            if (level > 0) Log.d(TAG, "UPGRADE_APPLIED stage=${rules.number} type=$type level=$level")
        }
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
                mutableState.value = current.copy(
                    stage = current.stage.copy(remainingMs = remainingMs),
                    saleNotice = current.saleNotice?.takeIf { nowMs < it.expiresAtMs },
                )
                if (!waitUnlessEnded(minOf(remainingMs, STAGE_TIMER_REFRESH_MS))) return@launch
            }
        }.logJobCompletion("stage-timer run=$runId")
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
        cancelAllQualityJobs(reason)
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
        mutableState.value = GameUiState(
            stage = progress,
            gold = current.gold,
            phase = outcome,
            workshopUpgrades = current.workshopUpgrades,
            activeUpgrades = current.activeUpgrades,
            statistics = current.statistics.copy(
                missedOrders = current.statistics.missedOrders + current.customers.size,
                playedMs = stageDeadlineMs,
            ),
        )
        sound(when (outcome) {
            GamePhase.STAGE_CLEARED -> SoundCue.STAGE_CLEAR
            GamePhase.GAME_CLEARED -> SoundCue.GAME_CLEAR
            else -> SoundCue.GAME_OVER
        })
        return true
    }

    private fun updateRunningState(reason: String) {
        if (gameEnded.isCompleted || !mutableState.value.phase.isPlaying) return
        val shouldRun = foreground && !mutableState.value.pausedByPlayer && !guideOpen
        if (shouldRun == (activeSinceMs != null)) return

        if (shouldRun) {
            val isResume = stageAnnounced
            activeSinceMs = elapsedRealtime()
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
            resumeQuality()
        } else {
            if (finishStageAtDeadline(playTimeMs())) return
            freezeClock()
            if (finishStageAtDeadline(accumulatedPlayMs)) return
            refreshPatience(accumulatedPlayMs)
            pauseBrewing(reason)
            for (id in CauldronId.entries) refreshQuality(id, accumulatedPlayMs)
            cancelAllQualityJobs(reason)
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
                sound(SoundCue.BUTTON)
                Log.d(TAG, "Cauldron selected: id=${action.cauldron.number}")
            }
            is BrewingAction.Add -> current.selectedCauldron?.let { addIngredient(it, action.ingredient) }
            is BrewingAction.Reset -> {
                if (clearCauldron(action.cauldron, "ingredients reset") { it is CauldronContents.Preparing }) {
                    sound(SoundCue.BUTTON)
                }
            }
            is BrewingAction.Start -> startBrewing(action.cauldron)
            is BrewingAction.Cancel -> {
                if (clearCauldron(action.cauldron, "brew cancelled: player request") {
                    it is CauldronContents.Brewing
                }) {
                    brewingJobs[action.cauldron]?.cancel(CancellationException("player request"))
                    onBrewAudioCancel?.invoke(action.cauldron)
                    sound(SoundCue.BUTTON)
                }
            }
            is BrewingAction.Discard -> {
                val batch = (current.cauldrons[action.cauldron] as? CauldronContents.Finished)?.batchId
                if (clearCauldron(action.cauldron, "potion discarded") { it is CauldronContents.Finished }) {
                    cancelQualityJob(action.cauldron, "potion discarded")
                    sound(SoundCue.DISCARD, action.cauldron, batch)
                }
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
        sound(SoundCue.INGREDIENT, id)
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
        val durationMs = mutableState.value.activeUpgrades.brewingDurationMs(recipe.durationMs)
        val brew = CauldronContents.Brewing(nextBatchId++, preparation, recipe, playTimeMs(), durationMs)
        setCauldron(id, brew)
        sound(SoundCue.BREW_START, id, brew.batchId)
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
        }.logJobCompletion("brewing run=$runId cauldron=${id.number} batch=${brew.batchId}")
    }

    private fun refreshBrewing(id: CauldronId, brew: CauldronContents.Brewing, nowMs: Long): Long {
        val elapsedMs = nowMs - brew.startedAtMs
        val remainingMs = (brew.durationMs - elapsedMs).coerceAtLeast(0L)
        if (remainingMs == 0L) {
            val finished = CauldronContents.Finished(
                potion = brew.recipe.potion,
                batchId = brew.batchId,
                freshness = PotionFreshness(nowMs, mutableState.value.activeUpgrades.qualityHoldMs()),
            )
            setCauldron(id, finished)
            sound(SoundCue.BREW_FINISH, id, brew.batchId)
            Log.d(TAG, "Brewing finished: id=${id.number}, batch=${brew.batchId}, potion=${brew.recipe.potion}, elapsedMs=$elapsedMs")
            if (activeSinceMs != null) startQualityJob(id, finished)
        } else if (remainingMs != brew.remainingMs) {
            setCauldron(id, brew.copy(remainingMs = remainingMs))
        }
        return remainingMs
    }

    private fun resumeQuality() {
        for ((id, contents) in mutableState.value.cauldrons) {
            if (contents is CauldronContents.Finished) startQualityJob(id, contents)
        }
    }

    private fun startQualityJob(id: CauldronId, finished: CauldronContents.Finished) {
        if (qualityJobs[id]?.isActive == true || finished.quality == PotionFreshness.MIN_QUALITY) return
        val runId = stageRunId
        qualityJobs[id] = viewModelScope.launch {
            val label = "id=${id.number} batch=${finished.batchId} run=$runId"
            val nowMs = playTimeMs()
            val nextInMs = finished.freshness.nextDecreaseAt(nowMs)?.minus(nowMs)
            Log.d(TAG, "QUALITY_JOB_START $label quality=${finished.quality} holdMs=${finished.freshness.holdMs} nextInMs=$nextInMs")
            var endReason = "stage ended"
            try {
                while (isCurrentRun(runId)) {
                    ensureActive()
                    val current = mutableState.value.cauldrons[id] as? CauldronContents.Finished
                    if (current?.batchId != finished.batchId) {
                        endReason = "batch replaced"
                        break
                    }
                    val now = playTimeMs()
                    if (now >= stageDeadlineMs) break
                    refreshQuality(id, now)
                    val next = current.freshness.nextDecreaseAt(now)
                    if (next == null) {
                        endReason = "minimum quality"
                        break
                    }
                    if (!waitUnlessEnded(next - now)) {
                        endReason = "game ended"
                        break
                    }
                }
            } catch (cancelled: CancellationException) {
                endReason = cancelled.message ?: "ViewModel scope closed"
                Log.d(TAG, "QUALITY_JOB_CANCEL $label reason=$endReason")
                throw cancelled
            } finally {
                Log.d(TAG, "QUALITY_JOB_END $label reason=$endReason")
            }
        }.logJobCompletion("quality run=$runId cauldron=${id.number} batch=${finished.batchId}")
    }

    private fun refreshQuality(id: CauldronId, nowMs: Long) {
        val finished = mutableState.value.cauldrons[id] as? CauldronContents.Finished ?: return
        val quality = finished.freshness.qualityAt(nowMs)
        if (quality == finished.quality) return
        setCauldron(id, finished.copy(quality = quality))
        val price = mutableState.value.activeUpgrades.salePrice(finished.potion.price, quality)
        Log.d(
            TAG,
            "QUALITY_DECREASE id=${id.number} batch=${finished.batchId} quality=${finished.quality}->$quality " +
                "ageMs=${nowMs - finished.freshness.finishedAtMs} salePrice=$price",
        )
    }

    private fun cancelQualityJob(id: CauldronId, reason: String) {
        qualityJobs.remove(id)?.cancel(CancellationException(reason))
    }

    private fun cancelAllQualityJobs(reason: String) {
        for (id in CauldronId.entries) cancelQualityJob(id, reason)
    }

    private fun setCauldron(id: CauldronId, contents: CauldronContents) {
        val current = mutableState.value
        mutableState.value = current.copy(cauldrons = current.cauldrons + (id to contents))
    }

    private fun startJobs() {
        val runId = stageRunId
        if (spawnJob?.isActive != true) {
            spawnJob = launchLogged("Customer spawn", runId) {
                while (waitUnlessEnded((nextSpawnAtMs - playTimeMs()).coerceAtLeast(0L))) {
                    val now = playTimeMs()
                    if (!isCurrentRun(runId) || now >= stageDeadlineMs) break
                    if (now < nextSpawnAtMs) continue
                    refreshPatience(now)
                    val current = mutableState.value
                    if (current.customers.size < MAX_CUSTOMERS) {
                        val customer = Customer(
                            id = nextCustomerId++,
                            order = Order(pickPotion()),
                            arrivalTimeMs = now,
                            patienceLimitMs = current.activeUpgrades.customerPatienceMs(),
                            slot = (0 until MAX_CUSTOMERS).first { slot -> current.customers.none { it.slot == slot } },
                            dialogueIndex = pickDialogue(),
                            appearance = CustomerAppearance.entries.random(),
                        )
                        mutableState.value = current.copy(customers = current.customers + customer)
                        sound(SoundCue.ARRIVE)
                        Log.d(TAG, "Customer arrived: id=${customer.id}, potion=${customer.order.potion}")
                        Log.d(TAG, "CUSTOMER_APPEARANCE id=${customer.id} type=${customer.appearance}")
                    }
                    nextSpawnAtMs = now + current.stage.rules.spawnIntervalMs
                }
            }
        }
        if (patienceJob?.isActive != true) {
            patienceJob = launchLogged("Customer patience", runId) {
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

    private fun launchLogged(label: String, runId: Long, block: suspend () -> Unit): Job = viewModelScope.launch {
        Log.d(TAG, "$label coroutine started")
        try {
            block()
            Log.d(TAG, "$label coroutine completed: ${if (gameEnded.isCompleted) "game ended" else "stage ended"}")
        } catch (cancelled: CancellationException) {
            Log.d(TAG, "$label coroutine cancelled: ${cancelled.message ?: "ViewModel scope closed"}")
            throw cancelled
        }
    }.logJobCompletion("$label run=$runId")

    private fun Job.logJobCompletion(label: String): Job {
        val jobId = System.identityHashCode(this).toString(16)
        Log.d(TAG, "JOB_TRACKED job=$jobId name=$label")
        invokeOnCompletion { cause ->
            val outcome = when (cause) {
                null -> "completed"
                is CancellationException -> "cancelled"
                else -> "failed"
            }
            Log.d(TAG, "JOB_END job=$jobId name=$label outcome=$outcome reason=${cause?.message}")
        }
        return this
    }

    private fun refreshPatience(now: Long) {
        val current = mutableState.value
        if (current.customers.isEmpty() && current.departures.isEmpty()) return
        val departures = current.departures.mapNotNullTo(mutableListOf()) { departure ->
            val age = now - departure.startedAtMs
            departure.copy(ageMs = age).takeIf { age < CUSTOMER_DEPARTURE_MS }
        }
        val remaining = current.customers.mapNotNull { customer ->
            val patience = customer.patienceLimitMs - (now - customer.arrivalTimeMs)
            if (patience <= 0L) {
                Log.d(TAG, "Customer patience expired, customer left: id=${customer.id}")
                departures += depart(customer, CustomerMood.LEAVING, now)
                null
            } else {
                val updated = customer.copy(remainingPatienceMs = patience)
                if (updated.mood == customer.mood) updated else {
                    logMoodChange(customer, updated.mood)
                    updated.copy(dialogueIndex = pickDialogue())
                }
            }
        }
        val missed = current.customers.size - remaining.size
        mutableState.value = current.copy(
            customers = remaining,
            departures = departures,
            stage = current.stage.copy(missedOrders = current.stage.missedOrders + missed),
            statistics = current.statistics.copy(missedOrders = current.statistics.missedOrders + missed),
        )
    }

    private fun pickDialogue(): Int = (0 until CUSTOMER_DIALOGUE_COUNT).random()

    private fun depart(customer: Customer, mood: CustomerMood, now: Long): CustomerDeparture {
        logMoodChange(customer, mood)
        return CustomerDeparture(customer, mood, pickDialogue(), now)
    }

    private fun logMoodChange(customer: Customer, mood: CustomerMood) {
        val label = "run=$stageRunId id=${customer.id}"
        when (mood) {
            CustomerMood.ANGRY -> sound(SoundCue.ANGRY)
            CustomerMood.LEAVING -> sound(SoundCue.LEAVE)
            else -> Unit
        }
        Log.d(TAG, "CUSTOMER_MOOD_CHANGED $label from=${customer.mood} to=$mood")
        when (mood) {
            CustomerMood.ANGRY, CustomerMood.LEAVING, CustomerMood.HAPPY ->
                Log.d(TAG, "CUSTOMER_${mood.name} $label")
            else -> Unit
        }
    }

    private fun playTimeMs(): Long =
        accumulatedPlayMs + (activeSinceMs?.let { elapsedRealtime() - it } ?: 0L)

    private fun freezeClock() {
        accumulatedPlayMs = playTimeMs()
        activeSinceMs = null
    }
}
