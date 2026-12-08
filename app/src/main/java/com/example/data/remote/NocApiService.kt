package com.example.data.remote

import com.example.data.model.AnalyzeRequest
import com.example.data.model.AnalyzeResponse
import com.example.data.model.DashboardResponse
import com.example.data.model.DevicesResponse
import com.example.data.model.HealthResponse
import com.example.data.model.IncidentsResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface NocApiService {

  @GET("api/health")
  suspend fun checkHealth(): HealthResponse

  @GET("api/dashboard")
  suspend fun getDashboard(): DashboardResponse

  @GET("api/devices")
  suspend fun getDevices(
    @Query("status") status: String? = null,
    @Query("type") type: String? = null,
    @Query("q") query: String? = null,
  ): DevicesResponse

  @GET("api/incidents")
  suspend fun getIncidents(
    @Query("status") status: String? = null,
    @Query("device") device: String? = null,
    @Query("from") fromDate: String? = null,
    @Query("to") toDate: String? = null,
    @Query("limit") limit: Int = 100,
  ): IncidentsResponse

  @POST("api/incidents/{id}/analyze")
  suspend fun analyzeIncident(
    @Path("id") incidentId: Long,
    @Body request: AnalyzeRequest = AnalyzeRequest(),
  ): AnalyzeResponse
}
