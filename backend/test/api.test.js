import test from 'node:test';
import assert from 'node:assert/strict';
import { once } from 'node:events';
import { IncomingMessage, ServerResponse } from 'node:http';
import { Duplex } from 'node:stream';
import { createApp } from '../src/app.js';
import { createRepository, buildWhere } from '../src/repositories/restaurant-repository.js';
import { parseFilters, parseSlug } from '../src/utils/validation.js';
import { loadConfig } from '../src/config/config.js';
import { selectOpenStreetMapPlace } from '../src/repositories/restaurant-repository.js';

test('OpenStreetMap place query keeps unknown prices explicit and tags its provenance', () => {
  assert.match(selectOpenStreetMapPlace, /NULL AS min_price, NULL AS max_price/);
  assert.match(selectOpenStreetMapPlace, /'OpenStreetMap' AS data_source/);
  assert.match(selectOpenStreetMapPlace, /o\.source_url/);
  assert.match(selectOpenStreetMapPlace, /o\.cuisine/);
});

test('rejects invalid filters, repeated parameters and unknown sort expressions', () => {
  for (const value of [{ limit: '0' }, { page: '-1' }, { limit: '101' }, { q: ['a', 'b'] }, { sort: 'name; DROP TABLE users' }, { budget: 'under30' }, { unknown: 'x' }, { category: 'Mì Quảng' }]) {
    assert.throws(() => parseFilters(value), { status: 400 });
  }
  assert.throws(() => parseSlug('../users'), { status: 400 });
});

test('rating sort accepts only the documented value and preserves search filters', () => {
  const filters = parseFilters({ sort: 'rating', q: 'mi quang', district: 'Hải Châu', budget: 'under50', page: '2', limit: '5' });
  assert.equal(filters.sort, 'rating');
  assert.equal(filters.q, 'mi quang');
  assert.equal(filters.district, 'Hải Châu');
  assert.equal(filters.budget, 'under50');
  assert.equal(filters.page, 2);
  assert.equal(filters.limit, 5);
  for (const sort of ['rating DESC', 'rating; DROP TABLE reviews', 'Rating']) {
    assert.throws(() => parseFilters({ sort }), { status: 400 });
  }
});

test('search tokens use parameters and treat SQL LIKE wildcards as literals', () => {
  const where = buildWhere(parseFilters({ q: "Đà Nẵng %_! 'OR", category: 'mi-quang', district: 'Hải Châu', budget: 'under50' }));
  assert.ok(where.sql.includes('r.is_active = TRUE'));
  assert.ok(where.sql.includes('r.min_price < 50000'));
  assert.ok(!where.sql.includes("'OR"));
  assert.deepEqual(where.params, ['mi-quang', 'Hải Châu', '%da%', '%nang%', '%!%!_!!%', "%'or%"]);
  assert.ok(buildWhere(parseFilters({ budget: '50to100' })).sql.includes('r.max_price >= 50000'));
});

test('configuration requires an explicit password decision and valid ports', () => {
  assert.throws(() => loadConfig({ DB_PASSWORD: 'CHANGE_ME' }), /DB_PASSWORD/);
  assert.equal(loadConfig({ DB_PASSWORD: '' }).database.password, '');
  assert.throws(() => loadConfig({ DB_PASSWORD: '', DB_PORT: 'abc' }), /DB_PORT/);
  assert.throws(() => loadConfig({ NODE_ENV: 'production', DB_PASSWORD: '' }), /DB_PASSWORD/);
  assert.throws(() => loadConfig({ NODE_ENV: 'production', DB_PASSWORD: 'strong_db_password', PASSWORD_RESET_SECRET: 'short' }), /PASSWORD_RESET_SECRET/);
  const prodCfg = loadConfig({
    NODE_ENV: 'production',
    DB_PASSWORD: 'strong_db_password',
    PASSWORD_RESET_SECRET: '0123456789abcdef0123456789abcdef',
    TRUST_PROXY: '1',
    DB_POOL_SIZE: '15'
  });
  assert.equal(prodCfg.isProduction, true);
  assert.equal(prodCfg.host, '0.0.0.0');
  assert.equal(prodCfg.trustProxy, 1);
  assert.equal(prodCfg.database.connectionLimit, 15);
});

