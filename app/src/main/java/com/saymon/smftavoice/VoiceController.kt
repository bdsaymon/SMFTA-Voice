package com.saymon.smftavoice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

interface VoiceCallbacks {
    fun onListeningStarted()
    fun onPartialTranscript(text: String)
    fun onFinalTranscript(text: String)
    fun onRmsChanged(rmsdB: Float)
    fun onSpeechError(messageBn: String)
    fun onSpeakingStateChanged(speaking: Boolean)
    fun onTtsStatusChanged(ready: Boolean, detailBn: String)
}

/**
 * Manages Android SpeechRecognizer (STT) and TextToSpeech (TTS) on the main looper.
 * - Supports bn-BD and en-US STT with partial transcripts and live amplitude feedback.
 * - Supports queued sentence TTS with automatic Bangla/English detection and Male/Female voice selection.
 * - Reports honest Bangla error messages when STT/TTS fails or lacks voices.
 */
class VoiceController(
    context: Context,
    private val callbacks: VoiceCallbacks
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null

    @Volatile
    private var ttsReady = false
    @Volatile
    private var preferredGender: VoiceGender = VoiceGender.FEMALE
    @Volatile
    private var ttsEnabled: Boolean = true
    private val activeUtterances = AtomicInteger(0)

    init {
        initTts()
    }

    private fun initTts() {
        mainHandler.post {
            textToSpeech = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            activeUtterances.incrementAndGet()
                            mainHandler.post { callbacks.onSpeakingStateChanged(true) }
                        }

                        override fun onDone(utteranceId: String?) {
                            if (activeUtterances.decrementAndGet() <= 0) {
                                activeUtterances.set(0)
                                mainHandler.post { callbacks.onSpeakingStateChanged(false) }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (activeUtterances.decrementAndGet() <= 0) {
                                activeUtterances.set(0)
                                mainHandler.post {
                                    callbacks.onSpeakingStateChanged(false)
                                    callbacks.onTtsStatusChanged(
                                        true,
                                        "TTS দিয়ে উত্তর পড়তে সমস্যা হয়েছে। ফোনের TTS engine যাচাই করুন।"
                                    )
                                }
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (activeUtterances.decrementAndGet() <= 0) {
                                activeUtterances.set(0)
                                mainHandler.post {
                                    callbacks.onSpeakingStateChanged(false)
                                    callbacks.onTtsStatusChanged(
                                        true,
                                        "TTS ত্রুটি (code $errorCode)। ফোনের Speech Services যাচাই করুন।"
                                    )
                                }
                            }
                        }
                    })
                    val voiceInfo = inspectAvailableVoicesSummary(preferredGender)
                    callbacks.onTtsStatusChanged(true, voiceInfo)
                } else {
                    ttsReady = false
                    callbacks.onTtsStatusChanged(
                        false,
                        "ফোনে Text-to-Speech চালু হয়নি। Settings → Accessibility → Text-to-speech যাচাই করুন।"
                    )
                }
            }
        }
    }

    fun updateTtsConfig(enabled: Boolean, gender: VoiceGender) {
        ttsEnabled = enabled
        preferredGender = gender
        if (!enabled) {
            stopSpeaking()
        } else if (ttsReady) {
            callbacks.onTtsStatusChanged(true, inspectAvailableVoicesSummary(gender))
        }
    }

    fun startListening(languageTag: String) {
        mainHandler.post {
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                callbacks.onSpeechError("এই ফোনে Google Speech Recognition service পাওয়া যায়নি।")
                return@post
            }

            destroyRecognizerInternal()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    callbacks.onListeningStarted()
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    callbacks.onRmsChanged(rmsdB)
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onError(error: Int) {
                    val message = mapSpeechErrorToBangla(error)
                    callbacks.onSpeechError(message)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    if (best.isNotEmpty()) {
                        callbacks.onFinalTranscript(best)
                    } else {
                        callbacks.onSpeechError("কোনো কথা বুঝতে পারিনি। আবার পরিষ্কার করে বলুন।")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull()?.trim().orEmpty()
                    if (partial.isNotEmpty()) {
                        callbacks.onPartialTranscript(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            runCatching {
                recognizer.startListening(intent)
            }.onFailure {
                callbacks.onSpeechError("Microphone চালু করা যায়নি। Mic permission যাচাই করুন।")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            }
        }
    }

    fun speak(text: String, flush: Boolean = false) {
        if (!ttsEnabled) return
        val cleaned = sanitizeForSpeech(text)
        if (cleaned.isEmpty()) return

        mainHandler.post {
            val tts = textToSpeech
            if (tts == null || !ttsReady) {
                callbacks.onTtsStatusChanged(
                    false,
                    "TTS এখনো প্রস্তুত নয়। উত্তর স্ক্রিনে দেখা যাচ্ছে।"
                )
                return@post
            }

            val locale = detectSentenceLocale(cleaned)
            applyVoiceForLocale(tts, locale, preferredGender)

            val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            if (flush) activeUtterances.set(0)
            tts.speak(cleaned, queueMode, null, UUID.randomUUID().toString())
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            activeUtterances.set(0)
            runCatching { textToSpeech?.stop() }
            callbacks.onSpeakingStateChanged(false)
        }
    }

    fun stopAll() {
        stopListening()
        stopSpeaking()
    }

    fun release() {
        mainHandler.post {
            destroyRecognizerInternal()
            runCatching {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
            }
            textToSpeech = null
            ttsReady = false
        }
    }

    private fun destroyRecognizerInternal() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun applyVoiceForLocale(tts: TextToSpeech, locale: Locale, gender: VoiceGender) {
        val voices = runCatching { tts.voices }.getOrNull().orEmpty()
        val matchingLangVoices = voices.filter { voice ->
            !voice.isNetworkConnectionRequired &&
                voice.locale.language.equals(locale.language, ignoreCase = true)
        }.ifEmpty {
            voices.filter { it.locale.language.equals(locale.language, ignoreCase = true) }
        }

        val chosen = pickVoiceByGender(matchingLangVoices, gender)
        if (chosen != null) {
            tts.voice = chosen
        } else {
            val res = tts.setLanguage(locale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.US)
            }
        }
    }

    private fun pickVoiceByGender(voices: List<Voice>, gender: VoiceGender): Voice? {
        if (voices.isEmpty()) return null
        val maleTokens = listOf("male", "bn-bd-x-ban", "bn-in-x-bnf", "en-us-x-iom", "en-us-x-tpd", "man", "#male")
        val femaleTokens = listOf("female", "bn-bd-x-bna", "bn-in-x-bnx", "en-us-x-sfg", "en-us-x-tpf", "woman", "#female")
        val preferredTokens = if (gender == VoiceGender.MALE) maleTokens else femaleTokens
        val excludedTokens = if (gender == VoiceGender.MALE) femaleTokens else maleTokens

        val directMatch = voices.firstOrNull { voice ->
            val name = voice.name.lowercase(Locale.ROOT)
            val features = voice.features.joinToString(" ").lowercase(Locale.ROOT)
            preferredTokens.any { name.contains(it) || features.contains(it) } &&
                excludedTokens.none { name.contains(it) }
        }
        return directMatch ?: voices.firstOrNull()
    }

    private fun inspectAvailableVoicesSummary(gender: VoiceGender): String {
        val tts = textToSpeech ?: return "TTS প্রস্তুত নয়"
        val voices = runCatching { tts.voices }.getOrNull().orEmpty()
        val bnCount = voices.count { it.locale.language.equals("bn", ignoreCase = true) }
        val enCount = voices.count { it.locale.language.equals("en", ignoreCase = true) }
        return if (bnCount == 0) {
            "TTS প্রস্তুত (English: ${enCount}টি voice; ফোনে Bangla TTS voice install নেই)"
        } else {
            "TTS প্রস্তুত (Bangla: ${bnCount}টি, English: ${enCount}টি voice; পছন্দ: ${gender.labelBn})"
        }
    }

    private fun detectSentenceLocale(text: String): Locale {
        val hasBanglaChar = text.any { it in '\u0980'..'\u09FF' }
        return if (hasBanglaChar) Locale("bn", "BD") else Locale.US
    }

    private fun sanitizeForSpeech(text: String): String =
        text.replace(Regex("[*_`#~]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun mapSpeechErrorToBangla(errorCode: Int): String = when (errorCode) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio রেকর্ড করতে সমস্যা হয়েছে।"
        SpeechRecognizer.ERROR_CLIENT -> "Voice শুনতে বাধা এসেছে।"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission দেওয়া নেই। Permissions tab থেকে চালু করুন।"
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Speech recognition-এর জন্য internet সংযোগ পাওয়া যায়নি। নিচে লিখে command দিন।"
        SpeechRecognizer.ERROR_NO_MATCH -> "কথা স্পষ্ট বোঝা যায়নি। আবার চেষ্টা করুন।"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer এখন ব্যস্ত। এক সেকেন্ড পর আবার চেষ্টা করুন।"
        SpeechRecognizer.ERROR_SERVER -> "Google Speech server থেকে সাড়া মেলেনি।"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কোনো কথা শোনা যায়নি। আবার বলুন।"
        else -> "Voice input ত্রুটি (code $errorCode)। আবার চেষ্টা করুন।"
    }
}
