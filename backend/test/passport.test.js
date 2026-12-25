import test from 'node:test';
import assert from 'node:assert/strict';
import { parseOnboardingProfileInput, summarizePassport } from '../src/routes/passport-routes.js';

test('summarizePassport computes streaks, levels, districts, categories, and Waterllama challenges', () => {
  const empty = summarizePassport({ checkins: [], favoriteCount: 0, reviewCount: 0, today: '2026-11-23' });
  assert.equal(empty.stats.level, 1);
  assert.equal(empty.stats.levelTitle, 'Khách dạo phố');
  assert.equal(empty.stats.fillPercent, 0);
  assert.equal(empty.stats.currentStreak, 0);
  assert.equal(empty.challenges.length, 5);
  assert.ok(empty.challenges.every(c => !c.completed));

  const checkins = [
    { id: '1', placeSlug: 'mi-quang', placeName: 'Mì Quảng', categorySlug: 'mi-quang', categoryName: 'Mì Quảng', district: 'Hải Châu', mood: 'happy', note: null, visitedOn: '2026-11-18' },
    { id: '2', placeSlug: 'banh-xeo', placeName: 'Bánh xèo', categorySlug: 'banh-xeo', categoryName: 'Bánh xèo', district: 'Thanh Khê', mood: 'date', note: null, visitedOn: '2026-11-21' },
    { id: '3', placeSlug: 'bun-cha-ca', placeName: 'Bún chả cá', categorySlug: 'bun-ca', categoryName: 'Bún cá', district: 'Sơn Trà', mood: 'sad', note: null, visitedOn: '2026-11-22' },
    { id: '4', placeSlug: 'ca-phe-1', placeName: 'Cà phê 1', categorySlug: 'ca-phe', categoryName: 'Cà phê', district: 'Ngũ Hành Sơn', mood: 'deadline', note: null, visitedOn: '2026-11-22' },
    { id: '5', placeSlug: 'ca-phe-2', placeName: 'Cà phê 2', categorySlug: 'ca-phe', categoryName: 'Cà phê', district: 'Hải Châu', mood: 'broke', note: null, visitedOn: '2026-11-23' }
  ];

  const full = summarizePassport({ checkins, favoriteCount: 5, reviewCount: 2, today: '2026-11-23' });
  assert.equal(full.stats.totalCheckins, 5);
  assert.equal(full.stats.uniquePlaces, 5);
  assert.equal(full.stats.uniqueDistricts, 4);
  assert.equal(full.stats.uniqueCategories, 4);
  assert.equal(full.stats.currentStreak, 3);
  assert.equal(full.stats.bestStreak, 3);
  assert.equal(full.stats.weeklyCheckins, 5);
  assert.deepEqual(full.visitedDates, ['2026-11-18', '2026-11-21', '2026-11-22', '2026-11-23']);
  assert.equal(full.stats.level, 2);
  assert.equal(full.stats.levelTitle, 'Thổ địa xóm nhỏ');
  assert.equal(full.stats.fillPercent, 100);
  assert.ok(full.challenges.every(c => c.completed));
  assert.equal(full.districts[0].district, 'Hải Châu');
  assert.equal(full.districts[0].count, 2);
  assert.equal(full.categories[0].slug, 'ca-phe');
});

test('parseOnboardingProfileInput validates survey enums, district, and weekly goal', () => {
  const valid = parseOnboardingProfileInput({
    persona: 'local_explorer',
    mealSchedule: 'evening_night',
    preferredBudget: 'under50',
    preferredDistrict: ' Hải Châu ',
    spiceLevel: 'spicy',
    weeklyGoal: 5,
    smartReminders: false
  });
  assert.deepEqual(valid, {
    persona: 'local_explorer',
    mealSchedule: 'evening_night',
    preferredBudget: 'under50',
    preferredDistrict: 'Hải Châu',
    spiceLevel: 'spicy',
    weeklyGoal: 5,
    smartReminders: false
  });

  assert.throws(() => parseOnboardingProfileInput({
    persona: 'invalid',
    mealSchedule: 'evening_night',
    preferredBudget: 'all',
    preferredDistrict: 'Đà Nẵng',
    spiceLevel: 'medium',
    weeklyGoal: 4
  }));

  assert.throws(() => parseOnboardingProfileInput({
    persona: 'student_office',
    mealSchedule: 'morning_coffee',
    preferredBudget: 'all',
    preferredDistrict: 'Đà Nẵng',
    spiceLevel: 'medium',
    weeklyGoal: 30
  }));
});
