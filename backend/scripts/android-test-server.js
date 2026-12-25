// Temporary API/database solely for Android instrumentation. Never writes to foodiego.
import mysql from 'mysql2/promise';
import { createPool } from '../src/config/database.js';
import { readFile } from 'node:fs/promises';
import { randomUUID } from 'node:crypto';
import { loadConfig } from '../src/config/config.js';
import { createApp } from '../src/app.js';
import { createRepository } from '../src/repositories/restaurant-repository.js';
import { createAccountRepository } from '../src/repositories/account-repository.js';
import { createAdminRepository } from '../src/repositories/admin-repository.js';
import { hashPassword } from '../src/utils/security.js';
import { createPasswordRepository } from '../src/repositories/password-repository.js';
import express from 'express';

const name = `foodiego_android_test_${Date.now()}_${randomUUID().replaceAll('-', '').slice(0, 8)}`;
let control, pool, server, created = false;
async function cleanup() {
  if (server) await new Promise(resolve => { server.close(resolve); server.closeAllConnections(); });
  if (pool) await pool.end();
  if (control && created && /^foodiego_android_test_\d+_[a-f0-9]{8}$/.test(name)) await control.query(`DROP DATABASE \`${name}\``);
  if (control) await control.end();
  console.log('Android test database cleaned up.');
}
try {
  const config = loadConfig(); control = await mysql.createConnection(config.database);
  await control.query(`CREATE DATABASE \`${name}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`); created = true;
  pool = createPool({ ...config.database, database: name });
  for (const file of ['01_schema.sql', '02_seed.sql', '05_sessions.sql', '06_restaurant_coordinates.sql', '07_password_resets.sql', '08_community.sql', '09_openstreetmap.sql', '10_foodie_passport.sql', '11_foodie_survey.sql']) {
    const text = (await readFile(new URL(`../../database/${file}`, import.meta.url), 'utf8')).split('\n')
      .filter(line => !line.trim().startsWith('--') && !/^\s*(CREATE DATABASE|USE )/i.test(line)).join('\n');
    for (const statement of text.split(';').map(s => s.trim()).filter(Boolean)) await pool.query(statement);
  }
  // Only test fixture credentials, never provisioned in the configured database.
  const hash = await hashPassword('Android-test-123!');
  // Multiple entries deliberately reuse a file: gallery keys must use photo IDs.
  await pool.execute("INSERT INTO restaurant_images(restaurant_id,image_path,alt_text,credit,sort_order) VALUES(1,'restaurants/mi-quang.jpg','Ảnh thử thứ hai','Test fixture',1),(1,'restaurants/mi-quang.jpg','Ảnh thử thứ ba','Test fixture',2)");
  await pool.execute("INSERT INTO users (name, email, password_hash, role) VALUES ('Android Admin', 'android-admin@example.test', ?, 'ADMIN')", [hash]);
  const repo = createRepository(pool);
  const app = express();
  const mailbox = new Map();
  app.get('/api/test-marker', (req, res) => res.json({ testOnly: true, database: name }));
  // This mailbox exists ONLY on the isolated, loopback Android test server.
  app.get('/api/test-mail', (req, res) => res.json({ code: mailbox.get(req.query.email) || null }));
  app.post('/api/test-shutdown', (req, res) => {
    res.json({ stopping: true });
    setImmediate(async () => { await cleanup(); process.exit(0); });
  });
  app.use(createApp(repo, { accounts: createAccountRepository(pool), admin: createAdminRepository(pool), communityPool: pool,
    passwords: createPasswordRepository(pool), resetSecret: 'android-isolated-mailbox-reset-secret',
    mailer: { async sendReset(address, code) { mailbox.set(address, code); }, async sendChanged() {} } }));
  server = app.listen(3001, '127.0.0.1', () => console.log(`ANDROID_TEST_READY http://127.0.0.1:3001 (${name})`));
  server.on('error', async error => { console.error(`Test server failed: ${error.code}`); await cleanup(); process.exitCode = 1; });
  process.once('SIGINT', async () => { await cleanup(); process.exit(0); });
  process.once('SIGTERM', async () => { await cleanup(); process.exit(0); });
} catch (error) { console.error(`Test setup failed: ${error.code || error.name}`); await cleanup(); process.exitCode = 1; }
