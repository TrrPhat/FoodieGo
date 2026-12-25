import { Router } from 'express';
import { authMiddleware } from '../middleware/auth.js';
import { badInput, bodyObject, id, notFound } from '../utils/input.js';
import { HttpError, parseSlug } from '../utils/validation.js';

const allowedCheckinMoods = ['sad', 'happy', 'broke', 'deadline', 'date'];
const allowedPersonas = ['student_office', 'local_explorer', 'friends_date'];
const allowedMealSchedules = ['morning_coffee', 'lunch_afternoon', 'evening_night'];
const allowedBudgets = ['all', 'under50', '50to100'];
const allowedSpiceLevels = ['mild', 'medium', 'spicy'];

export function parseOnboardingProfileInput(rawBody) {
  const body = bodyObject(rawBody ?? {}, [
    'persona',
    'mealSchedule',
    'preferredBudget',
    'preferredDistrict',
    'spiceLevel',
    'weeklyGoal',
    'smartReminders'
  ]);

  const persona = typeof body.persona === 'string' && allowedPersonas.includes(body.persona)
    ? body.persona
    : badInput('persona phải là student_office, local_explorer hoặc friends_date.');
  const mealSchedule = typeof body.mealSchedule === 'string' && allowedMealSchedules.includes(body.mealSchedule)
    ? body.mealSchedule
    : badInput('mealSchedule phải là morning_coffee, lunch_afternoon hoặc evening_night.');
  const preferredBudget = typeof body.preferredBudget === 'string' && allowedBudgets.includes(body.preferredBudget)
    ? body.preferredBudget
    : badInput('preferredBudget phải là all, under50 hoặc 50to100.');

  if (typeof body.preferredDistrict !== 'string') badInput('preferredDistrict phải là chuỗi.');
  const preferredDistrict = body.preferredDistrict.trim();
  if (!preferredDistrict || preferredDistrict.length > 80) {
    badInput('preferredDistrict cần từ 1 đến 80 ký tự.');
  }

  const spiceLevel = typeof body.spiceLevel === 'string' && allowedSpiceLevels.includes(body.spiceLevel)
    ? body.spiceLevel
    : badInput('spiceLevel phải là mild, medium hoặc spicy.');

  const weeklyGoal = Number(body.weeklyGoal);
  if (!Number.isInteger(weeklyGoal) || weeklyGoal < 1 || weeklyGoal > 21) {
    badInput('weeklyGoal phải là số nguyên từ 1 đến 21.');
  }

  if (body.smartReminders != null && typeof body.smartReminders !== 'boolean') {
    badInput('smartReminders phải là boolean.');
  }
  const smartReminders = body.smartReminders ?? true;

  return {
    persona,
    mealSchedule,
    preferredBudget,
    preferredDistrict,
    spiceLevel,
    weeklyGoal,
    smartReminders
  };
}

function serializeOnboardingRow(row) {
  if (!row) return null;
  return {
    persona: row.persona,
    mealSchedule: row.meal_schedule,
    preferredBudget: row.preferred_budget,
    preferredDistrict: row.preferred_district,
    spiceLevel: row.spice_level,
    weeklyGoal: Number(row.weekly_goal),
    smartReminders: Boolean(row.smart_reminders),
    updatedAt: row.updated_at
  };
}

export function vnDateString(date = new Date()) {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh' }).format(date);
}

function dayNumber(isoDate) {
  const [y, m, d] = isoDate.split('-').map(Number);
  return Math.floor(Date.UTC(y, m - 1, d) / 86400000);
}

function levelInfo(totalCheckins) {
  const level = Math.floor(totalCheckins / 5) + 1;
  const fillPercent = totalCheckins === 0 ? 0 : (((totalCheckins - 1) % 5) + 1) * 20;
  let levelTitle = 'Khách dạo phố';
  if (totalCheckins >= 30) levelTitle = 'Đại sứ Ẩm thực';
  else if (totalCheckins >= 15) levelTitle = 'Sành vị Đà thành';
  else if (totalCheckins >= 5) levelTitle = 'Thổ địa xóm nhỏ';
  else if (totalCheckins >= 1) levelTitle = 'Tân binh mê ăn';
  return { level, levelTitle, fillPercent };
}

