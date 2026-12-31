package su.afk.yummy.tv.core.preferences.auth

import java.nio.file.Files
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

class WindowsDpapiSecretStoreTest {
    private object TestProtector : SecretProtector {
        override fun protect(value: ByteArray) = value.map { (it.toInt() xor 0x5a).toByte() }.toByteArray()
        override fun unprotect(value: ByteArray) = protect(value)
    }

    @Test
    fun migratesEveryLegacyEntryAndPreservesTombstones() {
        val dir = Files.createTempDirectory("yummy-dpapi")
        try {
            val file = dir.resolve("secrets").toFile()
            val legacy = FileDesktopSecretStore(file)
            legacy.write("token", "old-token")
            legacy.write("sessions", "saved-sessions")
            legacy.write("prefix", "dpapi:v1:legacy-plaintext")
            legacy.write("__pending_keychain_token", "1")
            val secured = WindowsDpapiSecretStore(file, TestProtector)
            assertEquals("old-token", secured.read("token"))
            assertEquals("saved-sessions", secured.read("sessions"))
            assertEquals("dpapi:v1:legacy-plaintext", secured.read("prefix"))
            assertEquals("1", secured.read("__pending_keychain_token"))
            assertFalse(file.readText().contains(Base64.getEncoder().encodeToString("old-token".toByteArray())))
            assertFalse(file.readText().contains(Base64.getEncoder().encodeToString("saved-sessions".toByteArray())))
            secured.write("token", "new-token")
            assertEquals("new-token", WindowsDpapiSecretStore(file, TestProtector).read("token"))
            secured.delete("token")
            assertNull(secured.read("token"))
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun failedMigrationDoesNotOverwriteOldFile() {
        val dir = Files.createTempDirectory("yummy-dpapi-failure")
        try {
            val file = dir.resolve("secrets").toFile()
            FileDesktopSecretStore(file).write("token", "old-token")
            val before = file.readBytes()
            val fail = object : SecretProtector {
                override fun protect(value: ByteArray): ByteArray = error("unavailable")
                override fun unprotect(value: ByteArray): ByteArray = error("unavailable")
            }
            assertFailsWith<IllegalStateException> { WindowsDpapiSecretStore(file, fail) }
            assertContentEquals(before, file.readBytes())
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun nativeDpapiRoundTripOnWindows() {
        if (!System.getProperty("os.name").startsWith("Windows", ignoreCase = true)) return
        val dir = Files.createTempDirectory("yummy-dpapi-native")
        try {
            val file = dir.resolve("secrets").toFile()
            val store = WindowsDpapiSecretStore(file)
            store.write("token", "example-token")
            assertEquals("example-token", WindowsDpapiSecretStore(file).read("token"))
            assertFalse(file.readText().contains(Base64.getEncoder().encodeToString("example-token".toByteArray())))
        } finally {
            dir.toFile().deleteRecursively()
        }
    }
}
