package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.IncidentDto
import com.example.ui.components.MonoChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.UnconfiguredServerCard
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusCritical
import com.example.ui.viewmodel.AiAnalysisUiState
import com.example.ui.viewmodel.UiState

@Composable
fun IncidentDetailAiScreen(
  isConfigured: Boolean,
  selectedIncident: IncidentDto?,
  allIncidentsState: UiState<List<IncidentDto>>,
  aiState: AiAnalysisUiState,
  onSelectIncident: (IncidentDto) -> Unit,
  onAnalyzeClick: (Boolean) -> Unit,
  onOpenSettings: () -> Unit,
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
      if (!isConfigured) {
        item { UnconfiguredServerCard(onOpenSettings = onOpenSettings) }
        return@LazyColumn
      }

      // Quick selector if there are incidents loaded
      if (allIncidentsState is UiState.Success && allIncidentsState.data.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Pilih Insiden untuk Analisa",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(allIncidentsState.data.take(10), key = { it.id }) { item ->
                FilterChip(
                  selected = selectedIncident?.id == item.id,
                  onClick = { onSelectIncident(item) },
                  label = { Text("#${item.id} ${item.deviceName}") },
                  modifier = Modifier.testTag("select_incident_chip_${item.id}"),
                )
              }
            }
          }
        }
      }

      if (selectedIncident == null) {
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Psychology,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
              )
              Text(
                text = "Belum Ada Insiden Dipilih",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text = "Ketuk salah satu item gangguan di Dashboard atau Riwayat Gangguan untuk melihat detail teknis dan menjalankan Analisa Penyebab dengan AI.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        return@LazyColumn
      }

      // Technical Details Card
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Insiden #${selectedIncident.id}",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              StatusBadge(status = selectedIncident.status)
            }

            Text(
              text = selectedIncident.deviceName,
              style = MaterialTheme.typography.headlineSmall,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              MonoChip(text = selectedIncident.ipOrPon)
              StatusBadge(status = selectedIncident.incidentType)
              MonoChip(text = selectedIncident.targetType)
            }

            Text(
              text = selectedIncident.summaryMessage,
              style = MaterialTheme.typography.bodyLarge,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            DetailRow("Waktu Mulai", formatTimestamp(selectedIncident.startedAt))
            DetailRow("Waktu Pulih", formatTimestamp(selectedIncident.resolvedAt))
            DetailRow("Durasi Gangguan", formatDuration(selectedIncident.durationSeconds))
            DetailRow(
              "Debounce Trigger",
              "${selectedIncident.failureCountAtOpen ?: 2}x polling gagal beruntun",
            )

            if (!selectedIncident.technicalSnapshot.isNullOrEmpty()) {
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  Icons.Rounded.Terminal,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "Snapshot Telemetri Teknis",
                  style = MaterialTheme.typography.labelMedium,
                )
              }
              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                selectedIncident.technicalSnapshot.forEach { (k, v) ->
                  Text(
                    text = "$k: ${v ?: "-"}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
      }

      // AI Analysis Action Button
      item {
        Button(
          onClick = { onAnalyzeClick(false) },
          enabled = aiState !is AiAnalysisUiState.Loading,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("analyze_with_ai_button"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          if (aiState is AiAnalysisUiState.Loading) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("Menganalisa Log dengan Gemini AI...")
          } else {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Analisa Penyebab dengan AI")
          }
        }
      }

      // AI Diagnosis Result Card
      item {
        AnimatedVisibility(visible = aiState !is AiAnalysisUiState.Idle) {
          when (aiState) {
            is AiAnalysisUiState.Success -> {
              Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                      )
                      Text(
                        text = "Diagnosa & Langkah Teknisi (AI)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    OutlinedButton(
                      onClick = { onAnalyzeClick(true) },
                      modifier = Modifier.testTag("reanalyze_ai_button"),
                    ) {
                      Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Analisa Ulang",
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }

                  Text(
                    text = aiState.result.analysis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )

                  Text(
                    text =
                      if (aiState.result.cached) "Hasil tersimpan di database • ${formatTimestamp(aiState.result.analyzedAt)}"
                      else "Dianalisa langsung oleh Gemini API • ${formatTimestamp(aiState.result.analyzedAt)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            is AiAnalysisUiState.Error -> {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = "Gagal menjalankan analisa AI: ${aiState.message}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = StatusCritical,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
            else -> Unit
          }
        }
      }
    }
  }
}

@Composable
private fun DetailRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
