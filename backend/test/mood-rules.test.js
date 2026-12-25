import test from 'node:test';
import assert from 'node:assert/strict';
import { moodMatches } from '../src/services/mood-rules.js';
import { selectMood } from '../src/routes/discovery-routes.js';
const r = (id, name, minPrice) => ({ id, name, minPrice, category: { name: 'Khác', slug: 'khac' } });
test('five mood rules match Vietnamese normalized names and whole keywords', () => {
  assert.ok(moodMatches(r('1', 'BÚN CHẢ CÁ', 40000), 'sad'));
  assert.ok(moodMatches(r('2', 'Bánh xèo Bà Dưỡng', 30000), 'happy'));
  assert.ok(moodMatches(r('3', 'CÀ PHÊ', 40000), 'deadline'));
  assert.ok(moodMatches(r('4', 'Kem hẹn hò', 40000), 'date'));
  assert.ok(!moodMatches(r('5', 'Chim cảnh', 40000), 'sad'));
});
test('broke strictly prefers minimum prices below 30000 and exposes fallback', () => {
  const cheap = r('1', 'Quán A', 29999), boundary = r('2', 'Quán B', 30000);
  assert.deepEqual(selectMood([cheap, boundary], 'broke'), { data: [cheap], fallback: false });
  assert.deepEqual(selectMood([boundary], 'broke'), { data: [boundary], fallback: true });
  assert.deepEqual(selectMood([], 'broke'), { data: [], fallback: false });
});
