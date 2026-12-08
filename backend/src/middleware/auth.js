import crypto from 'node:crypto';
import { config } from '../config/env.js';

export function requireBearerAuth(req, res, next) {
  const expectedToken = config.apiBearerToken;
  if (!expectedToken) {
    return res.status(500).json({
      error: 'Server misconfigured: API_BEARER_TOKEN is not set in .env'
    });
  }

  const authHeader = req.headers.authorization || '';
  if (!authHeader.startsWith('Bearer ')) {
    return res.status(401).json({
      error: 'Unauthorized: Missing Bearer token'
    });
  }

  const providedToken = authHeader.slice(7).trim();
  const expectedBuf = Buffer.from(expectedToken, 'utf8');
  const providedBuf = Buffer.from(providedToken, 'utf8');

  if (
    expectedBuf.length !== providedBuf.length ||
    !crypto.timingSafeEqual(expectedBuf, providedBuf)
  ) {
    return res.status(401).json({
      error: 'Unauthorized: Invalid Bearer token'
    });
  }

  next();
}
