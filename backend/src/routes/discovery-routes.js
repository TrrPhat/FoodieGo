import { Router } from 'express';
import { randomInt } from 'node:crypto';
import { HttpError, parseFilters, parseSlug } from '../utils/validation.js';
import { badInput } from '../utils/input.js';
import { bearer } from '../utils/security.js';
import { moodMatches, moodNames } from '../services/mood-rules.js';

export function distanceKm(lat1, lon1, lat2, lon2) {
  const rad = degrees => degrees * Math.PI / 180;
  const a = Math.sin(rad(lat2 - lat1) / 2) ** 2 + Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(rad(lon2 - lon1) / 2) ** 2;
  return 6371.0088 * 2 * Math.atan2(Math.sqrt(Math.min(1, a)), Math.sqrt(Math.max(0, 1 - a)));
}
export function selectMood(candidates, mood, saved = new Set()) {
  const preferred = candidates.filter(r => moodMatches(r, mood, saved));
  return { data: preferred.length ? preferred : candidates, fallback: !!mood && !preferred.length && !!candidates.length };
}
export function randomSelection(list, count, random = randomInt) {
  const copy = [...list];
  for (let i = copy.length - 1; i > 0; i--) { const j = random(i + 1); [copy[i], copy[j]] = [copy[j], copy[i]]; }
  return copy.slice(0, count);
}

export function discoveryRoutes(repository, accounts) {
  const router = Router();
  function filters(query, extras) {
    const base = Object.fromEntries(Object.entries(query).filter(([key]) => !extras.includes(key)));
    return parseFilters(base);
  }
  async function selection(req, applyPreferences = false) {
    const filter = filters(req.query, ['mood', 'previousSlug']);
    const mood = req.query.mood || '';
    if (typeof mood !== 'string' || !moodNames.includes(mood)) badInput('mood: sad, happy, broke, deadline hoặc date.');
    let saved = new Set();
    let personalized = false;
    let preferences = [];
    if (req.get('authorization')) {
      const user = await accounts.authenticate(bearer(req));
      if (!user) throw new HttpError(401, 'UNAUTHORIZED', 'Phiên đăng nhập không còn hiệu lực.');
      saved = await accounts.favoriteIds(user.id); personalized = true;
      if (applyPreferences && !mood) preferences = await accounts.preferences(user.id);
    }
    let candidates = await repository.discoveryCandidates(filter);
    const favoriteCategories = new Set(preferences.map(c => c.slug));
    const preferred = candidates.filter(r => favoriteCategories.has(r.category.slug));
    const preferenceApplied = preferred.length > 0;
    if (preferenceApplied) candidates = preferred;
    const result = selectMood(candidates, mood, saved);
    return { ...result, mood: mood || null, personalized, preferenceApplied, filters: filter };
  }
  router.get('/discovery/recommendations', async (req, res) => {
    if (req.query.previousSlug !== undefined) badInput('previousSlug chỉ dùng cho roulette.');
    const result = await selection(req, true);
    res.json({ data: randomSelection(result.data, 2), meta: { mood: result.mood, moodFallback: result.fallback, personalized: result.personalized, preferenceApplied: result.preferenceApplied, algorithm: 'rules', candidateCount: result.data.length } });
  });
  router.get('/discovery/roulette', async (req, res) => {
    const previous = req.query.previousSlug === undefined ? null : parseSlug(req.query.previousSlug);
    const result = await selection(req);
    const choices = result.data.filter(r => r.slug !== previous);
    res.json({ data: randomSelection(choices.length ? choices : result.data, 1)[0] || null,
      meta: { mood: result.mood, moodFallback: result.fallback, personalized: result.personalized, candidateCount: result.data.length, singleCandidate: result.data.length === 1, algorithm: 'random' } });
  });
  router.get('/restaurants/nearby', async (req, res) => {
    const filter = filters(req.query, ['latitude', 'longitude', 'radiusKm']);
    const coordinate = (key, min, max) => {
      const value = req.query[key];
      if (typeof value !== 'string' || !/^-?\d+(\.\d+)?$/.test(value) || Number(value) < min || Number(value) > max) badInput(`${key} không hợp lệ.`);
      return Number(value);
    };
    const latitude = coordinate('latitude', -90, 90); const longitude = coordinate('longitude', -180, 180);
    const radius = req.query.radiusKm === undefined ? '5' : req.query.radiusKm;
    if (typeof radius !== 'string' || !['1', '2', '5', '10'].includes(radius)) badInput('radiusKm cần là 1, 2, 5 hoặc 10.');
    if (req.query.sort !== undefined && req.query.sort !== 'suggested') badInput('Quán gần bạn luôn sắp xếp theo khoảng cách.');
    const candidates = await repository.discoveryCandidates(filter);
    const located = candidates.filter(r => r.latitude !== null && r.longitude !== null);
    const near = located.map(r => ({ ...r, distanceKm: distanceKm(latitude, longitude, r.latitude, r.longitude) }))
      .filter(r => r.distanceKm <= Number(radius)).sort((a, b) => a.distanceKm - b.distanceKm || a.slug.localeCompare(b.slug));
    const offset = (filter.page - 1) * filter.limit;
    res.json({ data: near.slice(offset, offset + filter.limit), pagination: { page: filter.page, limit: filter.limit, total: near.length, totalPages: Math.ceil(near.length / filter.limit) },
      meta: { radiusKm: Number(radius), distanceType: 'straight-line', missingCoordinates: candidates.length - located.length } });
  });
  return router;
}
