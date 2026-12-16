package su.afk.yummy.tv.core.preferences.auth

import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.util.Base64
import java.util.Locale
import java.util.Properties
import java.util.concurrent.TimeUnit

/**
 * Платформенное хранилище секретов Desktop (токены авторизации, API-токены).
 * На macOS использует системный Keychain (`security`), на Linux — `secret-tool`,
 * при недоступности системной связки ключей понижается до файла с правами владельца (`0600`).
 */
interface DesktopSecretStore {
    val storageMode: TokenStorageMode

    fun read(account: String): String?

    fun write(account: String, value: String)

    fun delete(account: String)
}

/** Хранилище в памяти для тестов. */
class InMemoryDesktopSecretStore(
    override val storageMode: TokenStorageMode = TokenStorageMode.KEYSTORE,
) : DesktopSecretStore {
    private val map = LinkedHashMap<String, String>()

    @Synchronized
    override fun read(account: String): String? = map[account]

    @Synchronized
    override fun write(account: String, value: String) {
        map[account] = value
    }

    @Synchronized
    override fun delete(account: String) {
        map.remove(account)
    }
}

/** Файловый фолбэк с правами доступа только для владельца (`0600`). */
class FileDesktopSecretStore(
    private val file: File = defaultDesktopSecretsFile(),
) : DesktopSecretStore {
    override val storageMode: TokenStorageMode = TokenStorageMode.FALLBACK

    @Synchronized
    override fun read(account: String): String? {
        val props = loadProperties()
        val encoded = props.getProperty(account) ?: return null
        return runCatching { String(Base64.getDecoder().decode(encoded), Charsets.UTF_8) }.getOrNull()
    }

    @Synchronized
    override fun write(account: String, value: String) {
        val props = loadProperties()
        props.setProperty(account, Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8)))
        saveProperties(props)
    }

    @Synchronized
    override fun delete(account: String) {
        val props = loadProperties()
        if (props.remove(account) != null) {
            saveProperties(props)
        }
    }

    private fun loadProperties(): Properties {
        val props = Properties()
        if (file.isFile) {
            runCatching { file.inputStream().use(props::load) }
        }
        return props
    }

    private fun saveProperties(props: Properties) {
        file.parentFile?.mkdirs()
        file.outputStream().use { props.store(it, null) }
        restrictToOwner(file)
    }

    companion object {
        fun defaultDesktopSecretsFile(): File {
            val dir = File(System.getProperty("user.home"), ".yummytv").apply { mkdirs() }
            return File(dir, ".secrets")
        }

        private fun restrictToOwner(file: File) {
            runCatching {
                Files.setPosixFilePermissions(
                    file.toPath(),
                    setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE),
                )
            }.onFailure {
                file.setReadable(false, false)
                file.setWritable(false, false)
                file.setReadable(true, true)
                file.setWritable(true, true)
            }
        }
    }
}

/**
 * Обёртка над системной связкой ключей ОС.
 * Секреты кодируются в Base64 и передаются в `security -i` / `secret-tool` через stdin,
 * чтобы не попадать в аргументы командной строки (`ps`).
 */
