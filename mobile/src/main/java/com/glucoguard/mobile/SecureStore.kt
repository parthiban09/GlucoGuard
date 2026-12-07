package com.glucoguard.mobile

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec

/**
 * Key-value storage where every value is encrypted with AES-256-GCM.
 *
 * The key lives in the Android Keystore: it is generated inside secure hardware
 * (StrongBox when the phone has it, otherwise the TEE), can never be exported, and
 * is useless on any other device. Copying the app's files off the phone gives only
 * ciphertext. GCM also detects tampering: a modified value fails to decrypt.
 */
class SecureStore(context: Context, fileName: String) {

    private val prefs = context.getSharedPreferences(fileName, Context.MODE_PRIVATE)
    private val key: SecretKey by lazy { loadOrCreateKey() }

    fun getString(name: String): String? = prefs.getString(name, null)?.let(::decrypt)

    fun putString(name: String, value: String) {
        prefs.edit().putString(name, encrypt(value)).apply()
    }

    /** True when the key lives in StrongBox or the TEE (it can never leave the chip). */
    fun isHardwareBacked(): Boolean = runCatching {
        val info = SecretKeyFactory.getInstance(key.algorithm, KEYSTORE).getKeySpec(key, KeyInfo::class.java) as KeyInfo
        info.securityLevel == KeyProperties.SECURITY_LEVEL_STRONGBOX ||
            info.securityLevel == KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT
    }.getOrDefault(false)

    /** Encrypts and decrypts a random value to prove the key and cipher work. */
    fun selfTest(): Boolean = runCatching {
        val probe = java.util.UUID.randomUUID().toString()
        decrypt(encrypt(probe)) == probe
    }.getOrDefault(false)

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key) // Keystore picks a fresh random IV every time
        val sealed = cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(sealed, Base64.NO_WRAP)
    }

    /** Returns null if the value was tampered with or the key is gone. */
    private fun decrypt(stored: String): String? = runCatching {
        val bytes = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
    }.getOrNull()

    private fun loadOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        fun generate(strongBox: Boolean): SecretKey {
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .setIsStrongBoxBacked(strongBox)
                .build()
            return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
                .apply { init(spec) }
                .generateKey()
        }
        return runCatching { generate(strongBox = true) }.getOrElse { generate(strongBox = false) }
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "glucoguard_patient_data_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
