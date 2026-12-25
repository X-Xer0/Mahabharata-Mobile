package com.continuity.mahabharata.audio

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.continuity.mahabharata.domain.Narration
import com.continuity.mahabharata.domain.speechPhrases
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.nio.channels.FileChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/** Lazy local VITS inference. Map the model instead of allocating a second copy on the Java heap. */
internal class IndicVoice(private val context: Context) {
    private val lock = Mutex()
    private var session: OrtSession? = null
    private val env by lazy { OrtEnvironment.getEnvironment() }
    private val tokens by lazy {
        val json = context.assets.open("sntts/vocab.json").bufferedReader().use { it.readText() }
        val vocab = JSONObject(json).getJSONArray("vocab_tokens")
        (0 until vocab.length()).associateBy { vocab.getString(it) }
    }

    private suspend fun synthesize(text: String, voice: Narration, rate: Float): FloatArray =
        withContext(Dispatchers.Default) {
            lock.withLock {
                val model = session ?: context.assets.openFd("sntts/model_quantized.onnx").use { fd ->
                    fd.createInputStream().channel.use { ch ->
                        val mapped = ch.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.length)
                        OrtSession.SessionOptions().use { options ->
                            options.setIntraOpNumThreads(2)
                            options.setMemoryPatternOptimization(false)
                            options.setCPUArenaAllocator(false)
                            env.createSession(mapped, options).also { session = it }
                        }
                    }
                }
                currentCoroutineContext().ensureActive()
                val chars = text.replace("ङ्", "ं").replace("ऋ", "रि").replace("ॐ", "ओम्")
                    .replace("ऽ", "").replace(Regex("[,()—:/]"), " ").trim()
                val ids = (chars + " ।").mapNotNull { tokens[it.toString()] }
                // VITS interleaves a zero blank before, between and after tokens.
                val inputs = LongArray(ids.size * 2 + 1)
                ids.forEachIndexed { i, id -> inputs[2 * i + 1] = id.toLong() }
                val shape = longArrayOf(1, inputs.size.toLong())
                val args = mutableMapOf<String, OnnxTensor>()
                try {
                    args["input_ids"] = OnnxTensor.createTensor(env, LongBuffer.wrap(inputs), shape)
                    args["attention_mask"] = OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(inputs.size) { 1 }), shape)
                    val language = if (voice == Narration.SANSKRIT) 0L else 1L
                    args["lang_id"] = OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(language)), longArrayOf(1))
                    args["scales"] = OnnxTensor.createTensor(env, FloatBuffer.wrap(floatArrayOf(rate, .35f)), longArrayOf(2))
                    model.run(args, setOf("waveform")).use { result ->
                        (result[0].value as Array<*>)[0] as FloatArray
                    }
                } finally {
                    args.values.forEach { it.close() }
                }
            }
        }

    suspend fun speak(text: String, voice: Narration, rate: Float, onReady: () -> Unit) = coroutineScope {
        val phrases = speechPhrases(text)
        var pending = async { synthesize(phrases.first(), voice, rate) }
        for (i in phrases.indices) {
            val pcm = pending.await()
            currentCoroutineContext().ensureActive()
            if (i == 0) onReady()
            if (i < phrases.lastIndex) pending = async { synthesize(phrases[i + 1], voice, rate) }
            play(pcm)
            delay(240)
        }
    }

    private suspend fun play(samples: FloatArray) = withContext(Dispatchers.IO) {
        val format = AudioFormat.Builder().setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(16000).build()
        val track = AudioTrack.Builder().setAudioAttributes(speechAttributes).setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(samples.size * 4).build()
        try {
            check(track.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING) == samples.size)
            track.play()
            withTimeout(samples.size / 16L + 2500L) {
                while (track.playbackHeadPosition < samples.size) delay(40)
            }
        } finally {
            track.release()
        }
    }

    suspend fun release() = lock.withLock {
        session?.close()
        session = null
    }
}

internal val speechAttributes: AudioAttributes = AudioAttributes.Builder()
    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).setUsage(AudioAttributes.USAGE_MEDIA).build()
