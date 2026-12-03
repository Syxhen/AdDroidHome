package com.syxhen.addroidhome.tile

import com.syxhen.addroidhome.data.model.ServerConfig
import com.syxhen.addroidhome.data.network.AdGuardNetworkFactory
import com.syxhen.addroidhome.data.network.LocalNetworkPolicy
import com.syxhen.addroidhome.data.network.api.AdGuardHomeApi
import com.syxhen.addroidhome.data.network.model.ServerStatusDto
import com.syxhen.addroidhome.data.network.model.SetProtectionRequest
import com.syxhen.addroidhome.data.storage.ServerConfigStorage
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

enum class TileVisualState {
    Active,
    Inactive,
    Unavailable,
}

data class ProtectionTileModel(
    val state: TileVisualState,
    val label: String = DEFAULT_TILE_LABEL,
    val subtitle: String,
    val contentDescription: String,
    val needsAppLaunch: Boolean = false,
) {
    companion object {
        const val DEFAULT_TILE_LABEL = "AdGuard DNS"
    }
}

/**
 * Coordinates Quick Settings tile state queries and protection toggle/pause actions against
 * the active AdGuard Home server without depending directly on Android framework classes.
 */
class ProtectionTileController(
    private val storage: ServerConfigStorage,
    private val tilePreferences: QuickSettingsTilePreferences,
    private val apiFactory: (ServerConfig) -> AdGuardHomeApi = { config ->
        AdGuardNetworkFactory.createApi(
            baseUrl = config.baseUrl,
            username = config.username.ifBlank { null },
            password = if (config.username.isBlank()) null else config.password,
            trustSelfSignedCerts = config.trustSelfSignedCerts,
        )
    },
) {

    fun hasActiveServer(): Boolean = storage.load() != null

    fun loadingModel(): ProtectionTileModel {
        val server = storage.load()
        val subtitle = server?.displayLabel?.let { "Syncing · $it" } ?: "Checking..."
        return ProtectionTileModel(
            state = TileVisualState.Unavailable,
            subtitle = subtitle,
            contentDescription = "Updating AdGuard Home DNS protection status",
        )
    }

    suspend fun loadCurrentState(): ProtectionTileModel {
        val config = storage.load() ?: return notConfiguredModel()
        val normalized = normalizeConfig(config)
        val validationError = validateServerUrl(normalized)
        if (validationError != null) {
            return errorModel(normalized, validationError)
        }

        return try {
            val status = apiFactory(normalized).getStatus()
            statusToModel(normalized, status)
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            errorModel(normalized, mapShortError(error))
        }
    }

    suspend fun toggleProtection(): ProtectionTileModel {
        val config = storage.load() ?: return notConfiguredModel()
        val normalized = normalizeConfig(config)
        val validationError = validateServerUrl(normalized)
        if (validationError != null) {
            return errorModel(normalized, validationError)
        }

        return try {
            val api = apiFactory(normalized)
            val currentStatus = api.getStatus()
            val request = if (currentStatus.protectionEnabled) {
                val action = tilePreferences.getTapAction()
                SetProtectionRequest(
                    enabled = false,
                    durationMillis = action.pauseDurationMillis,
                )
            } else {
                SetProtectionRequest(
                    enabled = true,
                    durationMillis = null,
                )
            }
            api.setProtection(request)
            val updatedStatus = api.getStatus()
            statusToModel(normalized, updatedStatus)
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            errorModel(normalized, mapShortError(error))
        }
    }

    private fun notConfiguredModel(): ProtectionTileModel =
        ProtectionTileModel(
            state = TileVisualState.Inactive,
            subtitle = "Open app to connect",
            contentDescription = "AdGuard DNS not connected. Tap to open AdDroid Home.",
            needsAppLaunch = true,
        )

    private fun statusToModel(
        config: ServerConfig,
        status: ServerStatusDto,
    ): ProtectionTileModel {
        val server = config.displayLabel
        return if (status.protectionEnabled) {
            ProtectionTileModel(
                state = TileVisualState.Active,
                subtitle = "On · $server",
                contentDescription = "AdGuard DNS protection is active on $server",
            )
        } else {
            val remaining = formatRemainingDuration(status.protectionDisabledDurationMillis)
            val statusText = if (remaining != null) "Paused $remaining" else "Paused"
            ProtectionTileModel(
                state = TileVisualState.Inactive,
                subtitle = "$statusText · $server",
                contentDescription = "AdGuard DNS protection is $statusText on $server",
            )
        }
    }

    private fun errorModel(
        config: ServerConfig,
        reason: String,
    ): ProtectionTileModel =
        ProtectionTileModel(
            state = TileVisualState.Inactive,
            subtitle = "$reason · ${config.displayLabel}",
            contentDescription = "AdGuard DNS $reason on ${config.displayLabel}. Tap to retry.",
        )

    private fun normalizeConfig(config: ServerConfig): ServerConfig =
        config.copy(
            baseUrl = ServerConfig.normalizeBaseUrl(config.baseUrl),
            username = config.username.trim(),
            name = config.name.trim(),
        )

    private fun validateServerUrl(config: ServerConfig): String? {
        if (!ServerConfig.isValidUrl(config.baseUrl)) {
            return "Invalid URL"
        }
        return if (!LocalNetworkPolicy.isCleartextAllowedForUrl(config.baseUrl)) {
            "HTTPS required"
        } else {
            null
        }
    }

    private fun mapShortError(error: Throwable): String = when (error) {
        is HttpException -> when (error.code()) {
            401, 403 -> "Auth error"
            else -> "HTTP ${error.code()}"
        }
        is SSLException -> "TLS error"
        is SocketTimeoutException -> "Timed out"
        is UnknownHostException -> "Host offline"
        is IOException -> "Offline"
        else -> "Error"
    }

    companion object {
        fun formatRemainingDuration(durationMillis: Long): String? {
            if (durationMillis <= 0L) return null
            val totalSeconds = (durationMillis + 999L) / 1_000L
            return when {
                totalSeconds < 60L -> "${totalSeconds}s"
                totalSeconds < 3_600L -> "${(totalSeconds + 59L) / 60L}m"
                else -> {
                    val hours = totalSeconds / 3_600L
                    val minutes = (totalSeconds % 3_600L) / 60L
                    if (minutes > 0L) "${hours}h ${minutes}m" else "${hours}h"
                }
            }
        }
    }
}
