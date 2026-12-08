package com.example.data.repository

import com.example.data.model.AnalyzeRequest
import com.example.data.model.AnalyzeResponse
import com.example.data.model.DashboardResponse
import com.example.data.model.DevicesResponse
import com.example.data.model.HealthResponse
import com.example.data.model.IncidentDto
import com.example.data.remote.DynamicServerManager
import java.io.IOException
import retrofit2.HttpException

sealed interface ResourceResult<out T> {
  data class Success<T>(val data: T) : ResourceResult<T>
  data class Error(val message: String, val isAuthError: Boolean = false) : ResourceResult<Nothing>
}

class NocRepository(private val serverManager: DynamicServerManager) {

  fun updateCredentials(serverUrl: String, bearerToken: String) {
    serverManager.baseUrl = serverUrl
    serverManager.bearerToken = bearerToken
  }

  suspend fun checkHealth(serverUrl: String): ResourceResult<HealthResponse> {
    serverManager.baseUrl = serverUrl
    return safeCall { serverManager.apiService.checkHealth() }
  }

  suspend fun fetchDashboard(): ResourceResult<DashboardResponse> = safeCall {
    serverManager.apiService.getDashboard()
  }

  suspend fun fetchDevices(
    status: String? = null,
    type: String? = null,
    query: String? = null,
  ): ResourceResult<DevicesResponse> = safeCall {
    serverManager.apiService.getDevices(
      status = status?.takeIf { it != "ALL" },
      type = type?.takeIf { it != "ALL" },
      query = query?.takeIf { it.isNotBlank() },
    )
  }

  suspend fun fetchIncidents(
    status: String? = null,
    device: String? = null,
    fromDate: String? = null,
    toDate: String? = null,
  ): ResourceResult<List<IncidentDto>> = safeCall {
    serverManager.apiService.getIncidents(
      status = status?.takeIf { it != "ALL" },
      device = device?.takeIf { it.isNotBlank() },
      fromDate = fromDate?.takeIf { it.isNotBlank() },
      toDate = toDate?.takeIf { it.isNotBlank() },
    ).incidents
  }

  suspend fun analyzeIncident(
    incidentId: Long,
    forceRefresh: Boolean = false,
  ): ResourceResult<AnalyzeResponse> = safeCall {
    serverManager.apiService.analyzeIncident(
      incidentId = incidentId,
      request = AnalyzeRequest(forceRefresh = forceRefresh),
    )
  }

  private suspend fun <T> safeCall(block: suspend () -> T): ResourceResult<T> {
    return try {
      ResourceResult.Success(block())
    } catch (e: HttpException) {
      val msg =
        when (e.code()) {
          401 -> "Token Bearer tidak valid atau ditolak server (HTTP 401)."
          404 -> "Endpoint atau data tidak ditemukan di backend (HTTP 404)."
          500, 502, 503 -> "Server backend atau database sedang bermasalah (HTTP ${e.code()})."
          else -> "Gagal terhubung ke API (HTTP ${e.code()})."
        }
      ResourceResult.Error(msg, isAuthError = e.code() == 401)
    } catch (e: IOException) {
      ResourceResult.Error(
        "Tidak dapat menjangkau server VPS (${e.localizedMessage ?: "Network timeout"})."
      )
    } catch (e: IllegalStateException) {
      ResourceResult.Error(e.message ?: "Konfigurasi server belum lengkap.")
    } catch (e: Exception) {
      ResourceResult.Error(e.localizedMessage ?: "Terjadi kesalahan tak terduga.")
    }
  }
}
