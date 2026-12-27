package com.whatsauto.agent.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.whatsauto.agent.ui.components.AboutSupportDialog
import com.whatsauto.agent.ui.components.UpdateAvailableDialog
import com.whatsauto.agent.ui.navigation.AppDestination
import com.whatsauto.agent.ui.state.MainViewModel
import com.whatsauto.agent.ui.theme.AccentEmerald
import com.whatsauto.agent.ui.theme.AccentEmeraldMuted
import com.whatsauto.agent.ui.theme.BackgroundDark
import com.whatsauto.agent.ui.theme.SurfaceDark
import com.whatsauto.agent.ui.theme.TextSecondary
import com.whatsauto.agent.update.ApkDownloaderInstaller

@Composable
fun WhatsAutoApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val todayRepliesCount by viewModel.todayRepliesCount.collectAsStateWithLifecycle()
    val totalRepliesCount by viewModel.totalRepliesCount.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val debugSimulateTamper by viewModel.debugSimulateTamper.collectAsStateWithLifecycle()
    val listenerConnected by viewModel.listenerConnected.collectAsStateWithLifecycle()
    val lastDiagnostic by viewModel.lastDiagnostic.collectAsStateWithLifecycle()

    var showAboutDialog by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAppResumed(context)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BackgroundDark,
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceDark,
                tonalElevation = 0.dp
            ) {
                AppDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentEmerald,
                            selectedTextColor = AccentEmerald,
                            indicatorColor = AccentEmeraldMuted,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.DASHBOARD.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(AppDestination.DASHBOARD.route) {
                DashboardScreen(
                    settings = settings,
                    permissionStatus = permissionStatus,
                    listenerConnected = listenerConnected,
                    lastDiagnostic = lastDiagnostic,
                    todayRepliesCount = todayRepliesCount,
                    totalRepliesCount = totalRepliesCount,
                    activeRulesCount = rules.count { it.isEnabled },
                    onToggleMaster = { enabled ->
                        viewModel.setMasterEnabled(context, enabled)
                    },
                    onRefreshPermissions = {
                        viewModel.onAppResumed(context)
                    },
                    onReconnectListener = {
                        viewModel.reconnectListener(context)
                    },
                    onOpenAbout = { showAboutDialog = true }
                )
            }

            composable(AppDestination.RULES.route) {
                RulesScreen(
                    rules = rules,
                    onToggleRule = viewModel::toggleRule,
                    onSaveRule = viewModel::saveRule,
                    onDeleteRule = viewModel::deleteRule,
                    onImportRules = viewModel::importRules
                )
            }

            composable(AppDestination.SIMULATOR.route) {
                SimulatorScreen(
                    debugSimulateTamper = debugSimulateTamper,
                    onSetDebugSimulateTamper = viewModel::setDebugSimulateTamper,
                    onEvaluate = viewModel::simulateMessage,
                    onEvaluateMissedCall = viewModel::simulateMissedCall
                )
            }

            composable(AppDestination.HISTORY_SETTINGS.route) {
                HistorySettingsScreen(
                    logs = logs,
                    settings = settings,
                    onClearHistory = viewModel::clearHistory,
                    onSetEnableWhatsApp = viewModel::setEnableWhatsApp,
                    onSetEnableWhatsAppBusiness = viewModel::setEnableWhatsAppBusiness,
                    onSetIgnoreGroups = viewModel::setIgnoreGroups,
                    onSetCooldownMinutes = viewModel::setCooldownMinutes,
                    onSetReplyDelaySeconds = viewModel::setReplyDelaySeconds,
                    onSetExcludedContactsCsv = viewModel::setExcludedContactsCsv,
                    onSetUseWhitelistMode = viewModel::setUseWhitelistMode,
                    onSetScheduleEnabled = viewModel::setScheduleEnabled,
                    onSetScheduleRange = viewModel::setScheduleRange,
                    onOpenAbout = { showAboutDialog = true }
                )
            }
        }
    }

    if (showAboutDialog) {
        AboutSupportDialog(
            isCheckingUpdate = updateState.isChecking,
            updateFeedbackMessage = updateState.feedbackMessage,
            onCheckUpdatesNow = { viewModel.checkForUpdates(manual = true) },
            onDismiss = { showAboutDialog = false }
        )
    }

    updateState.availableRelease?.let { release ->
        UpdateAvailableDialog(
            release = release,
            onDownloadAndInstall = {
                viewModel.dismissUpdateDialog()
                ApkDownloaderInstaller.downloadAndInstall(context, release)
            },
            onDismiss = viewModel::dismissUpdateDialog
        )
    }
}
