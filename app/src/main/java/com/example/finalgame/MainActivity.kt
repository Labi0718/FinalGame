package com.example.finalgame

import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import com.example.finalgame.ui.theme.FinalGameTheme

class MainActivity : ComponentActivity() {
    private companion object {
        const val SHOW_WORKSHOP = "show_workshop"
        const val GUIDE_PAGE = "guide_page"
    }

    private val gameModel = lazy { ViewModelProvider(this)[GameViewModel::class.java] }
    private val gameViewModel by gameModel
    private lateinit var audio: AudioController
    private var showWorkshop by mutableStateOf(false)
    private var guidePage by mutableStateOf<GuidePage?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showWorkshop = savedInstanceState?.getBoolean(SHOW_WORKSHOP) == true
        guidePage = GuidePage.entries.firstOrNull { it.name == savedInstanceState?.getString(GUIDE_PAGE) }
        if (showWorkshop && guidePage != null) gameViewModel.setGuideOpen(true)

        audio = AudioController(this)
        if (showWorkshop) attachGameAudio()
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        enableEdgeToEdge()
        updateSystemBars()
        setContent {
            CompositionLocalProvider(LocalMenuSound provides ::menuSound) {
                FinalGameTheme(darkTheme = true, dynamicColor = false) {
                    if (showWorkshop) {
                        GameRoute(
                            viewModel = gameViewModel,
                            onAudioPhase = audio::showPhase,
                            recipesExpanded = guidePage == GuidePage.RECIPES,
                            onExit = ::showTitle,
                            onOpenGuide = { openGuide(GuidePage.HOW_TO_PLAY) },
                            onToggleRecipes = {
                                if (guidePage == GuidePage.RECIPES) closeGuide() else openGuide(GuidePage.RECIPES)
                            },
                        )
                    } else {
                        TitleScreen(
                            onStart = ::startGame,
                            onOpenGuide = { openGuide(GuidePage.HOW_TO_PLAY) },
                            onQuit = ::quitGame,
                        )
                    }
                    if (guidePage == GuidePage.HOW_TO_PLAY) {
                        GuideDialog(onDismiss = ::closeGuide)
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            updateSystemBars()
            if (::audio.isInitialized) audio.refresh()
        }
    }

    private fun updateSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val bars = WindowInsetsCompat.Type.systemBars()
        if (showWorkshop) {
            controller.show(bars)
        } else {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(bars)
        }
    }

    private fun quitGame() {
        audio.release()
        if (gameModel.isInitialized()) gameViewModel.endGame()
        finish()
    }

    override fun onStart() {
        super.onStart()
        if (showWorkshop) gameViewModel.setForeground(true)
        audio.showPhase(if (showWorkshop) gameViewModel.state.value.phase else null)
        audio.setForeground(true)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(SHOW_WORKSHOP, showWorkshop)
        outState.putString(GUIDE_PAGE, guidePage?.name)
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        audio.setForeground(false)
        if (showWorkshop) {
            if (isFinishing) {
                gameViewModel.endGame()
            } else {
                gameViewModel.setForeground(false)
            }
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (gameModel.isInitialized()) {
            gameViewModel.onSound = null
            gameViewModel.onAudioReset = null
            gameViewModel.onBrewAudioCancel = null
        }
        audio.release()
        super.onDestroy()
    }

    private fun attachGameAudio() {
        gameViewModel.onSound = ::playSound
        gameViewModel.onAudioReset = audio::reset
        gameViewModel.onBrewAudioCancel = audio::stopCauldron
    }

    private fun playSound(event: SoundEvent) {
        runCatching { audio.emit(event) }
            .onFailure { Log.w("AlchemistAudio", "Sound event failed: ${event.cue}", it) }
    }

    private fun menuSound(cue: SoundCue) = playSound(SoundEvent(cue))

    private fun startGame() {
        attachGameAudio()
        audio.showPhase(gameViewModel.state.value.phase)
        showWorkshop = true
        updateSystemBars()
        gameViewModel.setForeground(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    private fun showTitle() {
        audio.reset("return to title")
        gameViewModel.returnToTitle()
        audio.showPhase(null)
        guidePage = null
        showWorkshop = false
        updateSystemBars()
    }

    private fun openGuide(page: GuidePage) {
        if (showWorkshop) gameViewModel.setGuideOpen(true)
        guidePage = page
        if (page == GuidePage.RECIPES) menuSound(SoundCue.BOOK)
    }

    private fun closeGuide() {
        guidePage = null
        if (showWorkshop) gameViewModel.setGuideOpen(false)
    }
}
