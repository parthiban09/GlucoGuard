package com.glucoguard.mobile

import android.content.Context
import com.glucoguard.shared.FastingMode
import com.glucoguard.shared.Language
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EmergencyContact(val name: String, val phone: String)

/** Patient name, family contacts and language. Everything is encrypted on disk. */
class ContactsStore(context: Context) {

    val store = SecureStore(context, "glucoguard_secure")

    init {
        migrateOldPlainTextFile(context)
    }

    private val _contacts = MutableStateFlow(parse(store.getString(KEY_CONTACTS)))
    val contacts: StateFlow<List<EmergencyContact>> = _contacts.asStateFlow()

    private val _patientName = MutableStateFlow(store.getString(KEY_NAME).orEmpty())
    val patientName: StateFlow<String> = _patientName.asStateFlow()

    private val _language = MutableStateFlow(Language.fromCode(store.getString(KEY_LANGUAGE)))
    val language: StateFlow<Language> = _language.asStateFlow()

    /** Spoken alerts on or off (on by default). */
    private val _voice = MutableStateFlow(store.getString(KEY_VOICE) != "0")
    val voice: StateFlow<Boolean> = _voice.asStateFlow()

    private val _fasting = MutableStateFlow(FastingMode.fromCode(store.getString(KEY_FASTING)))
    val fasting: StateFlow<FastingMode> = _fasting.asStateFlow()

    fun setVoice(on: Boolean) {
        _voice.value = on
        store.putString(KEY_VOICE, if (on) "1" else "0")
    }

    fun setFasting(mode: FastingMode) {
        _fasting.value = mode
        store.putString(KEY_FASTING, mode.code)
    }

    fun setPatientName(name: String) {
        val clean = name.take(MAX_NAME)
        _patientName.value = clean
        store.putString(KEY_NAME, clean)
    }

    fun setLanguage(language: Language) {
        _language.value = language
        store.putString(KEY_LANGUAGE, language.code)
    }

    fun add(contact: EmergencyContact) = save(_contacts.value + contact)

    fun remove(contact: EmergencyContact) = save(_contacts.value - contact)

    private fun save(list: List<EmergencyContact>) {
        _contacts.value = list
        store.putString(KEY_CONTACTS, list.joinToString("\n") { "${clean(it.name)}|${it.phone}" })
    }

    private fun clean(text: String) = text.replace("|", " ").replace("\n", " ").take(MAX_NAME)

    private fun parse(raw: String?): List<EmergencyContact> =
        raw.orEmpty().lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size == 2 && parts[1].isNotBlank()) EmergencyContact(parts[0], parts[1]) else null
        }

    /** Earlier versions stored contacts unencrypted in "sos": move them across and delete the old file. */
    private fun migrateOldPlainTextFile(context: Context) {
        val old = context.getSharedPreferences("sos", Context.MODE_PRIVATE)
        if (old.all.isEmpty()) return
        old.getString("contacts", null)?.let { store.putString(KEY_CONTACTS, it) }
        old.getString("patient_name", null)?.let { store.putString(KEY_NAME, it) }
        old.edit().clear().commit()
        context.deleteSharedPreferences("sos")
    }

    private companion object {
        const val KEY_CONTACTS = "contacts"
        const val KEY_NAME = "patient_name"
        const val KEY_LANGUAGE = "language"
        const val KEY_VOICE = "voice"
        const val KEY_FASTING = "fasting"
        const val MAX_NAME = 60
    }
}
