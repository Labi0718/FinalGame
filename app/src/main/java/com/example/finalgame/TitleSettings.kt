package com.example.finalgame

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt

internal data class AudioSettings(
    val musicVolume: Int = 100,
    val effectsVolume: Int = 100,
    val musicEnabled: Boolean = true,
    val effectsEnabled: Boolean = true,
)

internal class AudioSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("audio_settings", Context.MODE_PRIVATE)

    fun load() = AudioSettings(
        musicVolume = preferences.getInt("music_volume", 100).coerceIn(0, 100),
        effectsVolume = preferences.getInt("effects_volume", 100).coerceIn(0, 100),
        musicEnabled = preferences.getBoolean("music_enabled", true),
        effectsEnabled = preferences.getBoolean("effects_enabled", true),
    )

    fun save(settings: AudioSettings) {
        preferences.edit()
            .putInt("music_volume", settings.musicVolume)
            .putInt("effects_volume", settings.effectsVolume)
            .putBoolean("music_enabled", settings.musicEnabled)
            .putBoolean("effects_enabled", settings.effectsEnabled)
            .apply()
    }
}

@Composable
internal fun TitleSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { AudioSettingsStore(context) }
    var settings by remember(store) { mutableStateOf(store.load()) }
    fun update(next: AudioSettings) {
        settings = next
        store.save(next)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.title_settings), color = Gold) },
        text = {
            Row(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AudioControl(R.string.title_music, settings.musicVolume, settings.musicEnabled,
                        { update(settings.copy(musicVolume = it)) }, { update(settings.copy(musicEnabled = it)) })
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AudioControl(R.string.title_effects, settings.effectsVolume, settings.effectsEnabled,
                        { update(settings.copy(effectsVolume = it)) }, { update(settings.copy(effectsEnabled = it)) })
                }
            }
        },
        confirmButton = { WorkshopButton(R.string.title_settings_close, true, onDismiss) },
        modifier = Modifier.widthIn(max = 544.dp).fillMaxWidth(0.9f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = PanelBackground,
    )
}

@Composable
private fun AudioControl(label: Int, volume: Int, enabled: Boolean, onVolume: (Int) -> Unit, onEnabled: (Boolean) -> Unit) {
    val name = stringResource(label)
    var draft by remember(volume) { mutableFloatStateOf(volume.toFloat()) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.titleSmall)
        Switch(
            checked = enabled,
            onCheckedChange = onEnabled,
            modifier = Modifier.semantics { contentDescription = name },
        )
    }
    val volumeLabel = stringResource(R.string.title_audio_volume, name)
    Text(stringResource(R.string.title_audio_percent, draft.roundToInt()), color = Gold)
    Slider(
        value = draft,
        onValueChange = { draft = it },
        onValueChangeFinished = { onVolume(draft.roundToInt()) },
        valueRange = 0f..100f,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = volumeLabel },
    )
}

@Composable
internal fun TitleExitDialog(onDismiss: () -> Unit, onExit: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.title_exit_prompt), color = Ink) },
        confirmButton = { WorkshopButton(R.string.title_exit_confirm, true, onExit) },
        dismissButton = { WorkshopButton(R.string.confirm_cancel, true, onDismiss) },
        containerColor = PanelBackground,
    )
}
