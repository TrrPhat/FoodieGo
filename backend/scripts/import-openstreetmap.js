import { readFile } from 'node:fs/promises';
import { loadConfig } from '../src/config/config.js';
import mysql from 'mysql2/promise';

const sourcePath = new URL('../../database/imports/openstreetmap/danang-places-2026-11-04.json', import.meta.url);
const normalize = value => value.toLocaleLowerCase('vi').normalize('NFD').replace(/\p{M}/gu, '').replaceAll('đ', 'd')
  .replace(/[^a-z0-9]+/g, ' ').trim();
const categories = {
  restaurant: ['nha-hang', 'Nhà hàng'], cafe: ['ca-phe', 'Cà phê'],
  fast_food: ['do-an-nhanh', 'Đồ ăn nhanh'], food_court: ['khu-am-thuc', 'Khu ẩm thực'],
  ice_cream: ['kem-trang-mieng', 'Kem & tráng miệng'], bar: ['bar-pub', 'Bar & Pub'], pub: ['bar-pub', 'Bar & Pub'],
  food_truck: ['do-an-nhanh', 'Đồ ăn nhanh'], bakery: ['tiem-banh', 'Tiệm bánh'],
  pastry: ['tiem-banh', 'Tiệm bánh'], confectionery: ['tiem-banh', 'Tiệm bánh']
};
const fullAddress = tags => {
  if (tags['addr:full']) return tags['addr:full'].slice(0, 255);
  return [
    [tags['addr:housenumber'], tags['addr:street']].filter(Boolean).join(' '),
    tags['addr:suburb'] || tags['addr:quarter'] || tags['addr:neighbourhood'] || tags['addr:district'],
    tags['addr:city'] || 'Đà Nẵng'
  ].filter(Boolean).join(', ').slice(0, 255);
};

let pool;
try {
  const snapshot = JSON.parse(await readFile(sourcePath, 'utf8').then(t => t.replace(/^\uFEFF/, '')));
  if (snapshot.license !== 'ODbL-1.0' || !Array.isArray(snapshot.elements)) throw new Error('Snapshot phải là extract ODbL của OpenStreetMap.');
  pool = mysql.createPool(loadConfig().database);
  const [current] = await pool.execute('SELECT slug, name, address, latitude, longitude FROM restaurants');
  const sourceRows = snapshot.elements.flatMap(element => {
    const tags = element.tags || {};
    const name = (tags.name || tags['name:vi'] || '').trim();
    const type = tags.amenity || tags.shop;
    const category = categories[type];
    if (!name || !category || ['private', 'no'].includes(tags.access)) return [];
    const center = element.center || element;
    const latitude = center.lat == null ? null : Number(center.lat);
    const longitude = center.lon == null ? null : Number(center.lon);
    const address = fullAddress(tags);
    const nameKey = normalize(name);
    const duplicate = current.find(r => {
      if (normalize(r.name) !== nameKey) return false;
      const sameAddress = normalize(r.address) === normalize(address);
      const sameCoordinates = r.latitude != null && r.longitude != null && latitude != null && longitude != null &&
        Math.hypot(Number(r.latitude) - latitude, (Number(r.longitude) - longitude) * 0.7) < 0.001;
      return sameAddress || sameCoordinates;
    });
    return [{
      osmType: element.type, osmId: String(element.id), slug: `osm-${element.type}-${element.id}`, name,
      categorySlug: category[0], categoryName: category[1], cuisine: tags.cuisine?.slice(0, 160) || null,
      district: (tags['addr:district'] || tags['addr:suburb'] || tags['addr:quarter'] || tags['addr:city_district'] || 'Đà Nẵng').slice(0, 100),
      address, latitude, longitude, openingHours: tags.opening_hours?.slice(0, 255) || null,
      sourceUrl: `https://www.openstreetmap.org/${element.type}/${element.id}`, rawTags: JSON.stringify(tags), duplicateOf: duplicate?.slug || null
    }];
  });
  const columns = ['osmType', 'osmId', 'slug', 'name', 'categorySlug', 'categoryName', 'cuisine', 'district', 'address', 'latitude', 'longitude', 'openingHours', 'sourceUrl', 'rawTags', 'duplicateOf'];
  for (let offset = 0; offset < sourceRows.length; offset += 100) {
    const batch = sourceRows.slice(offset, offset + 100);
    const placeholders = batch.map(() => `(${columns.map(() => '?').join(',')})`).join(',');
    const params = batch.flatMap(row => columns.map(column => row[column]));
    await pool.execute(`INSERT INTO osm_places (osm_type,osm_id,slug,name,category_slug,category_name,cuisine,district,address,latitude,longitude,opening_hours,source_url,raw_tags,duplicate_of) VALUES ${placeholders}
      ON DUPLICATE KEY UPDATE name=VALUES(name),category_slug=VALUES(category_slug),category_name=VALUES(category_name),cuisine=VALUES(cuisine),district=VALUES(district),address=VALUES(address),
      latitude=VALUES(latitude),longitude=VALUES(longitude),opening_hours=VALUES(opening_hours),source_url=VALUES(source_url),raw_tags=VALUES(raw_tags),duplicate_of=VALUES(duplicate_of)`, params);
  }
  console.log(`OpenStreetMap import OK: ${sourceRows.length} named places, ${sourceRows.filter(r => !r.duplicateOf).length} places visible, ${sourceRows.filter(r => r.duplicateOf).length} linked to existing FoodieGo venues. Source remains separable in osm_places.`);
} catch (error) {
  console.error(`OpenStreetMap import failed (${error.code || error.name}). ${error.code ? 'Kiểm tra database/cấu trúc.' : error.message}`);
  process.exitCode = 1;
} finally {
  if (pool) await pool.end();
}
