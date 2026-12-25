import test from 'node:test';
import assert from 'node:assert/strict';
import { hashPassword, verifyPassword, newToken, tokenHash } from '../src/utils/security.js';
import { restaurantInput, id, pageQuery, relativeImagePath } from '../src/utils/input.js';
import { distanceKm, selectMood, randomSelection } from '../src/routes/discovery-routes.js';

test('password storage is salted and wrong/legacy passwords fail', async () => {
  const a = await hashPassword('foodiego-test-123'); const b = await hashPassword('foodiego-test-123');
  assert.notEqual(a, b); assert.ok(!a.includes('foodiego-test-123'));
  assert.equal(await verifyPassword('foodiego-test-123', a), true);
  assert.equal(await verifyPassword('wrong-password', a), false);
  assert.equal(await verifyPassword('foodiego-test-123', 'legacy-android-hash'), false);
  const token = newToken(); assert.equal(token.length, 64); assert.notEqual(tokenHash(token), token);
});
test('admin input rejects mass assignment, malformed IDs, unsafe files and coordinates', () => {
  assert.throws(() => restaurantInput({ role: 'ADMIN' }, true));
  assert.throws(() => restaurantInput({ latitude: 91 }, true));
  assert.throws(() => restaurantInput({ minPrice: 3.5 }, true));
  assert.throws(() => restaurantInput({}, true));
  assert.throws(() => id('18446744073709551616'));
  assert.throws(() => pageQuery({ page: ['1', '2'] }));
  assert.throws(() => relativeImagePath('restaurants/../../.env'));
  assert.throws(() => relativeImagePath('restaurants/file.svg'));
  assert.equal(relativeImagePath('restaurants/abc-123.webp'), 'restaurants/abc-123.webp');
});
test('distance and mood fallbacks retain filtered input and random selection is unique', () => {
  assert.equal(distanceKm(16, 108, 16, 108), 0);
  assert.ok(Math.abs(distanceKm(0, 0, 0, 1) - 111.195) < .01);
  const rows = [{ id: '1', category: { slug: 'mi-quang' } }, { id: '2', category: { slug: 'banh-xeo' } }];
  assert.deepEqual(selectMood(rows, 'happy').data.map(r => r.id), ['2']);
  assert.deepEqual(selectMood(rows, 'explore', new Set(['1'])).data.map(r => r.id), ['2']);
  assert.equal(selectMood(rows.slice(0, 1), 'happy').fallback, true);
  assert.deepEqual(selectMood([], 'happy'), { data: [], fallback: false });
  assert.equal(new Set(randomSelection(rows, 4).map(r => r.id)).size, 2);
});
