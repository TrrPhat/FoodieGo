import dotenv from 'dotenv';
import { fileURLToPath } from 'node:url';

dotenv.config({ path: fileURLToPath(new URL('../../.env', import.meta.url)), quiet: true });

function parsePort(value, fallback, name) {
  const n = value === undefined || value === '' ? fallback : Number(value);
  if (!Number.isInteger(n) || n < 1 || n > 65535) throw new Error(`${name} phải là cổng từ 1 đến 65535.`);
  return n;
}

function parsePoolSize(value, fallback) {
  if (value === undefined || value === '') return fallback;
  const n = Number(value);
  if (!Number.isInteger(n) || n < 1 || n > 100) throw new Error('DB_POOL_SIZE phải là số nguyên từ 1 đến 100.');
  return n;
}

function parseTrustProxy(value) {
  if (value === undefined || value === '' || value === 'false' || value === '0') return false;
  if (value === 'true') return true;
  const hops = Number(value);
  if (Number.isInteger(hops) && hops >= 1 && hops <= 10) return hops;
  throw new Error('TRUST_PROXY phải là true, false hoặc số bước proxy từ 1 đến 10.');
}

export function loadConfig(env = process.env) {
  const nodeEnv = env.NODE_ENV || 'development';
  const isProduction = nodeEnv === 'production';

  if (env.DB_PASSWORD === undefined || env.DB_PASSWORD === 'CHANGE_ME') {
    throw new Error('Hãy điền DB_PASSWORD trong backend/.env. Nếu tài khoản không có mật khẩu, dùng DB_PASSWORD=');
  }
  if (isProduction && env.DB_PASSWORD === '' && env.ALLOW_EMPTY_DB_PASSWORD !== 'true') {
    throw new Error('Môi trường production yêu cầu DB_PASSWORD khác rỗng.');
  }

  const resetSecret = env.PASSWORD_RESET_SECRET || '';
  if (isProduction && (resetSecret === 'CHANGE_ME' || resetSecret.length < 32)) {
    throw new Error('Môi trường production yêu cầu PASSWORD_RESET_SECRET tối thiểu 32 ký tự.');
  }

  return {
    nodeEnv,
    isProduction,
    host: env.HOST || (isProduction ? '0.0.0.0' : '127.0.0.1'),
    port: parsePort(env.PORT, 3000, 'PORT'),
    trustProxy: parseTrustProxy(env.TRUST_PROXY),
    resetSecret,
    database: {
      host: env.DB_HOST || '127.0.0.1',
      port: parsePort(env.DB_PORT, 3306, 'DB_PORT'),
      database: env.DB_NAME || 'foodiego',
      user: env.DB_USER || 'root',
      password: env.DB_PASSWORD,
      charset: 'utf8mb4_unicode_ci',
      timezone: 'Z',
      supportBigNumbers: true,
      bigNumberStrings: true,
      waitForConnections: true,
      connectionLimit: parsePoolSize(env.DB_POOL_SIZE, isProduction ? 10 : 5),
      queueLimit: isProduction ? 50 : 200,
      connectTimeout: 5000,
      multipleStatements: false
    }
  };
}
