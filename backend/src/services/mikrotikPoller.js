import https from 'node:https';
import axios from 'axios';
import { config } from '../config/env.js';

function createMikrotikClient() {
  const protocol = config.mikrotik.useSsl ? 'https' : 'http';
  const baseURL = `${protocol}://${config.mikrotik.host}:${config.mikrotik.port}/rest`;

  const httpsAgent = config.mikrotik.useSsl
    ? new https.Agent({ rejectUnauthorized: !config.mikrotik.allowSelfSigned })
    : undefined;

  return axios.create({
    baseURL,
    timeout: 6000,
    httpsAgent,
    auth: {
      username: config.mikrotik.username,
      password: config.mikrotik.password
    },
    headers: {
      Accept: 'application/json'
    }
  });
}

/**
 * Polls MikroTik RouterOS v7 REST API for interface states, active PPPoE sessions,
 * and router CPU/memory resource health.
 */
export async function pollMikrotikRouter() {
  if (!config.mikrotik.enabled) {
    return null;
  }

  const client = createMikrotikClient();

  const [interfacesRes, pppActiveRes, resourceRes] = await Promise.all([
    client.get('/interface'),
    client.get('/ppp/active'),
    client.get('/system/resource')
  ]);

  const interfaces = Array.isArray(interfacesRes.data) ? interfacesRes.data : [];
  const pppSessions = Array.isArray(pppActiveRes.data) ? pppActiveRes.data : [];
  const resource = resourceRes.data || {};

  return {
    routerHost: config.mikrotik.host,
    system: {
      boardName: resource['board-name'] || 'MikroTik',
      version: resource.version || '7.x',
      uptime: resource.uptime || null,
      cpuLoad: Number(resource['cpu-load'] || 0),
      freeMemoryBytes: Number(resource['free-memory'] || 0),
      totalMemoryBytes: Number(resource['total-memory'] || 0)
    },
    interfaces: interfaces.map((iface) => ({
      id: iface['.id'],
      name: iface.name,
      type: iface.type,
      running: iface.running === 'true' || iface.running === true,
      disabled: iface.disabled === 'true' || iface.disabled === true,
      rxBytes: Number(iface['rx-byte'] || 0),
      txBytes: Number(iface['tx-byte'] || 0),
      linkDowns: Number(iface['link-downs'] || 0)
    })),
    pppoeActiveCount: pppSessions.length,
    pppoeSessions: pppSessions.map((sess) => ({
      name: sess.name,
      service: sess.service,
      callerId: sess['caller-id'],
      address: sess.address,
      uptime: sess.uptime
    }))
  };
}
