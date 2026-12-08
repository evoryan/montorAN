package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ServerConfig
import com.example.data.local.ThemeMode
import com.example.data.model.UptimeTrendPoint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusCriticalContainerDark
import com.example.ui.theme.StatusCriticalContainerLight
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusOnlineContainerDark
import com.example.ui.theme.StatusOnlineContainerLight
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainerDark
import com.example.ui.theme.StatusWarningContainerLight
import com.example.ui.viewmodel.ConnectionTestState

@Composable
fun StatusBadge(
  status: String,
  modifier: Modifier = Modifier,
) {
  val isDark = isSystemInDarkTheme() || MaterialTheme.colorScheme.background.red < 0.2f
  val normalized = status.uppercase()

  val (label, textColor, bgColor) =
    when (normalized) {
      "ONLINE", "UP", "RESOLVED" ->
        Triple(
          if (normalized == "RESOLVED") "PULIH" else normalized,
          StatusOnline,
          if (isDark) StatusOnlineContainerDark else StatusOnlineContainerLight,
        )
      "HIGH_LATENCY", "HIGH_ATTENUATION", "WARNING" ->
        Triple(
          when (normalized) {
            "HIGH_LATENCY" -> "HIGH LATENCY"
            "HIGH_ATTENUATION" -> "REDAMAN TINGGI"
            else -> "WARNING"
          },
          StatusWarning,
          if (isDark) StatusWarningContainerDark else StatusWarningContainerLight,
        )
      "LOS", "DOWN", "OFFLINE", "OPEN", "CRITICAL", "INTERFACE_DOWN" ->
        Triple(
          if (normalized == "OPEN") "AKTIF" else normalized,
          StatusCritical,
          if (isDark) StatusCriticalContainerDark else StatusCriticalContainerLight,
        )
      else ->
        Triple(
          normalized,
          MaterialTheme.colorScheme.onSurfaceVariant,
          MaterialTheme.colorScheme.surfaceVariant,
        )
    }

  Surface(
    modifier = modifier,
    color = bgColor,
    shape = RoundedCornerShape(999.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier = Modifier.size(7.dp).clip(CircleShape).background(textColor)
      )
      Text(
        text = label,
        color = textColor,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun UnconfiguredServerCard(
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(modifier = Modifier.fillMaxWidth().height(160.dp)) {
        Image(
          painter = painterResource(id = R.drawable.img_noc_topology_banner),
          contentDescription = "Ilustrasi Topologi Jaringan RT/RW Net",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Transparent,
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    )
                )
              )
        )
        Row(
          modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.SettingsEthernet,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Hubungkan ke Backend VPS",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text =
            "Masukkan alamat REST API Node.js di VPS Anda (via HTTPS atau tunnel WireGuard) serta Bearer Token untuk memantau MikroTik, OLT C-Data, dan riwayat insiden secara real-time.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
          onClick = onOpenSettings,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("setup_server_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.SettingsSuggest,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Atur Koneksi Server VPS")
        }
      }
    }
  }
}

@Composable
fun ErrorRetryCard(
  message: String,
  onRetry: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = androidx.compose.foundation.BorderStroke(1.dp, StatusCritical.copy(alpha = 0.4f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CloudOff,
          contentDescription = "Koneksi Gagal",
          tint = StatusCritical,
        )
        Text(
          text = "Koneksi Backend Bermasalah",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onRetry,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("retry_button"),
        ) {
          Text("Coba Lagi")
        }
        OutlinedButton(
          onClick = onOpenSettings,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("open_settings_on_error_button"),
        ) {
          Text("Ubah Server")
        }
      }
    }
  }
}

