@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package su.afk.yummy.tv.data.account.backup

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlock
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecAttrSynchronizable
import platform.Security.kSecAttrSynchronizableAny
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

/**
 * Резервная копия refresh-токена в iOS Keychain с попыткой синхронизации через iCloud Keychain
 * (`kSecAttrSynchronizable = true`). При недоступности iCloud Keychain (симулятор или
 * отключённая синхронизация) автоматически сохраняет в локальный Keychain.
 */
internal class IosAuthTokenBackup : AuthTokenBackup {
    override suspend fun save(token: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = token.encodeToByteArray()
                val data = bytes.toNSData()
                deleteInternal(synchronizable = true)
                val syncedStatus = addInternal(data = data, synchronizable = true)
                if (syncedStatus != errSecSuccess) {
                    deleteInternal(synchronizable = false)
                    addInternal(data = data, synchronizable = false)
                }
            }
        }
    }

    override suspend fun restore(): String? = withContext(Dispatchers.IO) {
        runCatching {
            readInternal(synchronizableAny = true)?.toByteArray()?.decodeToString()
                ?.takeIf(String::isNotBlank)
        }.getOrNull()
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) {
            runCatching {
                deleteInternal(synchronizable = true)
                deleteInternal(synchronizable = false)
            }
        }
    }

    private fun addInternal(
        data: NSData,
        synchronizable: Boolean,
    ): Int {
        val query = createBaseQuery(
            synchronizable = if (synchronizable) kCFBooleanTrue else null,
        )
        val dataRef = CFBridgingRetain(data)
        try {
            CFDictionarySetValue(query, kSecValueData, dataRef)
            CFDictionarySetValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlock)
            return SecItemAdd(query, null)
        } finally {
            if (dataRef != null) CFRelease(dataRef)
            CFRelease(query)
        }
    }

    private fun readInternal(synchronizableAny: Boolean): NSData? = memScoped {
        val query = createBaseQuery(
            synchronizable = if (synchronizableAny) kSecAttrSynchronizableAny else null,
        )
        try {
            CFDictionarySetValue(query, kSecReturnData, kCFBooleanTrue)
            CFDictionarySetValue(query, kSecMatchLimit, kSecMatchLimitOne)
            val resultRef = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, resultRef.ptr)
            if (status != errSecSuccess) return@memScoped null
            val raw = resultRef.value ?: return@memScoped null
            CFBridgingRelease(raw) as? NSData
        } finally {
            CFRelease(query)
        }
    }

    private fun deleteInternal(synchronizable: Boolean) {
        val query = createBaseQuery(
            synchronizable = if (synchronizable) kCFBooleanTrue else null,
        )
        try {
            SecItemDelete(query)
        } finally {
            CFRelease(query)
        }
    }

    private fun createBaseQuery(synchronizable: CFTypeRef?): CFMutableDictionaryRef {
        val dict = CFDictionaryCreateMutable(
            kCFAllocatorDefault,
            0,
            kCFTypeDictionaryKeyCallBacks.ptr,
            kCFTypeDictionaryValueCallBacks.ptr,
        ) ?: error("Failed to allocate Keychain query dictionary")
        val serviceRef = CFBridgingRetain(SERVICE_NAME)
        val accountRef = CFBridgingRetain(ACCOUNT_NAME)
        try {
            CFDictionarySetValue(dict, kSecClass, kSecClassGenericPassword)
            CFDictionarySetValue(dict, kSecAttrService, serviceRef)
            CFDictionarySetValue(dict, kSecAttrAccount, accountRef)
            if (synchronizable != null) {
                CFDictionarySetValue(dict, kSecAttrSynchronizable, synchronizable)
            }
        } finally {
            if (serviceRef != null) CFRelease(serviceRef)
            if (accountRef != null) CFRelease(accountRef)
        }
        return dict
    }

    private fun ByteArray.toNSData(): NSData {
        if (isEmpty()) return NSData()
        return usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
        }
    }

    private fun NSData.toByteArray(): ByteArray {
        val len = length.toInt()
        if (len == 0) return ByteArray(0)
        val out = ByteArray(len)
        val src = bytes ?: return ByteArray(0)
        out.usePinned { pinned ->
            memcpy(pinned.addressOf(0), src, length)
        }
        return out
    }

    private companion object {
        const val SERVICE_NAME = "su.afk.yummy.tv.auth.backup"
        const val ACCOUNT_NAME = "refresh_token"
    }
}