test('repository globally paginates FoodieGo and OpenStreetMap places', async () => {
  const calls = [];
  const row = {
    id: '9007199254740993', slug: 'mi-quang', name: 'Mì Quảng', description: 'Món ăn', category_id: 1,
    category_slug: 'mi-quang', category_name: 'Mì Quảng', city: 'Đà Nẵng', district: 'Hải Châu', address: 'Địa chỉ',
    min_price: '35000', max_price: '65000', prices_verified: 0, latitude: null, longitude: null,
    opening_hours: null, tags: '["Đặc sản"]', source_url: null,
    cover_image_path: 'restaurants/mi-quang.jpg', average_rating: null, review_count: 0
  };
  const next = { ...row, id: '9007199254740994', slug: 'banh-xeo', name: 'Bánh xèo' };
  const osm = { ...row, id: 'osm-node-9', slug: 'osm-node-9', name: 'Quán OSM', min_price: null, max_price: null,
    category_name: 'Cà phê', category_slug: 'ca-phe', cover_image_path: null, data_source: 'OpenStreetMap',
    latitude: '16.07', longitude: '108.22', tags: '["Cà phê"]', source_url: 'https://www.openstreetmap.org/node/9' };
  const pool = { async execute(sql, params) {
    calls.push({ sql, params });
    if (sql.startsWith('SELECT COUNT')) return [[{ total: 2 }]];
    if (sql.startsWith('SELECT id, image_path')) return [[{ id: 2, image_path: 'restaurants/mi-quang.jpg', alt_text: 'Ảnh', credit: 'Nguồn', source_url: null, sort_order: 0 }]];
    if (sql.includes('FROM osm_places')) return [[osm]];
    if (sql.includes('WHERE r.slug = ?')) return [[params[0] === 'mi-quang' ? row : null].filter(Boolean)];
    if (sql.includes('FROM restaurants r')) return [[row, next]];
    return [[]];
  } };
  const repo = createRepository(pool);
  const result = await repo.restaurants(parseFilters({ page: '2', limit: '1', q: 'mi' }));
  assert.equal(result.data[0].id, '9007199254740994');
  assert.equal(result.pagination.total, 3);
  assert.equal(result.pagination.totalPages, 3);
  assert.ok(calls.some(c => c.sql.includes('r.name') && c.params.includes('%mi%')));
  const detail = await repo.restaurant('mi-quang');
  assert.equal(detail.id, '9007199254740993');
  assert.equal(detail.averageRating, null);
  assert.equal(detail.images[0].url, '/uploads/restaurants/mi-quang.jpg');
  const openPlace = await repo.restaurant('osm-node-9');
  assert.equal(openPlace.dataSource, 'OpenStreetMap');
  assert.equal(openPlace.pricesUnknown, true);
  assert.equal(openPlace.minPrice, 0);
  assert.equal(openPlace.images.length, 0);
});

test('repository returns null for missing restaurants without loading photos', async () => {
  let count = 0;
  const repo = createRepository({ async execute() { count++; return [[]]; } });
  assert.equal(await repo.restaurant('missing'), null);
  assert.equal(count, 2);
});

test('HTTP endpoints and errors use the documented JSON contract', { timeout: 5000 }, async () => {
  const filters = [];
  let fail = false;
  const repository = {
    async health() { if (fail) throw Object.assign(new Error('secret password and SQL'), { code: 'ECONNREFUSED' }); },
    async categories() { return [{ id: '1', slug: 'mi-quang', name: 'Mì Quảng' }]; },
    async restaurants(f) { filters.push(f); return { data: [], pagination: { page: f.page, limit: f.limit, total: 0, totalPages: 0 } }; },
    async restaurant(slug) { return slug === 'mi-quang' ? { slug, images: [] } : null; }
  };
  const logs = [];
  const app = createApp(repository, { logger: { error: (...args) => logs.push(args) } });
  // Exercise Express with Node HTTP messages in-process; no TCP permissions required.
  const rawRequest = async path => {
    const chunks = [];
    const socket = new Duplex({ read() {}, write(chunk, encoding, callback) { chunks.push(Buffer.from(chunk)); callback(); } });
    const req = new IncomingMessage(socket);
    req.method = 'GET'; req.url = path; req.headers = { host: 'localhost' };
    req.httpVersion = '1.0'; req.httpVersionMajor = 1; req.httpVersionMinor = 0;
    const res = new ServerResponse(req);
    res.assignSocket(socket);
    socket.on('drain', () => res.emit('drain'));
    const done = once(res, 'finish');
    app(req, res); req.push(null);
    await done;
    const raw = Buffer.concat(chunks);
    const body = raw.subarray(raw.indexOf('\r\n\r\n') + 4);
    socket.destroy();
    return { status: res.statusCode, headers: res.getHeaders(), raw: body };
  };
  const request = async path => { const response = await rawRequest(path); return { status: response.status, body: JSON.parse(response.raw.toString()) }; };
  assert.deepEqual(await request('/api/health'), { status: 200, body: { status: 'ok', database: 'connected' } });
  assert.equal((await request('/api/categories')).body.data[0].name, 'Mì Quảng');
  const listing = await request('/api/restaurants?q=mi+quang&budget=under50&sort=price&page=2&limit=5');
  assert.equal(listing.status, 200);
  assert.equal(filters[0].q, 'mi quang');
  assert.equal(filters[0].limit, 5);
  assert.equal((await request('/api/restaurants?sort=rating&q=mi&budget=under50')).status, 200);
  assert.equal(filters[1].sort, 'rating');
  assert.equal(filters[1].q, 'mi');
  assert.equal(filters[1].budget, 'under50');
  assert.equal((await request('/api/restaurants/mi-quang')).body.data.slug, 'mi-quang');
  assert.equal((await request('/api/restaurants/missing')).status, 404);
  assert.equal((await request('/api/restaurants?limit=bad')).status, 400);
  assert.equal((await request('/api/restaurants?q=a&q=b')).status, 400);
  assert.equal((await request('/api/nope')).status, 404);
  assert.equal((await request('/uploads/.env')).status, 404);
  const photo = await rawRequest('/uploads/restaurants/mi-quang.jpg');
  assert.equal(photo.status, 200);
  assert.match(photo.headers['content-type'], /image\/jpeg/);
  assert.ok(photo.raw.length > 1000);
  fail = true;
  const health = await request('/api/health');
  assert.equal(health.status, 503);
  assert.equal(health.body.error.code, 'DATABASE_UNAVAILABLE');
  assert.ok(!JSON.stringify([health.body, logs]).includes('secret password'));
});