@Composable
fun UptimeTrendCanvas(
  points: List<UptimeTrendPoint>,
  modifier: Modifier = Modifier,
) {
  val lineColor = MaterialTheme.colorScheme.primary
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
  val fillBrush =
    Brush.verticalGradient(
      colors = listOf(lineColor.copy(alpha = 0.30f), lineColor.copy(alpha = 0.02f))
    )

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier =
        Modifier.fillMaxWidth()
          .height(130.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
          .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
      val w = size.width
      val h = size.height

      // Horizontal reference grid lines (100%, 95%, 90%)
      for (i in 0..2) {
        val y = h * (i / 2f)
        drawLine(
          color = gridColor,
          start = Offset(0f, y),
          end = Offset(w, y),
          strokeWidth = 1.dp.toPx(),
        )
      }

      if (points.isEmpty()) return@Canvas

      val values = points.map { it.uptimePct.toFloat().coerceIn(0f, 100f) }
      val minVal = (values.minOrNull() ?: 90f).coerceAtMost(95f)
      val maxVal = 100f
      val range = (maxVal - minVal).coerceAtLeast(5f)

      val stepX = if (values.size > 1) w / (values.size - 1) else w
      val linePath = Path()
      val areaPath = Path()

      values.forEachIndexed { index, v ->
        val x = if (values.size == 1) w / 2f else index * stepX
        val norm = (v - minVal) / range
        val y = h - (norm * h)

        if (index == 0) {
          linePath.moveTo(x, y)
          areaPath.moveTo(x, h)
          areaPath.lineTo(x, y)
        } else {
          linePath.lineTo(x, y)
          areaPath.lineTo(x, y)
        }

        drawCircle(
          color = if (v < 98f) StatusWarning else lineColor,
          radius = 3.5.dp.toPx(),
          center = Offset(x, y),
        )
      }

      val lastX = if (values.size == 1) w / 2f else (values.size - 1) * stepX
      areaPath.lineTo(lastX, h)
      areaPath.close()

      drawPath(path = areaPath, brush = fillBrush)
      drawPath(
        path = linePath,
        color = lineColor,
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
      )
    }

    if (points.isNotEmpty()) {
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = points.first().hourLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (points.size > 2) {
          Text(
            text = points[points.size / 2].hourLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = points.last().hourLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSettingsBottomSheet(
  currentConfig: ServerConfig,
  testState: ConnectionTestState,
  onTestAndSave: (String, String) -> Unit,
  onThemeSelected: (ThemeMode) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var urlInput by remember(currentConfig.serverUrl) { mutableStateOf(currentConfig.serverUrl) }
  var tokenInput by remember(currentConfig.bearerToken) { mutableStateOf(currentConfig.bearerToken) }
  var showToken by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Konfigurasi Server VPS & Tema",
          style = MaterialTheme.typography.titleLarge,
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("close_settings_button"),
        ) {
          Icon(imageVector = Icons.Rounded.Close, contentDescription = "Tutup")
        }
      }

      OutlinedTextField(
        value = urlInput,
        onValueChange = { urlInput = it },
        label = { Text("URL Backend VPS (HTTPS / WireGuard)") },
        placeholder = { Text("https://noc.domainanda.id") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("server_url_input"),
      )

      OutlinedTextField(
        value = tokenInput,
        onValueChange = { tokenInput = it },
        label = { Text("Bearer Token API") },
        placeholder = { Text("API_BEARER_TOKEN dari .env") },
        singleLine = true,
        visualTransformation =
          if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
          IconButton(onClick = { showToken = !showToken }) {
            Text(
              text = if (showToken) "Sembunyi" else "Lihat",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("bearer_token_input"),
      )

      when (testState) {
        is ConnectionTestState.Testing -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text("Menguji koneksi & autentikasi Bearer Token...", style = MaterialTheme.typography.bodyMedium)
          }
        }
        is ConnectionTestState.Success -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusOnline)
            Text(
              text = testState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = StatusOnline,
            )
          }
        }
        is ConnectionTestState.Error -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusCritical)
            Text(
              text = testState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = StatusCritical,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        ConnectionTestState.Idle -> Unit
      }

      Button(
        onClick = { onTestAndSave(urlInput, tokenInput) },
        enabled = testState !is ConnectionTestState.Testing,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_connection_button"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("Uji Koneksi & Simpan")
      }

      Text(
        text = "Mode Tampilan Teknisi",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ThemeMode.entries.forEach { mode ->
          val selected = currentConfig.themeMode == mode
          FilterChip(
            selected = selected,
            onClick = { onThemeSelected(mode) },
            label = {
              Text(
                when (mode) {
                  ThemeMode.SYSTEM -> "Sistem"
                  ThemeMode.DARK -> "Gelap (NOC)"
                  ThemeMode.LIGHT -> "Terang"
                }
              )
            },
            leadingIcon = {
              Icon(
                imageVector =
                  when (mode) {
                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                    ThemeMode.SYSTEM -> Icons.Rounded.SettingsSuggest
                  },
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.weight(1f).testTag("theme_chip_${mode.name.lowercase()}"),
          )
        }
      }
    }
  }
}

fun formatDuration(seconds: Long?): String {
  if (seconds == null || seconds <= 0) return "Berlangsung"
  val hrs = seconds / 3600
  val mins = (seconds % 3600) / 60
  val secs = seconds % 60
  return buildString {
    if (hrs > 0) append("${hrs}j ")
    if (mins > 0 || hrs > 0) append("${mins}m ")
    append("${secs}d")
  }.trim()
}

fun formatTimestamp(isoString: String?): String {
  if (isoString.isNullOrBlank()) return "-"
  return isoString.replace("T", " ").substringBefore(".")
}

@Composable
fun MonoChip(
  text: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        .padding(horizontal = 7.dp, vertical = 3.dp)
  ) {
    Text(
      text = text,
      fontFamily = JetBrainsMonoFontFamily,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
