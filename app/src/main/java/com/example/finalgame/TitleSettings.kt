package com.example.finalgame

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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

    fun observe(onChange: (AudioSettings) -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange(load()) }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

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
    MenuDialog(onDismiss, Modifier.widthIn(max = 570.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.title_settings), color = Gold, style = MaterialTheme.typography.titleLarge)
            MenuClose(onDismiss)
        }
        Row(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.weight(1f)) {
                AudioControl(R.string.title_music, settings.musicVolume, settings.musicEnabled,
                    { update(settings.copy(musicVolume = it)) }, { update(settings.copy(musicEnabled = it)) })
            }
            Column(Modifier.weight(1f)) {
                AudioControl(R.string.title_effects, settings.effectsVolume, settings.effectsEnabled,
                    { update(settings.copy(effectsVolume = it)) }, { update(settings.copy(effectsEnabled = it)) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioControl(label: Int, volume: Int, enabled: Boolean, onVolume: (Int) -> Unit, onEnabled: (Boolean) -> Unit) {
    val name = stringResource(label)
    val draft = volume.toFloat()
    val menuSound = LocalMenuSound.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.titleSmall)
        Box(
            Modifier.size(52.dp, 48.dp).toggleable(enabled, role = Role.Switch) { next -> menuSound(SoundCue.BUTTON); onEnabled(next) }
                .semantics { contentDescription = name },
            contentAlignment = Alignment.Center,
        ) {
            PixelArt(if (enabled) R.drawable.workshop_ui_toggle_on else R.drawable.workshop_ui_toggle_off, Modifier.size(42.dp, 21.dp))
        }
    }
    val volumeLabel = stringResource(R.string.title_audio_volume, name)
    Text(stringResource(R.string.title_audio_percent, draft.roundToInt()), color = Gold)
    BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
        val unit = maxWidth / 100
        Box(Modifier.size(maxWidth, unit * 12)) {
            PixelArt(R.drawable.workshop_ui_slider_frame, Modifier.fillMaxSize())
            PixelArt(R.drawable.workshop_ui_slider_fill, Modifier.offset(unit * 6, unit * 4).size(unit * 88, unit * 4), fill = draft / 100f)
            PixelArt(R.drawable.workshop_ui_slider_handle, Modifier.offset(x = unit * (2 + 88 * draft / 100f)).size(unit * 8, unit * 12))
        }
        Slider(
            value = draft,
            onValueChange = { if (it.roundToInt() != volume) onVolume(it.roundToInt()) },
            valueRange = 0f..100f,
            thumb = {},
            track = { Spacer(Modifier.fillMaxWidth().height(24.dp)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = unit * 6)
                .semantics { contentDescription = volumeLabel },
        )
    }
}

@Composable
internal fun TitleExitDialog(onDismiss: () -> Unit, onExit: () -> Unit) {
    MenuDialog(onDismiss) {
        Text(stringResource(R.string.title_exit_prompt), color = Gold, style = MaterialTheme.typography.titleLarge)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            WorkshopButton(R.string.confirm_cancel, true, onDismiss)
            WorkshopButton(R.string.title_exit_confirm, true, onExit)
        }
    }
}
