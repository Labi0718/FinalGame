package com.example.finalgame

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameFlowInstrumentedTest {
    @Test
    fun readyScreenDoesNotRunClockAndRepeatedStartOnlyStartsOneRun() = withGame {
        act { setForeground(true) }
        elapse(20_000)
        assertEquals(GamePhase.STAGE_READY, current.phase)
        assertTrue(current.customers.isEmpty())
        assertEquals(60_000L, current.stage.remainingMs)

        act { repeat(8) { startStage() } }
        elapse(2_000)
        await("first customer") { it.customers.size == 1 }
        assertEquals(listOf(1L), current.customers.map { it.id })
        assertEquals(GamePhase.RUNNING, current.phase)
    }

    @Test
    fun repeatedBrewingCancellationAndLastMillisecondCancellationLeaveNoBatch() = withGame {
        enterStage()
        act {
            repeat(5) {
                prepareHealing()
                onBrewingAction(BrewingAction.Start(CauldronId.ONE))
                onBrewingAction(BrewingAction.Start(CauldronId.ONE))
                onBrewingAction(BrewingAction.Cancel(CauldronId.ONE))
            }
            prepareHealing()
            onBrewingAction(BrewingAction.Start(CauldronId.ONE))
        }
        act {
            elapse(3_999)
            onBrewingAction(BrewingAction.Cancel(CauldronId.ONE))
        }
        elapse(5_000)
        Thread.sleep(250)
        assertEquals(CauldronContents.Idle, current.cauldrons[CauldronId.ONE])

        act {
            prepareHealing()
            onBrewingAction(BrewingAction.Start(CauldronId.ONE))
        }
        elapse(4_001)
        await("next batch finishes") { it.cauldrons[CauldronId.ONE] is CauldronContents.Finished }
        assertEquals(7L, (current.cauldrons.getValue(CauldronId.ONE) as CauldronContents.Finished).batchId)
    }

    @Test
    fun saleJustBeforePatienceExpiresCannotPayTwice() = withGame {
        enterStage()
        elapse(2_000)
        await("first order") { it.customers.size == 1 }
        val customer = current.customers.first()
        act {
            elapse(25_999)
            prepareHealing()
            onBrewingAction(BrewingAction.Start(CauldronId.ONE))
        }
        elapse(4_000)
        await("potion ready") { it.cauldrons[CauldronId.ONE] is CauldronContents.Finished }
        act { repeat(6) { sellPotion(customer.id) } }
        assertEquals(30, current.gold)
        assertEquals(1, current.statistics.sales)
        assertEquals(100, current.statistics.averageQuality)
        assertTrue(current.customers.none { it.id == customer.id })
        val departure = current.departures.single { it.customer.id == customer.id }
        assertEquals(CustomerMood.HAPPY, departure.mood)
        assertEquals(customer.appearance, departure.customer.appearance)
        assertEquals(CauldronContents.Idle, current.cauldrons[CauldronId.ONE])
        act { restartGame() }
        assertTrue(current.departures.isEmpty())
    }

    @Test
    fun saleAtStageCutoffCannotChangeResult() = withGame {
        enterStage()
        elapse(30_000)
        await("order placed at second 30") { it.customers.size == 1 }
        val customer = current.customers.first()
        act {
            elapse(25_999)
            prepareHealing()
            onBrewingAction(BrewingAction.Start(CauldronId.ONE))
        }
        elapse(4_000)
        await("potion ready at 59,999ms") { it.cauldrons[CauldronId.ONE] is CauldronContents.Finished }
        act {
            sellPotion(customer.id)
            elapse(1)
            sellPotion(customer.id)
        }
        assertEquals(GamePhase.GAME_OVER, current.phase)
        assertEquals(30, current.gold)
        assertEquals(1, current.statistics.sales)
        assertEquals(60_000L, current.statistics.playedMs)
    }

    @Test
    fun guidePauseBackgroundAndRunResetsDoNotLeakWork() = withGame {
        enterStage()
        act {
            prepareHealing()
            onBrewingAction(BrewingAction.Start(CauldronId.ONE))
            elapse(1_000)
            repeat(3) {
                togglePause()
                setGuideOpen(true)
                elapse(20_000)
                setGuideOpen(false)
                assertTrue(current.pausedByPlayer)
                assertEquals(GamePhase.PAUSED, current.phase)
                togglePause()
                setForeground(false)
                elapse(20_000)
                setForeground(true)
                assertEquals(GamePhase.RUNNING, current.phase)
            }
        }
        val brew = current.cauldrons[CauldronId.ONE] as CauldronContents.Brewing
        assertEquals(3_000L, brew.remainingMs)
        act {
            togglePause()
            restartGame()
            assertReset()
            startStage()
            prepareHealing()
            onBrewingAction(BrewingAction.Start(CauldronId.ONE))
            togglePause()
            returnToTitle()
            assertReset()
        }
        elapse(90_000)
        Thread.sleep(250)
        assertReset()
    }

    @Test
    fun moodsAndDepartureAgeUseOnlyActiveGameTime() = withGame {
        enterStage()
        elapse(2_000)
        await("first customer") { it.customers.size == 1 }
        val first = current.customers.first()
        val id = first.id
        elapse(12_000)
        await("impatient") { it.customers.firstOrNull { customer -> customer.id == id }?.mood == CustomerMood.IMPATIENT }
        val impatient = current.customers.first { it.id == id }
        val dialogue = impatient.dialogueIndex
        assertEquals(first.appearance, impatient.appearance)
        assertEquals(first.slot, impatient.slot)
        elapse(1_000)
        await("patience tick") { it.customers.first { customer -> customer.id == id }.remainingPatienceMs == 17_000L }
        assertEquals(dialogue, current.customers.first { it.id == id }.dialogueIndex)
        act { togglePause() }
        elapse(40_000)
        assertEquals(CustomerMood.IMPATIENT, current.customers.first { it.id == id }.mood)
        act { togglePause() }
        elapse(8_000)
        await("angry") { it.customers.firstOrNull { customer -> customer.id == id }?.mood == CustomerMood.ANGRY }
        val angry = current.customers.first { it.id == id }
        assertEquals(first.appearance, angry.appearance)
        assertEquals(first.slot, angry.slot)
        elapse(9_000)
        await("leaving") { it.departures.any { departure -> departure.customer.id == id } }
        assertTrue(current.customers.none { it.id == id })
        val departure = current.departures.single { it.customer.id == id }
        assertEquals(CustomerMood.LEAVING, departure.mood)
        assertEquals(first.appearance, departure.customer.appearance)
        assertEquals(first.slot, departure.customer.slot)
        act { setForeground(false) }
        val age = current.departures.single { it.customer.id == id }.ageMs
        elapse(40_000)
        assertEquals(age, current.departures.single { it.customer.id == id }.ageMs)
        act { setForeground(true) }
        elapse(CUSTOMER_DEPARTURE_MS)
        await("departure cleared") { it.departures.none { departure -> departure.customer.id == id } }
    }

    @Test
    fun expiredCustomerCannotBuyEvenWhenThePotionIsReady() = withGame {
        enterStage()
        elapse(2_000)
        await("first order") { it.customers.size == 1 }
        val id = current.customers.first().id
        act {
            elapse(26_000)
            prepareHealing()
            onBrewingAction(BrewingAction.Start(CauldronId.ONE))
        }
        elapse(4_000)
        await("potion ready") { it.cauldrons[CauldronId.ONE] is CauldronContents.Finished }
        act { repeat(6) { sellPotion(id) } }
        assertEquals(0, current.gold)
        assertEquals(1, current.stage.missedOrders)
        assertEquals(SaleRejection.ORDER_UNAVAILABLE, current.saleRejection)
        assertEquals(CustomerMood.LEAVING, current.departures.single { it.customer.id == id }.mood)
        assertTrue(current.cauldrons[CauldronId.ONE] is CauldronContents.Finished)
    }


    @Test
    fun soundEventsTrackEachBatchAndDoNotRepeatOnResume() = withGame {
        val events = java.util.concurrent.CopyOnWriteArrayList<SoundEvent>()
        enterStage()
        act {
            onSound = { events += it }
            for (id in CauldronId.entries) {
                onBrewingAction(BrewingAction.Select(id))
                onBrewingAction(BrewingAction.Add(Ingredient.RED_HERB))
                onBrewingAction(BrewingAction.Add(Ingredient.PURIFIED_WATER))
                onBrewingAction(BrewingAction.Start(id))
            }
            togglePause()
            elapse(20_000)
            togglePause()
        }
        assertEquals(listOf(CauldronId.ONE, CauldronId.TWO),
            events.filter { it.cue == SoundCue.BREW_START }.map { it.cauldron })
        elapse(4_000)
        await("both brew finish events") { events.count { it.cue == SoundCue.BREW_FINISH } == 2 }
        val starts = events.filter { it.cue == SoundCue.BREW_START }.map { it.cauldron to it.batch }.toSet()
        val finishes = events.filter { it.cue == SoundCue.BREW_FINISH }.map { it.cauldron to it.batch }.toSet()
        assertEquals(2, starts.size)
        assertEquals(starts, finishes)
    }

    private class Fixture {
        private var timeMs = 100_000L
        private val vm = GameViewModel(elapsedRealtime = { timeMs }, pickPotion = { PotionType.HEALING })
        val current: GameUiState get() = vm.state.value

        fun act(block: GameViewModel.() -> Unit) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync { vm.block() }
        }

        fun elapse(ms: Long) {
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                timeMs += ms
            } else {
                act { timeMs += ms }
            }
        }

        fun enterStage() = act {
            setForeground(true)
            startStage()
        }

        fun await(description: String, condition: (GameUiState) -> Boolean) {
            val deadline = SystemClock.elapsedRealtime() + 5_000L
            while (SystemClock.elapsedRealtime() < deadline) {
                if (condition(current)) return
                Thread.sleep(20)
            }
            error("Timed out: $description")
        }

        fun assertReset() {
            assertEquals(GamePhase.STAGE_READY, current.phase)
            assertEquals(0, current.gold)
            assertEquals(RunStatistics(), current.statistics)
            assertEquals(60_000L, current.stage.remainingMs)
            assertTrue(current.customers.isEmpty())
            assertTrue(current.cauldrons.values.all { it == CauldronContents.Idle })
            assertNull(current.saleNotice)
        }

        fun GameViewModel.prepareHealing() {
            onBrewingAction(BrewingAction.Select(CauldronId.ONE))
            onBrewingAction(BrewingAction.Add(Ingredient.RED_HERB))
            onBrewingAction(BrewingAction.Add(Ingredient.PURIFIED_WATER))
        }
    }

    private fun withGame(test: Fixture.() -> Unit) {
        val fixture = Fixture()
        try {
            fixture.test()
        } finally {
            fixture.act { endGame() }
        }
    }
}
