package com.syxhen.addroidhome.data.model

import kotlinx.serialization.Serializable
import java.net.URI
import java.util.UUID

@Serializable
data class ServerConfig(
    val baseUrl: String,
    val username: String = "",
    val password: String = "",
    val trustSelfSignedCerts: Boolean = false,
    val id: String = "",
    val name: String = "",
) {
    val displayHost: String
        get() = runCatching {
            val uri = URI(baseUrl)
            val host = uri.host ?: return baseUrl
            if (uri.port != -1) "$host:${uri.port}" else host
        }.getOrDefault(baseUrl)

    val displayLabel: String
        get() = name.trim().ifBlank { displayHost }

    companion object {
        fun normalizeBaseUrl(rawInput: String): String {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return ""

            val withScheme = if (
                trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "http://$trimmed"
            }

            return withScheme
                .trimEnd('/')
                .removeSuffix("/control")
                .trimEnd('/')
        }

        fun isValidUrl(normalizedUrl: String): Boolean {
            if (normalizedUrl.isBlank()) return false
            return runCatching {
                val uri = URI(normalizedUrl)
                (uri.scheme.equals("http", ignoreCase = true) ||
                    uri.scheme.equals("https", ignoreCase = true)) &&
                    !uri.host.isNullOrBlank()
            }.getOrDefault(false)
        }
    }
}

@Serializable
data class ServerProfilesSnapshot(
    val profiles: List<ServerConfig> = emptyList(),
    val activeProfileId: String? = null,
) {
    val activeProfile: ServerConfig?
        get() = activeProfileId?.let { id -> profiles.firstOrNull { it.id == id } }

    fun upsert(
        config: ServerConfig,
        idGenerator: () -> String = { UUID.randomUUID().toString() },
    ): ServerProfilesSnapshot {
        val cleaned = config.copy(
            baseUrl = ServerConfig.normalizeBaseUrl(config.baseUrl),
            username = config.username.trim(),
            name = config.name.trim(),
        )
        val existingIndex = when {
            cleaned.id.isNotBlank() -> profiles.indexOfFirst { it.id == cleaned.id }
            else -> profiles.indexOfFirst {
                it.baseUrl.equals(cleaned.baseUrl, ignoreCase = true) &&
                    it.username == cleaned.username
            }
        }

        val resolvedId = if (existingIndex >= 0) {
            profiles[existingIndex].id
        } else {
            cleaned.id.ifBlank { idGenerator() }
        }
        val stored = cleaned.copy(id = resolvedId)
        val nextProfiles = if (existingIndex >= 0) {
            profiles.toMutableList().apply { this[existingIndex] = stored }
        } else {
            profiles + stored
        }
        return copy(
            profiles = nextProfiles,
            activeProfileId = resolvedId,
        )
    }

    fun withActiveProfile(profileId: String?): ServerProfilesSnapshot {
        val validId = profileId?.takeIf { id -> profiles.any { it.id == id } }
        return copy(activeProfileId = validId)
    }

    fun withoutProfile(profileId: String): ServerProfilesSnapshot {
        val nextProfiles = profiles.filterNot { it.id == profileId }
        val nextActive = if (activeProfileId == profileId) null else activeProfileId
        return copy(
            profiles = nextProfiles,
            activeProfileId = nextActive,
        )
    }
}
