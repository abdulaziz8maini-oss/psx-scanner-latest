package com.example.psxscanner.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.psxscanner.data.AppTab
import com.example.psxscanner.ui.components.GitHubSyncSettingsDialog
import com.example.psxscanner.ui.components.StockDetailSheet
import com.example.psxscanner.ui.screens.ScreenerScreen
import com.example.psxscanner.ui.screens.SectorsScreen
import com.example.psxscanner.ui.screens.SipPlannerScreen
import com.example.psxscanner.ui.theme.AccentEmeraldBright
import com.example.psxscanner.ui.theme.AccentEmeraldSoft
import com.example.psxscanner.ui.theme.BgDeep
import com.example.psxscanner.ui.theme.BgHeader
import com.example.psxscanner.ui.theme.TextMuted

private data class NavTabMeta(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabMeta(AppTab.SCREENER, Icons.Filled.Analytics, Icons.Outlined.Analytics),
    NavTabMeta(AppTab.SECTORS, Icons.Filled.Factory, Icons.Outlined.Factory),
    NavTabMeta(AppTab.SIP, Icons.Filled.Calculate, Icons.Outlined.Calculate)
)

@Composable
fun PsxScannerApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importJsonUri(uri)
        }
    }

    // Auto-refresh from GitHub when returning to the app if data is stale (>15 min)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    // Back from secondary tabs returns to Screener
    if (state.activeTab != AppTab.SCREENER && state.selectedStock == null && !state.showGitHubSettingsDialog) {
        BackHandler { viewModel.selectTab(AppTab.SCREENER) }
    }

    val onUploadClick = {
        openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }
    val onSyncClick = { viewModel.syncFromGitHub(isAuto = false) }
    val onOpenSettingsClick = viewModel::openGitHubSettings

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
    ) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            containerColor = BgDeep,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWide) {
                    NavigationBar(containerColor = BgHeader) {
                        NAV_TABS.forEach { meta ->
                            val selected = state.activeTab == meta.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(meta.tab) },
                                modifier = Modifier.testTag("nav_tab_${meta.tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) meta.selectedIcon else meta.unselectedIcon,
                                        contentDescription = meta.tab.label
                                    )
                                },
                                label = { Text(meta.tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentEmeraldBright,
                                    selectedTextColor = AccentEmeraldBright,
                                    indicatorColor = AccentEmeraldSoft,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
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
                if (isWide) {
                    NavigationRail(
                        containerColor = BgHeader,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        NAV_TABS.forEach { meta ->
                            val selected = state.activeTab == meta.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(meta.tab) },
                                modifier = Modifier.testTag("nav_rail_${meta.tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) meta.selectedIcon else meta.unselectedIcon,
                                        contentDescription = meta.tab.label
                                    )
                                },
                                label = { Text(meta.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AccentEmeraldBright,
                                    selectedTextColor = AccentEmeraldBright,
                                    indicatorColor = AccentEmeraldSoft,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                when (state.activeTab) {
                    AppTab.SCREENER -> ScreenerScreen(
                        state = state,
                        isWide = isWide,
                        onSyncGitHub = onSyncClick,
                        onOpenSettings = onOpenSettingsClick,
                        onUpload = onUploadClick,
                        onToggleWarnings = viewModel::toggleWarningsExpanded,
                        onQueryChange = viewModel::updateQuery,
                        onVerdictChange = viewModel::updateVerdict,
                        onToggleMoreFilters = viewModel::toggleMoreFiltersExpanded,
                        onSectorChange = viewModel::updateSector,
                        onStatusChange = viewModel::updateStatus,
                        onLiquidityChange = viewModel::updateLiquidity,
                        onPresetChange = viewModel::applyPreset,
                        onToggleWeights = viewModel::toggleWeightsExpanded,
                        onWeightsChange = viewModel::updateWeights,
                        onToggleInvestableOnly = viewModel::toggleInvestableOnly,
                        onToggleUsd = viewModel::toggleUsd,
                        onToggleLowDebt = viewModel::toggleLowDebt,
                        onToggleHighDiv = viewModel::toggleHighDiv,
                        onToggleNoCircDebt = viewModel::toggleNoCircDebt,
                        onResetFilters = viewModel::resetFilters,
                        onSelectSort = viewModel::selectSort,
                        onOpenStock = viewModel::openStockDetail,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.SECTORS -> SectorsScreen(
                        state = state,
                        isWide = isWide,
                        onSyncGitHub = onSyncClick,
                        onOpenSettings = onOpenSettingsClick,
                        onUpload = onUploadClick,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.SIP -> SipPlannerScreen(
                        state = state,
                        isWide = isWide,
                        onSyncGitHub = onSyncClick,
                        onOpenSettings = onOpenSettingsClick,
                        onUpload = onUploadClick,
                        onUpdateSip = viewModel::updateSip,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val selectedStock = state.selectedStock
        if (selectedStock != null) {
            StockDetailSheet(
                stock = selectedStock,
                onDismiss = viewModel::closeStockDetail
            )
        }

        if (state.showGitHubSettingsDialog) {
            GitHubSyncSettingsDialog(
                currentUrl = state.githubUrl,
                autoRefreshEnabled = state.autoRefreshEnabled,
                onDismiss = viewModel::closeGitHubSettings,
                onSaveAndSync = viewModel::saveGitHubSettingsAndSync,
                onReloadBundled = { viewModel.reloadBundledData(showToast = true) },
                onUploadJson = {
                    viewModel.closeGitHubSettings()
                    onUploadClick()
                }
            )
        }
    }
}
