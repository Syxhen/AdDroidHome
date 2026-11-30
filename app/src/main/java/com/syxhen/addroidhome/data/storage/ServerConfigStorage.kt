package com.syxhen.addroidhome.data.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import com.syxhen.addroidhome.data.model.ServerConfig
import com.syxhen.addroidhome.data.model.ServerProfilesSnapshot
import com.syxhen.addroidhome.data.network.AdGuardNetworkFactory
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface ServerConfigStorage {
    fun load(): ServerConfig? = loadProfiles().activeProfile
    fun loadProfiles(): ServerProfilesSnapshot
    fun save(config: ServerConfig): ServerProfilesSnapshot
    fun setActiveProfileId(profileId: String?): ServerProfilesSnapshot
    fun deleteProfile(profileId: String): ServerProfilesSnapshot
    fun clear()
}

/**
 * Encrypts [ServerProfilesSnapshot] using an Android Keystore AES-256/GCM key and persists
 * the IV + ciphertext in private SharedPreferences. Automatically migrates legacy single-server
 * payloads on first read.
 */
class EncryptedServerConfigStorage(
    context: Context,
) : ServerConfigStorage {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = AdGuardNetworkFactory.json

    override fun loadProfiles(): ServerProfilesSnapshot {
        val profilesIv = prefs.getString(KEY_PROFILES_IV, null)
        val profilesPayload = prefs.getString(KEY_PROFILES_PAYLOAD, null)
        if (profilesIv != null && profilesPayload != null) {
            return runCatching {
                val plaintext = decrypt(profilesIv, profilesPayload)
                json.decodeFromString<ServerProfilesSnapshot>(plaintext)
            }.onFailure {
                clearProfilesKeys()
            }.getOrDefault(ServerProfilesSnapshot())
        }

        // Seamless migration from v1 single-server storage.
        val legacyIv = prefs.getString(KEY_LEGACY_IV, null) ?: return ServerProfilesSnapshot()
        val legacyPayload = prefs.getString(KEY_LEGACY_PAYLOAD, null) ?: return ServerProfilesSnapshot()
        val migratedConfig = runCatching {
            val plaintext = decrypt(legacyIv, legacyPayload)
            json.decodeFromString<ServerConfig>(plaintext)
        }.onFailure {
            clearLegacyKeys()
        }.getOrNull() ?: return ServerProfilesSnapshot()

        val migratedSnapshot = ServerProfilesSnapshot().upsert(migratedConfig)
        persistSnapshot(migratedSnapshot)
        clearLegacyKeys()
        return migratedSnapshot
    }

    override fun save(config: ServerConfig): ServerProfilesSnapshot {
        val next = loadProfiles().upsert(config)
        persistSnapshot(next)
        return next
    }

    override fun setActiveProfileId(profileId: String?): ServerProfilesSnapshot {
        val next = loadProfiles().withActiveProfile(profileId)
        persistSnapshot(next)
        return next
    }

    override fun deleteProfile(profileId: String): ServerProfilesSnapshot {
        val next = loadProfiles().withoutProfile(profileId)
        if (next.profiles.isEmpty()) {
            clear()
        } else {
            persistSnapshot(next)
        }
        return next
    }

    override fun clear() {
        prefs.edit {
            remove(KEY_PROFILES_IV)
            remove(KEY_PROFILES_PAYLOAD)
            remove(KEY_LEGACY_IV)
            remove(KEY_LEGACY_PAYLOAD)
        }
    }

    private fun persistSnapshot(snapshot: ServerProfilesSnapshot) {
        val plaintext = json.encodeToString(snapshot).encodeToByteArray()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.doFinal(plaintext)
        prefs.edit {
            putString(KEY_PROFILES_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            putString(KEY_PROFILES_PAYLOAD, Base64.encodeToString(encrypted, Base64.NO_WRAP))
        }
    }

    private fun decrypt(ivEncoded: String, payloadEncoded: String): String {
        val iv = Base64.decode(ivEncoded, Base64.NO_WRAP)
        val encrypted = Base64.decode(payloadEncoded, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(encrypted).decodeToString()
    }

    private fun clearProfilesKeys() {
        prefs.edit {
            remove(KEY_PROFILES_IV)
            remove(KEY_PROFILES_PAYLOAD)
        }
    }

    private fun clearLegacyKeys() {
        prefs.edit {
            remove(KEY_LEGACY_IV)
            remove(KEY_LEGACY_PAYLOAD)
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "addroid_home_server_config_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_LENGTH_BITS = 128
        const val PREFS_NAME = "addroid_home_secure_prefs"
        const val KEY_LEGACY_IV = "server_config_iv"
        const val KEY_LEGACY_PAYLOAD = "server_config_payload"
        const val KEY_PROFILES_IV = "server_profiles_iv"
        const val KEY_PROFILES_PAYLOAD = "server_profiles_payload"
    }
}