export function summarizePassport({ checkins, favoriteCount = 0, reviewCount = 0, today = vnDateString() }) {
  const uniqueDays = [...new Set(checkins.map(c => c.visitedOn))].sort();
  let bestStreak = 0;
  let run = 0;
  let prevDay = null;
  for (const dayStr of uniqueDays) {
    const num = dayNumber(dayStr);
    run = prevDay !== null && num - prevDay === 1 ? run + 1 : 1;
    if (run > bestStreak) bestStreak = run;
    prevDay = num;
  }

  const todayNum = dayNumber(today);
  let currentStreak = 0;
  if (uniqueDays.length) {
    const daySet = new Set(uniqueDays.map(dayNumber));
    let cursor = daySet.has(todayNum) ? todayNum : (daySet.has(todayNum - 1) ? todayNum - 1 : null);
    while (cursor !== null && daySet.has(cursor)) {
      currentStreak++;
      cursor--;
    }
  }
  const weeklyCheckins = checkins.filter(c => {
    const diff = todayNum - dayNumber(c.visitedOn);
    return diff >= 0 && diff <= 6;
  }).length;

  const districtCounts = new Map();
  const categoryMap = new Map();
  const placeSlugs = new Set();
  for (const row of checkins) {
    placeSlugs.add(row.placeSlug);
    districtCounts.set(row.district, (districtCounts.get(row.district) || 0) + 1);
    const prevCat = categoryMap.get(row.categorySlug) || { slug: row.categorySlug, name: row.categoryName, count: 0 };
    prevCat.count += 1;
    categoryMap.set(row.categorySlug, prevCat);
  }

  const totalCheckins = checkins.length;
  const uniquePlaces = placeSlugs.size;
  const uniqueDistricts = districtCounts.size;
  const uniqueCategories = categoryMap.size;
  const { level, levelTitle, fillPercent } = levelInfo(totalCheckins);

  const districts = [...districtCounts.entries()]
    .map(([district, count]) => ({ district, count }))
    .sort((a, b) => b.count - a.count || a.district.localeCompare(b.district));

  const categories = [...categoryMap.values()]
    .sort((a, b) => b.count - a.count || a.name.localeCompare(b.name));

  const challenge = (key, title, description, progress, target) => ({
    id: key,
    title,
    description,
    progress: Math.min(progress, target),
    target,
    completed: progress >= target
  });

  const challenges = [
    challenge('first-checkin', 'Bữa ngon đầu tiên', 'Ghé thăm và check-in 1 quán bất kỳ tại Đà Nẵng', totalCheckins, 1),
    challenge('three-districts', 'Dạo khắp Đà thành', 'Khám phá ẩm thực tại 3 quận khác nhau', uniqueDistricts, 3),
    challenge('four-cuisines', 'Sành vị miền Trung', 'Thưởng thức 4 nhóm món ăn khác nhau', uniqueCategories, 4),
    challenge('two-reviews', 'Người kể chuyện vị ngon', 'Viết 2 bài đánh giá chia sẻ trải nghiệm', reviewCount, 2),
    challenge('five-favorites', 'Sổ tay sành ăn', 'Lưu 5 địa điểm yêu thích để dành hẹn sau', favoriteCount, 5)
  ];

  const recentCheckins = [...checkins]
    .sort((a, b) => b.visitedOn.localeCompare(a.visitedOn) || Number(b.id) - Number(a.id))
    .slice(0, 20);

  return {
    stats: {
      totalCheckins,
      uniquePlaces,
      uniqueDistricts,
      uniqueCategories,
      currentStreak,
      bestStreak,
      weeklyCheckins,
      level,
      levelTitle,
      fillPercent
    },
    districts,
    categories,
    challenges,
    visitedDates: uniqueDays.slice(-180),
    recentCheckins
  };
}

