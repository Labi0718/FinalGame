package com.example.finalgame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.finalgame.ui.theme.FinalGameTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel by lazy { ViewModelProvider(this)[GameViewModel::class.java] }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FinalGameTheme(darkTheme = true, dynamicColor = false) {
                GameRoute(gameViewModel, onExit = {
                    gameViewModel.endGame()
                    finish()
                })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        gameViewModel.setForeground(true)
    }

    override fun onStop() {
        if (isFinishing) {
            gameViewModel.endGame()
        } else {
            gameViewModel.setForeground(false)
        }
        super.onStop()
    }
}
