package com.atlassky.app.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.*
import java.util.Locale

/** Main-thread ownership. Each gesture starts at most one offline utterance. */
internal class VoiceController(private val context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var generation = 0
    var activity by mutableStateOf("")
        private set

    fun stop() {
        generation++
        main.removeCallbacksAndMessages(null)
        recognizer?.apply { cancel(); destroy() }
        recognizer = null
        tts?.apply { stop(); shutdown() }
        tts = null
        activity = ""
    }

    fun listen(onDraft: (String) -> Unit, status: (String) -> Unit) {
        stop()
        if (Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            status("Ditado local indisponível. Use um aparelho com Android 12+ e reconhecimento instalado.")
            return
        }
        val current = generation
        activity = "Ouvindo"
        fun finish(text: String?) {
            if (generation != current) return
            stop()
            if (text.isNullOrBlank()) status("Sem transcrição. Confira o microfone e o pacote local pt-BR.")
            else {
                onDraft(text)
                status("Revise a transcrição antes de enviar.")
            }
        }
        try {
            val engine = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            recognizer = engine
            engine.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    finish(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull())
                }
                override fun onError(error: Int) = finish(null)
                override fun onEndOfSpeech() {
                    if (generation == current) activity = "Transcrevendo"
                }
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            main.postDelayed({ finish(null) }, 30_000)
            engine.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            })
        } catch (_: RuntimeException) { finish(null) }
    }

    fun speak(text: String, status: (String) -> Unit) {
        stop()
        val current = generation
        activity = "Preparando voz"
        fun finish(error: Boolean) {
            if (generation != current) return
            stop()
            if (error) status("Não foi possível ler. Confira a voz local em português no Android.")
        }
        main.postDelayed({ finish(true) }, 360_000)
        try {
            tts = TextToSpeech(context) { code ->
                main.post {
                    if (generation != current) return@post
                    val engine = tts ?: return@post
                    val voice = if (code == TextToSpeech.SUCCESS) engine.voices?.firstOrNull {
                        it.locale == Locale.forLanguageTag("pt-BR") && !it.isNetworkConnectionRequired
                    } else null
                    if (voice == null || engine.setVoice(voice) != TextToSpeech.SUCCESS) {
                        finish(true)
                        return@post
                    }
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) {}
                        override fun onDone(id: String?) { main.post { finish(false) } }
                        @Deprecated("Android TTS callback")
                        override fun onError(id: String?) { main.post { finish(true) } }
                    })
                    activity = "Falando"
                    if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "atlas") == TextToSpeech.ERROR)
                        finish(true)
                }
            }
        } catch (_: RuntimeException) { finish(true) }
    }
}