export function passportRoutes(pool, repository, accounts) {
  const router = Router();
  const auth = authMiddleware(accounts);

  async function buildPassport(userId) {
    const [checkinRows, favRows, reviewRows] = await Promise.all([
      pool.execute(
        `SELECT id, place_slug, place_name, category_slug, category_name, district, mood, note,
                DATE_FORMAT(visited_on, '%Y-%m-%d') AS visited_on, created_at
         FROM restaurant_checkins
         WHERE user_id = ?
         ORDER BY visited_on DESC, id DESC`,
        [userId]
      ),
      pool.execute('SELECT COUNT(*) AS total FROM favorites WHERE user_id = ?', [userId]),
      pool.execute('SELECT COUNT(*) AS total FROM reviews WHERE user_id = ? AND is_visible = TRUE', [userId])
    ]);

    const checkins = checkinRows[0].map(row => ({
      id: String(row.id),
      placeSlug: row.place_slug,
      placeName: row.place_name,
      categorySlug: row.category_slug,
      categoryName: row.category_name,
      district: row.district,
      mood: row.mood || null,
      note: row.note || null,
      visitedOn: row.visited_on,
      createdAt: row.created_at
    }));

    return summarizePassport({
      checkins,
      favoriteCount: Number(favRows[0][0].total),
      reviewCount: Number(reviewRows[0][0].total)
    });
  }

  router.get('/me/passport', auth, async (req, res) => {
    res.json({ data: await buildPassport(req.user.id) });
  });

  router.post('/restaurants/:slug/checkins', auth, async (req, res) => {
    const slug = parseSlug(req.params.slug);
    const body = bodyObject(req.body ?? {}, ['mood', 'note']);

    let mood = null;
    if (body.mood != null && body.mood !== '') {
      if (typeof body.mood !== 'string' || !allowedCheckinMoods.includes(body.mood)) {
        badInput('mood cần là sad, happy, broke, deadline hoặc date.');
      }
      mood = body.mood;
    }

    let note = null;
    if (body.note != null && String(body.note).trim() !== '') {
      if (typeof body.note !== 'string') badInput('Ghi chú phải là chuỗi ký tự.');
      const trimmed = body.note.trim();
      if (trimmed.length > 300) badInput('Ghi chú tối đa 300 ký tự.');
      note = trimmed;
    }

    const place = await repository.restaurant(slug);
    if (!place) throw new HttpError(404, 'RESTAURANT_NOT_FOUND', 'Không tìm thấy quán.');

    const visitedOn = vnDateString();
    await pool.execute(
      `INSERT INTO restaurant_checkins
         (user_id, place_slug, place_name, category_slug, category_name, district, mood, note, visited_on)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
       ON DUPLICATE KEY UPDATE
         place_name = VALUES(place_name),
         category_slug = VALUES(category_slug),
         category_name = VALUES(category_name),
         district = VALUES(district),
         mood = VALUES(mood),
         note = VALUES(note)`,
      [
        req.user.id,
        place.slug,
        place.name,
        place.category.slug,
        place.category.name,
        place.district,
        mood,
        note,
        visitedOn
      ]
    );

    const [[savedRow]] = await pool.execute(
      `SELECT id, place_slug, place_name, category_slug, category_name, district, mood, note,
              DATE_FORMAT(visited_on, '%Y-%m-%d') AS visited_on, created_at
       FROM restaurant_checkins
       WHERE user_id = ? AND place_slug = ? AND visited_on = ?`,
      [req.user.id, place.slug, visitedOn]
    );

    const passport = await buildPassport(req.user.id);
    res.status(201).json({
      data: {
        id: String(savedRow.id),
        placeSlug: savedRow.place_slug,
        placeName: savedRow.place_name,
        categorySlug: savedRow.category_slug,
        categoryName: savedRow.category_name,
        district: savedRow.district,
        mood: savedRow.mood || null,
        note: savedRow.note || null,
        visitedOn: savedRow.visited_on,
        createdAt: savedRow.created_at
      },
      passport
    });
  });

  router.delete('/me/checkins/:id', auth, async (req, res) => {
    const checkinId = id(req.params.id);
    const [result] = await pool.execute(
      'DELETE FROM restaurant_checkins WHERE id = ? AND user_id = ?',
      [checkinId, req.user.id]
    );
    if (!result.affectedRows) notFound('Không tìm thấy check-in.');
    res.status(204).end();
  });

  router.get('/me/onboarding-profile', auth, async (req, res) => {
    const [rows] = await pool.execute(
      `SELECT persona, meal_schedule, preferred_budget, preferred_district, spice_level, weekly_goal, smart_reminders, updated_at
       FROM user_onboarding_profiles
       WHERE user_id = ?`,
      [req.user.id]
    );
    res.json({ data: serializeOnboardingRow(rows[0]) });
  });

  router.put('/me/onboarding-profile', auth, async (req, res) => {
    const input = parseOnboardingProfileInput(req.body);
    await pool.execute(
      `INSERT INTO user_onboarding_profiles
         (user_id, persona, meal_schedule, preferred_budget, preferred_district, spice_level, weekly_goal, smart_reminders)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)
       ON DUPLICATE KEY UPDATE
         persona = VALUES(persona),
         meal_schedule = VALUES(meal_schedule),
         preferred_budget = VALUES(preferred_budget),
         preferred_district = VALUES(preferred_district),
         spice_level = VALUES(spice_level),
         weekly_goal = VALUES(weekly_goal),
         smart_reminders = VALUES(smart_reminders)`,
      [
        req.user.id,
        input.persona,
        input.mealSchedule,
        input.preferredBudget,
        input.preferredDistrict,
        input.spiceLevel,
        input.weeklyGoal,
        input.smartReminders ? 1 : 0
      ]
    );
    const [[saved]] = await pool.execute(
      `SELECT persona, meal_schedule, preferred_budget, preferred_district, spice_level, weekly_goal, smart_reminders, updated_at
       FROM user_onboarding_profiles
       WHERE user_id = ?`,
      [req.user.id]
    );
    res.json({ data: serializeOnboardingRow(saved) });
  });

  return router;
}
