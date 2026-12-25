import mysql from 'mysql2/promise';
import { readFile } from 'node:fs/promises';
import { loadConfig } from '../src/config/config.js';
let db;
try {
  db = await mysql.createConnection(loadConfig().database);
  const existingCounts = `SELECT (SELECT COUNT(*) FROM users) AS users, (SELECT COUNT(*) FROM restaurants) AS restaurants,
    (SELECT COUNT(*) FROM reviews) AS reviews, (SELECT COUNT(*) FROM favorites) AS favorites`;
  const [before] = await db.execute(existingCounts);
  for (const file of ['05_sessions.sql', '07_password_resets.sql', '08_community.sql', '09_openstreetmap.sql', '10_foodie_passport.sql', '11_foodie_survey.sql']) {
    const sql = (await readFile(new URL(`../../database/${file}`, import.meta.url), 'utf8')).split('\n').filter(line => !line.trim().startsWith('--')).join('\n');
    for (const statement of sql.split(';').map(s => s.trim()).filter(Boolean)) await db.query(statement);
  }
  const [after] = await db.execute(existingCounts);
  console.log('Migrations: OK. Existing counts unchanged:', JSON.stringify(before[0]) === JSON.stringify(after[0]));
} catch (error) { console.error(`Migration failed (${error.code || 'CONFIG'}). ${error.code ? 'Kiểm tra database/cấu hình.' : error.message}`); process.exitCode = 1; }
finally { if (db) await db.end(); }
