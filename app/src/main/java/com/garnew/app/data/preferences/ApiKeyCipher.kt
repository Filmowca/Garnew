package com.garnew.app.data.preferences

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure-Kotlin sanitizer & safe diagnostic masker for Garmin Personal API keys.
 * Strips whitespace, CR/LF line breaks, accidental quotes, and repeated auth prefixes
 * (`Authorization:`, `ApiKey `, `Bearer `).
 */
object ApiTokenSanitizer {

    private val LEADING_PREFIX_REGEX = Regex(
        pattern = "^(?:authorization\\s*:\\s*|apikey\\s+|bearer\\s+)+",
        option = RegexOption.IGNORE_CASE
    )

    fun sanitize(raw: String): String {
        var cleaned = raw
            .replace("\r", "")
            .replace("\n", "")
            .replace("\t", "")
            .trim()
        if (cleaned.isEmpty()) return ""

        // Iteratively strip surrounding quotes and accidental auth prefixes in any nesting order
        // (e.g. `Authorization: Bearer "GCDC_..."` or `"ApiKey GCDC_..."`)
        var prev: String
        do {
            prev = cleaned
            if (cleaned.length >= 2 &&
                ((cleaned.startsWith('"') && cleaned.endsWith('"')) ||
                    (cleaned.startsWith('\'') && cleaned.endsWith('\'')))
            ) {
                cleaned = cleaned.substring(1, cleaned.length - 1).trim()
            }
            cleaned = cleaned.replace(LEADING_PREFIX_REGEX, "").trim()
        } while (cleaned != prev && cleaned.isNotEmpty())

        // Strip any inner CR/LF or spaces that could break HTTP headers
        return cleaned.filterNot { it == '\r' || it == '\n' }
    }

    /**
     * Returns true if the token already looks like a 3-segment JWT (`eyJ... . ... . ...`).
     */
    fun looksLikeJwt(token: String): Boolean {
        val clean = sanitize(token)
        val parts = clean.split('.')
        return parts.size == 3 && parts.all { it.length >= 8 } && clean.startsWith("eyJ")
    }

    /**
     * Never exposes the full token — returns only length and safe 4-char prefix/suffix preview.
     */
    fun maskForDiagnostics(token: String): String {
        val clean = sanitize(token)
        if (clean.isEmpty()) return "empty (0)"
        val len = clean.length
        return if (len <= 10) {
            "len=$len (${clean.take(2)}***)"
        } else {
            "len=$len (${clean.take(4)}...${clean.takeLast(4)})"
        }
    }
}

/**
 * Encrypts and decrypts the Garmin Personal API key using AES-256-GCM stored exclusively
 * in Android Keystore. Uses standard `java.util.Base64` (Android API 26+) so cryptographic
 * round-trips are also directly unit-testable on the JVM.
 */
@Singleton
class ApiKeyCipher @Inject constructor() {

    private companion object {
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS = "garnew_garmin_api_token_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
        const val IV_SEPARATOR = ":"
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )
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

    fun encrypt(plainText: String): String {
        val sanitized = ApiTokenSanitizer.sanitize(plainText)
        if (sanitized.isBlank()) return ""
        return runCatching { encryptWithKey(sanitized, getOrCreateKey()) }.getOrDefault("")
    }

    fun decrypt(cipherText: String): String {
        if (cipherText.isBlank()) return ""
        return runCatching { decryptWithKey(cipherText, getOrCreateKey()) }.getOrDefault("")
    }

    internal fun encryptWithKey(plainText: String, key: SecretKey): String {
        val sanitized = ApiTokenSanitizer.sanitize(plainText)
        if (sanitized.isBlank()) return ""
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = Base64.getEncoder().encodeToString(cipher.iv)
        val encrypted = Base64.getEncoder().encodeToString(
            cipher.doFinal(sanitized.toByteArray(Charsets.UTF_8))
        )
        return "$iv$IV_SEPARATOR$encrypted"
    }

    internal fun decryptWithKey(cipherText: String, key: SecretKey): String {
        if (cipherText.isBlank()) return ""
        val parts = cipherText.split(IV_SEPARATOR)
        if (parts.size != 2) return ""
        val iv = Base64.getDecoder().decode(parts[0])
        val encrypted = Base64.getDecoder().decode(parts[1])
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plain = String(cipher.doFinal(encrypted), Charsets.UTF_8)
        return ApiTokenSanitizer.sanitize(plain)
    }
}
