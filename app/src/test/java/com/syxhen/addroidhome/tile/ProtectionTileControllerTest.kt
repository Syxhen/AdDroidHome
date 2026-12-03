package com.syxhen.addroidhome.tile

import com.syxhen.addroidhome.data.model.ServerConfig
import com.syxhen.addroidhome.data.model.ServerProfilesSnapshot
import com.syxhen.addroidhome.data.network.api.AdGuardHomeApi
import com.syxhen.addroidhome.data.network.model.AddFilterUrlRequest
import com.syxhen.addroidhome.data.network.model.BlockedServicesAllDto
import com.syxhen.addroidhome.data.network.model.BlockedServicesScheduleDto
import com.syxhen.addroidhome.data.network.model.CheckHostResponseDto
import com.syxhen.addroidhome.data.network.model.EnabledStatusDto
import com.syxhen.addroidhome.data.network.model.FilterStatusDto
import com.syxhen.addroidhome.data.network.model.QueryLogResponseDto
import com.syxhen.addroidhome.data.network.model.RefreshFiltersRequest
import com.syxhen.addroidhome.data.network.model.RefreshFiltersResponse
import com.syxhen.addroidhome.data.network.model.RemoveFilterUrlRequest
import com.syxhen.addroidhome.data.network.model.RewriteDeleteRequest
import com.syxhen.addroidhome.data.network.model.RewriteEntryDto
import com.syxhen.addroidhome.data.network.model.RewriteUpdateRequest
import com.syxhen.addroidhome.data.network.model.SafeSearchConfigDto
import com.syxhen.addroidhome.data.network.model.ServerStatusDto
import com.syxhen.addroidhome.data.network.model.SetFilterUrlRequest
import com.syxhen.addroidhome.data.network.model.SetFilteringConfigRequest
import com.syxhen.addroidhome.data.network.model.SetFilteringRulesRequest
import com.syxhen.addroidhome.data.network.model.SetProtectionRequest
import com.syxhen.addroidhome.data.network.model.StatsDto
import com.syxhen.addroidhome.data.storage.ServerConfigStorage
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class ProtectionTileControllerTest {

    @Test
    fun `returns not-configured launch model when no active server is saved`() = runTest {
        val controller = ProtectionTileController(
            storage = InMemoryServerConfigStorage(),
            tilePreferences = InMemoryTilePreferences(),
            apiFactory = { error("API should not be called without active server") },
        )

        assertFalse(controller.hasActiveServer())
        val state = controller.loadCurrentState()
        assertEquals(TileVisualState.Inactive, state.state)
        assertEquals("Open app to connect", state.subtitle)
        assertTrue(state.needsAppLaunch)

        val toggled = controller.toggleProtection()
        assertTrue(toggled.needsAppLaunch)
    }

    @Test
    fun `loadCurrentState reflects active and timed-pause protection states`() = runTest {
        val config = ServerConfig(
            baseUrl = "http://192.168.1.2:3000",
            username = "admin",
            password = "secret",
            id = "home",
            name = "Home Primary",
        )
        val fakeApi = StubTileApi(protectionEnabled = true)
        val controller = ProtectionTileController(
            storage = InMemoryServerConfigStorage(config),
            tilePreferences = InMemoryTilePreferences(),
            apiFactory = { fakeApi },
        )

        val active = controller.loadCurrentState()
        assertEquals(TileVisualState.Active, active.state)
        assertEquals("On · Home Primary", active.subtitle)
        assertFalse(active.needsAppLaunch)

        fakeApi.protectionEnabled = false
        fakeApi.disabledDurationMillis = 300_000L
        val paused = controller.loadCurrentState()
        assertEquals(TileVisualState.Inactive, paused.state)
        assertEquals("Paused 5m · Home Primary", paused.subtitle)
    }

    @Test
    fun `toggleProtection pauses for configured duration and resumes immediately when paused`() = runTest {
        val config = ServerConfig(
            baseUrl = "https://adguard.home.local",
            username = "admin",
            password = "pw",
            id = "home",
            name = "Home",
        )
        val prefs = InMemoryTilePreferences(QuickSettingsTileAction.Pause15Minutes)
        val fakeApi = StubTileApi(protectionEnabled = true)
        val controller = ProtectionTileController(
            storage = InMemoryServerConfigStorage(config),
            tilePreferences = prefs,
            apiFactory = { fakeApi },
        )

        // First tap while active -> pauses for 15 minutes
        val paused = controller.toggleProtection()
        assertEquals(
            SetProtectionRequest(enabled = false, durationMillis = 15L * 60_000L),
            fakeApi.lastProtectionRequest,
        )
        assertEquals(TileVisualState.Inactive, paused.state)
        assertEquals("Paused 15m · Home", paused.subtitle)

        // Second tap while paused -> re-enables immediately
        val resumed = controller.toggleProtection()
        assertEquals(
            SetProtectionRequest(enabled = true, durationMillis = null),
            fakeApi.lastProtectionRequest,
        )
        assertEquals(TileVisualState.Active, resumed.state)
        assertEquals("On · Home", resumed.subtitle)

        // Switch preference to ToggleOff -> disables indefinitely (durationMillis = null)
        prefs.setTapAction(QuickSettingsTileAction.ToggleOff)
        val disabled = controller.toggleProtection()
        assertEquals(
            SetProtectionRequest(enabled = false, durationMillis = null),
            fakeApi.lastProtectionRequest,
        )
        assertEquals(TileVisualState.Inactive, disabled.state)
        assertEquals("Paused · Home", disabled.subtitle)
    }

    @Test
    fun `maps network, auth, and cleartext policy failures to retryable inactive states`() = runTest {
        val lanConfig = ServerConfig(baseUrl = "http://192.168.1.2:3000", name = "LAN")

        val offlineController = ProtectionTileController(
            storage = InMemoryServerConfigStorage(lanConfig),
            tilePreferences = InMemoryTilePreferences(),
            apiFactory = { StubTileApi(failWith = IOException("Unreachable")) },
        )
        val offline = offlineController.loadCurrentState()
        assertEquals(TileVisualState.Inactive, offline.state)
        assertEquals("Offline · LAN", offline.subtitle)

        val authController = ProtectionTileController(
            storage = InMemoryServerConfigStorage(lanConfig),
            tilePreferences = InMemoryTilePreferences(),
            apiFactory = {
                StubTileApi(
                    failWith = HttpException(
                        Response.error<ServerStatusDto>(
                            401,
                            "Unauthorized".toResponseBody("text/plain".toMediaType()),
                        ),
                    ),
                )
            },
        )
        assertEquals("Auth error · LAN", authController.toggleProtection().subtitle)

        val publicHttpConfig = ServerConfig(baseUrl = "http://adguard.example.com", name = "Public")
        val policyController = ProtectionTileController(
            storage = InMemoryServerConfigStorage(publicHttpConfig),
            tilePreferences = InMemoryTilePreferences(),
            apiFactory = { error("Must reject cleartext public HTTP before creating API") },
        )
        assertEquals("HTTPS required · Public", policyController.loadCurrentState().subtitle)
    }

    @Test
    fun `formatRemainingDuration formats seconds, minutes, and hours concisely`() {
        assertNull(ProtectionTileController.formatRemainingDuration(0L))
        assertEquals("45s", ProtectionTileController.formatRemainingDuration(45_000L))
        assertEquals("5m", ProtectionTileController.formatRemainingDuration(300_000L))
        assertEquals("1h", ProtectionTileController.formatRemainingDuration(3_600_000L))
        assertEquals("1h 30m", ProtectionTileController.formatRemainingDuration(5_400_000L))
    }
}

