package com.example.finalgame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import com.example.finalgame.ui.theme.FinalGameTheme

class MainActivity : ComponentActivity() {
    private companion object {
        const val SHOW_WORKSHOP = "show_workshop"
        const val GUIDE_PAGE = "guide_page"
    }

    private val gameViewModel by lazy { ViewModelProvider(this)[GameViewModel::class.java] }
    private var showWorkshop by mutableStateOf(false)
    private var guidePage by mutableStateOf<GuidePage?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showWorkshop = savedInstanceState?.getBoolean(SHOW_WORKSHOP) == true
        guidePage = GuidePage.entries.firstOrNull { it.name == savedInstanceState?.getString(GUIDE_PAGE) }
        if (showWorkshop && guidePage != null) gameViewModel.setGuideOpen(true)

        enableEdgeToEdge()
        setContent {
            FinalGameTheme(darkTheme = true, dynamicColor = false) {
                if (showWorkshop) {
                    GameRoute(
                        viewModel = gameViewModel,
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
                        onQuit = ::finish,
                    )
                }
                if (guidePage == GuidePage.HOW_TO_PLAY) {
                    GuideDialog(onDismiss = ::closeGuide)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (showWorkshop) gameViewModel.setForeground(true)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(SHOW_WORKSHOP, showWorkshop)
        outState.putString(GUIDE_PAGE, guidePage?.name)
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        if (showWorkshop) {
            if (isFinishing) {
                gameViewModel.endGame()
            } else {
                gameViewModel.setForeground(false)
            }
        }
        super.onStop()
    }

    private fun startGame() {
        showWorkshop = true
        gameViewModel.setForeground(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    private fun showTitle() {
        gameViewModel.returnToTitle()
        guidePage = null
        showWorkshop = false
    }

    private fun openGuide(page: GuidePage) {
        if (showWorkshop) gameViewModel.setGuideOpen(true)
        guidePage = page
    }

    private fun closeGuide() {
        guidePage = null
        if (showWorkshop) gameViewModel.setGuideOpen(false)
    }
}
