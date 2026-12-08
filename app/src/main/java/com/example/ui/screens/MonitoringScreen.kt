package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DevicesResponse
import com.example.data.model.IpDeviceDto
import com.example.data.model.OnuDeviceDto
import com.example.data.model.PonPortDto
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.MonoChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.UnconfiguredServerCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.DeviceCategoryFilter
import com.example.ui.viewmodel.DeviceStatusFilter
import com.example.ui.viewmodel.UiState

@Composable
fun MonitoringScreen(
  state: UiState<DevicesResponse>,
  categoryFilter: DeviceCategoryFilter,
  statusFilter: DeviceStatusFilter,
  searchQuery: String,
  onCategoryChange: (DeviceCategoryFilter) -> Unit,
  onStatusChange: (DeviceStatusFilter) -> Unit,
  onSearchChange: (String) -> Unit,
  onRetry: () -> Unit,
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (state is UiState.Unconfigured) {
        item { UnconfiguredServerCard(onOpenSettings = onOpenSettings) }
        return@LazyColumn
      }

      // Search Bar & Filter Chips
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Cari IP, nama router, pelanggan ONU, atau MAC...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari Perangkat") },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Hapus Pencarian")
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("device_search_input"),
          )

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DeviceCategoryFilter.entries) { cat ->
              FilterChip(
                selected = categoryFilter == cat,
                onClick = { onCategoryChange(cat) },
                label = { Text(cat.label) },
                modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}"),
              )
            }
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DeviceStatusFilter.entries) { st ->
              FilterChip(
                selected = statusFilter == st,
                onClick = { onStatusChange(st) },
                label = { Text(st.label) },
                modifier = Modifier.testTag("status_chip_${st.name.lowercase()}"),
              )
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
          val data = state.data

          // OLT PON Ports Overview strip if available
          if (data.ponPorts.isNotEmpty() && categoryFilter != DeviceCategoryFilter.ROUTER_IP) {
            item {
              Text(
                text = "Port PON OLT C-Data (${data.ponPorts.size})",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(data.ponPorts, key = { it.id }) { port ->
                  PonPortCard(port = port)
                }
              }
            }
          }

          // Monitored Router / AP / IP Devices
          if (categoryFilter != DeviceCategoryFilter.OLT_ONU) {
            item {
              Text(
                text = "Router MikroTik & IP Target (${data.ipDevices.size})",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            if (data.ipDevices.isEmpty()) {
              item { EmptyFilterMessage("Tidak ada perangkat IP yang cocok dengan filter.") }
            } else {
              items(data.ipDevices, key = { "ip_${it.id}" }) { device ->
                IpDeviceCard(device = device)
              }
            }
          }

          // C-Data OLT ONUs
          if (categoryFilter != DeviceCategoryFilter.ROUTER_IP) {
            item {
              Text(
                text = "ONU / ONT Pelanggan OLT C-Data (${data.onus.size})",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            if (data.onus.isEmpty()) {
              item { EmptyFilterMessage("Tidak ada ONU C-Data yang cocok dengan filter.") }
            } else {
              items(data.onus, key = { "onu_${it.id}" }) { onu ->
                OnuDeviceCard(onu = onu)
              }
            }
          }
        }
        UiState.Unconfigured -> Unit
      }
    }
  }
}

@Composable
private fun PonPortCard(port: PonPortDto) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          Icons.Rounded.Cable,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(text = port.portLabel, style = MaterialTheme.typography.titleMedium)
        StatusBadge(status = port.operStatus)
      }
      Text(
        text = "ONU Aktif: ${port.activeOnuCount}/${port.totalOnuCount}",
        fontFamily = JetBrainsMonoFontFamily,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun IpDeviceCard(device: IpDeviceDto) {
  val latencyColor =
    when {
      device.status == "DOWN" -> StatusCritical
      device.status == "HIGH_LATENCY" -> StatusWarning
      else -> StatusOnline
    }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("ip_device_card_${device.id}"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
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
            Icons.Rounded.Router,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = device.name,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (!device.location.isNullOrBlank()) {
              Text(
                text = device.location,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        StatusBadge(status = device.status)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          MonoChip(text = device.ipAddress)
          if (!device.mikrotikInterface.isNullOrBlank()) {
            MonoChip(text = device.mikrotikInterface)
          }
        }
        Text(
          text =
            if (device.latencyMs != null) "${device.latencyMs} ms"
            else "Loss ${device.packetLossPct?.toInt() ?: 100}%",
          fontFamily = JetBrainsMonoFontFamily,
          style = MaterialTheme.typography.labelMedium,
          color = latencyColor,
        )
      }

      Text(
        text = "Cek terakhir: ${formatTimestamp(device.lastCheckedAt)}",
        fontFamily = JetBrainsMonoFontFamily,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun OnuDeviceCard(onu: OnuDeviceDto) {
  val rxColor =
    when {
      onu.status == "LOS" || onu.status == "OFFLINE" -> StatusCritical
      onu.status == "HIGH_ATTENUATION" -> StatusWarning
      else -> StatusOnline
    }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("onu_device_card_${onu.id}"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = onu.customerName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${onu.oltName} • ${onu.ponPort} (ONU #${onu.onuIndex})",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusBadge(status = onu.status)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (!onu.macAddress.isNullOrBlank()) {
            MonoChip(text = onu.macAddress)
          }
          if (!onu.pppoeUsername.isNullOrBlank()) {
            MonoChip(text = onu.pppoeUsername)
          }
        }
        Text(
          text =
            if (onu.rxPowerDbm != null) "Rx: ${onu.rxPowerDbm} dBm"
            else "Rx: -- dBm",
          fontFamily = JetBrainsMonoFontFamily,
          style = MaterialTheme.typography.labelMedium,
          color = rxColor,
        )
      }
    }
  }
}

@Composable
private fun EmptyFilterMessage(message: String) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.fillMaxWidth().padding(16.dp),
    )
  }
}
