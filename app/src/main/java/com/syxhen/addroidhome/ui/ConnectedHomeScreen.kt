package com.syxhen.addroidhome.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.syxhen.addroidhome.data.model.ServerConfig
import com.syxhen.addroidhome.data.network.model.DnsAnswerDto
import com.syxhen.addroidhome.data.network.model.DnsQuestionDto
import com.syxhen.addroidhome.data.network.model.FilterListDto
import com.syxhen.addroidhome.data.network.model.QueryLogClientInfoDto
import com.syxhen.addroidhome.data.network.model.QueryLogFilter
import com.syxhen.addroidhome.data.network.model.QueryLogItemDto
import com.syxhen.addroidhome.data.network.model.ResultRuleDto
import com.syxhen.addroidhome.data.network.model.RewriteEntryDto
import com.syxhen.addroidhome.data.network.model.SafeSearchEngine
import com.syxhen.addroidhome.tile.QuickSettingsTileAction
import com.syxhen.addroidhome.ui.dashboard.DashboardContent
import com.syxhen.addroidhome.ui.dashboard.sampleDashboardSnapshot
import com.syxhen.addroidhome.ui.filters.FiltersContent
import com.syxhen.addroidhome.ui.icons.add
import com.syxhen.addroidhome.ui.icons.apps
import com.syxhen.addroidhome.ui.icons.check_circle
import com.syxhen.addroidhome.ui.icons.chevron_right
import com.syxhen.addroidhome.ui.icons.dashboard
import com.syxhen.addroidhome.ui.icons.delete
import com.syxhen.addroidhome.ui.icons.edit
import com.syxhen.addroidhome.ui.icons.filter_list
import com.syxhen.addroidhome.ui.icons.logout
import com.syxhen.addroidhome.ui.icons.receipt_long
import com.syxhen.addroidhome.ui.icons.refresh
import com.syxhen.addroidhome.ui.icons.settings
import com.syxhen.addroidhome.ui.querylog.QueryLogContent
import com.syxhen.addroidhome.ui.querylog.sampleQueryLogItems
import com.syxhen.addroidhome.ui.services.BlockedServicesContent
import com.syxhen.addroidhome.ui.settings.SettingsContent
import com.syxhen.addroidhome.ui.settings.sampleSettingsState
import com.syxhen.addroidhome.ui.theme.AdDroidHomeTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectedHomeScreen(
    selectedTab: MainTab,
    dashboardState: DashboardUiState,
    queryLogState: QueryLogUiState,
    filtersState: FiltersUiState,
    blockedServicesState: BlockedServicesUiState,
    settingsState: SettingsUiState,
    onSelectTab: (MainTab) -> Unit,
    onRefreshDashboard: () -> Unit,
    onSelectStatsTimeRange: (StatsTimeRange) -> Unit,
    onToggleProtection: (Boolean) -> Unit,
    onPauseProtection: (Long) -> Unit,
    onOpenQueryLog: (search: String, filter: QueryLogFilter) -> Unit,
    onQueryLogSearchChange: (String) -> Unit,
    onQueryLogSearchSubmit: () -> Unit,
    onQueryLogFilterSelected: (QueryLogFilter) -> Unit,
    onRefreshQueryLog: () -> Unit,
    onLoadMoreQueryLog: () -> Unit,
    onSetDomainBlocked: (QueryLogItemDto, Boolean) -> Unit,
    onFiltersSectionSelected: (FiltersSection) -> Unit,
    onRefreshFiltersStatus: () -> Unit,
    onSetFilteringEnabled: (Boolean) -> Unit,
    onToggleFilterList: (FilterListDto, Boolean, Boolean) -> Unit,
    onAddFilterList: (name: String, url: String, whitelist: Boolean) -> Unit,
    onRemoveFilterList: (FilterListDto, Boolean) -> Unit,
    onCheckForFilterUpdates: (whitelist: Boolean) -> Unit,
    onCustomRulesDraftChange: (String) -> Unit,
    onDiscardCustomRules: () -> Unit,
    onSaveCustomRules: () -> Unit,
    onBlockedServicesSearchChange: (String) -> Unit,
    onBlockedServicesGroupSelected: (String?) -> Unit,
    onBlockedServicesShowBlockedOnlyChange: (Boolean) -> Unit,
    onToggleBlockedService: (String, Boolean) -> Unit,
    onRefreshBlockedServices: () -> Unit,
    onDiscardBlockedServicesChanges: () -> Unit,
    onSaveBlockedServices: () -> Unit,
    onRefreshSettings: () -> Unit,
    onSetSafeBrowsingEnabled: (Boolean) -> Unit,
    onSetParentalEnabled: (Boolean) -> Unit,
    onSetSafeSearchEnabled: (Boolean) -> Unit,
    onToggleSafeSearchEngine: (SafeSearchEngine, Boolean) -> Unit,
    onSetRewritesEnabled: (Boolean) -> Unit,
    onAddRewrite: (domain: String, answer: String, enabled: Boolean) -> Unit,
    onUpdateRewrite: (target: RewriteEntryDto, updated: RewriteEntryDto) -> Unit,
    onDeleteRewrite: (RewriteEntryDto) -> Unit,
    onClearDnsCache: () -> Unit,
    onClearQueryLog: () -> Unit,
    onResetStats: () -> Unit,
    onDisconnect: () -> Unit,
    onDismissDashboardError: () -> Unit,
    onDismissQueryLogFeedback: () -> Unit,
    onDismissFiltersFeedback: () -> Unit,
    onDismissBlockedServicesFeedback: () -> Unit,
    onDismissSettingsFeedback: () -> Unit,
    modifier: Modifier = Modifier,
    savedProfiles: List<ServerConfig> = emptyList(),
    activeProfileId: String? = null,
    switchingProfileId: String? = null,
    onSelectProfile: (String) -> Unit = {},
    onAddServer: () -> Unit = {},
    onEditProfile: (String) -> Unit = {},
    onDeleteProfile: (String) -> Unit = {},
    onSelectQuickSettingsTileAction: (QuickSettingsTileAction) -> Unit = {},
    onAddQuickSettingsTile: () -> Unit = {},
    onCheckHostInputChange: (String) -> Unit = {},
    onCheckHostSubmit: () -> Unit = {},
    onClearCheckHost: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showServerSwitcher by remember { mutableStateOf(false) }
    var lastObservedActiveProfileId by remember { mutableStateOf(activeProfileId) }

    LaunchedEffect(activeProfileId) {
        if (lastObservedActiveProfileId != activeProfileId) {
            lastObservedActiveProfileId = activeProfileId
            showServerSwitcher = false
        }
    }

    LaunchedEffect(dashboardState.errorMessage) {
        val message = dashboardState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissDashboardError()
    }

    val queryLogFeedback = queryLogState.errorMessage ?: queryLogState.statusMessage
    LaunchedEffect(queryLogFeedback) {
        val message = queryLogFeedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissQueryLogFeedback()
    }

    val filtersFeedback = filtersState.errorMessage ?: filtersState.statusMessage
    LaunchedEffect(filtersFeedback) {
        val message = filtersFeedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissFiltersFeedback()
    }

    val servicesFeedback = blockedServicesState.errorMessage ?: blockedServicesState.statusMessage
    LaunchedEffect(servicesFeedback) {
        val message = servicesFeedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissBlockedServicesFeedback()
    }

    val settingsFeedback = settingsState.errorMessage ?: settingsState.statusMessage
    LaunchedEffect(settingsFeedback) {
        val message = settingsFeedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissSettingsFeedback()
    }

    val isRefreshingActiveTab = when (selectedTab) {
        MainTab.Dashboard -> dashboardState.isRefreshing
        MainTab.QueryLog -> queryLogState.isLoading
        MainTab.Filters -> filtersState.isLoading || filtersState.isRefreshingLists
        MainTab.Services -> blockedServicesState.isLoading || blockedServicesState.isSaving
        MainTab.Settings -> settingsState.isLoading
    }

    val topBarSubtitle = when (selectedTab) {
        MainTab.Dashboard -> {
            val version = dashboardState.snapshot?.status?.version
                ?.takeIf { it.isNotBlank() }
                ?.let { "AdGuard Home $it" }
            val host = dashboardState.serverHost.takeIf {
                dashboardState.serverName.isNotBlank() && it.isNotBlank()
            }
            listOfNotNull(host, version).joinToString(" · ").takeIf { it.isNotBlank() }
        }
        MainTab.QueryLog,
        MainTab.Filters,
        MainTab.Services,
        MainTab.Settings,
        -> dashboardState.serverName.trim()
            .ifBlank { dashboardState.serverHost }
            .takeIf { it.isNotBlank() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Surface(
                        onClick = { showServerSwitcher = true },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        modifier = Modifier.semantics {
                            role = Role.Button
                            contentDescription = "Switch server, active: ${dashboardState.displayTitle}"
                        },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = when (selectedTab) {
                                        MainTab.Dashboard -> dashboardState.displayTitle
                                        MainTab.QueryLog -> "Query Log"
                                        MainTab.Filters -> "Filters"
                                        MainTab.Services -> "Blocked Services"
                                        MainTab.Settings -> "Settings"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!topBarSubtitle.isNullOrBlank()) {
                                    Text(
                                        text = topBarSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (switchingProfileId != null) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = chevron_right,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .rotate(90f),
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            when (selectedTab) {
                                MainTab.Dashboard -> onRefreshDashboard()
                                MainTab.QueryLog -> onRefreshQueryLog()
                                MainTab.Filters -> onRefreshFiltersStatus()
                                MainTab.Services -> onRefreshBlockedServices()
                                MainTab.Settings -> onRefreshSettings()
                            }
                        },
                        enabled = !isRefreshingActiveTab && switchingProfileId == null,
                    ) {
                        Icon(
                            imageVector = refresh,
                            contentDescription = "Refresh",
                        )
                    }
                    IconButton(
                        onClick = onDisconnect,
                        enabled = switchingProfileId == null,
                    ) {
                        Icon(
                            imageVector = logout,
                            contentDescription = "Disconnect server",
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    MainTab.Dashboard -> dashboard
                                    MainTab.QueryLog -> receipt_long
                                    MainTab.Filters -> filter_list
                                    MainTab.Services -> apps
                                    MainTab.Settings -> settings
                                },
                                contentDescription = tab.label,
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        when (selectedTab) {
            MainTab.Dashboard -> DashboardContent(
                state = dashboardState,
                onRefresh = onRefreshDashboard,
                onSelectTimeRange = onSelectStatsTimeRange,
                onToggleProtection = onToggleProtection,
                onPauseProtection = onPauseProtection,
                onOpenQueryLog = onOpenQueryLog,
                modifier = Modifier.padding(innerPadding),
            )

            MainTab.QueryLog -> QueryLogContent(
                state = queryLogState,
                onSearchChange = onQueryLogSearchChange,
                onSearchSubmit = onQueryLogSearchSubmit,
                onFilterSelected = onQueryLogFilterSelected,
                onRefresh = onRefreshQueryLog,
                onLoadMore = onLoadMoreQueryLog,
                onSetDomainBlocked = onSetDomainBlocked,
                modifier = Modifier.padding(innerPadding),
            )

            MainTab.Filters -> FiltersContent(
                state = filtersState,
                onSelectSection = onFiltersSectionSelected,
                onRefreshStatus = onRefreshFiltersStatus,
                onSetFilteringEnabled = onSetFilteringEnabled,
                onToggleFilterList = onToggleFilterList,
                onAddFilterList = onAddFilterList,
                onRemoveFilterList = onRemoveFilterList,
                onCheckForUpdates = onCheckForFilterUpdates,
                onCustomRulesDraftChange = onCustomRulesDraftChange,
                onDiscardCustomRules = onDiscardCustomRules,
                onSaveCustomRules = onSaveCustomRules,
                onCheckHostInputChange = onCheckHostInputChange,
                onCheckHostSubmit = onCheckHostSubmit,
                onClearCheckHost = onClearCheckHost,
                modifier = Modifier.padding(innerPadding),
            )

            MainTab.Services -> BlockedServicesContent(
                state = blockedServicesState,
                onSearchChange = onBlockedServicesSearchChange,
                onGroupSelected = onBlockedServicesGroupSelected,
                onShowBlockedOnlyChange = onBlockedServicesShowBlockedOnlyChange,
                onToggleService = onToggleBlockedService,
                onRefresh = onRefreshBlockedServices,
                onDiscardChanges = onDiscardBlockedServicesChanges,
                onSaveChanges = onSaveBlockedServices,
                modifier = Modifier.padding(innerPadding),
            )

            MainTab.Settings -> SettingsContent(
                state = settingsState,
                onRefresh = onRefreshSettings,
                onSetSafeBrowsingEnabled = onSetSafeBrowsingEnabled,
                onSetParentalEnabled = onSetParentalEnabled,
                onSetSafeSearchEnabled = onSetSafeSearchEnabled,
                onToggleSafeSearchEngine = onToggleSafeSearchEngine,
                onSetRewritesEnabled = onSetRewritesEnabled,
                onAddRewrite = onAddRewrite,
                onUpdateRewrite = onUpdateRewrite,
                onDeleteRewrite = onDeleteRewrite,
                onClearDnsCache = onClearDnsCache,
                onClearQueryLog = onClearQueryLog,
                onResetStats = onResetStats,
                onSelectQuickSettingsTileAction = onSelectQuickSettingsTileAction,
                onAddQuickSettingsTile = onAddQuickSettingsTile,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    if (showServerSwitcher) {
        ServerProfilesBottomSheet(
            profiles = savedProfiles,
            activeProfileId = activeProfileId,
            switchingProfileId = switchingProfileId,
            onSelectProfile = { profileId ->
                if (profileId == activeProfileId) {
                    showServerSwitcher = false
                } else {
                    onSelectProfile(profileId)
                }
            },
            onAddServer = {
                showServerSwitcher = false
                onAddServer()
            },
            onEditProfile = { profileId ->
                showServerSwitcher = false
                onEditProfile(profileId)
            },
            onDeleteProfile = { profileId ->
                if (profileId == activeProfileId) {
                    showServerSwitcher = false
                }
                onDeleteProfile(profileId)
            },
            onDismiss = { showServerSwitcher = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerProfilesBottomSheet(
    profiles: List<ServerConfig>,
    activeProfileId: String?,
    switchingProfileId: String?,
    onSelectProfile: (String) -> Unit,
    onAddServer: () -> Unit,
    onEditProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var deletingProfile by remember { mutableStateOf<ServerConfig?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Servers",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (profiles.isNotEmpty()) {
                    Text(
                        text = if (profiles.size == 1) "1 saved" else "${profiles.size} saved",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (profiles.isEmpty()) {
                Text(
                    text = "No saved server profiles yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    profiles.forEach { profile ->
                        val isActive = profile.id.isNotBlank() && profile.id == activeProfileId
                        val isSwitching = profile.id.isNotBlank() && profile.id == switchingProfileId
                        val hostSubtitle = profile.displayHost.takeIf { it != profile.displayLabel }
                        val details = listOfNotNull(
                            hostSubtitle,
                            profile.username.trim().takeIf { it.isNotBlank() },
                            "Self-signed TLS".takeIf { profile.trustSelfSignedCerts },
                        ).joinToString(" · ")

                        Surface(
                            onClick = { onSelectProfile(profile.id) },
                            enabled = switchingProfileId == null,
                            shape = RoundedCornerShape(14.dp),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                when {
                                    isSwitching -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    }
                                    isActive -> {
                                        Icon(
                                            imageVector = check_circle,
                                            contentDescription = "Active server",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = profile.displayLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (details.isNotBlank()) {
                                        Text(
                                            text = details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onEditProfile(profile.id) },
                                    enabled = switchingProfileId == null,
                                ) {
                                    Icon(
                                        imageVector = edit,
                                        contentDescription = "Edit ${profile.displayLabel}",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { deletingProfile = profile },
                                    enabled = switchingProfileId == null,
                                ) {
                                    Icon(
                                        imageVector = delete,
                                        contentDescription = "Remove ${profile.displayLabel}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            FilledTonalButton(
                onClick = onAddServer,
                enabled = switchingProfileId == null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Server")
            }
        }
    }

    deletingProfile?.let { profile ->
        val isActive = profile.id.isNotBlank() && profile.id == activeProfileId
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            title = { Text("Remove Server?") },
            text = {
                Text(
                    if (isActive) {
                        "Remove ${profile.displayLabel} from saved servers? You will be disconnected from this server."
                    } else {
                        "Remove ${profile.displayLabel} from saved servers?"
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingProfile = null
                        onDeleteProfile(profile.id)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProfile = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ConnectedHomePreviewHost(
    selectedTab: MainTab,
    queryLogState: QueryLogUiState = QueryLogUiState(),
    settingsState: SettingsUiState = SettingsUiState(),
) {
    val sampleProfiles = listOf(
        ServerConfig(
            baseUrl = "http://192.168.1.2:3000",
            username = "admin",
            password = "",
            id = "home-primary",
            name = "Home Primary",
        ),
        ServerConfig(
            baseUrl = "https://dns.lab.local",
            username = "ops",
            password = "",
            trustSelfSignedCerts = true,
            id = "homelab-backup",
            name = "Homelab Backup",
        ),
    )
    AdDroidHomeTheme(darkTheme = true, dynamicColor = false) {
        ConnectedHomeScreen(
            selectedTab = selectedTab,
            dashboardState = DashboardUiState(
                serverName = "Home Primary",
                serverHost = "192.168.1.2:3000",
                snapshot = sampleDashboardSnapshot(protectionEnabled = true),
                selectedTimeRange = StatsTimeRange.Last24Hours,
                defaultWindowMillis = 24L * 3_600_000L,
            ),
            queryLogState = queryLogState,
            filtersState = FiltersUiState(),
            blockedServicesState = BlockedServicesUiState(),
            settingsState = settingsState,
            savedProfiles = sampleProfiles,
            activeProfileId = "home-primary",
            onSelectTab = {},
            onRefreshDashboard = {},
            onSelectStatsTimeRange = {},
            onToggleProtection = {},
            onPauseProtection = {},
            onOpenQueryLog = { _, _ -> },
            onQueryLogSearchChange = {},
            onQueryLogSearchSubmit = {},
            onQueryLogFilterSelected = {},
            onRefreshQueryLog = {},
            onLoadMoreQueryLog = {},
            onSetDomainBlocked = { _, _ -> },
            onFiltersSectionSelected = {},
            onRefreshFiltersStatus = {},
            onSetFilteringEnabled = {},
            onToggleFilterList = { _, _, _ -> },
            onAddFilterList = { _, _, _ -> },
            onRemoveFilterList = { _, _ -> },
            onCheckForFilterUpdates = {},
            onCustomRulesDraftChange = {},
            onDiscardCustomRules = {},
            onSaveCustomRules = {},
            onBlockedServicesSearchChange = {},
            onBlockedServicesGroupSelected = {},
            onBlockedServicesShowBlockedOnlyChange = {},
            onToggleBlockedService = { _, _ -> },
            onRefreshBlockedServices = {},
            onDiscardBlockedServicesChanges = {},
            onSaveBlockedServices = {},
            onRefreshSettings = {},
            onSetSafeBrowsingEnabled = {},
            onSetParentalEnabled = {},
            onSetSafeSearchEnabled = {},
            onToggleSafeSearchEngine = { _, _ -> },
            onSetRewritesEnabled = {},
            onAddRewrite = { _, _, _ -> },
            onUpdateRewrite = { _, _ -> },
            onDeleteRewrite = {},
            onClearDnsCache = {},
            onClearQueryLog = {},
            onResetStats = {},
            onDisconnect = {},
            onDismissDashboardError = {},
            onDismissQueryLogFeedback = {},
            onDismissFiltersFeedback = {},
            onDismissBlockedServicesFeedback = {},
            onDismissSettingsFeedback = {},
        )
    }
}

@Preview(name = "Connected Home Dark", showBackground = true, widthDp = 412, heightDp = 824)
@Composable
private fun ConnectedHomeDarkPreview() {
    ConnectedHomePreviewHost(selectedTab = MainTab.Dashboard)
}

@Preview(name = "Connected Query Log Dark", showBackground = true, widthDp = 412, heightDp = 824)
@Composable
private fun ConnectedHomeQueryLogDarkPreview() {
    val extendedItems = sampleQueryLogItems() + listOf(
        QueryLogItemDto(
            time = "2026-11-26T01:13:41+01:00",
            question = DnsQuestionDto(name = "nas.home.lan", type = "A", dnsClass = "IN"),
            answer = listOf(DnsAnswerDto(type = "A", value = "192.168.1.50", ttl = 10)),
            client = "192.168.1.22",
            clientInfo = QueryLogClientInfoDto(name = "Workstation"),
            elapsedMs = "0.18",
            reason = "Rewrite",
            status = "NOERROR",
        ),
        QueryLogItemDto(
            time = "2026-11-26T01:13:18+01:00",
            question = DnsQuestionDto(name = "telemetry.example.com", type = "A", dnsClass = "IN"),
            client = "192.168.1.40",
            clientInfo = QueryLogClientInfoDto(name = "Living Room TV"),
            elapsedMs = "0.35",
            reason = "FilteredBlackList",
            rules = listOf(ResultRuleDto(filterListId = 1L, text = "||telemetry.example.com^")),
            status = "NOERROR",
        ),
        QueryLogItemDto(
            time = "2026-11-26T01:12:54+01:00",
            question = DnsQuestionDto(name = "android.com", type = "HTTPS", dnsClass = "IN"),
            cached = true,
            upstream = "https://dns.cloudflare.com/dns-query",
            client = "192.168.1.15",
            clientInfo = QueryLogClientInfoDto(name = "Pixel 9"),
            elapsedMs = "0.94",
            reason = "NotFilteredNotFound",
            status = "NOERROR",
        ),
    )
    ConnectedHomePreviewHost(
        selectedTab = MainTab.QueryLog,
        queryLogState = QueryLogUiState(
            items = extendedItems,
            hasLoadedOnce = true,
        ),
    )
}

@Preview(name = "Connected Settings Dark", showBackground = true, widthDp = 412, heightDp = 824)
@Composable
private fun ConnectedHomeSettingsDarkPreview() {
    ConnectedHomePreviewHost(
        selectedTab = MainTab.Settings,
        settingsState = sampleSettingsState(),
    )
}
