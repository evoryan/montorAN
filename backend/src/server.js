import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import morgan from 'morgan';
import { config } from './config/env.js';
import { testDatabaseConnection } from './config/db.js';
import apiRoutes from './routes/api.js';
import { startPollWorker } from './workers/pollWorker.js';

const app = express();

app.use(helmet());
app.use(cors());
app.use(express.json({ limit: '1mb' }));
app.use(morgan('combined'));

app.use('/api', apiRoutes);

app.use((err, _req, res, _next) => {
  console.error('[API Error]', err);
  res.status(err.statusCode || 500).json({
    error: err.message || 'Internal Server Error'
  });
});

let scheduledTask = null;

async function bootstrap() {
  try {
    await testDatabaseConnection();
    console.log('[DB] MySQL connection verified.');
  } catch (err) {
    console.error(`[DB] Warning: Could not verify MySQL on startup (${err.message}). Ensure MySQL is running.`);
  }

  scheduledTask = startPollWorker();

  const server = app.listen(config.port, '0.0.0.0', () => {
    console.log(`[NetPulse NOC] REST API listening on http://0.0.0.0:${config.port}`);
  });

  const shutdown = () => {
    console.log('[NetPulse NOC] Shutting down...');
    if (scheduledTask) scheduledTask.stop();
    server.close(() => process.exit(0));
  };

  process.on('SIGINT', shutdown);
  process.on('SIGTERM', shutdown);
}

bootstrap();
