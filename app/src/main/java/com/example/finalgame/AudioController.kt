package com.example.finalgame

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.staticCompositionLocalOf

internal enum class SoundCue(val resource: Int) {
    BUTTON(R.raw.sfx_button_click), ARRIVE(R.raw.sfx_customer_arrive),
    INGREDIENT(R.raw.sfx_ingredient_add), BREW_START(R.raw.sfx_brew_start), BREW_FINISH(R.raw.sfx_brew_finish),
    SOLD(R.raw.sfx_potion_sold), ANGRY(R.raw.sfx_customer_angry), LEAVE(R.raw.sfx_customer_leave),
    DISCARD(R.raw.sfx_potion_discard), BOOK(R.raw.sfx_recipe_open), UPGRADE(R.raw.sfx_upgrade_buy),
    STAGE_CLEAR(R.raw.sfx_stage_clear), GAME_CLEAR(R.raw.sfx_game_clear), GAME_OVER(R.raw.sfx_game_over),
}

internal data class SoundEvent(val cue: SoundCue, val cauldron: CauldronId? = null, val batch: Long? = null)
internal val LocalMenuSound = staticCompositionLocalOf<(SoundCue) -> Unit> { {} }

internal class AudioController(context: Context) {
    private enum class Track(val resource: Int) {
        TITLE(R.raw.bgm_title), WORKSHOP(R.raw.bgm_workshop), SHOP(R.raw.bgm_upgrade_shop),
    }

    private data class Stream(val event: SoundEvent, val endsAt: Long)

