import { transaction } from './account-repository.js';
import { badInput, notFound, pagination } from '../utils/input.js';
import { HttpError } from '../utils/validation.js';
import { selectRestaurant, restaurant } from './restaurant-repository.js';

const columns = { slug: 'slug', categoryId: 'category_id', name: 'name', description: 'description', city: 'city', district: 'district', address: 'address',
  minPrice: 'min_price', maxPrice: 'max_price', pricesVerified: 'prices_verified', latitude: 'latitude', longitude: 'longitude', openingHours: 'opening_hours',
  tags: 'tags', sourceUrl: 'source_url', isActive: 'is_active' };

export function createAdminRepository(pool) {
  async function locked(db, table, id) {
    const [rows] = await db.execute(`SELECT * FROM ${table} WHERE id = ? FOR UPDATE`, [id]);
    if (!rows.length) notFound('Không tìm thấy dữ liệu.');
    return rows[0];
  }
  async function validateRestaurant(db, record) {
    if (Number(record.min_price) > Number(record.max_price)) badInput('minPrice không được vượt maxPrice.');
    if ((record.latitude == null) !== (record.longitude == null)) badInput('Cần cả latitude và longitude hoặc cả hai là null.');
    const [rows] = await db.execute('SELECT id FROM categories WHERE id = ?', [record.category_id]);
    if (!rows.length) badInput('Danh mục không tồn tại.');
  }
  return {
    async restaurants(p) {
      const [counts] = await pool.execute('SELECT COUNT(*) AS total FROM restaurants');
      const [rows] = await pool.execute(`${selectRestaurant} ORDER BY r.id DESC LIMIT ? OFFSET ?`, [String(p.limit), String((p.page - 1) * p.limit)]);
      return { data: rows.map(r => ({ ...restaurant(r), isActive: Boolean(r.is_active) })), pagination: pagination(counts[0].total, p) };
    },
    async createRestaurant(data, contributionId = null) {
      return transaction(pool, async db => {
        if (contributionId != null) {
          const suggestion = await locked(db, 'restaurant_contributions', contributionId);
          if (suggestion.kind !== 'suggestion' || suggestion.status !== 'pending') badInput('Đề xuất này không còn chờ duyệt.');
        }
        const record = { latitude: null, longitude: null };
        for (const [key, value] of Object.entries(data)) record[columns[key]] = key === 'tags' ? JSON.stringify(value) : value;
        await validateRestaurant(db, record);
        const keys = Object.keys(record);
        const [result] = await db.execute(`INSERT INTO restaurants (${keys.join(', ')}) VALUES (${keys.map(() => '?').join(', ')})`, Object.values(record));
        if (contributionId != null) {
          await db.execute("UPDATE restaurant_contributions SET status = 'accepted', restaurant_id = ? WHERE id = ?", [String(result.insertId), contributionId]);
        }
        return { id: String(result.insertId), slug: data.slug };
      });
    },
    async editRestaurant(id, data) {
      return transaction(pool, async db => {
        const current = await locked(db, 'restaurants', id);
        const update = {};
        for (const [key, value] of Object.entries(data)) update[columns[key]] = key === 'tags' ? JSON.stringify(value) : value;
        await validateRestaurant(db, { ...current, ...update });
        await db.execute(`UPDATE restaurants SET ${Object.keys(update).map(key => `${key} = ?`).join(', ')} WHERE id = ?`, [...Object.values(update), id]);
      });
    },
    async hideRestaurant(id) {
      await transaction(pool, async db => { await locked(db, 'restaurants', id); await db.execute('UPDATE restaurants SET is_active = FALSE WHERE id = ?', [id]); });
    },
    async createCategory(slug, name) {
      const [result] = await pool.execute('INSERT INTO categories (slug, name) VALUES (?, ?)', [slug, name]);
      return { id: String(result.insertId), slug, name };
    },
    async editCategory(id, slug, name) {
      await transaction(pool, async db => {
        const current = await locked(db, 'categories', id);
        await db.execute('UPDATE categories SET slug = ?, name = ? WHERE id = ?', [slug, name, id]);
        await db.execute('UPDATE osm_places SET category_slug = ?, category_name = ? WHERE category_slug = ?', [slug, name, current.slug]);
      });
    },
    async deleteCategory(id) {
      await transaction(pool, async db => {
        const category = await locked(db, 'categories', id);
        const [rows] = await db.execute('SELECT COUNT(*) AS total FROM osm_places WHERE category_slug = ?', [category.slug]);
        if (Number(rows[0].total)) throw new HttpError(409, 'IN_USE', 'Danh mục còn có địa điểm OpenStreetMap đang dùng.');
        await db.execute('DELETE FROM categories WHERE id = ?', [id]);
      });
    },
    async images(id) {
      const [r] = await pool.execute('SELECT id FROM restaurants WHERE id = ?', [id]); if (!r.length) notFound('Không tìm thấy quán.');
      const [rows] = await pool.execute('SELECT * FROM restaurant_images WHERE restaurant_id = ? ORDER BY sort_order, id', [id]);
      return rows.map(r => ({ id: String(r.id), imagePath: r.image_path, url: `/uploads/${r.image_path}`, altText: r.alt_text, credit: r.credit, sourceUrl: r.source_url, sortOrder: r.sort_order }));
    },
    async addImage(id, data) {
      return transaction(pool, async db => {
        await locked(db, 'restaurants', id);
        const [result] = await db.execute('INSERT INTO restaurant_images (restaurant_id, image_path, alt_text, credit, source_url, sort_order) VALUES (?, ?, ?, ?, ?, ?)', [id, data.imagePath, data.altText, data.credit, data.sourceUrl, data.sortOrder]);
        return { id: String(result.insertId), url: `/uploads/${data.imagePath}` };
      });
    },
    async deleteImage(restaurantId, imageId) {
      const [result] = await pool.execute('DELETE FROM restaurant_images WHERE id = ? AND restaurant_id = ?', [imageId, restaurantId]);
      if (!result.affectedRows) notFound('Không tìm thấy ảnh của quán.');
    },
    async editImage(restaurantId, imageId, data) {
      await transaction(pool, async db => {
        const [rows] = await db.execute('SELECT id FROM restaurant_images WHERE id = ? AND restaurant_id = ? FOR UPDATE', [imageId, restaurantId]);
        if (!rows.length) notFound('Không tìm thấy ảnh của quán.');
        const fields = { altText: 'alt_text', credit: 'credit', sourceUrl: 'source_url', sortOrder: 'sort_order' };
        const entries = Object.entries(data);
        await db.execute(`UPDATE restaurant_images SET ${entries.map(([key]) => `${fields[key]} = ?`).join(', ')} WHERE id = ? AND restaurant_id = ?`, [...entries.map(([, value]) => value), imageId, restaurantId]);
      });
    },
    async moderateReview(id, visible) {
      await transaction(pool, async db => { await locked(db, 'reviews', id); await db.execute('UPDATE reviews SET is_visible = ? WHERE id = ?', [visible, id]); });
    },
    async users(p) {
      const [counts] = await pool.execute('SELECT COUNT(*) AS total FROM users');
      const [rows] = await pool.execute('SELECT id, name, email, role, is_active FROM users ORDER BY id LIMIT ? OFFSET ?', [String(p.limit), String((p.page - 1) * p.limit)]);
      return { data: rows.map(r => ({ id: String(r.id), name: r.name, email: r.email, role: r.role, isActive: Boolean(r.is_active) })), pagination: pagination(counts[0].total, p) };
    },
    async setUserActive(id, active, actorId) {
      await transaction(pool, async db => {
        const user = await locked(db, 'users', id);
        if (!active && user.role === 'ADMIN') badInput('Không khóa quản trị viên qua API này.');
        if (!active && String(id) === String(actorId)) badInput('Không tự khóa tài khoản.');
        await db.execute('UPDATE users SET is_active = ? WHERE id = ?', [active, id]);
        if (!active) await db.execute('DELETE FROM auth_sessions WHERE user_id = ?', [id]);
      });
    }
  };
}
