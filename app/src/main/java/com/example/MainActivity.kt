package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.data.MoreSubScreen
import com.example.ui.TrackerViewModel
import com.example.ui.components.ManualCoordDialog
import com.example.ui.components.PasteSmsDialog
import com.example.ui.screens.CommandsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.KmSummaryScreen
import com.example.ui.screens.MaintenanceScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.screens.TrackerScreen
import com.example.ui.theme.ST901TrackTheme

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val Destinations = listOf(
    NavDestination(
        tab = AppTab.MAP,
        labelRes = R.string.tab_map,
        selectedIcon = Icons.Filled.LocationOn,
        unselectedIcon = Icons.Outlined.LocationOn,
        testTag = "nav_map"
    ),
    NavDestination(
        tab = AppTab.HISTORY,
        labelRes = R.string.tab_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    ),
    NavDestination(
        tab = AppTab.COMMANDS,
        labelRes = R.string.tab_commands,
        selectedIcon = Icons.Filled.Terminal,
        unselectedIcon = Icons.Outlined.Terminal,
        testTag = "nav_commands"
    ),
    NavDestination(
        tab = AppTab.MORE,
        labelRes = R.string.tab_more,
        selectedIcon = Icons.Filled.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        testTag = "nav_more"
    )
)

class MainActivity : ComponentActivity() {
    private val viewModel: TrackerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.snackbarMessage.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            ST901TrackTheme(darkTheme = state.darkMode) {
                if (state.isPinEnabled && !state.isUnlocked) {
                    PinLockScreen(
                        deviceName = state.device.name,
                        onUnlockAttempt = { pin -> viewModel.tryUnlock(pin) }
                    )
                } else {
                    TrackerAppShell(
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackerAppShell(
    viewModel: TrackerViewModel,
    snackbarHostState: SnackbarHostState
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.currentTab != AppTab.MAP && state.moreSubScreen == MoreSubScreen.HUB) {
        viewModel.selectTab(AppTab.MAP)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        Destinations.forEach { dest ->
                            val selected = state.currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        Destinations.forEach { dest ->
                            val selected = state.currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    AnimatedContent(
                        targetState = state.currentTab,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val offset = if (forward) 48 else -48
                            (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { offset }) togetherWith
                                (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -offset / 2 })
                        },
                        label = "tab_transition"
                    ) { tab ->
                        when (tab) {
                            AppTab.MAP -> MapScreen(
                                state = state,
                                tileCacheManager = viewModel.tileCacheManager,
                                onPasteSmsClick = viewModel::openPasteDialog,
                                onManualCoordClick = viewModel::openManualCoordDialog,
                                onSyncTraccarClick = viewModel::syncTraccar,
                                onToggleGeofenceQuick = {
                                    viewModel.toggleGeofence(
                                        enabled = !state.device.geofenceEnabled,
                                        radiusMeters = state.device.geofenceRadiusMeters
                                    )
                                },
                                onLogCommand = viewModel::logCommandAction,
                                onGoToMoreSub = viewModel::openMoreSubScreen,
                                onGoToTab = viewModel::selectTab
                            )
                            AppTab.HISTORY -> HistoryScreen(
                                state = state,
                                onFilterSelected = viewModel::setHistoryFilter,
                                onFocusOnMap = viewModel::focusLocationOnMap,
                                onDeletePoint = viewModel::deleteLocationPoint,
                                onClearAll = viewModel::clearHistory,
                                onPasteSmsClick = viewModel::openPasteDialog
                            )
                            AppTab.COMMANDS -> CommandsScreen(
                                state = state,
                                onApnSelected = viewModel::updateApn,
                                onPasteSmsClick = viewModel::openPasteDialog,
                                onLogCommand = viewModel::logCommandAction
                            )
                            AppTab.MORE -> AnimatedContent(
                                targetState = state.moreSubScreen,
                                transitionSpec = {
                                    val forward = targetState != MoreSubScreen.HUB
                                    val offset = if (forward) 48 else -48
                                    (fadeIn(tween(200)) + slideInHorizontally(tween(200)) { offset }) togetherWith
                                        (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -offset / 2 })
                                },
                                label = "more_sub_transition"
                            ) { sub ->
                                when (sub) {
                                    MoreSubScreen.HUB -> MoreHubScreen(
                                        state = state,
                                        onOpenSubScreen = viewModel::openMoreSubScreen,
                                        onToggleGeofence = { enable ->
                                            viewModel.toggleGeofence(enable, state.device.geofenceRadiusMeters)
                                        },
                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                        onEnablePin = viewModel::enablePinLock,
                                        onDisablePin = viewModel::disablePinLock,
                                        onLockNow = viewModel::lockNow
                                    )
                                    MoreSubScreen.KM_SUMMARY -> KmSummaryScreen(
                                        state = state,
                                        onBack = viewModel::backFromMoreSubScreen
                                    )
                                    MoreSubScreen.MAINTENANCE -> MaintenanceScreen(
                                        state = state,
                                        onBack = viewModel::backFromMoreSubScreen,
                                        onSaveItem = viewModel::saveMaintenanceItem,
                                        onDeleteItem = viewModel::deleteMaintenanceItem
                                    )
                                    MoreSubScreen.SETUP_WIZARD -> SetupWizardScreen(
                                        state = state,
                                        onSaveQuickSimInfo = viewModel::saveQuickSimInfo,
                                        onSelectMode = viewModel::setTrackingMode,
                                        onSelectServer = viewModel::updateServer,
                                        onToggleStepDone = viewModel::setStepCompleted,
                                        onPasteSmsClick = viewModel::openPasteDialog,
                                        onSyncTraccarClick = viewModel::syncTraccar,
                                        onGoToTab = viewModel::selectTab,
                                        onOpenTrackerSettings = {
                                            viewModel.openMoreSubScreen(MoreSubScreen.TRACKER_SETTINGS)
                                        },
                                        onLogCommand = viewModel::logCommandAction,
                                        onBack = viewModel::backFromMoreSubScreen
                                    )
                                    MoreSubScreen.TRACKER_SETTINGS -> TrackerScreen(
                                        state = state,
                                        initialTraccarPassword = viewModel.getTraccarPassword(),
                                        onSaveDevice = viewModel::saveDeviceConfig,
                                        onSyncTraccar = viewModel::syncTraccar,
                                        onToggleGeofence = viewModel::toggleGeofence,
                                        onSetCurrentLocationGeofence = viewModel::setCurrentLocationAsGeofence,
                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                        onEnablePin = viewModel::enablePinLock,
                                        onDisablePin = viewModel::disablePinLock,
                                        onLockNow = viewModel::lockNow,
                                        onClearCommandLogs = viewModel::clearCommandLogs,
                                        onBack = viewModel::backFromMoreSubScreen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showPasteDialog) {
        PasteSmsDialog(
            onDismiss = viewModel::dismissPasteDialog,
            onSubmit = viewModel::parseAndSaveSms
        )
    }

    if (state.showManualCoordDialog) {
        ManualCoordDialog(
            onDismiss = viewModel::dismissManualCoordDialog,
            onSubmit = viewModel::addManualCoordinate
        )
    }
}
