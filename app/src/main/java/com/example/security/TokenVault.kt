package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.model.SocialPlatform
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and stores OAuth bearer tokens locally using Android Keystore AES-256-GCM.
 * Never persists raw tokens or social passwords in Firestore.
 */
class TokenVault(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val pendingStates = ConcurrentHashMap<String, OAuthSessionState>()

    data class OAuthSessionState(
        val state: String,
        val codeVerifier: String,
        val codeChallenge: String,
        val platform: SocialPlatform,
        val createdAtMillis: Long
    )

    fun createOAuthState(platform: SocialPlatform): OAuthSessionState {
        val random = SecureRandom()
        val stateBytes = ByteArray(24).also { random.nextBytes(it) }
        val verifierBytes = ByteArray(32).also { random.nextBytes(it) }

        val state = Base64.encodeToString(stateBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val verifier = Base64.encodeToString(verifierBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val challengeHash = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(challengeHash, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        val session = OAuthSessionState(
            state = state,
            codeVerifier = verifier,
            codeChallenge = challenge,
            platform = platform,
            createdAtMillis = System.currentTimeMillis()
        )
        pendingStates[state] = session
        return session
    }

    fun validateOAuthState(state: String, platform: SocialPlatform, maxAgeMillis: Long = 600_000L): Boolean {
        val saved = pendingStates[state] ?: return false
        val notExpired = (System.currentTimeMillis() - saved.createdAtMillis) <= maxAgeMillis
        val valid = saved.platform == platform && notExpired
        if (valid) pendingStates.remove(state)
        return valid
    }

    fun saveEncryptedToken(userId: String, platform: SocialPlatform, rawToken: String) {
        if (rawToken.isBlank()) {
            clearToken(userId, platform)
            return
        }
        val cipherPayload = encryptString(rawToken.trim())
        prefs.edit().putString(tokenKey(userId, platform), cipherPayload).apply()
    }

    fun readDecryptedToken(userId: String, platform: SocialPlatform): String? {
        val stored = prefs.getString(tokenKey(userId, platform), null) ?: return null
        return runCatching { decryptString(stored) }.getOrNull()
    }

    fun hasToken(userId: String, platform: SocialPlatform): Boolean =
        !readDecryptedToken(userId, platform).isNullOrBlank()

    fun clearToken(userId: String, platform: SocialPlatform) {
        prefs.edit().remove(tokenKey(userId, platform)).apply()
    }

    private fun tokenKey(userId: String, platform: SocialPlatform): String =
        "oauth_token_${userId}_${platform.name}"

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    internal fun encryptString(plaintext: String): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        return "$ivB64:$ctB64"
    }

    internal fun decryptString(payload: String): String {
        val parts = payload.split(":")
        require(parts.size == 2) { "Invalid encrypted token payload" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private companion object {
        const val PREFS_NAME = "piko_secure_token_vault"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "piko_oauth_token_aes_key"
        const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
