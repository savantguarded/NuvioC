package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 120 QUEUE_120: speaking a title into the queue's search, the way the Search page listens. The film pauses
// while it does, so its own sound isn't what is heard.

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.NuvioCMessage112

internal class NuvioCVoice120(private val begin: (NuvioCVoice120) -> Unit) {
    var listening by mutableStateOf(false)
    fun start() = begin(this)
}

/** Null where the TV can't listen. */
@Composable
internal fun rememberNuvioCVoice120(viewModel: PlayerViewModel, onText: (String) -> Unit): NuvioCVoice120? {
    val context = LocalContext.current
    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull() else null
    } ?: return null
    val heard by rememberUpdatedState(onText)
    val paused = remember { booleanArrayOf(false) }
    fun say(text: Int) = NuvioCMessage112.makeText(context, context.getString(text), Toast.LENGTH_SHORT).show()
    fun hold(on: Boolean) {
        if (on && viewModel.controller.uiState.value.isPlaying) { paused[0] = true; viewModel.onEvent(PlayerEvent.OnSetPlaybackPaused(paused = true)) }
        else if (!on && paused[0]) { paused[0] = false; viewModel.onEvent(PlayerEvent.OnSetPlaybackPaused(paused = false)) }
    }
    fun listen(v: NuvioCVoice120) {
        hold(true)
        v.listening = true
        runCatching {
            recognizer.cancel()
            recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            })
        }.onFailure { v.listening = false; hold(false); say(R.string.search_voice_unavailable) }
    }
    val holder = remember { arrayOfNulls<NuvioCVoice120>(1) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) holder[0]?.let(::listen) else say(R.string.search_voice_mic_permission) }
    val voice = remember {
        NuvioCVoice120 { v ->
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) listen(v) else ask.launch(Manifest.permission.RECORD_AUDIO)
        }.also { holder[0] = it }
    }
    DisposableEffect(recognizer) {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
            override fun onError(error: Int) {
                voice.listening = false
                hold(false)
                when (error) {
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT -> Unit
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> say(R.string.search_voice_no_speech)
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> say(R.string.search_voice_mic_permission)
                    else -> say(R.string.search_voice_failed)
                }
            }
            override fun onResults(results: Bundle?) {
                voice.listening = false
                hold(false)
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().replace("\u200E", "").replace("\u200F", "").trim()
                if (text.isEmpty()) say(R.string.search_voice_no_speech) else heard(text)
            }
        })
        onDispose { hold(false); recognizer.setRecognitionListener(null); recognizer.destroy() }
    }
    return voice
}
