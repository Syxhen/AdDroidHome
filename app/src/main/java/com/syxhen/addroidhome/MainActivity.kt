package com.syxhen.addroidhome

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.TileService
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.syxhen.addroidhome.data.model.ServerConfig
import com.syxhen.addroidhome.data.network.LocalNetworkPolicy
import com.syxhen.addroidhome.tile.ProtectionTileService
import com.syxhen.addroidhome.ui.AdGuardViewModel
import com.syxhen.addroidhome.ui.AppScreen
import com.syxhen.addroidhome.ui.ConnectedHomeScreen
import com.syxhen.addroidhome.ui.connection.ServerConnectionScreen
import com.syxhen.addroidhome.ui.connection.SessionRestoreScreen
import com.syxhen.addroidhome.ui.theme.AdDroidHomeTheme
import java.net.URI

class MainActivity : ComponentActivity() {

    private var tilePreferencesRequestToken by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && intent?.action == TileService.ACTION_QS_TILE_PREFERENCES) {
            tilePreferencesRequestToken++
        }
        enableEdgeToEdge()
        setContent {
            AdDroidHomeTheme {
                AdDroidHomeApp(
                    tilePreferencesRequestToken = tilePreferencesRequestToken,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == TileService.ACTION_QS_TILE_PREFERENCES) {
            tilePreferencesRequestToken++
        }
    }
}

