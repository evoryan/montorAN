import express from 'express';
import { pool } from '../config/db.js';
import { requireBearerAuth } from '../middleware/auth.js';
import { analyzeIncidentWithGemini } from '../services/geminiAnalyzer.js';

const router = express.Router();

// Public health check for PM2 / Android server verification
router.get('/health', async (_req, res) => {
  try {
    await pool.query('SELECT 1');
    res.json({
      status: 'ok',
      service: 'netpulse-noc-backend',
      timestamp: new Date().toISOString()
    });
  } catch (err) {
    res.status(503).json({
      status: 'degraded',
      error: err.message
    });
  }
});

// Protect all /api/* routes below with Bearer Token authentication
router.use(requireBearerAuth);

/**
 * 1. GET /api/dashboard
 * Summary cards (total IP/ONU online, offline/LOS, active incidents, uptime %, recent incidents, hourly trend)
 */
router.get('/dashboard', async (_req, res, next) => {
  try {
    const [[deviceStats]] = await pool.query(`
      SELECT
        COUNT(*) AS totalDevices,
        SUM(status = 'ONLINE') AS onlineDevices,
        SUM(status = 'HIGH_LATENCY') AS highLatencyDevices,
        SUM(status = 'DOWN') AS downDevices,
        ROUND(AVG(latency_ms), 2) AS avgLatencyMs
      FROM devices
      WHERE is_active = 1
    `);

    const [[onuStats]] = await pool.query(`
      SELECT
        COUNT(*) AS totalOnus,
        SUM(status = 'ONLINE') AS onlineOnus,
        SUM(status = 'HIGH_ATTENUATION') AS highAttenuationOnus,
        SUM(status IN ('LOS', 'OFFLINE')) AS offlineOrLosOnus
      FROM onu_devices
    `);

    const [[incidentStats]] = await pool.query(`
      SELECT
        SUM(status = 'OPEN') AS activeIncidents,
        SUM(status = 'RESOLVED' AND started_at >= NOW() - INTERVAL 24 HOUR) AS resolved24h
      FROM incidents
    `);

    const [[uptime24h]] = await pool.query(`
      SELECT
        ROUND(COALESCE(AVG(is_up) * 100, 100.0), 2) AS uptimePct
      FROM poll_metrics
      WHERE recorded_at >= NOW() - INTERVAL 24 HOUR
    `);

    const [recentIncidents] = await pool.query(`
      SELECT
        id, target_type, target_id, device_name, ip_or_pon,
        severity, incident_type, status, started_at, resolved_at,
        duration_seconds, summary_message,
        (ai_analysis_text IS NOT NULL) AS has_ai_analysis
      FROM incidents
      ORDER BY started_at DESC
      LIMIT 8
    `);

    const [uptimeTrend] = await pool.query(`
      SELECT
        DATE_FORMAT(recorded_at, '%H:00') AS hour_label,
        ROUND(AVG(is_up) * 100, 1) AS uptime_pct,
        ROUND(AVG(latency_ms), 1) AS avg_latency_ms
      FROM poll_metrics
      WHERE recorded_at >= NOW() - INTERVAL 12 HOUR
      GROUP BY DATE_FORMAT(recorded_at, '%Y-%m-%d %H:00'), hour_label
      ORDER BY MIN(recorded_at) ASC
    `);

    res.json({
      summary: {
        totalTargets: Number(deviceStats.totalDevices || 0) + Number(onuStats.totalOnus || 0),
        onlineCount:
          Number(deviceStats.onlineDevices || 0) + Number(onuStats.onlineOnus || 0),
        warningCount:
          Number(deviceStats.highLatencyDevices || 0) +
          Number(onuStats.highAttenuationOnus || 0),
        offlineOrLosCount:
          Number(deviceStats.downDevices || 0) + Number(onuStats.offlineOrLosOnus || 0),
        activeIncidents: Number(incidentStats.activeIncidents || 0),
        resolved24h: Number(incidentStats.resolved24h || 0),
        uptimePct: Number(uptime24h.uptimePct ?? 100),
        avgLatencyMs: Number(deviceStats.avgLatencyMs || 0),
        devicesTotal: Number(deviceStats.totalDevices || 0),
        devicesOnline: Number(deviceStats.onlineDevices || 0),
        onusTotal: Number(onuStats.totalOnus || 0),
        onusOnline: Number(onuStats.onlineOnus || 0)
      },
      uptimeTrend,
      recentIncidents
    });
  } catch (err) {
    next(err);
  }
});

/**
 * 2. GET /api/devices
 * Monitored IP routers/APs and C-Data OLT ONUs with optional status, category, and search query filters.
 */
