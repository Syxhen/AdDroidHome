package com.syxhen.addroidhome.tile

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import com.syxhen.addroidhome.MainActivity
import com.syxhen.addroidhome.R
import com.syxhen.addroidhome.data.storage.EncryptedServerConfigStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TileAddResult {
    Added,
    AlreadyAdded,
    Dismissed,
    UnsupportedApi,
    Error,
}

class ProtectionTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var refreshJob: Job? = null
    private var toggleJob: Job? = null

    private val controller: ProtectionTileController by lazy {
        ProtectionTileController(
            storage = EncryptedServerConfigStorage(applicationContext),
            tilePreferences = SharedPreferencesQuickSettingsTilePreferences(applicationContext),
        )
    }

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTileState()
    }

    override fun onStartListening() {
        super.onStartListening()
        if (toggleJob?.isActive == true) return
        refreshTileState()
    }

    override fun onStopListening() {
        refreshJob?.cancel()
        refreshJob = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) {
            unlockAndRun { handleTileClick() }
        } else {
            handleTileClick()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleTileClick() {
        if (toggleJob?.isActive == true) return
        if (!controller.hasActiveServer()) {
            openAppToConnect()
            return
        }

        refreshJob?.cancel()
        applyModel(controller.loadingModel())
        toggleJob = serviceScope.launch {
            val result = withContext(Dispatchers.IO) {
                controller.toggleProtection()
            }
            applyModel(result)
            if (result.needsAppLaunch) {
                openAppToConnect()
            }
        }
    }

    private fun refreshTileState() {
        refreshJob?.cancel()
        refreshJob = serviceScope.launch {
            val model = withContext(Dispatchers.IO) {
                controller.loadCurrentState()
            }
            applyModel(model)
        }
    }

    private fun applyModel(model: ProtectionTileModel) {
        val tile = qsTile ?: return
        tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_shield)
        tile.label = model.label
        tile.subtitle = model.subtitle
        tile.contentDescription = model.contentDescription
        tile.state = when (model.state) {
            TileVisualState.Active -> Tile.STATE_ACTIVE
            TileVisualState.Inactive -> Tile.STATE_INACTIVE
            TileVisualState.Unavailable -> Tile.STATE_UNAVAILABLE
        }
        tile.updateTile()
    }

    private fun openAppToConnect() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val wrapper = PendingIntentActivityWrapper(
            this,
            REQUEST_CODE_OPEN_APP,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT,
            false,
        )
        TileServiceCompat.startActivityAndCollapse(this, wrapper)
    }

    companion object {
        private const val REQUEST_CODE_OPEN_APP = 1001

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, ProtectionTileService::class.java)

        fun requestTileRefresh(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                requestListeningState(appContext, componentName(appContext))
            }
        }

        fun requestAddTile(
            context: Context,
            onResult: (TileAddResult) -> Unit,
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                onResult(TileAddResult.UnsupportedApi)
                return
            }
            val statusBarManager = context.getSystemService(StatusBarManager::class.java)
            if (statusBarManager == null) {
                onResult(TileAddResult.Error)
                return
            }
            statusBarManager.requestAddTileService(
                componentName(context),
                context.getString(R.string.qs_tile_label),
                Icon.createWithResource(context, R.drawable.ic_qs_shield),
                ContextCompat.getMainExecutor(context),
            ) { resultCode ->
                val mapped = when (resultCode) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> TileAddResult.Added
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> TileAddResult.AlreadyAdded
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> TileAddResult.Dismissed
                    else -> TileAddResult.Error
                }
                onResult(mapped)
            }
        }
    }
}
