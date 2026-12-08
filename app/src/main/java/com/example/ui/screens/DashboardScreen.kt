package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DashboardResponse
import com.example.data.model.IncidentDto
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.MonoChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.UnconfiguredServerCard
import com.example.ui.components.UptimeTrendCanvas
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.UiState

@Composable
fun DashboardScreen(
  state: UiState<DashboardResponse>,
  onRetry: () -> Unit,
  onOpenSettings: () -> Unit,
  onIncidentClick: (IncidentDto) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      when (state) {
        UiState.Unconfigured -> {
          item { UnconfiguredServerCard(onOpenSettings = onOpenSettings) }
        }
        UiState.Loading -> {
          item {
            Box(
              modifier = Modifier.fillMaxWidth().height(240.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator()
                Text(
                  text = "Memuat ringkasan NOC...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
        is UiState.Error -> {
          item {
            ErrorRetryCard(
              message = state.message,
              onRetry = onRetry,
              onOpenSettings = onOpenSettings,
            )
          }
        }
        is UiState.Success -> {
          val summary = state.data.summary

          // 3 Primary NOC Summary Cards
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              MetricSummaryCard(
                title = "Online",
                value = summary.onlineCount.toString(),
                subtitle = "dari ${summary.totalTargets} target",
                accent = StatusOnline,
                icon = Icons.Rounded.CheckCircle,
                modifier = Modifier.weight(1f).testTag("summary_card_online"),
              )
              MetricSummaryCard(
                title = "Offline / LOS",
                value = summary.offlineOrLosCount.toString(),
                subtitle = "${summary.warningCount} warning",
                accent = if (summary.offlineOrLosCount > 0) StatusCritical else StatusOnline,
                icon = Icons.Rounded.WarningAmber,
                modifier = Modifier.weight(1f).testTag("summary_card_offline"),
              )
              MetricSummaryCard(
                title = "Gangguan Aktif",
                value = summary.activeIncidents.toString(),
                subtitle = "${summary.resolved24h} pulih 24j",
                accent = if (summary.activeIncidents > 0) StatusCritical else MaterialTheme.colorScheme.primary,
                icon = Icons.Rounded.NotificationsActive,
                modifier = Modifier.weight(1f).testTag("summary_card_incidents"),
              )
            }
          }

          // Uptime & Latency Breakdown Strip
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(
                      text = "Uptime Jaringan (24 Jam)",
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                      text = "Router/AP: ${summary.devicesOnline}/${summary.devicesTotal} • ONU OLT: ${summary.onusOnline}/${summary.onusTotal}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text = "${summary.uptimePct}%",
                      fontFamily = JetBrainsMonoFontFamily,
                      style = MaterialTheme.typography.headlineSmall,
                      color = if (summary.uptimePct >= 99.0) StatusOnline else StatusWarning,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary,
                      )
                      Text(
                        text = "${summary.avgLatencyMs} ms avg",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }

                UptimeTrendCanvas(points = state.data.uptimeTrend)
              }
            }
          }

          // Recent Incidents List Header
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Insiden Terbaru",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text = "Ketuk untuk Analisa AI",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          if (state.data.recentIncidents.isEmpty()) {
            item {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(18.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(Icons.Rounded.Dns, contentDescription = null, tint = StatusOnline)
                  Column {
                    Text("Semua Sistem Normal", style = MaterialTheme.typography.titleMedium)
                    Text(
                      "Belum ada log gangguan tercatat pada periode ini.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          } else {
            items(state.data.recentIncidents, key = { it.id }) { incident ->
              IncidentSummaryRowCard(
                incident = incident,
                onClick = { onIncidentClick(incident) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MetricSummaryCard(
  title: String,
  value: String,
  subtitle: String,
  accent: Color,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accent,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = value,
        fontFamily = JetBrainsMonoFontFamily,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun IncidentSummaryRowCard(
  incident: IncidentDto,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .testTag("incident_item_${incident.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        1.dp,
        if (incident.status == "OPEN") StatusCritical.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
      ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.Router,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = incident.deviceName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        StatusBadge(status = incident.status)
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MonoChip(text = incident.ipOrPon)
        StatusBadge(status = incident.incidentType)
        if (incident.hasAiAnalysis == 1 || !incident.aiAnalysisText.isNullOrBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(999.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                Icons.Rounded.AutoAwesome,
                contentDescription = "Sudah Dianalisa AI",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "AI",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
      }

      Text(
        text = incident.summaryMessage,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Mulai: ${formatTimestamp(incident.startedAt)} • Durasi: ${formatDuration(incident.durationSeconds)}",
          fontFamily = JetBrainsMonoFontFamily,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
          contentDescription = "Buka Detail Insiden",
          modifier = Modifier.size(14.dp),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
