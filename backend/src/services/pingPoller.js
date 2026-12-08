import ping from 'ping';
import { config } from '../config/env.js';

/**
 * Probes an IP address via ICMP ping (3 packets) and computes reachability & latency.
 */
export async function probeDeviceIp(ipAddress) {
  const result = await ping.promise.probe(ipAddress, {
    timeout: 2,
    extra: ['-c', '3', '-i', '0.2']
  });

  const isAlive = Boolean(result.alive);
  const numericTime = Number(result.time);
  const latencyMs = isAlive && Number.isFinite(numericTime) ? Number(numericTime.toFixed(2)) : null;

  let packetLossPct = isAlive ? 0 : 100;
  if (typeof result.packetLoss === 'string' || typeof result.packetLoss === 'number') {
    const parsedLoss = Number(String(result.packetLoss).replace('%', '').trim());
    if (Number.isFinite(parsedLoss)) {
      packetLossPct = parsedLoss;
    }
  }

  let status = 'DOWN';
  if (isAlive) {
    status =
      latencyMs !== null && latencyMs >= config.polling.highLatencyThresholdMs
        ? 'HIGH_LATENCY'
        : 'ONLINE';
  }

  return {
    ipAddress,
    isAlive,
    status,
    latencyMs,
    packetLossPct
  };
}
