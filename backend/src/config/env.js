import dotenv from 'dotenv';

dotenv.config();

export const config = {
  port: Number(process.env.PORT || 3000),
  nodeEnv: process.env.NODE_ENV || 'development',
  apiBearerToken: process.env.API_BEARER_TOKEN || '',
  db: {
    host: process.env.DB_HOST || '127.0.0.1',
    port: Number(process.env.DB_PORT || 3306),
    user: process.env.DB_USER || 'netpulse',
    password: process.env.DB_PASSWORD || '',
    database: process.env.DB_NAME || 'netpulse_noc'
  },
  polling: {
    intervalSeconds: Math.max(10, Number(process.env.POLL_INTERVAL_SECONDS || 30)),
    debounceThreshold: Math.max(2, Number(process.env.DEBOUNCE_THRESHOLD || 2)),
    highLatencyThresholdMs: Number(process.env.HIGH_LATENCY_THRESHOLD_MS || 80),
    opticalHighAttenuationDbm: Number(process.env.OPTICAL_HIGH_ATTENUATION_DBM || -27.0)
  },
  mikrotik: {
    enabled: process.env.MIKROTIK_ENABLED === 'true',
    host: process.env.MIKROTIK_HOST || '10.10.0.1',
    port: Number(process.env.MIKROTIK_PORT || 443),
    useSsl: process.env.MIKROTIK_USE_SSL !== 'false',
    allowSelfSigned: process.env.MIKROTIK_ALLOW_SELF_SIGNED !== 'false',
    username: process.env.MIKROTIK_USER || 'noc_monitor',
    password: process.env.MIKROTIK_PASS || ''
  },
  olt: {
    enabled: process.env.OLT_ENABLED === 'true',
    name: process.env.OLT_NAME || 'OLT-CDATA-CORE-01',
    host: process.env.OLT_HOST || '10.10.0.10',
    snmpPort: Number(process.env.OLT_SNMP_PORT || 161),
    community: process.env.OLT_SNMP_COMMUNITY || 'public',
    oids: {
      ponStatus: process.env.OLT_OID_PON_STATUS || '1.3.6.1.4.1.17409.2.3.3.1.1.5',
      onuStatus: process.env.OLT_OID_ONU_STATUS || '1.3.6.1.4.1.17409.2.3.4.1.1.8',
      onuRxPower: process.env.OLT_OID_ONU_RX_POWER || '1.3.6.1.4.1.17409.2.3.4.1.1.23',
      onuMac: process.env.OLT_OID_ONU_MAC || '1.3.6.1.4.1.17409.2.3.4.1.1.7',
      onuDesc: process.env.OLT_OID_ONU_DESC || '1.3.6.1.4.1.17409.2.3.4.1.1.19'
    }
  },
  gemini: {
    apiKey: process.env.GEMINI_API_KEY || '',
    model: process.env.GEMINI_MODEL || 'gemini-2.5-flash'
  }
};
