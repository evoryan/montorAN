import snmp from 'net-snmp';
import { config } from '../config/env.js';

/**
 * Walks an SNMP subtree using SNMPv2c and returns [{ oid, suffix, value }].
 */
function snmpSubtree(session, baseOid) {
  return new Promise((resolve, reject) => {
    const results = [];
    session.subtree(
      baseOid,
      20,
      (varbinds) => {
        for (const vb of varbinds) {
          if (snmp.isVarbindError(vb)) continue;
          const suffix = vb.oid.startsWith(baseOid + '.')
            ? vb.oid.slice(baseOid.length + 1)
            : vb.oid;
          results.push({ oid: vb.oid, suffix, value: vb.value });
        }
      },
      (error) => {
        if (error) {
          reject(error);
        } else {
          resolve(results);
        }
      }
    );
  });
}

function formatMac(value) {
  if (Buffer.isBuffer(value) && value.length === 6) {
    return Array.from(value)
      .map((b) => b.toString(16).padStart(2, '0').toUpperCase())
      .join(':');
  }
  return String(value || '').trim();
}

/**
 * Maps C-Data GPON/EPON ONU integer status codes to normalized NOC statuses.
 * Standard C-Data Enterprise MIB:
 *   1 = Online / Authenticated
 *   2 = Offline / Power-off (Dying Gasp)
 *   3 = LOS (Loss of Signal)
 */
function mapCDataOnuStatus(rawCode, rxPowerDbm) {
  const code = Number(rawCode);
  if (code === 1) {
    if (
      rxPowerDbm !== null &&
      Number.isFinite(rxPowerDbm) &&
      rxPowerDbm <= config.polling.opticalHighAttenuationDbm
    ) {
      return 'HIGH_ATTENUATION';
    }
    return 'ONLINE';
  }
  if (code === 3) return 'LOS';
  if (code === 2 || code === 0) return 'OFFLINE';
  return 'UNKNOWN';
}

/**
 * Normalizes C-Data optical Rx power (often reported in 0.01 dBm integers, e.g. -2150 => -21.50 dBm).
 */
function parseRxPowerDbm(rawValue) {
  const num = Number(rawValue);
  if (!Number.isFinite(num) || num === 0 || num > 1000 || num < -10000) {
    return null;
  }
  if (num < -50 || num > 10) {
    return Number((num / 100).toFixed(2));
  }
  return Number(num.toFixed(2));
}

/**
 * Polls C-Data OLT PON port status and ONU optical/operational status over SNMPv2c.
 */
export async function pollCDataOlt() {
  if (!config.olt.enabled) {
    return null;
  }

  const session = snmp.createSession(config.olt.host, config.olt.community, {
    port: config.olt.snmpPort,
    version: snmp.Version2c,
    timeout: 4000,
    retries: 1
  });

  try {
    const [ponRows, onuStatusRows, onuRxRows, onuMacRows, onuDescRows] = await Promise.all([
      snmpSubtree(session, config.olt.oids.ponStatus).catch(() => []),
      snmpSubtree(session, config.olt.oids.onuStatus),
      snmpSubtree(session, config.olt.oids.onuRxPower).catch(() => []),
      snmpSubtree(session, config.olt.oids.onuMac).catch(() => []),
      snmpSubtree(session, config.olt.oids.onuDesc).catch(() => [])
    ]);

    const rxMap = new Map(onuRxRows.map((r) => [r.suffix, parseRxPowerDbm(r.value)]));
    const macMap = new Map(onuMacRows.map((r) => [r.suffix, formatMac(r.value)]));
    const descMap = new Map(onuDescRows.map((r) => [r.suffix, String(r.value || '').trim()]));

    const ponPorts = ponRows.map((row) => {
      const operStatus = Number(row.value) === 1 ? 'UP' : 'DOWN';
      return {
        oltName: config.olt.name,
        oltIp: config.olt.host,
        portIndex: row.suffix,
        portLabel: `PON ${row.suffix}`,
        operStatus
      };
    });

    const onus = onuStatusRows.map((row) => {
      const parts = row.suffix.split('.');
      const ponPort = parts.length >= 2 ? `PON ${parts[0]}/${parts[1]}` : `PON ${row.suffix}`;
      const onuIndex = parts[parts.length - 1] || row.suffix;
      const rxPowerDbm = rxMap.get(row.suffix) ?? null;
      const status = mapCDataOnuStatus(row.value, rxPowerDbm);
      const macAddress = macMap.get(row.suffix) || null;
      const customerName = descMap.get(row.suffix) || `ONU-${row.suffix}`;

      return {
        onuCode: `${config.olt.host}_${row.suffix}`,
        oltName: config.olt.name,
        oltIp: config.olt.host,
        ponPort,
        onuIndex,
        customerName,
        macAddress,
        rxPowerDbm,
        status
      };
    });

    return {
      oltName: config.olt.name,
      oltIp: config.olt.host,
      ponPorts,
      onus
    };
  } finally {
    session.close();
  }
}
