package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HealthResponse(
  val status: String,
  val service: String? = null,
  val timestamp: String? = null,
  val error: String? = null,
)

@JsonClass(generateAdapter = true)
data class DashboardResponse(
  val summary: DashboardSummary,
  val uptimeTrend: List<UptimeTrendPoint> = emptyList(),
  val recentIncidents: List<IncidentDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class DashboardSummary(
  val totalTargets: Int = 0,
  val onlineCount: Int = 0,
  val warningCount: Int = 0,
  val offlineOrLosCount: Int = 0,
  val activeIncidents: Int = 0,
  val resolved24h: Int = 0,
  val uptimePct: Double = 100.0,
  val avgLatencyMs: Double = 0.0,
  val devicesTotal: Int = 0,
  val devicesOnline: Int = 0,
  val onusTotal: Int = 0,
  val onusOnline: Int = 0,
)

@JsonClass(generateAdapter = true)
data class UptimeTrendPoint(
  @Json(name = "hour_label") val hourLabel: String,
  @Json(name = "uptime_pct") val uptimePct: Double,
  @Json(name = "avg_latency_ms") val avgLatencyMs: Double? = null,
)

@JsonClass(generateAdapter = true)
data class DevicesResponse(
  val ipDevices: List<IpDeviceDto> = emptyList(),
  val onus: List<OnuDeviceDto> = emptyList(),
  val ponPorts: List<PonPortDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class IpDeviceDto(
  val id: Long,
  @Json(name = "device_code") val deviceCode: String,
  val name: String,
  @Json(name = "device_type") val deviceType: String,
  @Json(name = "ip_address") val ipAddress: String,
  val location: String? = null,
  @Json(name = "mikrotik_interface") val mikrotikInterface: String? = null,
  val status: String,
  @Json(name = "latency_ms") val latencyMs: Double? = null,
  @Json(name = "packet_loss_pct") val packetLossPct: Double? = null,
  @Json(name = "last_checked_at") val lastCheckedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class OnuDeviceDto(
  val id: Long,
  @Json(name = "onu_code") val onuCode: String,
  @Json(name = "olt_name") val oltName: String,
  @Json(name = "olt_ip") val oltIp: String,
  @Json(name = "pon_port") val ponPort: String,
  @Json(name = "onu_index") val onuIndex: String,
  @Json(name = "customer_name") val customerName: String,
  @Json(name = "pppoe_username") val pppoeUsername: String? = null,
  @Json(name = "mac_address") val macAddress: String? = null,
  val status: String,
  @Json(name = "rx_power_dbm") val rxPowerDbm: Double? = null,
  @Json(name = "last_checked_at") val lastCheckedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class PonPortDto(
  val id: Long,
  @Json(name = "olt_name") val oltName: String,
  @Json(name = "olt_ip") val oltIp: String,
  @Json(name = "port_index") val portIndex: String,
  @Json(name = "port_label") val portLabel: String,
  @Json(name = "oper_status") val operStatus: String,
  @Json(name = "active_onu_count") val activeOnuCount: Int = 0,
  @Json(name = "total_onu_count") val totalOnuCount: Int = 0,
  @Json(name = "last_checked_at") val lastCheckedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class IncidentsResponse(
  val incidents: List<IncidentDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class IncidentDto(
  val id: Long,
  @Json(name = "target_type") val targetType: String,
  @Json(name = "target_id") val targetId: String,
  @Json(name = "device_name") val deviceName: String,
  @Json(name = "ip_or_pon") val ipOrPon: String,
  val severity: String,
  @Json(name = "incident_type") val incidentType: String,
  val status: String,
  @Json(name = "started_at") val startedAt: String,
  @Json(name = "resolved_at") val resolvedAt: String? = null,
  @Json(name = "duration_seconds") val durationSeconds: Long? = null,
  @Json(name = "failure_count_at_open") val failureCountAtOpen: Int? = null,
  @Json(name = "technical_snapshot") val technicalSnapshot: Map<String, Any?>? = null,
  @Json(name = "summary_message") val summaryMessage: String,
  @Json(name = "ai_analysis_text") val aiAnalysisText: String? = null,
  @Json(name = "ai_analyzed_at") val aiAnalyzedAt: String? = null,
  @Json(name = "has_ai_analysis") val hasAiAnalysis: Int? = null,
)

@JsonClass(generateAdapter = true)
data class AnalyzeRequest(
  val forceRefresh: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class AnalyzeResponse(
  val incidentId: Long,
  val cached: Boolean = false,
  val analyzedAt: String? = null,
  val analysis: String,
)
