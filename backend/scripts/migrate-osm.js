import mysql from 'mysql2/promise';
import { readFile } from 'node:fs/promises';
import { loadConfig } from '../src/config/config.js';

let db;
try {
  const config = loadConfig().database;
  if (!['localhost', '127.0.0.1', '::1'].includes(config.host) || config.database !== 'foodiego') {
    throw new Error('Migration này chỉ chạy trên database foodiego ở localhost.');
  }
  db = await mysql.createConnection(config);
  const [before] = await db.execute('SELECT COUNT(*) AS restaurants FROM restaurants');
  const script = (await readFile(new URL('../../database/09_openstreetmap.sql', import.meta.url), 'utf8'))
    .split('\n').filter(line => !line.trim().startsWith('--')).join('\n');
  for (const statement of script.split(';').map(part => part.trim()).filter(Boolean)) await db.query(statement);
  const [columns] = await db.execute("SELECT COUNT(*) AS count FROM information_schema.columns WHERE table_schema = ? AND table_name = 'osm_places' AND column_name = 'is_active'", [config.database]);
  if (Number(columns[0].count) === 0) await db.query('ALTER TABLE osm_places ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE AFTER duplicate_of');
  const [after] = await db.execute('SELECT COUNT(*) AS restaurants FROM restaurants');
  if (Number(before[0].restaurants) !== Number(after[0].restaurants)) throw new Error('Số quán FoodieGo hiện có đã đổi.');
  console.log('OpenStreetMap migration OK. Existing FoodieGo restaurants preserved.');
} catch (error) {
  console.error(`OpenStreetMap migration failed (${error.code || error.name}). ${error.code ? 'Kiểm tra cấu trúc database foodiego.' : error.message}`);
  process.exitCode = 1;
} finally {
  if (db) await db.end();
}
