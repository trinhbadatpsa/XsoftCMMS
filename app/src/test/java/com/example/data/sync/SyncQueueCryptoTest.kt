package com.example.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SyncQueueCryptoTest {

    private fun testKey(): SecretKey {
        val gen = KeyGenerator.getInstance("AES")
        gen.init(256)
        return gen.generateKey()
    }

    @Test
    fun encryptedRoundTrip_hidesPlaintextOnDiskAndDecryptsCleanly() {
        val dir = Files.createTempDirectory("sync-crypto").toFile()
        val file = File(dir, "xsoft_sync_ops.json")
        val key = testKey()
        val crypto = SyncQueueCrypto(encryptedProvider = { true }, secretKeyProvider = { key })
        val secretJson = """[{"collection":"workOrders","docId":"wo_1","payload":{"assigneeName":"Nguyen Van A"}}]"""

        crypto.writeText(file, secretJson)
        val rawOnDisk = file.readText(Charsets.UTF_8)
        assertTrue(rawOnDisk.startsWith(SyncQueueCrypto.ENVELOPE_PREFIX))
        assertFalse(rawOnDisk.contains("Nguyen Van A"))
        assertEquals(secretJson, crypto.readText(file))
    }

    @Test
    fun plaintextModeAndLegacyMigration_workSeamlessly() {
        val dir = Files.createTempDirectory("sync-crypto-legacy").toFile()
        val file = File(dir, "xsoft_sync_ops.json")
        val key = testKey()
        val plain = """[{"id":"legacy-1"}]"""

        // Written in plaintext when flag is off
        val plainCrypto = SyncQueueCrypto(encryptedProvider = { false }, secretKeyProvider = { key })
        plainCrypto.writeText(file, plain)
        assertEquals(plain, file.readText(Charsets.UTF_8))

        // Still readable when flag is later turned on (migration)
        val encCrypto = SyncQueueCrypto(encryptedProvider = { true }, secretKeyProvider = { key })
        assertEquals(plain, encCrypto.readText(file))
    }

    @Test
    fun readText_missingFile_returnsEmptyString() {
        val dir = Files.createTempDirectory("sync-crypto-missing").toFile()
        val file = File(dir, "does_not_exist.json")
        val crypto = SyncQueueCrypto(encryptedProvider = { true }, secretKeyProvider = { testKey() })
        assertEquals("", crypto.readText(file))
    }

    @Test(expected = IllegalArgumentException::class)
    fun readText_malformedEnvelopeMissingColon_throws() {
        val dir = Files.createTempDirectory("sync-crypto-bad").toFile()
        val file = File(dir, "bad.json")
        file.writeText("${SyncQueueCrypto.ENVELOPE_PREFIX}no-separator-here", Charsets.UTF_8)
        val crypto = SyncQueueCrypto(encryptedProvider = { true }, secretKeyProvider = { testKey() })
        crypto.readText(file)
    }

    @Test(expected = Exception::class)
    fun readText_wrongKey_throwsDecryptionError() {
        val dir = Files.createTempDirectory("sync-crypto-wrongkey").toFile()
        val file = File(dir, "ops.json")
        val writer = SyncQueueCrypto(encryptedProvider = { true }, secretKeyProvider = { testKey() })
        writer.writeText(file, """[{"id":"secret"}]""")

        val reader = SyncQueueCrypto(encryptedProvider = { true }, secretKeyProvider = { testKey() })
        reader.readText(file)
    }
}
