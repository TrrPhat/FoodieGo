// Exercises recovery only in a fresh disposable DB; emails are captured in memory.
import assert from 'node:assert/strict';
import mysql from 'mysql2/promise';
import { readFile } from 'node:fs/promises';
import { once } from 'node:events';
import { randomUUID } from 'node:crypto';
import { loadConfig } from '../src/config/config.js';
import { createApp } from '../src/app.js';
import { createRepository } from '../src/repositories/restaurant-repository.js';
import { createAccountRepository } from '../src/repositories/account-repository.js';
import { createPasswordRepository } from '../src/repositories/password-repository.js';
import { newToken, tokenHash } from '../src/utils/security.js';

const database = `foodiego_password_test_${Date.now()}_${randomUUID().slice(0, 8)}`;
let control, pool, server, created = false;
let checks = 0;
const messages = [];
const email = 'recovery@example.test';
const secret = 'password-recovery-integration-only-secret';
try {
  const config = loadConfig(); control = await mysql.createConnection(config.database);
  const [before] = await control.execute('SELECT (SELECT COUNT(*) FROM users) AS users,(SELECT COUNT(*) FROM restaurants) AS restaurants');
  await control.query(`CREATE DATABASE \`${database}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`); created = true;
  pool = mysql.createPool({ ...config.database, database });
  for (const file of ['01_schema.sql', '05_sessions.sql', '07_password_resets.sql']) {
    const text = (await readFile(new URL(`../../database/${file}`, import.meta.url), 'utf8')).split('\n')
      .filter(line => !line.trim().startsWith('--') && !/^\s*(CREATE DATABASE|USE )/i.test(line)).join('\n');
    for (const sql of text.split(';').filter(s => s.trim())) await pool.query(sql);
  }
  const accounts = createAccountRepository(pool);
  server = createApp(createRepository(pool), { accounts, passwords: createPasswordRepository(pool), resetSecret: secret,
    mailer: { async sendReset(to, code) { messages.push({ to, code }); }, async sendChanged() {} }, logger: { error() {} } }).listen(0, '127.0.0.1');
  await once(server, 'listening');
  const origin = `http://127.0.0.1:${server.address().port}/api`;
  async function request(method, path, body, status, token) {
    const response = await fetch(origin + path, { method, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      body: body === undefined ? undefined : JSON.stringify(body) });
    const text = await response.text(); assert.equal(response.status, status, `${path}: ${text}`); checks++;
    return text ? JSON.parse(text) : null;
  }
  const initial = (await request('POST', '/auth/register', { name: 'Recovery Test', email, password: 'original-pass-123' }, 201)).data;
  const [originalRows] = await pool.execute('SELECT password_hash FROM users WHERE id=?', [initial.user.id]);
  const originalHash = originalRows[0].password_hash;
  const forgot = address => request('POST', '/auth/forgot-password', { email: address }, 202);
  async function code() {
    await new Promise(resolve => setImmediate(resolve));
    return messages.at(-1).code;
  }
  const generic = await forgot('unknown@example.test');
  // utf8mb4_unicode_ci can match an accented alias: never deliver to that alias.
  const issued = await forgot('récovery@example.test');
  assert.deepEqual(issued, generic); assert.equal(messages.length, 1);
  assert.equal(messages[0].to, email);
  const first = await code(); assert.match(first, /^\d{8}$/); assert.ok(!JSON.stringify(issued).includes(first));
  const [stored] = await pool.execute('SELECT code_hash FROM password_resets'); assert.notEqual(stored[0].code_hash, first);
  await forgot(email); assert.equal(messages.length, 1); checks++;
  const reset = (value, status, address = email) => request('POST', '/auth/reset-password', { email: address, code: value, newPassword: 'reset-pass-456' }, status);
  await reset(first, 400, 'unknown@example.test');
  const wrong = first === '00000000' ? '11111111' : '00000000';
  await reset(wrong, 400);
  const [attempts] = await pool.execute('SELECT attempts FROM password_resets'); assert.equal(attempts[0].attempts, 1);
  await pool.execute('UPDATE password_resets SET expires_at=UTC_TIMESTAMP()-INTERVAL 1 SECOND');
  await reset(first, 400);
  await request('GET', '/me', undefined, 200, initial.token);
  await pool.execute('UPDATE password_resets SET requested_at=UTC_TIMESTAMP()-INTERVAL 61 SECOND');
  await forgot(email); const second = await code();
  for (let i = 0; i < 5; i++) await reset(second === '00000000' ? '11111111' : '00000000', 400);
  await reset(second, 400);
  await pool.execute('UPDATE password_resets SET requested_at=UTC_TIMESTAMP()-INTERVAL 61 SECOND');
  await forgot(email); const third = await code();
  const responses = await Promise.all([1, 2].map(() => fetch(origin + '/auth/reset-password', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ email, code: third, newPassword: 'reset-pass-456' }) })));
  assert.deepEqual(responses.map(r => r.status).sort(), [204, 400]); checks++;
  await request('GET', '/me', undefined, 401, initial.token);
  await reset(third, 400);
  await request('POST', '/auth/login', { email, password: 'original-pass-123' }, 401);
  const next = (await request('POST', '/auth/login', { email, password: 'reset-pass-456' }, 200)).data;
  await assert.rejects(() => accounts.login(initial.user.id, tokenHash(newToken()), new Date(Date.now() + 60000), originalHash), error => error.status === 401); checks++;
  await request('POST', '/me/password', { currentPassword: 'wrong-pass-123', newPassword: 'changed-pass-789' }, 400, next.token);
  await request('POST', '/me/password', { currentPassword: 'reset-pass-456', newPassword: 'reset-pass-456' }, 400, next.token);
  await forgot(email); const outstanding = await code();
  await request('POST', '/me/password', { currentPassword: 'reset-pass-456', newPassword: 'changed-pass-789' }, 204, next.token);
  await request('GET', '/me', undefined, 401, next.token);
  await reset(outstanding, 400);
  await request('POST', '/auth/login', { email, password: 'changed-pass-789' }, 200);
  const [after] = await control.execute('SELECT (SELECT COUNT(*) FROM users) AS users,(SELECT COUNT(*) FROM restaurants) AS restaurants');
  assert.deepEqual(after, before);
  console.log(`Password recovery: PASS (${checks} checks). Expiry, attempt limits, concurrent single use, session revocation, stale login and password change verified. No real email sent; main data unchanged.`);
} finally {
  if (server) { await new Promise(resolve => server.close(resolve)); server.closeAllConnections(); }
  if (pool) await pool.end();
  if (created && control) await control.query(`DROP DATABASE \`${database}\``);
  if (control) await control.end();
}