router.get('/devices', async (req, res, next) => {
  try {
    const statusFilter = String(req.query.status || 'ALL').toUpperCase();
    const typeFilter = String(req.query.type || 'ALL').toUpperCase();
    const search = String(req.query.q || '').trim().toLowerCase();

    let ipDevices = [];
    let onus = [];

    if (typeFilter === 'ALL' || typeFilter === 'IP' || typeFilter === 'ROUTER') {
      const [rows] = await pool.query(
        `SELECT id, device_code, name, device_type, ip_address, location,
                mikrotik_interface, status, latency_ms, packet_loss_pct,
                last_checked_at, metadata_json
         FROM devices
         WHERE is_active = 1
         ORDER BY FIELD(status, 'DOWN', 'HIGH_LATENCY', 'ONLINE', 'UNKNOWN'), name ASC`
      );
      ipDevices = rows.filter((d) => {
        const matchesStatus =
          statusFilter === 'ALL' ||
          (statusFilter === 'DOWN_LOS' && d.status === 'DOWN') ||
          (statusFilter === 'WARNING' && d.status === 'HIGH_LATENCY') ||
          d.status === statusFilter;
        const matchesSearch =
          !search ||
          d.name.toLowerCase().includes(search) ||
          d.ip_address.toLowerCase().includes(search) ||
          (d.location || '').toLowerCase().includes(search);
        return matchesStatus && matchesSearch;
      });
    }

    if (typeFilter === 'ALL' || typeFilter === 'ONU' || typeFilter === 'OLT') {
      const [rows] = await pool.query(
        `SELECT id, onu_code, olt_name, olt_ip, pon_port, onu_index,
                customer_name, pppoe_username, mac_address, status,
                rx_power_dbm, last_checked_at
         FROM onu_devices
         ORDER BY FIELD(status, 'LOS', 'OFFLINE', 'HIGH_ATTENUATION', 'ONLINE', 'UNKNOWN'),
                  pon_port ASC, customer_name ASC`
      );
      onus = rows.filter((o) => {
        const matchesStatus =
          statusFilter === 'ALL' ||
          (statusFilter === 'DOWN_LOS' && (o.status === 'LOS' || o.status === 'OFFLINE')) ||
          (statusFilter === 'WARNING' && o.status === 'HIGH_ATTENUATION') ||
          o.status === statusFilter;
        const matchesSearch =
          !search ||
          o.customer_name.toLowerCase().includes(search) ||
          o.pon_port.toLowerCase().includes(search) ||
          (o.mac_address || '').toLowerCase().includes(search) ||
          (o.pppoe_username || '').toLowerCase().includes(search);
        return matchesStatus && matchesSearch;
      });
    }

    const [ponPorts] = await pool.query(
      `SELECT id, olt_name, olt_ip, port_index, port_label, oper_status,
              active_onu_count, total_onu_count, last_checked_at
       FROM pon_ports ORDER BY port_index ASC`
    );

    res.json({
      ipDevices,
      onus,
      ponPorts
    });
  } catch (err) {
    next(err);
  }
});

/**
 * 3. GET /api/incidents
 * Full incident log with status (OPEN / RESOLVED), date range, and device search filters.
 */
router.get('/incidents', async (req, res, next) => {
  try {
    const status = String(req.query.status || 'ALL').toUpperCase();
    const device = String(req.query.device || '').trim();
    const dateFrom = req.query.from ? String(req.query.from) : null;
    const dateTo = req.query.to ? String(req.query.to) : null;
    const limit = Math.min(200, Math.max(1, Number(req.query.limit || 100)));

    const conditions = [];
    const params = [];

    if (status === 'OPEN' || status === 'RESOLVED') {
      conditions.push('status = ?');
      params.push(status);
    }
    if (device) {
      conditions.push('(device_name LIKE ? OR ip_or_pon LIKE ? OR target_id LIKE ?)');
      const likeVal = `%${device}%`;
      params.push(likeVal, likeVal, likeVal);
    }
    if (dateFrom) {
      conditions.push('DATE(started_at) >= ?');
      params.push(dateFrom);
    }
    if (dateTo) {
      conditions.push('DATE(started_at) <= ?');
      params.push(dateTo);
    }

    const whereClause = conditions.length > 0 ? `WHERE ${conditions.join(' AND ')}` : '';
    params.push(limit);

    const [rows] = await pool.query(
      `SELECT id, target_type, target_id, device_name, ip_or_pon,
              severity, incident_type, status, started_at, resolved_at,
              duration_seconds, failure_count_at_open, technical_snapshot,
              summary_message, ai_analysis_text, ai_analyzed_at
       FROM incidents
       ${whereClause}
       ORDER BY started_at DESC
       LIMIT ?`,
      params
    );

    res.json({ incidents: rows });
  } catch (err) {
    next(err);
  }
});

/**
 * 4. POST /api/incidents/:id/analyze
 * Calls Gemini API (@google/genai) on backend to diagnose root cause & technician steps.
 */
router.post('/incidents/:id/analyze', async (req, res, next) => {
  try {
    const incidentId = Number(req.params.id);
    const forceRefresh = Boolean(req.body?.forceRefresh);

    const [rows] = await pool.query(`SELECT * FROM incidents WHERE id = ? LIMIT 1`, [incidentId]);
    if (rows.length === 0) {
      return res.status(404).json({ error: `Incident #${incidentId} not found` });
    }

    const incident = rows[0];
    if (incident.ai_analysis_text && !forceRefresh) {
      return res.json({
        incidentId,
        cached: true,
        analyzedAt: incident.ai_analyzed_at,
        analysis: incident.ai_analysis_text
      });
    }

    // Gather related recent incidents on the same PON port or target for correlation
    const [relatedIncidents] = await pool.query(
      `SELECT id, device_name, ip_or_pon, incident_type, status, started_at
       FROM incidents
       WHERE id <> ? AND started_at >= DATE_SUB(?, INTERVAL 2 HOUR)
       ORDER BY started_at DESC
       LIMIT 5`,
      [incidentId, incident.started_at]
    );

    const analysisText = await analyzeIncidentWithGemini(incident, {
      concurrentOrRecentIncidents: relatedIncidents
    });

    const analyzedAt = new Date();
    await pool.query(
      `UPDATE incidents
       SET ai_analysis_text = ?, ai_analyzed_at = ?
       WHERE id = ?`,
      [analysisText, analyzedAt, incidentId]
    );

    res.json({
      incidentId,
      cached: false,
      analyzedAt: analyzedAt.toISOString(),
      analysis: analysisText
    });
  } catch (err) {
    next(err);
  }
});

export default router;
