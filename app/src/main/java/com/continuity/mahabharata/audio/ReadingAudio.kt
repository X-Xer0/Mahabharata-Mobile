package com.continuity.mahabharata.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.continuity.mahabharata.R
import com.continuity.mahabharata.data.Prefs
import com.continuity.mahabharata.domain.GitaChapter
import com.continuity.mahabharata.domain.Narration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** One focus owner. Both sources stop when the reader leaves the foreground. */
class ReadingAudio(private val context: Context, private val prefs: Prefs) {
    private val manager = context.getSystemService(AudioManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var visible = false
    private var reading = false
    private var focused = false
    private var music: MediaPlayer? = null
    private var narration: Job? = null
    private val indic = IndicVoice(context)
    private var device = DeviceVoice(context)

    var enabled by mutableStateOf(prefs.music)
        private set
    var level by mutableFloatStateOf(prefs.musicLevel)
        private set
    var language by mutableStateOf(prefs.narration)
        private set
    var rate by mutableFloatStateOf(prefs.speechRate)
        private set
    var activeVerse by mutableStateOf<Int?>(null)
        private set
    var preparing by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(speechAttributes)
        .setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener { change ->
            if (change < 0 && focused) interrupt()
        }.build()
    private val disconnected = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && focused) interrupt()
        }
    }

    init {
        ContextCompat.registerReceiver(context, disconnected,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun interrupt() {
        enabled = false
        prefs.music = false
        stop()
        updateMusic()
    }

    private fun focus(): Boolean {
        if (!focused && visible && reading) {
            focused = manager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        return focused
    }

    private fun abandonIfIdle() {
        if (focused && music == null && activeVerse == null) {
            focused = false
            manager.abandonAudioFocusRequest(focusRequest)
        }
    }

    fun foreground(value: Boolean) {
        visible = value
        if (!visible) stop()
        updateMusic()
    }

    fun reading(value: Boolean) {
        reading = value
        if (!reading) stop()
        updateMusic()
    }

    fun changeMusic(value: Boolean) {
        enabled = value
        prefs.music = value
        updateMusic()
    }

    fun changeLevel(value: Float) {
        level = value
        prefs.musicLevel = value
        volume()
    }

    private fun volume() {
        val gain = level * if (activeVerse == null) .62f else .14f
        music?.setVolume(gain, gain)
    }

    private fun updateMusic() {
        if (!visible || !reading || !enabled) {
            music?.release()
            music = null
            abandonIfIdle()
        } else if (music == null) {
            try {
                check(focus())
                music = checkNotNull(MediaPlayer.create(context, R.raw.dawn))
                music?.isLooping = true
                volume()
                music?.start()
            } catch (_: Exception) {
                changeMusic(false)
                Toast.makeText(context, "Reading music is unavailable right now.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun choose(value: Narration) {
        stop()
        language = value
        prefs.narration = value
    }

    fun changeRate(value: Float) {
        rate = value
        prefs.speechRate = value
    }

    fun play(chapter: GitaChapter, index: Int) {
        stop()
        if (!focus()) {
            error = "Audio is in use. Try again when it’s free."
            return
        }
        activeVerse = index
        preparing = true
        volume()
        narration = scope.launch {
            try {
                val systemVoice = language != Narration.SANSKRIT &&
                    runCatching { device.prepare(language, rate) }.getOrDefault(false)
                currentCoroutineContext().ensureActive()
                for (i in index..chapter.verses.lastIndex) {
                    activeVerse = i
                    preparing = true
                    val text = language.text(chapter.verses[i])
                    val spoken = systemVoice && device.speak(text) { preparing = false }
                    if (!spoken) {
                        device.stop()
                        if (language == Narration.ENGLISH) {
                            error = "Install an offline English voice in your device’s text-to-speech settings, then press play."
                            break
                        }
                        indic.speak(text, language, rate) { preparing = false }
                    }
                    delay(650)
                }
                finishVerse()
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                error = "Couldn’t read this verse. Check the voice or try again."
                finishVerse()
            } catch (_: LinkageError) {
                currentCoroutineContext().ensureActive()
                error = "This device can’t load the offline voice."
                finishVerse()
            }
        }
    }

    private fun finishVerse() {
        activeVerse = null
        preparing = false
        volume()
        abandonIfIdle()
    }

    fun stop() {
        narration?.cancel()
        narration = null
        device.stop()
        error = null
        finishVerse()
    }

    fun leaveGita() {
        stop()
        device.release()
        device = DeviceVoice(context)
        scope.launch(Dispatchers.IO) { indic.release() }
    }

    fun close() {
        foreground(false)
        scope.cancel()
        device.release()
        CoroutineScope(Dispatchers.IO).launch { indic.release() }
        context.unregisterReceiver(disconnected)
    }
}
