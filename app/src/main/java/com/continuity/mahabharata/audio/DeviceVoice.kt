package com.continuity.mahabharata.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.continuity.mahabharata.domain.Narration
import com.continuity.mahabharata.domain.VoiceChoice
import com.continuity.mahabharata.domain.bestVoice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/** Only consent to local voices, including on engines that also offer cloud voices. */
internal class DeviceVoice(private val context: Context) {
    private var engine: TextToSpeech? = null
    private val initialized = CompletableDeferred<Boolean>()
    private var sequence = 0

    suspend fun prepare(language: Narration, rate: Float): Boolean {
        if (engine == null) {
            engine = TextToSpeech(context) { initialized.complete(it == TextToSpeech.SUCCESS) }
        }
        if (withTimeoutOrNull(6000) { initialized.await() } != true) return false
        val tts = engine ?: return false
        val installed = tts.voices.orEmpty().filter {
            !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
        }
        val choice = bestVoice(installed.map {
            VoiceChoice(it.name, it.locale.language, it.locale.country, it.quality)
        }, language.language) ?: return false
        val selected = installed.first { it.name == choice.name }
        if (tts.setVoice(selected) != TextToSpeech.SUCCESS) return false
        tts.setAudioAttributes(speechAttributes)
        tts.setSpeechRate(.92f * rate)
        return true
    }

    suspend fun speak(text: String, onReady: () -> Unit): Boolean {
        val tts = engine ?: return false
        val done = CompletableDeferred<Boolean>()
        val id = (++sequence).toString()
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { if (utteranceId == id) done.complete(true) }
            @Deprecated("Required by Android TTS")
            override fun onError(utteranceId: String?) { if (utteranceId == id) done.complete(false) }
        })
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) return false
        onReady()
        return withTimeoutOrNull(90000) { done.await() } == true
    }

    fun stop() { engine?.stop() }

    fun release() {
        engine?.shutdown()
        engine = null
    }
}
