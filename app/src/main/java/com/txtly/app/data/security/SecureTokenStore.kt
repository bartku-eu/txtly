package com.txtly.app.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypts the GitHub token with an AES-GCM key kept in Android Keystore. */
object SecureTokenStore {
    private const val KEY_ALIAS = "txtly_github_token_key"
    private const val SECURE_PREFS = "secure_tokens"
    private const val SECURE_KEY = "github_token_enc"
    private const val LEGACY_PREFS = "settings"
    private const val LEGACY_KEY = "github_token"

    fun getToken(context: Context): String? {
        val securePrefs = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
        val stored = securePrefs.getString(SECURE_KEY, null)
        if (!stored.isNullOrBlank()) {
            decrypt(stored)?.let { return it }
            // Corrupted entry: drop it and try legacy fallback.
            securePrefs.edit().remove(SECURE_KEY).apply()
        }
        val legacyPrefs = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
        val legacy = legacyPrefs.getString(LEGACY_KEY, null)
        if (!legacy.isNullOrBlank()) {
            if (saveTokenChecked(context, legacy)) {
                legacyPrefs.edit().remove(LEGACY_KEY).apply()
            }
            return legacy
        }
        return null
    }

    fun saveToken(context: Context, token: String?) {
        saveTokenChecked(context, token)
    }

    /** Saves the token only after a successful encrypt/decrypt round-trip. */
    fun saveTokenChecked(context: Context, token: String?): Boolean {
        val securePrefs = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
        val legacyPrefs = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
        if (token.isNullOrBlank()) {
            securePrefs.edit().remove(SECURE_KEY).apply()
            legacyPrefs.edit().remove(LEGACY_KEY).apply()
            return true
        }
        val encrypted = encrypt(token) ?: return false
        if (decrypt(encrypted) != token) return false
        securePrefs.edit().putString(SECURE_KEY, encrypted).apply()
        legacyPrefs.edit().remove(LEGACY_KEY).apply()
        return true
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(value: String): String? = try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val encB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        "$ivB64:$encB64"
    } catch (_: Exception) {
        null
    }

    private fun decrypt(value: String): String? = try {
        val parts = value.split(":", limit = 2)
        if (parts.size != 2) null
        else {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        }
    } catch (_: Exception) {
        null
    }
}
