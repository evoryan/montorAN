import cron from 'node-cron';
import { pool } from '../config/db.js';
import { config } from '../config/env.js';
import { probeDeviceIp } from '../services/pingPoller.js';
import { pollMikrotikRouter } from '../services/mikrotikPoller.js';
import { pollCDataOlt } from '../services/cdataOltPoller.js';
import { processDeviceStateTransition } from '../services/incidentManager.js';

let isPolling = false;

async function pollIpTargetsAndMikrotik() {
  const [devices] = await pool.query(
    `SELECT id, device_code, name, device_type, ip_address, mikrotik_interface,
            status, consecutive_failures
     FROM devices WHERE is_active = 1`
  );

  let mikrotikData = null;
  try {
    mikrotikData = await pollMikrotikRouter();
  } catch (err) {
    console.warn(`[MikroTik Poller] Warning: ${err.message}`);
  }

  const ifaceMap = new Map(
    (mikrotikData?.interfaces || []).map((iface) => [iface.name, iface])
  );

  for (const device of devices) {
    try {
      const pingRes = await probeDeviceIp(device.ip_address);
      const linkedIface = device.mikrotik_interface
        ? ifaceMap.get(device.mikrotik_interface)
        : null;

      let effectiveStatus = pingRes.status;
      if (linkedIface && !linkedIface.running && !linkedIface.disabled) {
        effectiveStatus = 'DOWN';
      }

      const snapshot = {
        ipAddress: device.ip_address,
        latencyMs: pingRes.latencyMs,
        packetLossPct: pingRes.packetLossPct,
        mikrotikInterface: linkedIface || null,
        mikrotikCpuLoad: mikrotikData?.system?.cpuLoad ?? null,
        pppoeActiveCount: mikrotikData?.pppoeActiveCount ?? null
      };

      const nextFailures = await processDeviceStateTransition({
        targetType: 'DEVICE_IP',
        targetId: device.device_code,
        deviceName: device.name,
        ipOrPon: device.ip_address,
        currentStatus: effectiveStatus,
        previousConsecutiveFailures: device.consecutive_failures,
        technicalSnapshot: snapshot
      });

      const now = new Date();
      const statusChanged = effectiveStatus !== device.status;

      await pool.query(
        `UPDATE devices
         SET status = ?,
             latency_ms = ?,
             packet_loss_pct = ?,
             consecutive_failures = ?,
             last_checked_at = ?,
             last_status_change_at = IF(?, ?, last_status_change_at),
             metadata_json = ?
         WHERE id = ?`,
        [
          effectiveStatus,
          pingRes.latencyMs,
          pingRes.packetLossPct,
          nextFailures,
          now,
          statusChanged ? 1 : 0,
          now,
          JSON.stringify(snapshot),
          device.id
        ]
      );

      await pool.query(
        `INSERT INTO poll_metrics (target_type, target_id, is_up, latency_ms)
         VALUES ('DEVICE_IP', ?, ?, ?)`,
        [device.device_code, effectiveStatus !== 'DOWN' ? 1 : 0, pingRes.latencyMs]
      );
    } catch (err) {
      console.error(`[Device Poller] Error polling ${device.device_code}: ${err.message}`);
    }
  }
}

