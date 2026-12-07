package com.glucoguard.wear

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import com.glucoguard.shared.English
import com.glucoguard.shared.Language
import com.glucoguard.shared.Strings
import java.util.Locale

/**
 * Spoken alerts on the watch, for patients who cannot read the small screen easily.
 * Uses Irish when the watch has an Irish voice, otherwise English so an alert is never silent.
 */
object WatchSpeaker {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: Pair<Language, (Strings) -> String>? = null

    fun say(context: Context, text: (Strings) -> String) {
        if (!WatchState.voice.value) return
        val language = WatchState.language.value
        if (tts == null) {
            pending = language to text
            tts = TextToSpeech(context.applicationContext) { status ->
                ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    tts?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    tts?.setSpeechRate(0.9f)
                    pending?.let { (lang, t) -> speakNow(lang, t) }
                }
                pending = null
            }
            return
        }
        if (!ready) {
            pending = language to text
            return
        }
        speakNow(language, text)
    }

    private fun speakNow(language: Language, text: (Strings) -> String) {
        val engine = tts ?: return
        val irishOk = language == Language.IRISH &&
            engine.setLanguage(Locale.forLanguageTag("ga-IE")) >= TextToSpeech.LANG_AVAILABLE
        if (!irishOk) engine.setLanguage(Locale.UK)
        val strings = if (irishOk) language.strings else English
        engine.speak(text(strings), TextToSpeech.QUEUE_FLUSH, null, "glucoguard")
    }
}
