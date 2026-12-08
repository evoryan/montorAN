package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ServerConfig
import com.example.data.local.ServerPreferences
import com.example.data.local.ThemeMode
import com.example.data.model.AnalyzeResponse
import com.example.data.model.DashboardResponse
import com.example.data.model.DevicesResponse
import com.example.data.model.IncidentDto
import com.example.data.remote.DynamicServerManager
import com.example.data.repository.NocRepository
import com.example.data.repository.ResourceResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Unconfigured : UiState<Nothing>
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiAnalysisUiState {
  data object Idle : AiAnalysisUiState
  data object Loading : AiAnalysisUiState
  data class Success(val result: AnalyzeResponse) : AiAnalysisUiState
  data class Error(val message: String) : AiAnalysisUiState
}

sealed interface ConnectionTestState {
  data object Idle : ConnectionTestState
  data object Testing : ConnectionTestState
  data class Success(val message: String) : ConnectionTestState
  data class Error(val message: String) : ConnectionTestState
}

enum class DeviceCategoryFilter(val label: String, val apiParam: String) {
  ALL("Semua", "ALL"),
  ROUTER_IP("Router / AP", "IP"),
  OLT_ONU("ONU C-Data", "ONU"),
}

enum class DeviceStatusFilter(val label: String, val apiParam: String) {
  ALL("Semua", "ALL"),
  ONLINE("Online", "ONLINE"),
  DOWN_LOS("LOS / Down", "DOWN_LOS"),
  WARNING("High Latency / Redaman", "WARNING"),
}

enum class IncidentStatusFilter(val label: String, val apiParam: String) {
  ALL("Semua", "ALL"),
  OPEN("Aktif (OPEN)", "OPEN"),
  RESOLVED("Pulih (RESOLVED)", "RESOLVED"),
}

class NocViewModel(application: Application) : AndroidViewModel(application) {

  private val preferences = ServerPreferences(application.applicationContext)
  private val serverManager = DynamicServerManager()
  private val repository = NocRepository(serverManager)