class OsKeychainSecretStore(
    private val serviceName: String = DEFAULT_SERVICE_NAME,
    private val fallback: DesktopSecretStore = FileDesktopSecretStore(),
    private val osName: String = System.getProperty("os.name").orEmpty(),
) : DesktopSecretStore {

    private enum class Backend { MACOS_KEYCHAIN, LINUX_SECRET_TOOL, FALLBACK }

    private val backend: Backend = detectBackend(osName)

    @Volatile
    private var degradedToFallback: Boolean = backend == Backend.FALLBACK

    override val storageMode: TokenStorageMode
        get() = if (degradedToFallback) fallback.storageMode else TokenStorageMode.KEYSTORE

    override fun read(account: String): String? {
        val safeAccount = sanitizeAccount(account)
        if (!degradedToFallback) {
            val result = when (backend) {
                Backend.MACOS_KEYCHAIN -> readMacOs(safeAccount)
                Backend.LINUX_SECRET_TOOL -> readLinux(safeAccount)
                Backend.FALLBACK -> KeychainResult.Unavailable
            }
            when (result) {
                is KeychainResult.Found -> return result.value
                KeychainResult.NotFound -> return fallback.read(safeAccount)
                KeychainResult.Unavailable -> degradedToFallback = true
            }
        }
        return fallback.read(safeAccount)
    }

    override fun write(account: String, value: String) {
        val safeAccount = sanitizeAccount(account)
        if (!degradedToFallback) {
            val ok = when (backend) {
                Backend.MACOS_KEYCHAIN -> writeMacOs(safeAccount, value)
                Backend.LINUX_SECRET_TOOL -> writeLinux(safeAccount, value)
                Backend.FALLBACK -> false
            }
            if (ok) {
                fallback.delete(safeAccount)
                return
            }
            degradedToFallback = true
        }
        fallback.write(safeAccount, value)
    }

    override fun delete(account: String) {
        val safeAccount = sanitizeAccount(account)
        if (!degradedToFallback) {
            when (backend) {
                Backend.MACOS_KEYCHAIN -> deleteMacOs(safeAccount)
                Backend.LINUX_SECRET_TOOL -> deleteLinux(safeAccount)
                Backend.FALLBACK -> Unit
            }
        }
        fallback.delete(safeAccount)
    }

    private fun readMacOs(account: String): KeychainResult {
        val res = runProcess(listOf("/usr/bin/security", "find-generic-password", "-s", serviceName, "-a", account, "-w"))
            ?: return KeychainResult.Unavailable
        return when (res.exitCode) {
            0 -> decodeSecret(res.stdout.trim())?.let { KeychainResult.Found(it) } ?: KeychainResult.NotFound
            44 -> KeychainResult.NotFound // errSecItemNotFound
            else -> KeychainResult.Unavailable
        }
    }

    private fun writeMacOs(account: String, value: String): Boolean {
        val encoded = Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
        val command = "add-generic-password -U -s \"$serviceName\" -a \"$account\" -w \"$encoded\"\n"
        val res = runProcess(listOf("/usr/bin/security", "-i"), stdin = command) ?: return false
        return res.exitCode == 0
    }

    private fun deleteMacOs(account: String) {
        runProcess(listOf("/usr/bin/security", "delete-generic-password", "-s", serviceName, "-a", account))
    }

    private fun readLinux(account: String): KeychainResult {
        val res = runProcess(listOf("secret-tool", "lookup", "service", serviceName, "account", account))
            ?: return KeychainResult.Unavailable
        return when (res.exitCode) {
            0 -> decodeSecret(res.stdout.trim())?.let { KeychainResult.Found(it) } ?: KeychainResult.NotFound
            1 -> KeychainResult.NotFound
            else -> KeychainResult.Unavailable
        }
    }

    private fun writeLinux(account: String, value: String): Boolean {
        val encoded = Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
        val res = runProcess(
            listOf("secret-tool", "store", "--label=YummyTV $account", "service", serviceName, "account", account),
            stdin = encoded,
        ) ?: return false
        return res.exitCode == 0
    }

    private fun deleteLinux(account: String) {
        runProcess(listOf("secret-tool", "clear", "service", serviceName, "account", account))
    }

    private sealed interface KeychainResult {
        data class Found(val value: String) : KeychainResult
        data object NotFound : KeychainResult
        data object Unavailable : KeychainResult
    }

    private data class ProcessResult(val exitCode: Int, val stdout: String)

    private fun runProcess(command: List<String>, stdin: String? = null): ProcessResult? = runCatching {
        val process = ProcessBuilder(command)
            .redirectErrorStream(false)
            .start()
        if (stdin != null) {
            process.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(stdin)
                writer.flush()
            }
        } else {
            process.outputStream.close()
        }
        val stdout = process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val finished = process.waitFor(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            return null
        }
        ProcessResult(process.exitValue(), stdout)
    }.getOrNull()

    private fun decodeSecret(raw: String): String? {
        if (raw.isEmpty()) return ""
        return runCatching { String(Base64.getDecoder().decode(raw), Charsets.UTF_8) }.getOrElse { raw }
    }

    private fun sanitizeAccount(account: String): String =
        account.filter { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' }
            .ifEmpty { "default" }

    companion object {
        const val DEFAULT_SERVICE_NAME = "su.afk.yummy.tv.desktop"
        private const val PROCESS_TIMEOUT_SECONDS = 5L

        private fun detectBackend(osName: String): Backend {
            val lower = osName.lowercase(Locale.ROOT)
            return when {
                lower.contains("mac") && File("/usr/bin/security").canExecute() -> Backend.MACOS_KEYCHAIN
                lower.contains("linux") -> Backend.LINUX_SECRET_TOOL
                else -> Backend.FALLBACK
            }
        }
    }
}
