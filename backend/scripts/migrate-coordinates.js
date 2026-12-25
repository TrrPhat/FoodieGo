import mysql from 'mysql2/promise';
import { readFile, mkdir, writeFile } from 'node:fs/promises';
import { loadConfig } from '../src/config/config.js';

const db = await mysql.createConnection(loadConfig().database);
try {
  await db.beginTransaction();
  const [before] = await db.execute("SELECT id, slug, address, latitude, longitude FROM restaurants WHERE slug IN ('mi-quang','banh-xeo','bun-cha-ca') FOR UPDATE");
  const backup = new URL(`../backups/coordinates-${Date.now()}.json`, import.meta.url);
  await mkdir(new URL('../backups/', import.meta.url), { recursive: true });
  await writeFile(backup, JSON.stringify(before, null, 2), { flag: 'wx' });
  const sql = await readFile(new URL('../../database/06_restaurant_coordinates.sql', import.meta.url), 'utf8');
  const statements = sql.split('\n').filter(line => !line.trim().startsWith('--')).join('\n').split(';').filter(s => s.trim());
  let updated = 0;
  for (const statement of statements) { const [result] = await db.execute(statement); updated += result.affectedRows; }
  await db.commit();
  console.log(`Updated ${updated} restaurant coordinates; preserved existing coordinates. Backup: ${backup.pathname}`);
} catch (error) {
  await db.rollback();
  console.error(error.code || error.message); process.exitCode = 1;
} finally { await db.end(); }
