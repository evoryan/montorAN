import { pool } from '../config/db.js';
import { config } from '../config/env.js';

/**
 * Handles debounced state transitions for monitored IP devices and OLT ONUs/PON ports.
 * - Requires >= DEBOUNCE_THRESHOLD (default 2) consecutive failed polls before creating an OPEN incident.
 * - Automatically resolves any OPEN incident on recovery and calculates outage duration in seconds.
 */
export async function processDeviceStateTransition({
  targetType,
  targetId,
  deviceName,
  ipOrPon,
  currentStatus,
  previousConsecutiveFailures,
  technicalSnapshot
}) {
  const isFaulty =
    currentStatus === 'DOWN' ||
    currentStatus === 'LOS' ||
    currentStatus === 'OFFLINE' ||
    currentStatus === 'HIGH_ATTENUATION' ||
    currentStatus === 'INTERFACE_DOWN';

  const now = new Date();
  let newConsecutiveFailures = previousConsecutiveFailures;

  if (isFaulty) {
    newConsecutiveFailures += 1;

    // Debouncing: only open an incident after >= DEBOUNCE_THRESHOLD consecutive failures
    if (newConsecutiveFailures >= config.polling.debounceThreshold) {
      const [existingOpen] = await pool.query(
        `SELECT id FROM incidents
         WHERE target_type = ? AND target_id = ? AND status = 'OPEN'
         LIMIT 1`,
        [targetType, targetId]
      );

      if (existingOpen.length === 0) {
        const severity =
          currentStatus === 'HIGH_ATTENUATION' || currentStatus === 'HIGH_LATENCY'
            ? 'WARNING'
            : 'CRITICAL';

        const incidentType = mapIncidentType(currentStatus);
        const summaryMessage = buildSummaryMessage(deviceName, ipOrPon, incidentType, technicalSnapshot);

        await pool.query(
          `INSERT INTO incidents (
             target_type, target_id, device_name, ip_or_pon,
             severity, incident_type, status, started_at,
             failure_count_at_open, technical_snapshot, summary_message
           ) VALUES (?, ?, ?, ?, ?, ?, 'OPEN', ?, ?, ?, ?)`,
          [
            targetType,
            targetId,
            deviceName,
            ipOrPon,
            severity,
            incidentType,
            now,
            newConsecutiveFailures,
            JSON.stringify(technicalSnapshot || {}),
            summaryMessage
          ]
        );
      }
    }
  } else {
    // Healthy / ONLINE (or HIGH_LATENCY recovery from DOWN) -> reset counter & resolve OPEN incidents
    newConsecutiveFailures = 0;

    const [openIncidents] = await pool.query(
      `SELECT id, started_at FROM incidents
       WHERE target_type = ? AND target_id = ? AND status = 'OPEN'`,
      [targetType, targetId]
    );

    for (const incident of openIncidents) {
      const startedAt = new Date(incident.started_at);
      const durationSeconds = Math.max(1, Math.round((now.getTime() - startedAt.getTime()) / 1000));

      await pool.query(
        `UPDATE incidents
         SET status = 'RESOLVED',
             resolved_at = ?,
             duration_seconds = ?
         WHERE id = ?`,
        [now, durationSeconds, incident.id]
      );
    }
  }

  return newConsecutiveFailures;
}

function mapIncidentType(status) {
  switch (status) {
    case 'LOS':
      return 'LOS';
    case 'HIGH_ATTENUATION':
      return 'HIGH_ATTENUATION';
    case 'HIGH_LATENCY':
      return 'HIGH_LATENCY';
    case 'INTERFACE_DOWN':
      return 'INTERFACE_DOWN';
    default:
      return 'DOWN';
  }
}

function buildSummaryMessage(deviceName, ipOrPon, incidentType, snapshot) {
  const rx = snapshot?.rxPowerDbm !== undefined && snapshot?.rxPowerDbm !== null
    ? ` (Rx: ${snapshot.rxPowerDbm} dBm)`
    : '';
  const lat = snapshot?.latencyMs !== undefined && snapshot?.latencyMs !== null
    ? ` (Latency: ${snapshot.latencyMs} ms)`
    : '';
  return `${deviceName} [${ipOrPon}] mengalami gangguan ${incidentType}${rx}${lat}`;
}
