package su.afk.yummy.tv.core.preferences.auth

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import su.afk.yummy.tv.core.preferences.api.TokenStorageMode

/**
 * Хранение секретов iOS в системном Keychain (Generic Password).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosKeychainSecretStore(private val service: String = DEFAULT_SERVICE) {
    val storageMode: TokenStorageMode = TokenStorageMode.KEYSTORE

    fun read(key: String): String? = memScoped {
        val query = baseQuery(key)
        CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
        CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
        val result = alloc<CFTypeRefVar>()
        val status = SecItemCopyMatching(query, result.ptr)
        CFRelease(query)
        if (status != errSecSuccess) return null
        val data = CFBridgingRelease(result.value) as? NSData ?: return null
        NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
    }

    fun write(
        key: String,
        value: String,
    ) {
        val data = NSString.create(string = value).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        val dataRef = CFBridgingRetain(data)
        try {
            val query = baseQuery(key)
            val attributesToUpdate = CFDictionaryCreateMutable(null, 1, null, null)
            CFDictionaryAddValue(attributesToUpdate, kSecValueData, dataRef)
            val updateStatus = SecItemUpdate(query, attributesToUpdate)
            CFRelease(attributesToUpdate)
            if (updateStatus != errSecSuccess) {
                CFDictionaryAddValue(query, kSecValueData, dataRef)
                CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
                SecItemAdd(query, null)
            }
            CFRelease(query)
        } finally {
            CFRelease(dataRef)
        }
    }

    fun delete(key: String) {
        val query = baseQuery(key)
        SecItemDelete(query)
        CFRelease(query)
    }

    private fun baseQuery(key: String) = CFDictionaryCreateMutable(null, 4, null, null).also { query ->
        val serviceRef = CFBridgingRetain(service)
        val accountRef = CFBridgingRetain(key)
        CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(query, kSecAttrService, serviceRef)
        CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
        CFRelease(serviceRef)
        CFRelease(accountRef)
    }

    companion object {
        private const val DEFAULT_SERVICE = "su.afk.yummy.ios.secrets"
    }
}
