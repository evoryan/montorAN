import { GoogleGenAI } from '@google/genai';
import { config } from '../config/env.js';

let aiClient = null;

function getAiClient() {
  if (!config.gemini.apiKey) {
    throw new Error('GEMINI_API_KEY is not configured in .env');
  }
  if (!aiClient) {
    aiClient = new GoogleGenAI({ apiKey: config.gemini.apiKey });
  }
  return aiClient;
}

/**
 * Analyzes an incident record + surrounding network context using Gemini API (@google/genai)
 * and produces actionable RT/RW Net troubleshooting steps in Indonesian.
 */
export async function analyzeIncidentWithGemini(incident, relatedContext = {}) {
  const ai = getAiClient();

  const prompt = `
Anda adalah Senior Network Operations Center (NOC) Engineer spesialis jaringan FTTH (OLT C-Data), MikroTik RouterOS v7, dan RT/RW Net.
Analisa log insiden jaringan berikut dan berikan diagnosa teknis yang ringkas, akurat, dan praktis untuk teknisi lapangan.

DATA INSIDEN:
- ID Insiden: #${incident.id}
- Tipe Target: ${incident.target_type}
- Nama Perangkat / Pelanggan: ${incident.device_name}
- IP Address / Port PON: ${incident.ip_or_pon}
- Jenis Gangguan: ${incident.incident_type}
- Tingkat Keparahan: ${incident.severity}
- Status Saat Ini: ${incident.status}
- Waktu Mulai: ${incident.started_at}
- Waktu Pulih: ${incident.resolved_at || 'Belum pulih (Masih berlangsung)'}
- Durasi: ${incident.duration_seconds ? `${incident.duration_seconds} detik` : 'Berlangsung'}
- Jumlah Gagal Polling Beruntun saat Trigger: ${incident.failure_count_at_open}x
- Ringkasan: ${incident.summary_message}
- Snapshot Telemetri Teknis: ${JSON.stringify(incident.technical_snapshot || {}, null, 2)}

KONTEKS JARINGAN TERKAIT:
${JSON.stringify(relatedContext, null, 2)}

FORMAT JAWABAN (Gunakan bahasa Indonesia yang jelas & terstruktur):
1. **Ringkasan Masalah**: Penjelasan singkat arti teknis dari gangguan ini.
2. **Dugaan Penyebab Utama (Root Cause)**: Urutkan 2-3 kemungkinan paling besar (misal: kabel dropcore putus/tekukan tajam untuk LOS, adaptor/PLN mati untuk OFFLINE, port interface MikroTik flapping, atau interferensi/congestion).
3. **Langkah Pengecekan Teknisi Lapangan**: Daftar checklist berurutan yang harus dicek teknisi (dari NOC/MikroTik/OLT hingga ke lokasi tiang/ODP/rumah pelanggan).
4. **Rekomendasi Pencegahan**: 1-2 saran agar tidak terulang.
`.trim();

  const response = await ai.models.generateContent({
    model: config.gemini.model,
    contents: prompt
  });

  return response.text || 'Analisa AI tidak mengembalikan teks diagnosa.';
}
