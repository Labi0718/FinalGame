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

internal enum class GamePhase { RUNNING, PAUSED, ENDED }

internal data class GameUiState(
    val stage: Int = 1,
    val gold: Int = 0,
    val customers: List<Customer> = emptyList(),
    val phase: GamePhase = GamePhase.PAUSED,
    val selectedCauldron: CauldronId? = null,
    val cauldrons: Map<CauldronId, CauldronContents> = CauldronId.entries.associateWith { CauldronContents.Idle },
)

internal class GameViewModel : ViewModel() {
    private companion object {
        const val TAG = "AlchemistGame"
        const val FIRST_SPAWN_MS = 2_000L
        const val SPAWN_INTERVAL_MS = 8_000L
        const val PATIENCE_REFRESH_MS = 100L
        const val BREWING_REFRESH_MS = 100L
        const val MAX_CUSTOMERS = 3
    }

    private val mutableState = MutableStateFlow(GameUiState())
    val state = mutableState.asStateFlow()

    private var spawnJob: Job? = null
    private var patienceJob: Job? = null
    private val brewingJobs = mutableMapOf<CauldronId, Job>()
    private val gameEnded = CompletableDeferred<Unit>()
    private var foreground = false
    private var pausedByPlayer = false
    private var accumulatedPlayMs = 0L
    private var activeSinceMs: Long? = null
    private var nextSpawnAtMs = FIRST_SPAWN_MS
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
        if (!foreground || gameEnded.isCompleted) return
        pausedByPlayer = !pausedByPlayer
        updateRunningState(if (pausedByPlayer) "pause button" else "resume button")
    }

    @MainThread
    fun endGame() {
        if (!gameEnded.complete(Unit)) return
        freezeClock()
        mutableState.value = mutableState.value.copy(
            phase = GamePhase.ENDED,
            customers = emptyList(),
            selectedCauldron = null,
            cauldrons = CauldronId.entries.associateWith { CauldronContents.Idle },
        )
    }

    private fun updateRunningState(reason: String) {
        if (gameEnded.isCompleted) return
        val shouldRun = foreground && !pausedByPlayer
        if (shouldRun == (activeSinceMs != null)) return

        if (shouldRun) {
            val isResume = accumulatedPlayMs > 0L
            activeSinceMs = SystemClock.elapsedRealtime()
            mutableState.value = mutableState.value.copy(phase = GamePhase.RUNNING)
            Log.d(TAG, if (isResume) "Game resumed: $reason" else "Game started: $reason")
            startJobs()
            resumeBrewing(reason)
        } else {
            freezeClock()
            refreshPatience(accumulatedPlayMs)
            pauseBrewing(reason)
            mutableState.value = mutableState.value.copy(phase = GamePhase.PAUSED)
            Log.d(TAG, "Game paused: $reason")
            spawnJob?.cancel(CancellationException(reason))
            patienceJob?.cancel(CancellationException(reason))
        }
    }

    @MainThread
    fun onBrewingAction(action: BrewingAction) {
        val current = mutableState.value
        if (current.phase != GamePhase.RUNNING) return
        when (action) {
            is BrewingAction.Select -> {
                mutableState.value = current.copy(selectedCauldron = action.cauldron)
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
        brewingJobs[id] = viewModelScope.launch {
            val label = "id=${id.number}, batch=${brew.batchId}, potion=${brew.recipe.potion}"
            Log.d(TAG, "Brewing coroutine started: $label, remainingMs=${brew.remainingMs}")
            try {
                while (!gameEnded.isCompleted) {
                    ensureActive()
                    val current = mutableState.value.cauldrons[id] as? CauldronContents.Brewing
                    if (current?.batchId != brew.batchId || mutableState.value.phase != GamePhase.RUNNING) {
                        return@launch
                    }
                    val remainingMs = refreshBrewing(id, current, playTimeMs())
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
            setCauldron(id, CauldronContents.Finished(brew.recipe.potion))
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
        if (spawnJob?.isActive != true) {
            spawnJob = launchLogged("Customer spawn") {
                while (waitUnlessEnded((nextSpawnAtMs - playTimeMs()).coerceAtLeast(0L))) {
                    val now = playTimeMs()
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
                    nextSpawnAtMs = now + SPAWN_INTERVAL_MS
                }
            }
        }
        if (patienceJob?.isActive != true) {
            patienceJob = launchLogged("Customer patience") {
                while (waitUnlessEnded(PATIENCE_REFRESH_MS)) {
                    refreshPatience(playTimeMs())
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
            Log.d(TAG, "$label coroutine completed: game ended")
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
        mutableState.value = current.copy(customers = remaining)
    }

    private fun playTimeMs(): Long =
        accumulatedPlayMs + (activeSinceMs?.let { SystemClock.elapsedRealtime() - it } ?: 0L)

    private fun freezeClock() {
        accumulatedPlayMs = playTimeMs()
        activeSinceMs = null
    }
}
