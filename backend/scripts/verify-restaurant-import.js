// Validate the generated SQL only in a newly-created disposable database.
import assert from 'node:assert/strict';
import mysql from 'mysql2/promise';
import { readFile, writeFile } from 'node:fs/promises';
import { loadConfig } from '../src/config/config.js';

const name = `foodiego_import_check_${Date.now()}`;
assert.match(name, /^foodiego_import_check_[0-9]+$/);
const db = await mysql.createConnection({ ...loadConfig().database, multipleStatements: true });
let created = false;
try {
  const schema = (await readFile(new URL('../../database/01_schema.sql', import.meta.url), 'utf8'))
    .replace('CREATE DATABASE foodiego ', `CREATE DATABASE ${name} `).replace('USE foodiego;', `USE ${name};`);
  await db.query(schema); created = true;
  for (const path of ['02_seed.sql', '06_restaurant_coordinates.sql']) {
    await db.query((await readFile(new URL(`../../database/${path}`, import.meta.url), 'utf8')).replace('USE foodiego;', `USE ${name};`));
  }
  const [before] = await db.query('SELECT * FROM restaurants ORDER BY id');
  const sql = (await readFile(new URL('../../database/imports/danh-sach-quan/import_quan_foodiego.sql', import.meta.url), 'utf8'))
    .replace('USE foodiego;', `USE ${name};`);
  await db.query(sql);
  const [count] = await db.query('SELECT COUNT(*) AS n FROM restaurants');
  assert.equal(Number(count[0].n), 197);
  const [metadata] = await db.query('SELECT COUNT(*) AS n FROM restaurant_import_sources');
  assert.equal(Number(metadata[0].n), 195);
  const [original] = await db.query('SELECT * FROM restaurants WHERE id IN (1,2,3) ORDER BY id');
  assert.deepEqual(original, before);
  const [newRows] = await db.query('SELECT COUNT(*) AS n FROM restaurants WHERE id>3 AND prices_verified=FALSE AND latitude IS NULL AND longitude IS NULL AND opening_hours IS NULL');
  assert.equal(Number(newRows[0].n), 194);
  const [photos] = await db.query('SELECT COUNT(*) AS n FROM restaurant_images');
  assert.equal(Number(photos[0].n), 3);
  // Every original field survives JSON/SQL string escaping, without lost accents.
  const audit = JSON.parse(await readFile(new URL('../../database/imports/danh-sach-quan/bao_cao_chuan_hoa.json', import.meta.url), 'utf8'));
  const [stored] = await db.query('SELECT raw_record FROM restaurant_import_sources');
  const actual = new Map(stored.map(row => { const raw = typeof row.raw_record === 'string' ? JSON.parse(row.raw_record) : row.raw_record; return [raw.url_foody, raw]; }));
  for (const raw of audit.raw_records) assert.deepEqual(actual.get(raw.url_foody), raw);
  const [first] = await db.query('SELECT * FROM restaurants ORDER BY id');
  await db.query(sql);
  const [second] = await db.query('SELECT * FROM restaurants ORDER BY id');
  assert.deepEqual(second, first);
  const report = { status: 'PASS', inputRows: 195, newRestaurants: 194, reusedRestaurants: 1,
    totalRestaurantsWithOriginalSeed: 197, sourceRecords: 195, existingRowsPreserved: true,
    rawCsvFieldsPreserved: true, newImages: 0, newCoordinates: 0,
    reimportCreatesDuplicates: false, testedServer: 'MariaDB/XAMPP', mainDatabaseModified: false };
  await writeFile(new URL('../../database/imports/danh-sach-quan/verification.json', import.meta.url), JSON.stringify(report, null, 2));
  console.log(JSON.stringify(report, null, 2));
} finally {
  if (created) await db.query(`DROP DATABASE \`${name}\``);
  await db.end();
}
