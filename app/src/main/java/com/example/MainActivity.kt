package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.ServerSettingsBottomSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.IncidentDetailAiScreen
import com.example.ui.screens.IncidentsScreen
import com.example.ui.screens.MonitoringScreen
import com.example.ui.theme.NetPulseNocTheme
import com.example.ui.viewmodel.NocViewModel

enum class NocTab(
  val route: String,
  val title: String,
  val shortLabel: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  DASHBOARD(
    route = "dashboard",
    title = "Dashboard NOC",
    shortLabel = "Dashboard",
    selectedIcon = Icons.Filled.Dashboard,
    unselectedIcon = Icons.Outlined.Dashboard,
  ),
  MONITORING(
    route = "monitoring",
    title = "Monitoring IP & OLT",
    shortLabel = "IP & OLT",
    selectedIcon = Icons.Filled.Router,
    unselectedIcon = Icons.Outlined.Router,
  ),
  INCIDENTS(
    route = "incidents",
    title = "Riwayat Gangguan",
    shortLabel = "Gangguan",
    selectedIcon = Icons.Filled.History,
    unselectedIcon = Icons.Outlined.History,
  ),
  AI_DETAIL(
    route = "ai_detail",
    title = "Detail & Analisa AI",
    shortLabel = "Analisa AI",
    selectedIcon = Icons.Filled.Psychology,
    unselectedIcon = Icons.Outlined.Psychology,
  ),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: NocViewModel = viewModel()
      val serverConfig by viewModel.serverConfig.collectAsStateWithLifecycle()

      NetPulseNocTheme(themeMode = serverConfig.themeMode) {
        NetPulseNocApp(viewModel = viewModel)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetPulseNocApp(viewModel: NocViewModel) {
  val serverConfig by viewModel.serverConfig.collectAsStateWithLifecycle()
  val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val devicesState by viewModel.devicesState.collectAsStateWithLifecycle()
  val incidentsState by viewModel.incidentsState.collectAsStateWithLifecycle()
  val selectedIncident by viewModel.selectedIncident.collectAsStateWithLifecycle()
  val aiAnalysisState by viewModel.aiAnalysisState.collectAsStateWithLifecycle()
  val connectionTestState by viewModel.connectionTestState.collectAsStateWithLifecycle()

  val deviceCategory by viewModel.deviceCategory.collectAsStateWithLifecycle()
  val deviceStatus by viewModel.deviceStatus.collectAsStateWithLifecycle()
  val deviceSearch by viewModel.deviceSearch.collectAsStateWithLifecycle()

  val incidentStatus by viewModel.incidentStatus.collectAsStateWithLifecycle()
  val incidentDeviceQuery by viewModel.incidentDeviceQuery.collectAsStateWithLifecycle()
  val incidentDateFrom by viewModel.incidentDateFrom.collectAsStateWithLifecycle()
  val incidentDateTo by viewModel.incidentDateTo.collectAsStateWithLifecycle()

  var currentTab by rememberSaveable { mutableStateOf(NocTab.DASHBOARD) }
  var showSettingsSheet by remember { mutableStateOf(false) }

  BackHandler(enabled = currentTab != NocTab.DASHBOARD) {
    currentTab = NocTab.DASHBOARD
  }

  if (showSettingsSheet) {
    ServerSettingsBottomSheet(
      currentConfig = serverConfig,
      testState = connectionTestState,
      onTestAndSave = { url, token -> viewModel.testAndSaveConnection(url, token) },
      onThemeSelected = { mode -> viewModel.setThemeMode(mode) },
      onDismiss = {
        viewModel.resetConnectionTestState()
        showSettingsSheet = false
      },
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        TopAppBar(
          title = { Text(currentTab.title, style = MaterialTheme.typography.titleLarge) },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
          actions = {
            if (serverConfig.isConfigured) {
              IconButton(
                onClick = { viewModel.refreshAll() },
                modifier = Modifier.testTag("refresh_all_button"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan Data")
              }
            }
            IconButton(
              onClick = { showSettingsSheet = true },
              modifier = Modifier.testTag("open_server_settings_button"),
            ) {
              Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan Server & Tema")
            }
          },
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            NocTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.shortLabel,
                  )
                },
                label = { Text(tab.shortLabel, maxLines = 1) },
                modifier = Modifier.testTag("nav_tab_${tab.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            NocTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.shortLabel,
                  )
                },
                label = { Text(tab.shortLabel) },
                modifier = Modifier.testTag("rail_tab_${tab.route}"),
              )
            }
          }
        }

        when (currentTab) {
          NocTab.DASHBOARD ->
            DashboardScreen(
              state = dashboardState,
              onRetry = { viewModel.loadDashboard() },
              onOpenSettings = { showSettingsSheet = true },
              onIncidentClick = { incident ->
                viewModel.selectIncident(incident)
                currentTab = NocTab.AI_DETAIL
              },
            )
          NocTab.MONITORING ->
            MonitoringScreen(
              state = devicesState,
              categoryFilter = deviceCategory,
              statusFilter = deviceStatus,
              searchQuery = deviceSearch,
              onCategoryChange = { viewModel.updateDeviceFilters(category = it) },
              onStatusChange = { viewModel.updateDeviceFilters(status = it) },
              onSearchChange = { viewModel.updateDeviceFilters(query = it) },
              onRetry = { viewModel.loadDevices() },
              onOpenSettings = { showSettingsSheet = true },
            )
          NocTab.INCIDENTS ->
            IncidentsScreen(
              state = incidentsState,
              statusFilter = incidentStatus,
              deviceQuery = incidentDeviceQuery,
              fromDate = incidentDateFrom,
              toDate = incidentDateTo,
              onFiltersChange = { st, dev, from, to ->
                viewModel.updateIncidentFilters(st, dev, from, to)
              },
              onIncidentClick = { incident ->
                viewModel.selectIncident(incident)
                currentTab = NocTab.AI_DETAIL
              },
              onRetry = { viewModel.loadIncidents() },
              onOpenSettings = { showSettingsSheet = true },
            )
          NocTab.AI_DETAIL ->
            IncidentDetailAiScreen(
              isConfigured = serverConfig.isConfigured,
              selectedIncident = selectedIncident,
              allIncidentsState = incidentsState,
              aiState = aiAnalysisState,
              onSelectIncident = { viewModel.selectIncident(it) },
              onAnalyzeClick = { forceRefresh -> viewModel.analyzeSelectedIncident(forceRefresh) },
              onOpenSettings = { showSettingsSheet = true },
            )
        }
      }
    }
  }
}
