package com.glucoguard.mobile

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import com.glucoguard.shared.English
import com.glucoguard.shared.Language
import com.glucoguard.shared.Strings
import java.util.Locale

/**
 * Spoken alerts for patients who cannot read the screen easily.
 * Speaks in Irish when the phone has an Irish voice; otherwise it falls back to English
 * so the alert is never silent.
 */
class Speaker(context: Context) : TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context.applicationContext, this)
    private var ready = false
    private var pending: Pair<Language, (Strings) -> String>? = null

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (ready) {
            tts.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            tts.setSpeechRate(0.9f)
            pending?.let { (lang, text) -> speakNow(lang, text) }
        }
        pending = null
    }

    /** [text] builds the sentence from the strings of the language that will be spoken. */
    fun say(language: Language, text: (Strings) -> String) {
        if (!ready) {
            pending = language to text
            return
        }
        speakNow(language, text)
    }

    private fun speakNow(language: Language, text: (Strings) -> String) {
        val irishOk = language == Language.IRISH &&
            tts.setLanguage(Locale.forLanguageTag("ga-IE")) >= TextToSpeech.LANG_AVAILABLE
        val strings = if (irishOk) language.strings else English
        if (!irishOk) tts.setLanguage(Locale.UK)
        tts.speak(text(strings), TextToSpeech.QUEUE_FLUSH, null, "glucoguard")
    }
}