async function pollOltSnmpTargets() {
  let oltResult = null;
  try {
    oltResult = await pollCDataOlt();
  } catch (err) {
    console.warn(`[OLT SNMP Poller] Warning: ${err.message}`);
    return;
  }

  if (!oltResult) return;

  const now = new Date();

  // Upsert PON Ports
  for (const port of oltResult.ponPorts) {
    const portOnus = oltResult.onus.filter((o) => o.ponPort.includes(port.portIndex));
    const activeCount = portOnus.filter((o) => o.status === 'ONLINE').length;

    await pool.query(
      `INSERT INTO pon_ports (olt_name, olt_ip, port_index, port_label, oper_status, active_onu_count, total_onu_count, last_checked_at)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)
       ON DUPLICATE KEY UPDATE
         oper_status = VALUES(oper_status),
         active_onu_count = VALUES(active_onu_count),
         total_onu_count = VALUES(total_onu_count),
         last_checked_at = VALUES(last_checked_at)`,
      [
        port.oltName,
        port.oltIp,
        port.portIndex,
        port.portLabel,
        port.operStatus,
        activeCount,
        portOnus.length,
        now
      ]
    );
  }

  // Upsert & Debounce ONUs
  for (const onu of oltResult.onus) {
    const [existingRows] = await pool.query(
      `SELECT id, status, consecutive_failures FROM onu_devices WHERE onu_code = ? LIMIT 1`,
      [onu.onuCode]
    );
    const existing = existingRows[0];
    const prevFailures = existing?.consecutive_failures || 0;

    const snapshot = {
      oltName: onu.oltName,
      oltIp: onu.oltIp,
      ponPort: onu.ponPort,
      onuIndex: onu.onuIndex,
      macAddress: onu.macAddress,
      rxPowerDbm: onu.rxPowerDbm,
      status: onu.status
    };

    const nextFailures = await processDeviceStateTransition({
      targetType: 'OLT_ONU',
      targetId: onu.onuCode,
      deviceName: onu.customerName,
      ipOrPon: `${onu.ponPort} / ONU-${onu.onuIndex}`,
      currentStatus: onu.status,
      previousConsecutiveFailures: prevFailures,
      technicalSnapshot: snapshot
    });

    const statusChanged = existing ? existing.status !== onu.status : true;

    await pool.query(
      `INSERT INTO onu_devices (
         onu_code, olt_name, olt_ip, pon_port, onu_index, customer_name,
         mac_address, status, rx_power_dbm, consecutive_failures,
         last_checked_at, last_status_change_at
       ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
       ON DUPLICATE KEY UPDATE
         customer_name = VALUES(customer_name),
         mac_address = COALESCE(VALUES(mac_address), mac_address),
         status = VALUES(status),
         rx_power_dbm = VALUES(rx_power_dbm),
         consecutive_failures = VALUES(consecutive_failures),
         last_checked_at = VALUES(last_checked_at),
         last_status_change_at = IF(status <> VALUES(status), VALUES(last_status_change_at), last_status_change_at)`,
      [
        onu.onuCode,
        onu.oltName,
        onu.oltIp,
        onu.ponPort,
        onu.onuIndex,
        onu.customerName,
        onu.macAddress,
        onu.status,
        onu.rxPowerDbm,
        nextFailures,
        now,
        statusChanged ? now : now
      ]
    );

    await pool.query(
      `INSERT INTO poll_metrics (target_type, target_id, is_up, rx_power_dbm)
       VALUES ('OLT_ONU', ?, ?, ?)`,
      [onu.onuCode, onu.status === 'ONLINE' || onu.status === 'HIGH_ATTENUATION' ? 1 : 0, onu.rxPowerDbm]
    );
  }
}

export async function runPollCycle() {
  if (isPolling) {
    console.log('[PollWorker] Previous cycle still running, skipping...');
    return;
  }
  isPolling = true;
  const start = Date.now();
  try {
    await Promise.all([pollIpTargetsAndMikrotik(), pollOltSnmpTargets()]);
    console.log(`[PollWorker] Cycle completed in ${Date.now() - start} ms`);
  } catch (err) {
    console.error(`[PollWorker] Unexpected cycle error: ${err.message}`);
  } finally {
    isPolling = false;
  }
}

export function startPollWorker() {
  const intervalSec = config.polling.intervalSeconds;
  const cronExpr = `*/${intervalSec} * * * * *`;
  console.log(`[PollWorker] Scheduled every ${intervalSec}s (debounce=${config.polling.debounceThreshold}x)`);

  // Run immediately once on boot, then schedule every 30s
  runPollCycle();
  return cron.schedule(cronExpr, runPollCycle);
}
