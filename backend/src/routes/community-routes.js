import { Router } from 'express';
import { authMiddleware, adminMiddleware } from '../middleware/auth.js';
import { activeRestaurant, transaction } from '../repositories/account-repository.js';
import { badInput, bodyObject, id, notFound, pageQuery, pagination, requiredText, restaurantInput } from '../utils/input.js';
import { HttpError, parseSlug } from '../utils/validation.js';

const contributionRow = row => ({
  id: String(row.id), kind: row.kind, status: row.status, createdAt: row.created_at,
  restaurantId: row.restaurant_id == null ? null : String(row.restaurant_id),
  restaurantName: row.restaurant_name,
  details: typeof row.details === 'string' ? JSON.parse(row.details) : row.details
});

export function communityRoutes(pool, accounts, admin) {
  const router = Router();
  const auth = authMiddleware(accounts);
  const reportFields = ['address', 'hours', 'price', 'closed', 'other'];
  router.get('/open-data/openstreetmap.json', async (req, res) => {
    const [rows] = await pool.execute(`SELECT osm_type AS type, osm_id AS id, name, category_name AS category,
      city, district, address, latitude, longitude, opening_hours AS openingHours, source_url AS url, raw_tags AS tags
      FROM osm_places ORDER BY osm_type, osm_id`);
    res.setHeader('Content-Disposition', 'attachment; filename="foodiego-openstreetmap-venues.json"');
    res.json({ license: 'ODbL-1.0', attribution: '© OpenStreetMap contributors',
      source: 'https://www.openstreetmap.org/copyright', data: rows });
  });
  router.use('/me/contributions', auth);
  router.use('/me/collections', auth);
  router.use('/admin/contributions', auth, adminMiddleware);

  async function contributions(res, p, where, params) {
    const [counts] = await pool.execute(`SELECT COUNT(*) AS total FROM restaurant_contributions c WHERE ${where}`, params);
    const [rows] = await pool.execute(`SELECT c.*, r.name AS restaurant_name FROM restaurant_contributions c
      LEFT JOIN restaurants r ON r.id = c.restaurant_id WHERE ${where} ORDER BY c.id DESC LIMIT ? OFFSET ?`,
    [...params, String(p.limit), String((p.page - 1) * p.limit)]);
    res.json({ data: rows.map(contributionRow), pagination: pagination(counts[0].total, p) });
  }

  router.get('/me/contributions', (req, res) => contributions(res, pageQuery(req.query), 'c.user_id = ?', [req.user.id]));
  router.post('/me/contributions', async (req, res) => {
    const body = bodyObject(req.body, ['name', 'address', 'district', 'note']);
    const details = {
      name: requiredText(body.name, 'Tên quán', 2, 150),
      address: requiredText(body.address, 'Địa chỉ', 8, 255),
      district: requiredText(body.district, 'Khu vực', 2, 100),
      note: body.note ? requiredText(body.note, 'Ghi chú', 1, 1000) : ''
    };
    const [result] = await pool.execute("INSERT INTO restaurant_contributions (user_id, kind, details) VALUES (?, 'suggestion', ?)",
      [req.user.id, JSON.stringify(details)]);
    res.status(201).json({ data: { id: String(result.insertId) } });
  });

  router.post('/restaurants/:slug/reports', auth, async (req, res) => {
    const body = bodyObject(req.body, ['field', 'note']);
    if (!reportFields.includes(body.field)) badInput('Chọn nội dung cần báo sai.');
    const details = { field: body.field, note: requiredText(body.note, 'Nội dung báo sai', 5, 1000) };
    const slug = parseSlug(req.params.slug);
    const reportId = await transaction(pool, async db => {
      const restaurantId = await activeRestaurant(db, slug, true);
      const [result] = await db.execute("INSERT INTO restaurant_contributions (user_id, restaurant_id, kind, details) VALUES (?, ?, 'report', ?)",
        [req.user.id, restaurantId, JSON.stringify(details)]);
      return String(result.insertId);
    });
    res.status(201).json({ data: { id: reportId } });
  });

  router.get('/admin/contributions', (req, res) => contributions(res, pageQuery(req.query), "c.status = 'pending'", []));
  router.get('/admin/contributions/:id', async (req, res) => {
    const [rows] = await pool.execute('SELECT c.*, r.name AS restaurant_name FROM restaurant_contributions c LEFT JOIN restaurants r ON r.id = c.restaurant_id WHERE c.id = ?', [id(req.params.id)]);
    if (!rows.length) notFound('Không tìm thấy góp ý.');
    res.json({ data: contributionRow(rows[0]) });
  });
  router.post('/admin/contributions/:id/publish', async (req, res) => {
    res.status(201).json({ data: await admin.createRestaurant(restaurantInput(req.body), id(req.params.id)) });
  });
  router.patch('/admin/contributions/:id', async (req, res) => {
    const { status } = bodyObject(req.body, ['status']);
    if (!['accepted', 'rejected'].includes(status)) badInput('Trạng thái không hợp lệ.');
    const [result] = await pool.execute(`UPDATE restaurant_contributions SET status = ? WHERE id = ? AND status = 'pending'
      AND (? = 'rejected' OR kind = 'report')`, [status, id(req.params.id), status]);
    if (!result.affectedRows) throw new HttpError(409, 'CONTRIBUTION_STATE', 'Góp ý đã xử lý hoặc cần lưu qua biểu mẫu quán.');
    res.status(204).end();
  });

  router.get('/me/collections', async (req, res) => {
    const [rows] = await pool.execute(`SELECT c.id, c.name, r.slug FROM saved_collections c
      LEFT JOIN saved_collection_items i ON i.collection_id = c.id
      LEFT JOIN restaurants r ON r.id = i.restaurant_id AND r.is_active = TRUE
      WHERE c.user_id = ? ORDER BY c.name, c.id`, [req.user.id]);
    const collections = new Map();
    for (const row of rows) {
      const key = String(row.id);
      if (!collections.has(key)) collections.set(key, { id: key, name: row.name, slugs: [] });
      if (row.slug) collections.get(key).slugs.push(row.slug);
    }
    res.json({ data: [...collections.values()] });
  });
  router.post('/me/collections', async (req, res) => {
    const name = requiredText(bodyObject(req.body, ['name']).name, 'Tên bộ sưu tập', 1, 60);
    const collectionId = await transaction(pool, async db => {
      await db.execute('SELECT id FROM users WHERE id = ? FOR UPDATE', [req.user.id]);
      const [[{ total }]] = await db.execute('SELECT COUNT(*) AS total FROM saved_collections WHERE user_id = ?', [req.user.id]);
      if (Number(total) >= 30) badInput('Mỗi tài khoản có tối đa 30 bộ sưu tập.');
      const [result] = await db.execute('INSERT INTO saved_collections (user_id, name) VALUES (?, ?)', [req.user.id, name]);
      return String(result.insertId);
    });
    res.status(201).json({ data: { id: collectionId, name } });
  });
  router.delete('/me/collections/:id', async (req, res) => {
    const [result] = await pool.execute('DELETE FROM saved_collections WHERE id = ? AND user_id = ?', [id(req.params.id), req.user.id]);
    if (!result.affectedRows) notFound('Không tìm thấy bộ sưu tập.');
    res.status(204).end();
  });
  for (const method of ['put', 'delete']) router[method]('/me/collections/:id/restaurants/:slug', async (req, res) => {
    const collectionId = id(req.params.id);
    const slug = parseSlug(req.params.slug);
    const userId = req.user.id;
    await transaction(pool, async db => {
      const [collections] = await db.execute('SELECT id FROM saved_collections WHERE id = ? AND user_id = ? FOR UPDATE', [collectionId, userId]);
      if (!collections.length) notFound('Không tìm thấy bộ sưu tập.');
      const restaurantId = await activeRestaurant(db, slug, true);
      if (method === 'put') {
        const [favorites] = await db.execute('SELECT user_id FROM favorites WHERE user_id = ? AND restaurant_id = ? FOR UPDATE', [userId, restaurantId]);
        if (!favorites.length) badInput('Hãy lưu quán trước khi thêm vào bộ sưu tập.');
        await db.execute(`INSERT INTO saved_collection_items (collection_id, user_id, restaurant_id) VALUES (?, ?, ?)
          ON DUPLICATE KEY UPDATE collection_id = VALUES(collection_id)`, [collectionId, userId, restaurantId]);
      } else {
        await db.execute('DELETE FROM saved_collection_items WHERE collection_id = ? AND user_id = ? AND restaurant_id = ?', [collectionId, userId, restaurantId]);
      }
    });
    res.status(204).end();
  });
  return router;
}
