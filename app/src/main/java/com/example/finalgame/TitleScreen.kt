package com.example.finalgame

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

private enum class TitlePopup { SETTINGS, EXIT }

@Composable
internal fun TitleScreen(onStart: () -> Unit, onOpenGuide: () -> Unit, onQuit: () -> Unit) {
    var popup by rememberSaveable { mutableStateOf<TitlePopup?>(null) }
    BackHandler { popup = TitlePopup.EXIT }
    val title = stringResource(R.string.app_name)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color(0xFF15112C)).displayCutoutPadding(),
        contentAlignment = Alignment.Center,
    ) {
        val unit = minOf(maxWidth / 320, maxHeight / 180)
        Box(Modifier.size(unit * 320, unit * 180)) {
            PixelArt(R.drawable.workshop_title, Modifier.fillMaxSize().semantics { contentDescription = title })
            Column(
                Modifier.offset(unit * 143, unit * 75).width(unit * 120),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(unit * 4),
            ) {
                TitleImageButton(R.drawable.workshop_title_button_start, R.string.title_start_game, unit * 120, 1037f / 212, onStart)
                TitleImageButton(R.drawable.workshop_title_button_help, R.string.guide_how_to_play, unit * 100, 970f / 194, onOpenGuide)
                TitleImageButton(R.drawable.workshop_title_button_settings, R.string.title_settings, unit * 100, 921f / 193) {
                    popup = TitlePopup.SETTINGS
                }
                TitleImageButton(R.drawable.workshop_title_button_exit, R.string.title_quit, unit * 100, 970f / 193) {
                    popup = TitlePopup.EXIT
                }
            }
        }
    }
    when (popup) {
        TitlePopup.SETTINGS -> TitleSettingsDialog { popup = null }
        TitlePopup.EXIT -> TitleExitDialog(onDismiss = { popup = null }, onExit = onQuit)
        null -> Unit
    }
}

@Composable
private fun TitleImageButton(image: Int, label: Int, width: Dp, ratio: Float, onClick: () -> Unit) {
    val description = stringResource(label)
    val menuSound = LocalMenuSound.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "title press")
    Box(
        Modifier.size(width, width / ratio)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                menuSound(SoundCue.BUTTON)
                onClick()
            }
            .semantics { contentDescription = description },
    ) {
        PixelArt(image, Modifier.fillMaxSize().graphicsLayer {
            scaleX = scale
            scaleY = scale
        })
    }
}
