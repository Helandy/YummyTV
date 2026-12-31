package su.afk.yummy.tv.core.preferences.auth

import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermission
import java.nio.file.attribute.PosixFilePermissions
import java.util.Base64
import java.util.Locale
import java.util.Properties
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Платформенное хранилище секретов Desktop (токены авторизации, API-токены).
 * На macOS использует системный Keychain (`security`), на Linux — `secret-tool`,
 * при недоступности системной связки ключей понижается до файла с правами владельца (`0600`).
 */
interface DesktopSecretStore {
    val storageMode: TokenStorageMode

    fun read(account: String): String?

    fun write(
        account: String,
        value: String,
    )

    fun delete(account: String)
}

/** Хранилище в памяти для тестов. */
class InMemoryDesktopSecretStore(override val storageMode: TokenStorageMode = TokenStorageMode.KEYSTORE) :
    DesktopSecretStore {
    private val map = LinkedHashMap<String, String>()

    @Synchronized
    override fun read(account: String): String? = map[account]

    @Synchronized
    override fun write(
        account: String,
        value: String,
    ) {
        map[account] = value
    }

    @Synchronized
    override fun delete(account: String) {
        map.remove(account)
    }
}

/** Файловый фолбэк с правами доступа только для владельца (`0600`). */
class FileDesktopSecretStore(private val file: File = defaultDesktopSecretsFile()) : DesktopSecretStore {
    override val storageMode: TokenStorageMode = TokenStorageMode.FALLBACK

    @Synchronized
    override fun read(account: String): String? {
        val props = loadProperties()
        val encoded = props.getProperty(account) ?: return null
        return String(Base64.getDecoder().decode(encoded), Charsets.UTF_8)
    }

