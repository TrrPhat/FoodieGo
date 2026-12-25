import { randomBytes, scrypt as scryptCallback, timingSafeEqual, createHash } from 'node:crypto';
import { promisify } from 'node:util';
import { HttpError } from './validation.js';

const scrypt = promisify(scryptCallback);

export async function hashPassword(password) {
  const salt = randomBytes(16).toString('hex');
  const hash = await scrypt(password, salt, 64);
  return `scrypt$${salt}$${hash.toString('hex')}`;
}

export async function verifyPassword(password, stored) {
  const [scheme, salt, encoded] = String(stored || '').split('$');
  // Legacy Android demo hashes intentionally cannot authenticate server accounts.
  const valid = scheme === 'scrypt' && /^[a-f0-9]{32}$/.test(salt || '') && /^[a-f0-9]{128}$/.test(encoded || '');
  const hash = await scrypt(password, valid ? salt : '00000000000000000000000000000000', 64);
  return valid && timingSafeEqual(hash, Buffer.from(encoded, 'hex'));
}

export const tokenHash = token => createHash('sha256').update(token).digest('hex');
export const newToken = () => randomBytes(32).toString('hex');

export function bearer(req) {
  const authorization = req.get('authorization') || '';
  const match = /^Bearer ([a-f0-9]{64})$/.exec(authorization);
  if (!match) throw new HttpError(401, 'UNAUTHORIZED', 'Vui lòng đăng nhập.');
  return tokenHash(match[1]);
}

export const publicUser = row => ({
  id: String(row.id),
  name: row.name,
  email: row.email,
  role: row.role,
  avatarUrl: row.avatar_path ? `/uploads/${row.avatar_path}` : null
});

export function authThrottle({ maxAttempts = 30, windowMs = 15 * 60 * 1000, maxTrackedIps = 5000 } = {}) {
  const attempts = new Map();
  return (req, res, next) => {
    const now = Date.now();
    if (attempts.size > 1000) {
      for (const [key, value] of attempts) {
        if (value.until < now) attempts.delete(key);
      }
    }
    const key = req.ip || 'unknown';
    const item = attempts.get(key);
    if (!item || item.until < now) {
      if (!item && attempts.size >= maxTrackedIps) {
        const oldestKey = attempts.keys().next().value;
        if (oldestKey !== undefined) attempts.delete(oldestKey);
      }
      attempts.set(key, { count: 1, until: now + windowMs });
      return next();
    }
    if (++item.count > maxAttempts) {
      const retryAfter = Math.max(1, Math.ceil((item.until - now) / 1000));
      res.setHeader('Retry-After', String(retryAfter));
      return next(new HttpError(429, 'TOO_MANY_ATTEMPTS', 'Thử lại sau 15 phút.'));
    }
    next();
  };
}
