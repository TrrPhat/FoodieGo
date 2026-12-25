// Explicit integration command only. Creates/drops its OWN unique test database.
// Never clears or writes application rows in the configured database.
import mysql from 'mysql2/promise';
import { createPool } from '../src/config/database.js';
import assert from 'node:assert/strict';
import { readFile, unlink } from 'node:fs/promises';
import { once } from 'node:events';
import { randomUUID } from 'node:crypto';
import { loadConfig } from '../src/config/config.js';
import { createRepository } from '../src/repositories/restaurant-repository.js';
import { createAccountRepository } from '../src/repositories/account-repository.js';
import { createAdminRepository } from '../src/repositories/admin-repository.js';
import { createApp } from '../src/app.js';

const database = `foodiego_test_${Date.now()}_${randomUUID().replaceAll('-', '').slice(0, 8)}`;
let control, pool, server, created = false;
let assertions = 0;
const uploadedPaths = [];
const tables = ['users', 'categories', 'restaurants', 'restaurant_images', 'reviews', 'comments', 'favorites', 'user_preferences', 'osm_places'];
async function counts(db) {
  const result = {};
  for (const table of tables) { const [rows] = await db.execute(`SELECT COUNT(*) AS count FROM ${table}`); result[table] = rows[0].count; }
  return result;
}
async function executeFile(db, path) {
  const text = (await readFile(path, 'utf8')).split('\n').filter(line => !line.trim().startsWith('--') && !/^\s*(CREATE DATABASE|USE )/i.test(line)).join('\n');
  for (const statement of text.split(';').map(s => s.trim()).filter(Boolean)) await db.query(statement);
}
try {
  const config = loadConfig();
  control = await mysql.createConnection(config.database);
  const before = await counts(control);
  await control.query(`CREATE DATABASE \`${database}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`); created = true;
  pool = createPool({ ...config.database, database });
  await executeFile(pool, new URL('../../database/01_schema.sql', import.meta.url));
  await executeFile(pool, new URL('../../database/08_community.sql', import.meta.url));
  await executeFile(pool, new URL('../../database/02_seed.sql', import.meta.url));
  await executeFile(pool, new URL('../../database/09_openstreetmap.sql', import.meta.url));
  await executeFile(pool, new URL('../../database/10_foodie_passport.sql', import.meta.url));
  await executeFile(pool, new URL('../../database/11_foodie_survey.sql', import.meta.url));
  await executeFile(pool, new URL('../../database/05_sessions.sql', import.meta.url));
  server = createApp(createRepository(pool), { accounts: createAccountRepository(pool), admin: createAdminRepository(pool), communityPool: pool, logger: { error() {} } }).listen(0, '127.0.0.1');
  await once(server, 'listening');
  const base = `http://127.0.0.1:${server.address().port}`;
  async function request(method, path, expected, body, token, raw = false) {
    const headers = {};
    if (token) headers.Authorization = `Bearer ${token}`;
    if (body !== undefined) headers['Content-Type'] = raw ? 'image/jpeg' : 'application/json';
    const response = await fetch(base + '/api' + path, { method, headers, body: body === undefined ? undefined : raw ? body : JSON.stringify(body) });
    const text = await response.text(); const result = text ? JSON.parse(text) : null;
    assert.equal(response.status, expected, `${method} ${path}: ${text}`); assertions++;
    return result;
  }
  await request('GET', '/health', 200);
  const list = await request('GET', '/restaurants?q=mi%20quang', 200);
  assert.equal(list.data.length, 1); assert.equal(list.data[0].slug, 'mi-quang'); assertions++;
  assert.equal((await request('GET', '/restaurants?q=100%25', 200)).data.length, 0);
  assert.equal((await request('GET', '/restaurants?district=S%C6%A1n%20Tr%C3%A0', 200)).data.length, 0);
  await request('GET', '/restaurants?limit=bad', 400);
  await request('GET', '/me', 401);
  await request('POST', '/auth/register', 400, { name: 'Test', email: 'bad', password: 'short' });
  await request('POST', '/auth/register', 400, { name: 'Test', email: 'x@example.test', password: 'good-password', role: 'ADMIN' });
  const first = (await request('POST', '/auth/register', 201, { name: 'Tester One', email: 'one@example.test', password: 'integration-pass-123' })).data;
  const other = (await request('POST', '/auth/register', 201, { name: 'Tester Two', email: 'two@example.test', password: 'integration-pass-123' })).data;
  const adminAccount = (await request('POST', '/auth/register', 201, { name: 'Test Admin', email: 'admin@example.test', password: 'integration-pass-123' })).data;
  await request('POST', '/auth/register', 409, { name: 'Duplicate', email: 'one@example.test', password: 'integration-pass-123' });
  await request('POST', '/auth/login', 401, { email: 'one@example.test', password: 'wrong-password-123' });
  const login = (await request('POST', '/auth/login', 200, { email: 'one@example.test', password: 'integration-pass-123' })).data;
  const [stored] = await pool.execute('SELECT password_hash FROM users WHERE id = ?', [first.user.id]);
  assert.match(stored[0].password_hash, /^scrypt\$/); assertions++;
  const [sessions] = await pool.execute('SELECT token_hash FROM auth_sessions WHERE user_id = ?', [first.user.id]);
  assert.ok(sessions.every(s => s.token_hash !== first.token)); assertions++;
  await request('GET', '/admin/restaurants', 403, undefined, first.token);
  // Grant ADMIN only inside this newly created disposable database.
  await pool.execute("UPDATE users SET role = 'ADMIN' WHERE id = ?", [adminAccount.user.id]);
  const adminToken = adminAccount.token;
  await request('GET', '/admin/restaurants', 200, undefined, adminToken);
  await request('PATCH', '/me', 400, { role: 'ADMIN' }, first.token);
  const me = await request('PATCH', '/me', 200, { name: 'Updated Tester' }, first.token); assert.equal(me.data.name, 'Updated Tester');
  await request('PUT', '/me/preferences', 200, { categoryIds: ['1', '2'] }, first.token);
  await request('PUT', '/me/preferences', 400, { categoryIds: ['99999'] }, first.token);
  assert.equal((await request('GET', '/me/preferences', 200, undefined, first.token)).data.length, 2);
  const preferences = await request('GET', '/discovery/recommendations', 200, undefined, first.token);
  assert.equal(preferences.meta.preferenceApplied, true);
  assert.ok(preferences.data.every(r => ['mi-quang', 'banh-xeo'].includes(r.category.slug))); assertions++;
  await request('PUT', '/me/favorites/mi-quang', 204, undefined, first.token);
  await request('PUT', '/me/favorites/mi-quang', 204, undefined, first.token);
  assert.equal((await request('GET', '/me/favorites', 200, undefined, first.token)).pagination.total, 1);
  const review = (await request('POST', '/restaurants/mi-quang/reviews', 201, { rating: 5, content: 'Một trải nghiệm tốt để kiểm thử.' }, first.token)).data.id;
  await request('POST', '/restaurants/mi-quang/reviews', 409, { rating: 4, content: 'Không tạo hai đánh giá cùng quán.' }, first.token);
  await request('PATCH', `/reviews/${review}`, 404, { rating: 1, content: 'Người khác không được sửa bài.' }, other.token);
  await request('PATCH', `/reviews/${review}`, 204, { rating: 4, content: 'Đã cập nhật nội dung đánh giá.' }, first.token);
  const comment = (await request('POST', `/reviews/${review}/comments`, 201, { content: 'Bình luận thử' }, other.token)).data.id;
  await request('PATCH', `/comments/${comment}`, 404, { content: 'Không phải tác giả' }, first.token);
  await request('PATCH', `/comments/${comment}`, 204, { content: 'Nội dung đã cập nhật' }, other.token);
  assert.equal((await request('GET', `/reviews/${review}/comments`, 200)).pagination.total, 1);
  await request('PATCH', `/admin/reviews/${review}`, 204, { isVisible: false }, adminToken);
  assert.equal((await request('GET', '/restaurants/mi-quang/reviews', 200)).pagination.total, 0);
  await request('POST', `/reviews/${review}/comments`, 404, { content: 'Bài bị ẩn' }, other.token);
  assert.equal((await request('GET', '/restaurants/mi-quang', 200)).data.averageRating, null);
  await request('PATCH', `/admin/reviews/${review}`, 204, { isVisible: true }, adminToken);
  assert.equal((await request('GET', '/restaurants/mi-quang', 200)).data.averageRating, 4);
  assert.equal((await request('GET', '/me/reviews', 200, undefined, first.token)).pagination.total, 1);
  // Check real SQL ordering, stable pagination and moderation in this disposable DB.
  const pancakeFive = (await request('POST', '/restaurants/banh-xeo/reviews', 201, { rating: 5, content: 'Đánh giá năm sao để kiểm thử thứ tự.' }, other.token)).data.id;
  const pancakeThree = (await request('POST', '/restaurants/banh-xeo/reviews', 201, { rating: 3, content: 'Đánh giá ba sao để kiểm thử điểm trung bình.' }, first.token)).data.id;
  const ranked = (await request('GET', '/restaurants?sort=rating', 200)).data;
  assert.deepEqual(ranked.map(r => r.slug), ['banh-xeo', 'mi-quang', 'bun-cha-ca']);
  assert.deepEqual(ranked.map(r => [r.averageRating, r.reviewCount]), [[4, 2], [4, 1], [null, 0]]); assertions++;
  const ratingPageOne = await request('GET', '/restaurants?sort=rating&limit=1&page=1', 200);
  const ratingPageTwo = await request('GET', '/restaurants?sort=rating&limit=1&page=2', 200);
  assert.equal(ratingPageOne.pagination.total, 3);
  assert.equal(ratingPageOne.data[0].slug, 'banh-xeo');
  assert.equal(ratingPageTwo.data[0].slug, 'mi-quang'); assertions++;
  const ratingFiltered = (await request('GET', '/restaurants?sort=rating&q=mi&category=mi-quang&budget=under50&district=' + encodeURIComponent('Hải Châu'), 200)).data;
  assert.deepEqual(ratingFiltered.map(r => r.slug), ['mi-quang']); assertions++;
  const fishFive = (await request('POST', '/restaurants/bun-cha-ca/reviews', 201, { rating: 5, content: 'Điểm cao hơn phải xuất hiện trước.' }, other.token)).data.id;
  assert.deepEqual((await request('GET', '/restaurants?sort=rating', 200)).data.map(r => r.slug), ['bun-cha-ca', 'banh-xeo', 'mi-quang']); assertions++;
  await request('PATCH', `/admin/reviews/${pancakeThree}`, 204, { isVisible: false }, adminToken);
  const moderated = (await request('GET', '/restaurants?sort=rating', 200)).data;
  assert.deepEqual(moderated.map(r => r.slug), ['banh-xeo', 'bun-cha-ca', 'mi-quang']);
  assert.equal(moderated[0].averageRating, 5);
  assert.equal(moderated[0].reviewCount, 1); assertions++;
  await request('PATCH', `/admin/reviews/${pancakeThree}`, 204, { isVisible: true }, adminToken);
  await request('DELETE', `/reviews/${pancakeThree}`, 204, undefined, first.token);
  await request('DELETE', `/reviews/${pancakeFive}`, 204, undefined, other.token);
  await request('DELETE', `/reviews/${fishFive}`, 204, undefined, other.token);
  const newCategory = (await request('POST', '/admin/categories', 201, { name: 'Danh mục thử', slug: 'test-category' }, adminToken)).data.id;
  await request('PATCH', `/admin/categories/${newCategory}`, 204, { name: 'Danh mục đã sửa', slug: 'test-category' }, adminToken);
  const newRestaurant = (await request('POST', '/admin/restaurants', 201, { slug: 'test-restaurant', categoryId: newCategory, name: 'Quán thử nghiệm',
    description: 'Dữ liệu chỉ dùng trong database kiểm thử.', city: 'Đà Nẵng', district: 'Hải Châu', address: 'Địa chỉ kiểm thử', minPrice: 20000, maxPrice: 45000, latitude: 16.06, longitude: 108.22 }, adminToken)).data.id;
  await request('DELETE', `/admin/categories/${newCategory}`, 409, undefined, adminToken);
  await request('PATCH', `/admin/restaurants/${newRestaurant}`, 400, { minPrice: 999999 }, adminToken);
  await request('PATCH', `/admin/restaurants/${newRestaurant}`, 204, { minPrice: 25000, maxPrice: 50000, pricesVerified: true, tags: ['Thử nghiệm'] }, adminToken);
  await request('PATCH', `/admin/restaurants/${newRestaurant}`, 400, { latitude: null }, adminToken);
  await request('POST', '/admin/uploads', 400, Buffer.from('not an image!!'), adminToken, true);
  const photo = (await request('POST', '/admin/uploads', 201, await readFile(new URL('../uploads/restaurants/mi-quang.jpg', import.meta.url)), adminToken, true)).data;
  uploadedPaths.push(photo.imagePath);
  const attached = (await request('POST', `/admin/restaurants/${newRestaurant}/images`, 201, { imagePath: photo.imagePath, altText: 'Ảnh quán thử', sortOrder: 0 }, adminToken)).data.id;
  await request('PATCH', `/admin/restaurants/${newRestaurant}/images/${attached}`, 204, { altText: 'Mô tả ảnh đã sửa', credit: 'Ảnh thử nghiệm', sortOrder: 1 }, adminToken);
  await request('PATCH', `/admin/restaurants/${newRestaurant}/images/${attached}`, 204, { sortOrder: 0 }, adminToken);
  await request('PATCH', `/admin/restaurants/${newRestaurant}/images/${attached}`, 400, { imagePath: '../.env' }, adminToken);
  await request('POST', `/admin/restaurants/${newRestaurant}/images`, 409, { imagePath: photo.imagePath, altText: 'Trùng vị trí ảnh', sortOrder: 0 }, adminToken);
  assert.equal((await request('GET', '/restaurants/test-restaurant', 200)).data.images.length, 1);
  const near = await request('GET', '/restaurants/nearby?latitude=16.06&longitude=108.22&radiusKm=1', 200);
  assert.equal(near.data.length, 1); assert.equal(near.data[0].distanceKm, 0); assertions++;
  await request('GET', '/restaurants/nearby?latitude=999&longitude=108&radiusKm=5', 400);
  await request('GET', '/restaurants/nearby?latitude=16&longitude=108&radiusKm=3', 400);
  const fallback = await request('GET', '/discovery/recommendations?mood=happy&category=mi-quang', 200);
  assert.equal(fallback.meta.moodFallback, true); assert.ok(fallback.data.every(r => r.slug === 'mi-quang')); assertions++;
  const choice = (await request('GET', '/discovery/roulette', 200)).data;
  const second = (await request('GET', `/discovery/roulette?previousSlug=${choice.slug}`, 200)).data;
  assert.notEqual(choice.slug, second.slug); assertions++;
  assert.equal((await request('GET', '/discovery/roulette?category=ca-phe', 200)).data, null);
  await request('GET', '/discovery/roulette?mood=invalid', 400);
  const personalized = await request('GET', '/discovery/recommendations?mood=explore', 200, undefined, first.token);
  assert.ok(personalized.data.every(r => r.slug !== 'mi-quang')); assertions++;
  await request('DELETE', `/admin/restaurants/${newRestaurant}/images/${attached}`, 204, undefined, adminToken);
  await request('DELETE', `/admin/restaurants/${newRestaurant}`, 204, undefined, adminToken);
  await request('GET', '/restaurants/test-restaurant', 404);
  await request('POST', '/restaurants/test-restaurant/reviews', 404, { rating: 5, content: 'Quán bị ẩn không được đánh giá.' }, first.token);
  await request('GET', '/admin/reviews', 200, undefined, adminToken);
  await request('GET', '/admin/users', 200, undefined, adminToken);
  await request('PATCH', `/admin/users/${other.user.id}`, 204, { isActive: false }, adminToken);
  await request('GET', '/me', 401, undefined, other.token);
  await request('DELETE', `/comments/${comment}`, 404, undefined, first.token);
  await request('PATCH', `/admin/users/${other.user.id}`, 204, { isActive: true }, adminToken);
  const relogin = (await request('POST', '/auth/login', 200, { email: 'two@example.test', password: 'integration-pass-123' })).data;
  await request('DELETE', `/comments/${comment}`, 204, undefined, relogin.token);
  const reviewImage = await readFile(new URL('../uploads/restaurants/mi-quang.jpg', import.meta.url));
  await request('PATCH', `/reviews/${review}`, 404, { rating: 4, content: 'Không phải đánh giá của tôi.', photo: reviewImage.toString('base64') }, relogin.token);
  await request('PATCH', `/reviews/${review}`, 400, { rating: 4, content: 'Ảnh này không hợp lệ.', photo: 'YWJj' }, first.token);
  await request('PATCH', `/reviews/${review}`, 204, { rating: 4, content: 'Bài đánh giá kèm ảnh.', photo: reviewImage.toString('base64') }, first.token);
  const photoResponse = await fetch(`${base}/api/reviews/${review}/photo`);
  assert.equal(photoResponse.headers.get('content-type'), 'image/jpeg');
  assert.deepEqual(Buffer.from(await photoResponse.arrayBuffer()), reviewImage); assertions++;
  await request('PATCH', `/reviews/${review}`, 204, { rating: 4, content: 'Sửa nội dung và giữ ảnh cũ.' }, first.token);
  assert.equal((await request('GET', '/restaurants/mi-quang/reviews', 200)).data[0].hasPhoto, true); assertions++;
  await request('PATCH', `/admin/reviews/${review}`, 204, { isVisible: false }, adminToken);
  await request('GET', `/reviews/${review}/photo`, 404);
  await request('PATCH', `/admin/reviews/${review}`, 204, { isVisible: true }, adminToken);
  await request('PATCH', `/reviews/${review}`, 204, { rating: 4, content: 'Ảnh đã được bỏ khỏi bài.', photo: null }, first.token);
  await request('GET', `/reviews/${review}/photo`, 404);

  const suggestion = (await request('POST', '/me/contributions', 201, { name: 'Quán cộng đồng', address: '18 đường Kiểm Thử', district: 'Hải Châu' }, first.token)).data.id;
  assert.equal((await request('GET', '/me/contributions', 200, undefined, relogin.token)).data.length, 0); assertions++;
  await request('GET', '/admin/contributions', 403, undefined, first.token);
  const publication = { slug: 'quan-cong-dong', categoryId: '1', name: 'Quán cộng đồng', description: 'Quán mới được kiểm tra.', city: 'Đà Nẵng',
    district: 'Hải Châu', address: '18 đường Kiểm Thử', minPrice: 20000, maxPrice: 40000 };
  await request('GET', '/restaurants/quan-cong-dong', 404);
  await request('POST', `/admin/contributions/${suggestion}/publish`, 400, { ...publication, categoryId: '99999' }, adminToken);
  assert.equal((await request('GET', `/admin/contributions/${suggestion}`, 200, undefined, adminToken)).data.status, 'pending'); assertions++;
  await request('POST', `/admin/contributions/${suggestion}/publish`, 201, publication, adminToken);
  await request('POST', `/admin/contributions/${suggestion}/publish`, 400, { ...publication, slug: 'quan-trung' }, adminToken);
  await request('GET', '/restaurants/quan-cong-dong', 200);
  await request('GET', '/restaurants/quan-trung', 404);
  const newReview = (await request('POST', '/restaurants/quan-cong-dong/reviews', 201, {
    rating: 5, content: 'Đánh giá mới có ảnh ngay khi gửi.', photo: reviewImage.toString('base64')
  }, first.token)).data.id;
  assert.equal((await request('GET', '/restaurants/quan-cong-dong/reviews', 200)).data[0].hasPhoto, true); assertions++;
  await request('DELETE', `/reviews/${newReview}`, 204, undefined, first.token);
  await request('GET', `/reviews/${newReview}/photo`, 404);
  const report = (await request('POST', '/restaurants/quan-cong-dong/reports', 201, { field: 'hours', note: 'Cần xác minh lại giờ mở cửa.' }, first.token)).data.id;
  await request('PATCH', `/admin/contributions/${report}`, 204, { status: 'accepted' }, adminToken);
  assert.ok((await request('GET', '/me/contributions', 200, undefined, first.token)).data.every(r => r.status === 'accepted')); assertions++;

  const collection = (await request('POST', '/me/collections', 201, { name: 'Muốn thử' }, first.token)).data.id;
  const membership = `/me/collections/${collection}/restaurants/mi-quang`;
  await request('PUT', membership, 404, undefined, relogin.token);
  await request('PUT', `/me/collections/${collection}/restaurants/quan-cong-dong`, 400, undefined, first.token);
  await request('PUT', membership, 204, undefined, first.token);
  await request('PUT', membership, 204, undefined, first.token);
  assert.deepEqual((await request('GET', '/me/collections', 200, undefined, first.token)).data[0].slugs, ['mi-quang']); assertions++;
  assert.deepEqual((await request('GET', '/me/collections', 200, undefined, relogin.token)).data, []); assertions++;
  await request('DELETE', '/me/favorites/mi-quang', 204, undefined, first.token);
  assert.deepEqual((await request('GET', '/me/collections', 200, undefined, first.token)).data[0].slugs, []); assertions++;
  await request('PUT', '/me/favorites/mi-quang', 204, undefined, first.token);
  await request('DELETE', `/me/collections/${collection}`, 204, undefined, first.token);
  assert.equal((await request('GET', '/me/favorites', 200, undefined, first.token)).pagination.total, 1); assertions++;

  await request('DELETE', `/reviews/${review}`, 204, undefined, first.token);
  await request('DELETE', '/me/favorites/mi-quang', 204, undefined, first.token);
  await request('POST', '/auth/logout', 204, undefined, first.token);
  await request('GET', '/me', 401, undefined, first.token);
  await pool.execute('UPDATE auth_sessions SET expires_at = DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY) WHERE user_id = ?', [first.user.id]);
  await request('GET', '/me', 401, undefined, login.token);
  await pool.execute(`INSERT INTO osm_places (osm_type,osm_id,slug,name,category_slug,category_name,cuisine,district,address,latitude,longitude,
    opening_hours,source_url,raw_tags) VALUES ('node',90001,'osm-node-90001','Quán OSM thử','ca-phe','Cà phê',NULL,'Hải Châu',
    '10 đường Kiểm Thử, Hải Châu, Đà Nẵng',16.0665,108.2188,NULL,'https://www.openstreetmap.org/node/90001','{"amenity":"cafe"}')`);
  const mergedPlaces = await request('GET', '/restaurants?sort=name&limit=100', 200);
  assert.equal(mergedPlaces.pagination.total, 5);
  assert.equal(mergedPlaces.data.find(r => r.slug === 'osm-node-90001').pricesUnknown, true); assertions++;
  assert.equal((await request('GET', '/restaurants?category=ca-phe', 200)).data[0].dataSource, 'OpenStreetMap');
  assert.equal((await request('GET', '/restaurants?budget=under50', 200)).pagination.total, 4); assertions++;
  const openDetails = (await request('GET', '/restaurants/osm-node-90001', 200)).data;
  assert.equal(openDetails.pricesUnknown, true); assert.equal(openDetails.images.length, 0); assertions++;
  // Timestamps are real UTC moments even when the database server runs in another time zone
  const [[newest]] = await pool.execute('SELECT created_at FROM users ORDER BY id DESC LIMIT 1');
  assert.ok(Math.abs(Date.now() - newest.created_at.getTime()) < 10 * 60 * 1000, 'created_at must be the current moment'); assertions++;
  // A hidden OSM place is gone everywhere: list, detail and check-in
  await pool.execute("UPDATE osm_places SET is_active = FALSE WHERE slug = 'osm-node-90001'");
  assert.equal((await request('GET', '/restaurants?sort=name&limit=100', 200)).pagination.total, 4);
  await request('GET', '/restaurants/osm-node-90001', 404);
  await request('POST', '/restaurants/osm-node-90001/checkins', 404, { mood: 'happy' }, relogin.token);
  await pool.execute("UPDATE osm_places SET is_active = TRUE WHERE slug = 'osm-node-90001'"); assertions++;
  assert.equal((await request('GET', '/open-data/openstreetmap.json', 200)).license, 'ODbL-1.0');
  assert.equal((await request('GET', '/restaurants/nearby?latitude=16.0665&longitude=108.2188&radiusKm=1', 200)).data.some(r => r.slug === 'osm-node-90001'), true); assertions++;
  const [cafeCategory] = await pool.execute("SELECT id FROM categories WHERE slug = 'ca-phe'");
  await request('PATCH', `/admin/categories/${cafeCategory[0].id}`, 204, { slug: 'ca-phe-osm-test', name: 'Cà phê thử nghiệm' }, adminToken);
  assert.equal((await request('GET', '/restaurants?category=ca-phe-osm-test', 200)).data[0].category.name, 'Cà phê thử nghiệm');
  await request('DELETE', `/admin/categories/${cafeCategory[0].id}`, 409, undefined, adminToken);

  // Foodie Passport & check-ins (core + OSM venues)
  const initialPassport = (await request('GET', '/me/passport', 200, undefined, relogin.token)).data;
  assert.equal(initialPassport.stats.totalCheckins, 0);
  assert.equal(initialPassport.stats.fillPercent, 0);
  assert.equal(initialPassport.challenges.length, 5); assertions++;
  await request('POST', '/restaurants/mi-quang/checkins', 400, { mood: 'unknown' }, relogin.token);
  await request('POST', '/restaurants/missing-place/checkins', 404, { mood: 'happy' }, relogin.token);
  const checkin1 = await request('POST', '/restaurants/mi-quang/checkins', 201, { mood: 'happy', note: 'Nước dùng đậm đà' }, relogin.token);
  assert.equal(checkin1.data.placeSlug, 'mi-quang');
  assert.equal(checkin1.passport.stats.totalCheckins, 1);
  assert.equal(checkin1.passport.stats.currentStreak, 1);
  assert.equal(checkin1.passport.stats.fillPercent, 20);
  assert.equal(checkin1.passport.challenges.find(c => c.id === 'first-checkin').completed, true); assertions++;
  const checkin2 = await request('POST', '/restaurants/osm-node-90001/checkins', 201, { mood: 'deadline', note: 'Cà phê yên tĩnh' }, relogin.token);
  assert.equal(checkin2.data.placeSlug, 'osm-node-90001');
  assert.equal(checkin2.passport.stats.totalCheckins, 2);
  assert.equal(checkin2.passport.stats.uniquePlaces, 2);
  assert.equal(checkin2.passport.stats.uniqueCategories, 2); assertions++;
  await request('DELETE', `/me/checkins/${checkin1.data.id}`, 404, undefined, adminToken);
  await request('DELETE', `/me/checkins/${checkin1.data.id}`, 204, undefined, relogin.token);
  await request('DELETE', `/me/checkins/${checkin2.data.id}`, 204, undefined, relogin.token);
  const clearedPassport = (await request('GET', '/me/passport', 200, undefined, relogin.token)).data;
  assert.equal(clearedPassport.stats.totalCheckins, 0); assertions++;

  // Onboarding survey profile (first-launch survey persistence & validation)
  const initialOnboarding = (await request('GET', '/me/onboarding-profile', 200, undefined, relogin.token)).data;
  assert.equal(initialOnboarding, null); assertions++;
  await request('PUT', '/me/onboarding-profile', 400, { persona: 'unknown', mealSchedule: 'evening_night', preferredBudget: 'all', preferredDistrict: 'Đà Nẵng', spiceLevel: 'medium', weeklyGoal: 4 }, relogin.token);
  const savedSurvey = (await request('PUT', '/me/onboarding-profile', 200, {
    persona: 'local_explorer',
    mealSchedule: 'evening_night',
    preferredBudget: 'under50',
    preferredDistrict: 'Hải Châu',
    spiceLevel: 'spicy',
    weeklyGoal: 6,
    smartReminders: true
  }, relogin.token)).data;
  assert.equal(savedSurvey.persona, 'local_explorer');
  assert.equal(savedSurvey.preferredBudget, 'under50');
  assert.equal(savedSurvey.preferredDistrict, 'Hải Châu');
  assert.equal(savedSurvey.weeklyGoal, 6); assertions++;
  const fetchedSurvey = (await request('GET', '/me/onboarding-profile', 200, undefined, relogin.token)).data;
  assert.equal(fetchedSurvey.spiceLevel, 'spicy');
  assert.equal(fetchedSurvey.smartReminders, true); assertions++;

  assert.deepEqual(await counts(control), before); assertions++;
  console.log(`PASS: ${assertions} HTTP/data assertions. Original database row counts unchanged. Disposable database: ${database}`);
} catch (error) {
  console.error(error instanceof assert.AssertionError ? error.message : `Integration failed (${error.code || error.name}): ${error.code ? 'Kiểm tra database và schema.' : error.message}`);
  process.exitCode = 1;
} finally {
  if (server) await new Promise(resolve => { server.close(resolve); server.closeAllConnections(); });
  if (pool) await pool.end();
  for (const path of uploadedPaths) if (/^restaurants\/[a-f0-9-]{36}\.jpg$/.test(path)) await unlink(new URL(`../uploads/${path}`, import.meta.url)).catch(() => {});
  if (control && created && /^foodiego_test_\d+_[a-f0-9]{8}$/.test(database)) { await control.query(`DROP DATABASE \`${database}\``); console.log('Removed disposable test database.'); }
  if (control) await control.end();
}
