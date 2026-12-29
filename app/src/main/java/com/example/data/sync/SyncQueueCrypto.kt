package com.example.data.sync

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.iot.FeatureFlags
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Optional AES-256-GCM envelope wrapper for `xsoft_sync_ops.json` (MASVS-STORAGE, Task A9).
 * Avoids deprecated `androidx.security:security-crypto` alpha dependency by using
 * platform AndroidKeyStore AES-GCM directly (zero extra dependencies).
 *
 * When [encryptedProvider] returns false (default), writes plaintext JSON for backwards compatibility.
 * When enabled, reads both encrypted envelopes (`ENC:v1:...`) and legacy plaintext JSON seamlessly.
 */
class SyncQueueCrypto(
    private val encryptedProvider: () -> Boolean = { FeatureFlags.SYNC_QUEUE_ENCRYPTED },
    private val secretKeyProvider: () -> SecretKey = { getOrCreateKeystoreKey() },
) {
    fun writeText(file: File, plainText: String) {
        if (!encryptedProvider()) {
            file.writeText(plainText, Charsets.UTF_8)
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKeyProvider())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val encodedIv = Base64.encodeToString(iv, Base64.NO_WRAP)
        val encodedData = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        file.writeText("$ENVELOPE_PREFIX$encodedIv:$encodedData", Charsets.UTF_8)
    }

    fun readText(file: File): String {
        if (!file.exists()) return ""
        val raw = file.readText(Charsets.UTF_8)
        if (!raw.startsWith(ENVELOPE_PREFIX)) {
            // Backwards-compatible read of legacy plaintext queue JSON
            return raw
        }
        val payload = raw.removePrefix(ENVELOPE_PREFIX)
        val parts = payload.split(":", limit = 2)
        require(parts.size == 2) { "Corrupted encrypted sync queue envelope" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKeyProvider(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    companion object {
        const val ENVELOPE_PREFIX = "ENC:v1:"
        private const val KEY_ALIAS = "xsoft_sync_queue_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        private fun getOrCreateKeystoreKey(): SecretKey {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            gen.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
            return gen.generateKey()
        }
    }
}