  val serverConfig: StateFlow<ServerConfig> =
    preferences.serverConfigFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = ServerConfig(),
    )

  private val _dashboardState = MutableStateFlow<UiState<DashboardResponse>>(UiState.Unconfigured)
  val dashboardState: StateFlow<UiState<DashboardResponse>> = _dashboardState.asStateFlow()

  private val _devicesState = MutableStateFlow<UiState<DevicesResponse>>(UiState.Unconfigured)
  val devicesState: StateFlow<UiState<DevicesResponse>> = _devicesState.asStateFlow()

  private val _incidentsState = MutableStateFlow<UiState<List<IncidentDto>>>(UiState.Unconfigured)
  val incidentsState: StateFlow<UiState<List<IncidentDto>>> = _incidentsState.asStateFlow()

  private val _selectedIncident = MutableStateFlow<IncidentDto?>(null)
  val selectedIncident: StateFlow<IncidentDto?> = _selectedIncident.asStateFlow()

  private val _aiAnalysisState = MutableStateFlow<AiAnalysisUiState>(AiAnalysisUiState.Idle)
  val aiAnalysisState: StateFlow<AiAnalysisUiState> = _aiAnalysisState.asStateFlow()

  private val _connectionTestState =
    MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
  val connectionTestState: StateFlow<ConnectionTestState> = _connectionTestState.asStateFlow()

  // Monitoring filters
  private val _deviceCategory = MutableStateFlow(DeviceCategoryFilter.ALL)
  val deviceCategory: StateFlow<DeviceCategoryFilter> = _deviceCategory.asStateFlow()

  private val _deviceStatus = MutableStateFlow(DeviceStatusFilter.ALL)
  val deviceStatus: StateFlow<DeviceStatusFilter> = _deviceStatus.asStateFlow()

  private val _deviceSearch = MutableStateFlow("")
  val deviceSearch: StateFlow<String> = _deviceSearch.asStateFlow()

  // Incident filters
  private val _incidentStatus = MutableStateFlow(IncidentStatusFilter.ALL)
  val incidentStatus: StateFlow<IncidentStatusFilter> = _incidentStatus.asStateFlow()

  private val _incidentDeviceQuery = MutableStateFlow("")
  val incidentDeviceQuery: StateFlow<String> = _incidentDeviceQuery.asStateFlow()

  private val _incidentDateFrom = MutableStateFlow("")
  val incidentDateFrom: StateFlow<String> = _incidentDateFrom.asStateFlow()

  private val _incidentDateTo = MutableStateFlow("")
  val incidentDateTo: StateFlow<String> = _incidentDateTo.asStateFlow()

  init {
    viewModelScope.launch {
      preferences.serverConfigFlow.collectLatest { cfg ->
        repository.updateCredentials(cfg.serverUrl, cfg.bearerToken)
        if (cfg.isConfigured) {
          refreshAll()
        } else {
          _dashboardState.value = UiState.Unconfigured
          _devicesState.value = UiState.Unconfigured
          _incidentsState.value = UiState.Unconfigured
        }
      }
    }
  }

  fun refreshAll() {
    if (!serverConfig.value.isConfigured) return
    loadDashboard()
    loadDevices()
    loadIncidents()
  }

  fun loadDashboard() {
    if (!serverConfig.value.isConfigured) {
      _dashboardState.value = UiState.Unconfigured
      return
    }
    viewModelScope.launch {
      _dashboardState.value = UiState.Loading
      when (val res = repository.fetchDashboard()) {
        is ResourceResult.Success -> {
          _dashboardState.value = UiState.Success(res.data)
          if (_selectedIncident.value == null && res.data.recentIncidents.isNotEmpty()) {
            selectIncident(res.data.recentIncidents.first())
          }
        }
        is ResourceResult.Error -> _dashboardState.value = UiState.Error(res.message)
      }
    }
  }

  fun loadDevices() {
    if (!serverConfig.value.isConfigured) {
      _devicesState.value = UiState.Unconfigured
      return
    }
    viewModelScope.launch {
      _devicesState.value = UiState.Loading
      val res =
        repository.fetchDevices(
          status = _deviceStatus.value.apiParam,
          type = _deviceCategory.value.apiParam,
          query = _deviceSearch.value,
        )
      _devicesState.value =
        when (res) {
          is ResourceResult.Success -> UiState.Success(res.data)
          is ResourceResult.Error -> UiState.Error(res.message)
        }
    }
  }

  fun loadIncidents() {
    if (!serverConfig.value.isConfigured) {
      _incidentsState.value = UiState.Unconfigured
      return
    }
    viewModelScope.launch {
      _incidentsState.value = UiState.Loading
      val res =
        repository.fetchIncidents(
          status = _incidentStatus.value.apiParam,
          device = _incidentDeviceQuery.value,
          fromDate = _incidentDateFrom.value,
          toDate = _incidentDateTo.value,
        )
      when (res) {
        is ResourceResult.Success -> {
          _incidentsState.value = UiState.Success(res.data)
          val current = _selectedIncident.value
          if (current == null && res.data.isNotEmpty()) {
            selectIncident(res.data.first())
          } else if (current != null) {
            res.data.find { it.id == current.id }?.let { updated ->
              _selectedIncident.value = updated
            }
          }
        }
        is ResourceResult.Error -> _incidentsState.value = UiState.Error(res.message)
      }
    }
  }

  fun updateDeviceFilters(
    category: DeviceCategoryFilter = _deviceCategory.value,
    status: DeviceStatusFilter = _deviceStatus.value,
    query: String = _deviceSearch.value,
  ) {
    _deviceCategory.value = category
    _deviceStatus.value = status
    _deviceSearch.value = query
    loadDevices()
  }

  fun updateIncidentFilters(
    status: IncidentStatusFilter = _incidentStatus.value,
    deviceQuery: String = _incidentDeviceQuery.value,
    fromDate: String = _incidentDateFrom.value,
    toDate: String = _incidentDateTo.value,
  ) {
    _incidentStatus.value = status
    _incidentDeviceQuery.value = deviceQuery
    _incidentDateFrom.value = fromDate
    _incidentDateTo.value = toDate
    loadIncidents()
  }

  fun selectIncident(incident: IncidentDto) {
    _selectedIncident.value = incident
    val cachedText = incident.aiAnalysisText
    _aiAnalysisState.value =
      if (!cachedText.isNullOrBlank()) {
        AiAnalysisUiState.Success(
          AnalyzeResponse(
            incidentId = incident.id,
            cached = true,
            analyzedAt = incident.aiAnalyzedAt,
            analysis = cachedText,
          )
        )
      } else {
        AiAnalysisUiState.Idle
      }
  }

  fun analyzeSelectedIncident(forceRefresh: Boolean = false) {
    val incident = _selectedIncident.value ?: return
    viewModelScope.launch {
      _aiAnalysisState.value = AiAnalysisUiState.Loading
      when (val res = repository.analyzeIncident(incident.id, forceRefresh)) {
        is ResourceResult.Success -> {
          _aiAnalysisState.value = AiAnalysisUiState.Success(res.data)
          _selectedIncident.value =
            incident.copy(
              aiAnalysisText = res.data.analysis,
              aiAnalyzedAt = res.data.analyzedAt,
            )
        }
        is ResourceResult.Error -> {
          _aiAnalysisState.value = AiAnalysisUiState.Error(res.message)
        }
      }
    }
  }

  fun testAndSaveConnection(url: String, token: String) {
    val cleanUrl = url.trim().trimEnd('/')
    val cleanToken = token.trim()
    if (cleanUrl.isBlank() || (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://"))) {
      _connectionTestState.value =
        ConnectionTestState.Error("URL harus diawali http:// atau https://")
      return
    }
    if (cleanToken.isBlank()) {
      _connectionTestState.value = ConnectionTestState.Error("Bearer Token tidak boleh kosong")
      return
    }

    viewModelScope.launch {
      _connectionTestState.value = ConnectionTestState.Testing
      repository.updateCredentials(cleanUrl, cleanToken)
      when (val health = repository.checkHealth(cleanUrl)) {
        is ResourceResult.Success -> {
          when (val authCheck = repository.fetchDashboard()) {
            is ResourceResult.Success -> {
              preferences.saveConnection(cleanUrl, cleanToken)
              _connectionTestState.value =
                ConnectionTestState.Success("Terhubung ke ${health.data.service ?: "VPS NOC"}")
            }
            is ResourceResult.Error -> {
              _connectionTestState.value = ConnectionTestState.Error(authCheck.message)
            }
          }
        }
        is ResourceResult.Error -> {
          _connectionTestState.value = ConnectionTestState.Error(health.message)
        }
      }
    }
  }

  fun saveConnectionWithoutTesting(url: String, token: String) {
    viewModelScope.launch {
      preferences.saveConnection(url, token)
      _connectionTestState.value = ConnectionTestState.Idle
    }
  }

  fun resetConnectionTestState() {
    _connectionTestState.value = ConnectionTestState.Idle
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { preferences.saveThemeMode(mode) }
  }
}
