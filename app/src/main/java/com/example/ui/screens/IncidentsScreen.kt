package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.IncidentDto
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.MonoChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.UnconfiguredServerCard
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOnline
import com.example.ui.viewmodel.IncidentStatusFilter
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentsScreen(
  state: UiState<List<IncidentDto>>,
  statusFilter: IncidentStatusFilter,
  deviceQuery: String,
  fromDate: String,
  toDate: String,
  onFiltersChange: (IncidentStatusFilter, String, String, String) -> Unit,
  onIncidentClick: (IncidentDto) -> Unit,
  onRetry: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showFromDatePicker by remember { mutableStateOf(false) }
  var showToDatePicker by remember { mutableStateOf(false) }

  if (showFromDatePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showFromDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val formatted = pickerState.selectedDateMillis?.let { formatUtcDate(it) } ?: ""
            onFiltersChange(statusFilter, deviceQuery, formatted, toDate)
            showFromDatePicker = false
          }
        ) {
          Text("Pilih")
        }
      },
      dismissButton = {
        TextButton(onClick = { showFromDatePicker = false }) { Text("Batal") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (showToDatePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showToDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val formatted = pickerState.selectedDateMillis?.let { formatUtcDate(it) } ?: ""
            onFiltersChange(statusFilter, deviceQuery, fromDate, formatted)
            showToDatePicker = false
          }
        ) {
          Text("Pilih")
        }
      },
      dismissButton = {
        TextButton(onClick = { showToDatePicker = false }) { Text("Batal") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (state is UiState.Unconfigured) {
        item { UnconfiguredServerCard(onOpenSettings = onOpenSettings) }
        return@LazyColumn
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = deviceQuery,
            onValueChange = { onFiltersChange(statusFilter, it, fromDate, toDate) },
            placeholder = { Text("Filter nama perangkat, IP, atau port PON...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Filter Perangkat") },
            trailingIcon = {
              if (deviceQuery.isNotEmpty()) {
                IconButton(onClick = { onFiltersChange(statusFilter, "", fromDate, toDate) }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Hapus Filter")
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("incident_device_filter_input"),
          )

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(IncidentStatusFilter.entries) { st ->
              FilterChip(
                selected = statusFilter == st,
                onClick = { onFiltersChange(st, deviceQuery, fromDate, toDate) },
                label = { Text(st.label) },
                modifier = Modifier.testTag("incident_status_chip_${st.name.lowercase()}"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = fromDate.isNotBlank(),
              onClick = { showFromDatePicker = true },
              leadingIcon = {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text(if (fromDate.isNotBlank()) "Dari: $fromDate" else "Dari Tanggal") },
              modifier = Modifier.weight(1f).testTag("incident_date_from_chip"),
            )
            FilterChip(
              selected = toDate.isNotBlank(),
              onClick = { showToDatePicker = true },
              leadingIcon = {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text(if (toDate.isNotBlank()) "Sampai: $toDate" else "Sampai Tanggal") },
              modifier = Modifier.weight(1f).testTag("incident_date_to_chip"),
            )
            if (fromDate.isNotBlank() || toDate.isNotBlank()) {
              IconButton(
                onClick = { onFiltersChange(statusFilter, deviceQuery, "", "") },
                modifier = Modifier.testTag("clear_incident_dates_button"),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Reset Tanggal")
              }
            }
          }
        }
      }

      when (state) {
        UiState.Loading -> {
          item {
            Box(
              modifier = Modifier.fillMaxWidth().height(200.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator()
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
          val incidents = state.data
          if (incidents.isEmpty()) {
            item {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(20.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = StatusOnline)
                  Column {
                    Text("Tidak Ada Log Gangguan", style = MaterialTheme.typography.titleMedium)
                    Text(
                      "Belum ada insiden yang sesuai dengan filter tanggal atau perangkat.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          } else {
            items(incidents, key = { it.id }) { incident ->
              IncidentHistoryCard(
                incident = incident,
                onClick = { onIncidentClick(incident) },
              )
            }
          }
        }
        UiState.Unconfigured -> Unit
      }
    }
  }
}

@Composable
private fun IncidentHistoryCard(
  incident: IncidentDto,
  onClick: () -> Unit,
) {
  Card(
    modifier =
      Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("history_incident_${incident.id}"),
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
        Text(
          text = "#${incident.id} • ${incident.deviceName}",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f),
        )
        StatusBadge(status = incident.status)
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MonoChip(text = incident.ipOrPon)
        StatusBadge(status = incident.incidentType)
      }

      Text(
        text = incident.summaryMessage,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Mulai   : ${formatTimestamp(incident.startedAt)}",
          fontFamily = JetBrainsMonoFontFamily,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Selesai : ${formatTimestamp(incident.resolvedAt)}",
          fontFamily = JetBrainsMonoFontFamily,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Durasi  : ${formatDuration(incident.durationSeconds)}",
          fontFamily = JetBrainsMonoFontFamily,
          style = MaterialTheme.typography.labelSmall,
          color = if (incident.status == "OPEN") StatusCritical else StatusOnline,
        )
      }
    }
  }
}

private fun formatUtcDate(millis: Long): String {
  val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  formatter.timeZone = TimeZone.getTimeZone("UTC")
  return formatter.format(Date(millis))
}
