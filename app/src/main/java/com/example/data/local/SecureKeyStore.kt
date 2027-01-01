package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import com.example.data.network.GeminiLyricsHelper

/**
 * Encrypts and stores the admin's personal YouTube Data API v3 key locally on device
 * using Android Keystore (AES/GCM/NoPadding). Never hardcoded or transmitted to Supabase.
 */
class SecureKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveYouTubeApiKey(rawKey: String): Boolean {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            clearYouTubeApiKey()
            return true
        }
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherText = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            prefs.edit()
                .putString(KEY_YT_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_YT_DATA, Base64.encodeToString(cipherText, Base64.NO_WRAP))
                .apply()
            true
        }.getOrDefault(false)
    }

    fun loadYouTubeApiKey(): String {
        val ivB64 = prefs.getString(KEY_YT_IV, null) ?: return ""
        val dataB64 = prefs.getString(KEY_YT_DATA, null) ?: return ""
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(dataB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun hasYouTubeApiKey(): Boolean =
        !prefs.getString(KEY_YT_DATA, null).isNullOrBlank()

    fun clearYouTubeApiKey() {
        prefs.edit()
            .remove(KEY_YT_IV)
            .remove(KEY_YT_DATA)
            .apply()
    }

    fun saveGeminiApiKey(rawKey: String): Boolean {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            clearGeminiApiKey()
            return true
        }
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherText = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            prefs.edit()
                .putString(KEY_GEMINI_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_GEMINI_DATA, Base64.encodeToString(cipherText, Base64.NO_WRAP))
                .apply()
            true
        }.getOrDefault(false)
    }

    fun loadGeminiApiKey(): String {
        val ivB64 = prefs.getString(KEY_GEMINI_IV, null) ?: return ""
        val dataB64 = prefs.getString(KEY_GEMINI_DATA, null) ?: return ""
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(dataB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun hasGeminiApiKey(): Boolean =
        !prefs.getString(KEY_GEMINI_DATA, null).isNullOrBlank()

    fun clearGeminiApiKey() {
        prefs.edit()
            .remove(KEY_GEMINI_IV)
            .remove(KEY_GEMINI_DATA)
            .apply()
    }

    fun saveGeminiModelId(rawModelId: String): String {
        val normalized = GeminiLyricsHelper.normalizeModelId(rawModelId)
        prefs.edit()
            .putString(KEY_GEMINI_MODEL_ID, normalized)
            .apply()
        return normalized
    }

    fun loadGeminiModelId(): String {
        val saved = prefs.getString(KEY_GEMINI_MODEL_ID, null)
        return GeminiLyricsHelper.normalizeModelId(saved)
    }

    fun resetGeminiModelId(): String {
        prefs.edit().remove(KEY_GEMINI_MODEL_ID).apply()
        return GeminiLyricsHelper.DEFAULT_MODEL_ID
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "anasheed_yt_api_key_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_LENGTH = 128
        const val PREFS_NAME = "anasheed_secure_keys"
        const val KEY_YT_IV = "yt_api_key_iv"
        const val KEY_YT_DATA = "yt_api_key_data"
        const val KEY_GEMINI_IV = "gemini_api_key_iv"
        const val KEY_GEMINI_DATA = "gemini_api_key_data"
        const val KEY_GEMINI_MODEL_ID = "gemini_lyrics_model_id"
    }
}