private class InMemoryTilePreferences(
    private var action: QuickSettingsTileAction = QuickSettingsTileAction.Default,
) : QuickSettingsTilePreferences {
    override fun getTapAction(): QuickSettingsTileAction = action
    override fun setTapAction(action: QuickSettingsTileAction) {
        this.action = action
    }
}

private class InMemoryServerConfigStorage(
    initialConfig: ServerConfig? = null,
) : ServerConfigStorage {
    private var snapshot = if (initialConfig != null) {
        ServerProfilesSnapshot().upsert(initialConfig)
    } else {
        ServerProfilesSnapshot()
    }

    override fun loadProfiles(): ServerProfilesSnapshot = snapshot
    override fun save(config: ServerConfig): ServerProfilesSnapshot {
        snapshot = snapshot.upsert(config)
        return snapshot
    }

    override fun setActiveProfileId(profileId: String?): ServerProfilesSnapshot {
        snapshot = snapshot.withActiveProfile(profileId)
        return snapshot
    }

    override fun deleteProfile(profileId: String): ServerProfilesSnapshot {
        snapshot = snapshot.withoutProfile(profileId)
        return snapshot
    }

    override fun clear() {
        snapshot = ServerProfilesSnapshot()
    }
}

private class StubTileApi(
    var protectionEnabled: Boolean = true,
    var disabledDurationMillis: Long = 0L,
    private val failWith: Throwable? = null,
) : AdGuardHomeApi {

    var lastProtectionRequest: SetProtectionRequest? = null

    override suspend fun getStatus(): ServerStatusDto {
        failWith?.let { throw it }
        return ServerStatusDto(
            protectionEnabled = protectionEnabled,
            protectionDisabledDurationMillis = if (protectionEnabled) 0L else disabledDurationMillis,
            running = true,
            version = "v0.107.80",
        )
    }

    override suspend fun setProtection(request: SetProtectionRequest) {
        failWith?.let { throw it }
        lastProtectionRequest = request
        protectionEnabled = request.enabled
        disabledDurationMillis = if (request.enabled) 0L else (request.durationMillis ?: 0L)
    }

    override suspend fun getStats(recentMillis: Long?): StatsDto = error("Unused")
    override suspend fun getQueryLog(search: String?, olderThan: String?, limit: Int?, reasons: List<String>?, responseStatus: String?): QueryLogResponseDto = error("Unused")
    override suspend fun getFilteringStatus(): FilterStatusDto = error("Unused")
    override suspend fun setFilteringConfig(request: SetFilteringConfigRequest) = error("Unused")
    override suspend fun setFilterUrl(request: SetFilterUrlRequest) = error("Unused")
    override suspend fun addFilterUrl(request: AddFilterUrlRequest): ResponseBody = error("Unused")
    override suspend fun removeFilterUrl(request: RemoveFilterUrlRequest): ResponseBody = error("Unused")
    override suspend fun refreshFilters(request: RefreshFiltersRequest): RefreshFiltersResponse = error("Unused")
    override suspend fun setFilteringRules(request: SetFilteringRulesRequest) = error("Unused")
    override suspend fun checkHost(name: String, client: String?, qtype: String?): CheckHostResponseDto = error("Unused")
    override suspend fun getAllBlockedServices(): BlockedServicesAllDto = error("Unused")
    override suspend fun getBlockedServices(): BlockedServicesScheduleDto = error("Unused")
    override suspend fun updateBlockedServices(request: BlockedServicesScheduleDto) = error("Unused")
    override suspend fun getSafeBrowsingStatus(): EnabledStatusDto = error("Unused")
    override suspend fun enableSafeBrowsing() = error("Unused")
    override suspend fun disableSafeBrowsing() = error("Unused")
    override suspend fun getParentalStatus(): EnabledStatusDto = error("Unused")
    override suspend fun enableParental() = error("Unused")
    override suspend fun disableParental() = error("Unused")
    override suspend fun getSafeSearchStatus(): SafeSearchConfigDto = error("Unused")
    override suspend fun updateSafeSearchSettings(request: SafeSearchConfigDto) = error("Unused")
    override suspend fun getRewriteList(): List<RewriteEntryDto> = error("Unused")
    override suspend fun getRewriteSettings(): EnabledStatusDto = error("Unused")
    override suspend fun updateRewriteSettings(request: EnabledStatusDto) = error("Unused")
    override suspend fun addRewrite(request: RewriteEntryDto) = error("Unused")
    override suspend fun deleteRewrite(request: RewriteDeleteRequest) = error("Unused")
    override suspend fun updateRewrite(request: RewriteUpdateRequest) = error("Unused")
    override suspend fun clearDnsCache() = error("Unused")
    override suspend fun clearQueryLog() = error("Unused")
    override suspend fun resetStats() = error("Unused")
}
