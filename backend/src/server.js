import { createPool } from './config/database.js';
import { loadConfig } from './config/config.js';
import { createRepository } from './repositories/restaurant-repository.js';
import { createApp } from './app.js';
import { createAccountRepository } from './repositories/account-repository.js';
import { createAdminRepository } from './repositories/admin-repository.js';
import { createPasswordRepository } from './repositories/password-repository.js';
import { createMailer } from './services/mailer.js';

let pool;
let shuttingDown = false;

try {
  const config = loadConfig();
  pool = createPool(config.database);
  const repository = createRepository(pool);
  await repository.health();
  await pool.execute('SELECT token_hash FROM auth_sessions LIMIT 0');

  const app = createApp(repository, {
    accounts: createAccountRepository(pool),
    admin: createAdminRepository(pool),
    communityPool: pool,
    passwords: createPasswordRepository(pool),
    mailer: createMailer(),
    resetSecret: config.resetSecret,
    trustProxy: config.trustProxy,
    isProduction: config.isProduction
  });

  const server = app.listen(config.port, config.host, () => {
    console.log(`FoodieGo API (${config.nodeEnv}): http://${config.host}:${config.port}/api/health`);
  });

  server.on('error', async error => {
    console.error(`Không mở được API (${error.code || 'UNKNOWN'}). Kiểm tra HOST/PORT.`);
    await pool.end().catch(() => {});
    process.exitCode = 1;
  });

  const shutdown = signal => {
    if (shuttingDown) return;
    shuttingDown = true;
    console.log(`Nhận tín hiệu ${signal}, đang đóng kết nối an toàn...`);
    const forceTimer = setTimeout(() => process.exit(1), 10000);
    forceTimer.unref();
    server.close(async () => {
      await pool.end().catch(() => {});
      clearTimeout(forceTimer);
      process.exit(0);
    });
    server.closeIdleConnections();
  };

  process.once('SIGINT', () => shutdown('SIGINT'));
  process.once('SIGTERM', () => shutdown('SIGTERM'));
} catch (error) {
  console.error(error.code ? `Không kết nối được database (${error.code}). Kiểm tra backend/.env và server database.` : error.message);
  if (pool) await pool.end().catch(() => {});
  process.exitCode = 1;
}
