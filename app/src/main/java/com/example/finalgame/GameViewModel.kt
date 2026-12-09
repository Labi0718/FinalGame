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
)

internal class GameViewModel : ViewModel() {
    private companion object {
        const val TAG = "AlchemistGame"
        const val FIRST_SPAWN_MS = 2_000L
        const val SPAWN_INTERVAL_MS = 8_000L
        const val PATIENCE_REFRESH_MS = 100L
        const val MAX_CUSTOMERS = 3
    }

    private val mutableState = MutableStateFlow(GameUiState())
    val state = mutableState.asStateFlow()

    private var spawnJob: Job? = null
    private var patienceJob: Job? = null
    private val gameEnded = CompletableDeferred<Unit>()
    private var foreground = false
    private var pausedByPlayer = false
    private var accumulatedPlayMs = 0L
    private var activeSinceMs: Long? = null
    private var nextSpawnAtMs = FIRST_SPAWN_MS
    private var nextCustomerId = 1L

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
        } else {
            freezeClock()
            refreshPatience(accumulatedPlayMs)
            mutableState.value = mutableState.value.copy(phase = GamePhase.PAUSED)
            Log.d(TAG, "Game paused: $reason")
            spawnJob?.cancel(CancellationException(reason))
            patienceJob?.cancel(CancellationException(reason))
        }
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
