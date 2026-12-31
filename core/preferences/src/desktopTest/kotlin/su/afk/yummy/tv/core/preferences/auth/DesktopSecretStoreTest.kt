package su.afk.yummy.tv.core.preferences.auth

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopSecretStoreTest {
    private fun script(
        dir: File,
        body: String,
    ) = File(dir, "secret-tool").apply {
        writeText("#!/bin/sh\n$body\n")
        setExecutable(true)
    }

    @Test
    fun newerFallbackValueAndDeletionSurviveKeychainRecovery() {
        if (!File("/bin/sh").canExecute()) return
        val dir = Files.createTempDirectory("yummy-keychain-test").toFile()
        try {
            val tool = script(
                dir,
                """
                case "${'$'}1" in
                  lookup) echo b2xkLXRva2Vu; exit 0 ;;
                  store) cat >/dev/null; exit 2 ;;
                  clear) exit 2 ;;
                esac
                """.trimIndent(),
            )
            val secrets = File(dir, "secrets")
            fun store() = OsKeychainSecretStore(
                fallback = FileDesktopSecretStore(secrets),
                osName = "Linux",
                secretTool = tool.absolutePath,
            )
            assertEquals("old-token", store().read("token"))
            store().write("token", "new-token")
            assertEquals("new-token", store().read("token"))
            store().delete("token")
            assertNull(store().read("token"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun hungKeychainProcessIsBounded() {
        if (!File("/bin/sh").canExecute() || !File("/bin/sleep").canExecute()) return
        val dir = Files.createTempDirectory("yummy-keychain-timeout").toFile()
        try {
            val tool = script(dir, "exec /bin/sleep 15")
            val start = System.nanoTime()
            val store =
                OsKeychainSecretStore(
                    fallback = InMemoryDesktopSecretStore(),
                    osName = "Linux",
                    secretTool = tool.absolutePath,
                )
            assertNull(store.read("token"))
            assertTrue((System.nanoTime() - start) / 1_000_000_000 < 9)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun fallbackFileIsCreatedPrivateOnPosix() {
        val dir = Files.createTempDirectory("yummy-secret-permissions")
        try {
            if ("posix" !in dir.fileSystem.supportedFileAttributeViews()) return
            val file = dir.resolve("secrets")
            FileDesktopSecretStore(file.toFile()).write("token", "secret")
            val permissions = Files.getPosixFilePermissions(file)
            assertEquals(setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE), permissions)
            assertFalse(Files.readString(file).contains("secret"))
        } finally {
            dir.toFile().deleteRecursively()
        }
    }
}