    @Synchronized
    override fun write(
        account: String,
        value: String,
    ) {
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

    /** A format marker distinguishes encrypted values from arbitrary legacy strings. */
    @Synchronized
    internal fun migrateToDpapi(transform: (String) -> String) {
        val props = loadProperties()
        if (props.getProperty(DPAPI_FORMAT_KEY) == "1") return
        for (key in props.stringPropertyNames()) {
            val original = String(Base64.getDecoder().decode(props.getProperty(key)), Charsets.UTF_8)
            val next = transform(original)
            props.setProperty(key, Base64.getEncoder().encodeToString(next.toByteArray(Charsets.UTF_8)))
        }
        props.setProperty(DPAPI_FORMAT_KEY, "1")
        saveProperties(props, requireAtomic = true)
    }

    private fun loadProperties(): Properties {
        val props = Properties()
        if (file.isFile) {
            file.inputStream().use(props::load)
        }
        return props
    }

    private fun saveProperties(
        props: Properties,
        requireAtomic: Boolean = false,
    ) {
        val path = file.toPath().toAbsolutePath()
        Files.createDirectories(path.parent)
        val temp = if ("posix" in path.fileSystem.supportedFileAttributeViews()) {
            Files.createTempFile(
                path.parent,
                ".yummytv-secrets-",
                ".tmp",
                PosixFilePermissions.asFileAttribute(
                    setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE),
                ),
            )
        } else {
            Files.createTempFile(path.parent, ".yummytv-secrets-", ".tmp").also { restrictToOwner(it.toFile()) }
        }
        try {
            Files.newOutputStream(temp).use { props.store(it, null) }
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (e: AtomicMoveNotSupportedException) {
                if (requireAtomic) throw e
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    companion object {
        // The OS store sanitizes account names, so this key cannot collide with an account.
        private const val DPAPI_FORMAT_KEY = "~yummytv.dpapi.format"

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
    fallback: DesktopSecretStore? = null,
    private val osName: String = System.getProperty("os.name").orEmpty(),
    private val secretTool: String = "secret-tool",
) : DesktopSecretStore {

    private val fallback: DesktopSecretStore = fallback ?: if (osName.lowercase(Locale.ROOT).contains("windows")) {
        WindowsDpapiSecretStore()
    } else {
        FileDesktopSecretStore()
    }

    private enum class Backend { MACOS_KEYCHAIN, LINUX_SECRET_TOOL, FALLBACK }

    private val backend: Backend = detectBackend(osName)

    @Volatile
    private var degradedToFallback: Boolean = backend == Backend.FALLBACK

    override val storageMode: TokenStorageMode
        get() = if (degradedToFallback) fallback.storageMode else TokenStorageMode.KEYSTORE

    @Synchronized
    override fun read(account: String): String? {
        val safeAccount = sanitizeAccount(account)
        // A previous keychain failure may have left a newer value (or a deletion) in fallback.
        // Never resurrect the older keychain value while this durable marker is present.
        if (fallback.read(dirtyKey(safeAccount)) != null) return fallback.read(safeAccount)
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

    @Synchronized
    override fun write(
        account: String,
        value: String,
    ) {
        val safeAccount = sanitizeAccount(account)
        if (backend == Backend.FALLBACK && fallback is WindowsDpapiSecretStore) {
            fallback.write(safeAccount, value)
            return
        }
        if (!degradedToFallback) {
            val ok = when (backend) {
                Backend.MACOS_KEYCHAIN -> writeMacOs(safeAccount, value)
                Backend.LINUX_SECRET_TOOL -> writeLinux(safeAccount, value)
                Backend.FALLBACK -> false
            }
            if (ok) {
                fallback.delete(safeAccount)
                fallback.delete(dirtyKey(safeAccount))
                return
            }
            degradedToFallback = true
        }
        // A marker makes the fallback authoritative across restarts; clear the old value first.
        fallback.write(dirtyKey(safeAccount), "1")
        fallback.delete(safeAccount)
        fallback.write(safeAccount, value)
    }

    @Synchronized
    override fun delete(account: String) {
        val safeAccount = sanitizeAccount(account)
        if (backend == Backend.FALLBACK && fallback is WindowsDpapiSecretStore) {
            fallback.delete(safeAccount)
            return
        }
        if (!degradedToFallback) {
            val deleted = when (backend) {
                Backend.MACOS_KEYCHAIN -> deleteMacOs(safeAccount)
                Backend.LINUX_SECRET_TOOL -> deleteLinux(safeAccount)
                Backend.FALLBACK -> false
            }
            if (deleted) {
                fallback.delete(safeAccount)
                fallback.delete(dirtyKey(safeAccount))
                return
            }
            degradedToFallback = true
        }
        // A tombstone prevents a failed OS deletion from reviving the old secret.
        fallback.write(dirtyKey(safeAccount), "1")
        fallback.delete(safeAccount)
    }

    private fun dirtyKey(account: String): String = "__pending_keychain_$account"

    private fun readMacOs(account: String): KeychainResult {
        val res =
            runProcess(listOf("/usr/bin/security", "find-generic-password", "-s", serviceName, "-a", account, "-w"))
                ?: return KeychainResult.Unavailable
        return when (res.exitCode) {
            0 -> decodeSecret(res.stdout.trim())?.let { KeychainResult.Found(it) } ?: KeychainResult.NotFound
            44 -> KeychainResult.NotFound // errSecItemNotFound
            else -> KeychainResult.Unavailable
        }
    }

    private fun writeMacOs(
        account: String,
        value: String,
    ): Boolean {
        val encoded = Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
        val command = "add-generic-password -U -s \"$serviceName\" -a \"$account\" -w \"$encoded\"\n"
        val res = runProcess(listOf("/usr/bin/security", "-i"), stdin = command) ?: return false
        return res.exitCode == 0
    }

    private fun deleteMacOs(account: String): Boolean {
        val result =
            runProcess(listOf("/usr/bin/security", "delete-generic-password", "-s", serviceName, "-a", account))
        return result?.exitCode in setOf(0, 44)
    }

    private fun readLinux(account: String): KeychainResult {
        val res = runProcess(listOf(secretTool, "lookup", "service", serviceName, "account", account))
            ?: return KeychainResult.Unavailable
        return when (res.exitCode) {
            0 -> decodeSecret(res.stdout.trim())?.let { KeychainResult.Found(it) } ?: KeychainResult.NotFound
            1 -> KeychainResult.NotFound
            else -> KeychainResult.Unavailable
        }
    }

    private fun writeLinux(
        account: String,
        value: String,
    ): Boolean {
        val encoded = Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
        val res = runProcess(
            listOf(secretTool, "store", "--label=YummyTV $account", "service", serviceName, "account", account),
            stdin = encoded,
        ) ?: return false
        return res.exitCode == 0
    }

    private fun deleteLinux(account: String): Boolean =
        runProcess(listOf(secretTool, "clear", "service", serviceName, "account", account))?.exitCode == 0

    private sealed interface KeychainResult {
        data class Found(val value: String) : KeychainResult
        data object NotFound : KeychainResult
        data object Unavailable : KeychainResult
    }

    private data class ProcessResult(
        val exitCode: Int,
        val stdout: String,
    )

    private fun runProcess(
        command: List<String>,
        stdin: String? = null,
    ): ProcessResult? {
        val process = try {
            ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        } catch (_: Exception) {
            return null
        }
        val executor = Executors.newFixedThreadPool(2) { task ->
            Thread(task, "yummytv-keychain-io").apply { isDaemon = true }
        }
        return try {
            val stdout = executor.submit<String> {
                process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            val writer = executor.submit {
                process.outputStream.bufferedWriter(Charsets.UTF_8).use { out ->
                    if (stdin != null) out.write(stdin)
                }
            }
            if (!process.waitFor(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                null
            } else {
                writer.get(1, TimeUnit.SECONDS)
                ProcessResult(process.exitValue(), stdout.get(1, TimeUnit.SECONDS))
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        } catch (_: Exception) {
            null
        } finally {
            process.destroyForcibly()
            runCatching { process.inputStream.close() }
            runCatching { process.outputStream.close() }
            executor.shutdownNow()
        }
    }

    private fun decodeSecret(raw: String): String? {
        if (raw.isEmpty()) return ""
        return runCatching { String(Base64.getDecoder().decode(raw), Charsets.UTF_8) }.getOrElse { raw }
    }

    private fun sanitizeAccount(account: String): String = account.filter {
        it.isLetterOrDigit() || it == '_' ||
            it == '-' ||
            it == '.'
    }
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