@Composable
fun AdDroidHomeApp(
    tilePreferencesRequestToken: Int = 0,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val viewModel: AdGuardViewModel = viewModel(
        factory = AdGuardViewModel.provideFactory(appContext),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingProfileSwitchId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tilePreferencesRequestToken) {
        if (tilePreferencesRequestToken > 0) {
            viewModel.openTilePreferences()
        }
    }

    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val targetProfileId = pendingProfileSwitchId
        pendingProfileSwitchId = null
        if (granted) {
            if (targetProfileId != null) {
                viewModel.switchToProfile(targetProfileId)
            } else {
                viewModel.connect()
            }
        } else {
            viewModel.setConnectionError(
                "Local network permission is required on Android 17 to connect to LAN servers. " +
                    "Allow Nearby devices / Local network access and try again.",
            )
        }
    }

    val requestSwitchToProfile: (String) -> Unit = { profileId ->
        val profile = uiState.savedProfiles.firstOrNull { it.id == profileId }
        if (
            profile != null &&
            Build.VERSION.SDK_INT >= ANDROID_17_API_LEVEL &&
            requiresLocalNetworkPermission(context, profile.baseUrl)
        ) {
            pendingProfileSwitchId = profileId
            localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            viewModel.switchToProfile(profileId)
        }
    }

    Crossfade(
        targetState = uiState.screen,
        label = "screen_transition",
    ) { screen ->
        when (screen) {
            AppScreen.Restoring -> {
                val restoringServerLabel = uiState.savedProfiles
                    .firstOrNull { it.id == uiState.activeProfileId }
                    ?.displayLabel
                    ?: uiState.connection.serverName.trim().ifBlank {
                        ServerConfig(baseUrl = uiState.connection.serverUrl).displayHost
                    }
                SessionRestoreScreen(
                    serverLabel = restoringServerLabel,
                    onCancel = viewModel::cancelSessionRestore,
                )
            }

            AppScreen.Connection -> ServerConnectionScreen(
                state = uiState.connection,
                savedProfiles = uiState.savedProfiles,
                onServerNameChange = viewModel::onServerNameChange,
                onServerUrlChange = viewModel::onServerUrlChange,
                onUsernameChange = viewModel::onUsernameChange,
                onPasswordChange = viewModel::onPasswordChange,
                onTrustSelfSignedCertsChange = viewModel::onTrustSelfSignedCertsChange,
                onSelectSavedProfile = requestSwitchToProfile,
                onEditSavedProfile = viewModel::startEditProfile,
                onDeleteSavedProfile = viewModel::deleteProfile,
                onCancel = viewModel::cancelConnectionEdit,
                onConnect = {
                    if (
                        Build.VERSION.SDK_INT >= ANDROID_17_API_LEVEL &&
                        requiresLocalNetworkPermission(context, uiState.connection.serverUrl)
                    ) {
                        pendingProfileSwitchId = null
                        localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                    } else {
                        viewModel.connect()
                    }
                },
            )

            AppScreen.Dashboard -> ConnectedHomeScreen(
                selectedTab = uiState.selectedTab,
                dashboardState = uiState.dashboard,
                queryLogState = uiState.queryLog,
                filtersState = uiState.filters,
                blockedServicesState = uiState.blockedServices,
                settingsState = uiState.settings,
                savedProfiles = uiState.savedProfiles,
                activeProfileId = uiState.activeProfileId,
                switchingProfileId = uiState.switchingProfileId,
                onSelectProfile = requestSwitchToProfile,
                onAddServer = viewModel::startAddServer,
                onEditProfile = viewModel::startEditProfile,
                onDeleteProfile = viewModel::deleteProfile,
                onSelectQuickSettingsTileAction = viewModel::setQuickSettingsTileAction,
                onAddQuickSettingsTile = {
                    ProtectionTileService.requestAddTile(
                        context = context,
                        onResult = viewModel::reportQuickSettingsTileAddResult,
                    )
                },
                onSelectTab = viewModel::onSelectTab,
                onRefreshDashboard = viewModel::refreshDashboard,
                onSelectStatsTimeRange = viewModel::onSelectStatsTimeRange,
                onToggleProtection = { enabled -> viewModel.setProtection(enabled = enabled) },
                onPauseProtection = { durationMillis ->
                    viewModel.setProtection(enabled = false, durationMillis = durationMillis)
                },
                onOpenQueryLog = viewModel::openQueryLog,
                onQueryLogSearchChange = viewModel::onQueryLogSearchChange,
                onQueryLogSearchSubmit = viewModel::onQueryLogSearchSubmit,
                onQueryLogFilterSelected = viewModel::onQueryLogFilterSelected,
                onRefreshQueryLog = viewModel::refreshQueryLog,
                onLoadMoreQueryLog = viewModel::loadMoreQueryLog,
                onSetDomainBlocked = viewModel::setDomainBlocked,
                onFiltersSectionSelected = viewModel::onFiltersSectionSelected,
                onRefreshFiltersStatus = { viewModel.refreshFiltersStatus() },
                onSetFilteringEnabled = viewModel::setFilteringEnabled,
                onToggleFilterList = viewModel::toggleFilterList,
                onAddFilterList = viewModel::addFilterList,
                onRemoveFilterList = viewModel::removeFilterList,
                onCheckForFilterUpdates = viewModel::updateFilterListsFromUpstream,
                onCustomRulesDraftChange = viewModel::onCustomRulesDraftChange,
                onDiscardCustomRules = viewModel::discardCustomRulesChanges,
                onSaveCustomRules = viewModel::saveCustomRules,
                onCheckHostInputChange = viewModel::onCheckHostInputChange,
                onCheckHostSubmit = viewModel::checkHost,
                onClearCheckHost = viewModel::clearCheckHost,
                onBlockedServicesSearchChange = viewModel::onBlockedServicesSearchChange,
                onBlockedServicesGroupSelected = viewModel::onBlockedServicesGroupSelected,
                onBlockedServicesShowBlockedOnlyChange = viewModel::onBlockedServicesShowBlockedOnlyChange,
                onToggleBlockedService = viewModel::onToggleBlockedService,
                onRefreshBlockedServices = { viewModel.refreshBlockedServices() },
                onDiscardBlockedServicesChanges = viewModel::discardBlockedServicesChanges,
                onSaveBlockedServices = viewModel::saveBlockedServices,
                onRefreshSettings = viewModel::refreshSettings,
                onSetSafeBrowsingEnabled = viewModel::setSafeBrowsingEnabled,
                onSetParentalEnabled = viewModel::setParentalEnabled,
                onSetSafeSearchEnabled = viewModel::setSafeSearchEnabled,
                onToggleSafeSearchEngine = viewModel::toggleSafeSearchEngine,
                onSetRewritesEnabled = viewModel::setRewritesEnabled,
                onAddRewrite = viewModel::addRewrite,
                onUpdateRewrite = viewModel::updateRewrite,
                onDeleteRewrite = viewModel::deleteRewrite,
                onClearDnsCache = viewModel::clearDnsCache,
                onClearQueryLog = viewModel::clearQueryLog,
                onResetStats = viewModel::resetStats,
                onDisconnect = viewModel::disconnect,
                onDismissDashboardError = viewModel::dismissDashboardError,
                onDismissQueryLogFeedback = viewModel::dismissQueryLogFeedback,
                onDismissFiltersFeedback = viewModel::dismissFiltersFeedback,
                onDismissBlockedServicesFeedback = viewModel::dismissBlockedServicesFeedback,
                onDismissSettingsFeedback = viewModel::dismissSettingsFeedback,
            )
        }
    }
}

private fun requiresLocalNetworkPermission(
    context: Context,
    rawServerUrl: String,
): Boolean {
    if (Build.VERSION.SDK_INT < ANDROID_17_API_LEVEL) return false
    val normalized = ServerConfig.normalizeBaseUrl(rawServerUrl)
    val host = runCatching { URI(normalized).host }.getOrNull() ?: return false
    if (!LocalNetworkPolicy.isLocalOrPrivateHost(host)) return false
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_LOCAL_NETWORK,
    ) != PackageManager.PERMISSION_GRANTED
}

private const val ANDROID_17_API_LEVEL = 37