    private companion object { const val TAG = "AlchemistAudio" }
    private val app = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val settingsStore = AudioSettingsStore(app)
    private var settings = settingsStore.load()
    private val manager = app.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attributes).build()
    private val sounds = mutableMapOf<SoundCue, Int>()
    private val ready = mutableSetOf<Int>()
    private val durations = mutableMapOf<SoundCue, Long>()
    private val streams = mutableMapOf<Int, Stream>()
    private var foreground = false
    private var released = false
    private var phase: GamePhase? = null
    private var track: Track? = null
    private var player: MediaPlayer? = null
    private var prepared = false
    private var hasStarted = false
    private var playing = false
    private var shopPending = false
    private val startShop = Runnable {
        shopPending = false
        reconcile()
    }
    private var ownsFocus = false
    private var hasFocus = false
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (!ownsFocus || released) return@OnAudioFocusChangeListener
        Log.d(TAG, "AUDIO_FOCUS_CHANGED change=$change")
        hasFocus = change == AudioManager.AUDIOFOCUS_GAIN
        if (!hasFocus) {
            pauseMusic("audio focus")
            stopEffects("audio focus")
            cancelShopDelay()
            if (change == AudioManager.AUDIOFOCUS_LOSS) abandonFocus()
        } else {
            reconcile()
        }
    }
    private val request = if (Build.VERSION.SDK_INT >= 26) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attributes)
            .setWillPauseWhenDucked(true).setOnAudioFocusChangeListener(focusListener, handler).build()
    } else null
    private val stopObserving = settingsStore.observe(::updateSettings)

    init {
        Log.d(TAG, "AUDIO_INIT")
        pool.setOnLoadCompleteListener { _, id, status ->
            if (released) return@setOnLoadCompleteListener
            if (status == 0) ready += id
            Log.d(TAG, "AUDIO_LOAD_COMPLETE cue=${sounds.entries.firstOrNull { it.value == id }?.key} id=$id status=$status")
        }
        for (cue in SoundCue.entries) {
            sounds[cue] = pool.load(app, cue.resource, 1)
            durations[cue] = app.resources.openRawResourceFd(cue.resource).use { fd ->
                val reader = MediaMetadataRetriever()
                try {
                    reader.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1_500L
                } catch (error: RuntimeException) {
                    Log.w(TAG, "Audio duration unavailable: $cue", error)
                    1_500L
                } finally {
                    reader.release()
                }
            }
        }
    }

    fun setForeground(active: Boolean) {
        if (released || foreground == active) return
        foreground = active
        if (!active) {
            pauseMusic("background")
            stopEffects("background")
            cancelShopDelay()
            abandonFocus()
        } else reconcile()
    }

    fun refresh() = reconcile()

    fun showPhase(next: GamePhase?) {
        if (released || phase == next) return
        phase = next
        if (next != GamePhase.STAGE_CLEARED) cancelShopDelay()
        reconcile()
    }

    fun reset(reason: String) {
        cancelShopDelay()
        stopEffects(reason)
        stopMusic(reason)
    }

    fun emit(event: SoundEvent) {
        if (released) return
        val cue = event.cue
        if (cue == SoundCue.STAGE_CLEAR || cue == SoundCue.GAME_CLEAR || cue == SoundCue.GAME_OVER) reset("stage ended")
        val started = playEffect(event)
        if (cue == SoundCue.STAGE_CLEAR && started) {
            shopPending = true
            handler.postDelayed(startShop, durations.getValue(cue))
        }
    }

    fun stopCauldron(id: CauldronId) {
        stopEffects("brew cancelled") { it.cauldron == id && it.cue == SoundCue.BREW_START }
    }

    private fun playEffect(event: SoundEvent): Boolean {
        if (!foreground || !settings.effectsEnabled || settings.effectsVolume == 0) return false
        val sound = sounds[event.cue] ?: return false
        if (sound !in ready || !ensureFocus()) return false
        val now = SystemClock.elapsedRealtime()
        streams.entries.removeAll { it.value.endsAt <= now }
        val volume = settings.effectsVolume / 100f
        val id = pool.play(sound, volume, volume, 1, 0, 1f)
        if (id == 0) return false
        streams[id] = Stream(event, now + durations.getValue(event.cue))
        Log.d(TAG, "SFX_PLAY cue=${event.cue} stream=$id pot=${event.cauldron?.number} batch=${event.batch}")
        return true
    }

    private fun stopEffects(reason: String, filter: (SoundEvent) -> Boolean = { true }) {
        val now = SystemClock.elapsedRealtime()
        val entries = streams.iterator()
        while (entries.hasNext()) {
            val (id, stream) = entries.next()
            if (stream.endsAt > now && !filter(stream.event)) continue
            if (stream.endsAt > now) {
                pool.stop(id)
                Log.d(TAG, "SFX_STOP cue=${stream.event.cue} stream=$id reason=$reason")
            }
            entries.remove()
        }
    }

    private fun updateSettings(next: AudioSettings) {
        if (released || settings == next) return
        settings = next
        Log.d(TAG, "AUDIO_SETTINGS_CHANGED $next")
        if (!next.effectsEnabled || next.effectsVolume == 0) {
            stopEffects("effects disabled")
            cancelShopDelay()
        } else {
            val volume = next.effectsVolume / 100f
            streams.keys.forEach { pool.setVolume(it, volume, volume) }
        }
        reconcile()
        if ((!next.musicEnabled || next.musicVolume == 0) && (!next.effectsEnabled || next.effectsVolume == 0)) abandonFocus()
    }

    private fun reconcile() {
        if (released) return
        val desired = when (phase) {
            null -> Track.TITLE
            GamePhase.RUNNING, GamePhase.PAUSED -> Track.WORKSHOP
            GamePhase.STAGE_CLEARED -> if (shopPending) null else Track.SHOP
            else -> null
        }
        if (!settings.musicEnabled || settings.musicVolume == 0 || desired == null) {
            stopMusic("no active track")
            return
        }
        if (track != desired) stopMusic("track changed")
        val canPlay = foreground && phase != GamePhase.PAUSED
        if (!canPlay) {
            pauseMusic("game paused or background")
            return
        }
        if (!ensureFocus()) return
        if (player == null) prepare(desired)
        else playMusic()
    }

    private fun prepare(next: Track) {
        val media = MediaPlayer()
        track = next
        player = media
        try {
            media.setAudioAttributes(attributes)
            app.resources.openRawResourceFd(next.resource).use {
                media.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            media.isLooping = true
            media.setOnPreparedListener {
                if (player === it && !released) {
                    prepared = true
                    reconcile()
                }
            }
            media.setOnErrorListener { failed, what, extra ->
                if (player === failed) stopMusic("media error $what/$extra")
                true
            }
            media.prepareAsync()
        } catch (error: Exception) {
            Log.w(TAG, "BGM setup failed: $next", error)
            stopMusic("media error")
        }
    }

    private fun playMusic() {
        val media = player ?: return
        if (!prepared) return
        val volume = settings.musicVolume / 100f
        media.setVolume(volume, volume)
        if (playing) return
        media.start()
        playing = true
        Log.d(TAG, "${if (hasStarted) "BGM_RESUME" else "BGM_START"} track=$track positionMs=${media.currentPosition}")
        hasStarted = true
    }

    private fun pauseMusic(reason: String) {
        if (!playing) return
        player?.pause()
        playing = false
        Log.d(TAG, "BGM_PAUSE track=$track positionMs=${player?.currentPosition} reason=$reason")
    }

    private fun stopMusic(reason: String) {
        val media = player ?: return
        Log.d(TAG, "BGM_STOP track=$track reason=$reason")
        player = null
        track = null
        prepared = false
        hasStarted = false
        playing = false
        media.release()
    }

    @Suppress("DEPRECATION")
    private fun ensureFocus(): Boolean {
        if (ownsFocus) return hasFocus
        val result = if (Build.VERSION.SDK_INT >= 26 && request != null) manager.requestAudioFocus(request)
        else manager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        ownsFocus = hasFocus
        Log.d(TAG, "AUDIO_FOCUS_CHANGED request=$result")
        return hasFocus
    }

    @Suppress("DEPRECATION")
    private fun abandonFocus() {
        if (!ownsFocus) return
        ownsFocus = false
        hasFocus = false
        if (Build.VERSION.SDK_INT >= 26 && request != null) manager.abandonAudioFocusRequest(request)
        else manager.abandonAudioFocus(focusListener)
    }

    private fun cancelShopDelay() {
        handler.removeCallbacks(startShop)
        shopPending = false
    }

    fun release() {
        if (released) return
        released = true
        stopObserving()
        reset("release")
        pool.release()
        abandonFocus()
        Log.d(TAG, "AUDIO_RELEASE")
    }
}
