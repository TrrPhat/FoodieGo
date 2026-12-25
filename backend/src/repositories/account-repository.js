import { publicUser } from '../utils/security.js';
import { HttpError } from '../utils/validation.js';
import { pagination, notFound } from '../utils/input.js';

export async function transaction(pool, action) {
  const connection = await pool.getConnection();
  try { await connection.beginTransaction(); const result = await action(connection); await connection.commit(); return result; }
  catch (error) { await connection.rollback(); throw error; }
  finally { connection.release(); }
}
export async function activeRestaurant(db, slug, lock = false) {
  const [rows] = await db.execute(`SELECT id FROM restaurants WHERE slug = ? AND is_active = TRUE${lock ? ' FOR UPDATE' : ''}`, [slug]);
  if (!rows.length) notFound('Không tìm thấy quán.');
  return rows[0].id;
}
const reviewRow = r => ({ id: String(r.id), restaurantId: String(r.restaurant_id), restaurantSlug: r.restaurant_slug, restaurantName: r.restaurant_name,
  userId: String(r.user_id), author: r.author, rating: r.rating, content: r.content, isVisible: Boolean(r.is_visible), createdAt: r.created_at, updatedAt: r.updated_at,
  hasPhoto: Boolean(r.has_photo), photoUrl: r.has_photo && r.photo_public ? `/api/reviews/${r.id}/photo?v=${Number(r.updated_at)}` : null });

async function saveReviewPhoto(db, reviewId, photo) {
  if (photo === undefined) return;
  if (photo === null) await db.execute('DELETE FROM review_photos WHERE review_id = ?', [reviewId]);
  else await db.execute('INSERT INTO review_photos (review_id, photo) VALUES (?, ?) ON DUPLICATE KEY UPDATE photo = VALUES(photo)', [reviewId, photo]);
}

export function createAccountRepository(pool) {
  return {
    async userByEmail(email) {
      const [rows] = await pool.execute('SELECT * FROM users WHERE email = ?', [email]);
      return rows[0] || null;
    },
    async register({ name, email, passwordHash, tokenHash, expiresAt }) {
      return transaction(pool, async db => {
        const [result] = await db.execute("INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, 'USER')", [name, email, passwordHash]);
        const [rows] = await db.execute('SELECT * FROM users WHERE id = ?', [String(result.insertId)]);
        await db.execute('INSERT INTO auth_sessions (token_hash, user_id, expires_at) VALUES (?, ?, ?)', [tokenHash, rows[0].id, expiresAt]);
        return publicUser(rows[0]);
      });
    },
    async login(userId, hash, expiresAt, expectedPasswordHash) {
      const [result] = await pool.execute('INSERT INTO auth_sessions (token_hash, user_id, expires_at) SELECT ?, id, ? FROM users WHERE id = ? AND is_active = TRUE AND password_hash = ?', [hash, expiresAt, userId, expectedPasswordHash]);
      if (!result.affectedRows) throw new HttpError(401, 'INVALID_CREDENTIALS', 'Mật khẩu đã thay đổi. Vui lòng đăng nhập lại.');
    },
    async authenticate(hash) {
      const [rows] = await pool.execute(`SELECT u.* FROM users u JOIN auth_sessions s ON s.user_id = u.id
        WHERE s.token_hash = ? AND s.expires_at > UTC_TIMESTAMP() AND u.is_active = TRUE`, [hash]);
      return rows.length ? publicUser(rows[0]) : null;
    },
    async logout(hash) { await pool.execute('DELETE FROM auth_sessions WHERE token_hash = ?', [hash]); },
    async profile(userId, name) {
      await pool.execute('UPDATE users SET name = ? WHERE id = ? AND is_active = TRUE', [name, userId]);
      const [rows] = await pool.execute('SELECT * FROM users WHERE id = ?', [userId]);
      return publicUser(rows[0]);
    },
    async preferences(userId) {
      const [rows] = await pool.execute('SELECT c.id, c.slug, c.name FROM categories c JOIN user_preferences p ON p.category_id = c.id WHERE p.user_id = ? ORDER BY c.id', [userId]);
      return rows.map(r => ({ ...r, id: String(r.id) }));
    },
    async setPreferences(userId, categoryIds) {
      await transaction(pool, async db => {
        await db.execute('SELECT id FROM users WHERE id = ? FOR UPDATE', [userId]);
        if (categoryIds.length) {
          const [rows] = await db.execute(`SELECT id FROM categories WHERE id IN (${categoryIds.map(() => '?').join(',')})`, categoryIds);
          if (rows.length !== categoryIds.length) throw new HttpError(400, 'INVALID_CATEGORY', 'Danh mục không tồn tại.');
        }
        await db.execute('DELETE FROM user_preferences WHERE user_id = ?', [userId]);
        for (const categoryId of categoryIds) await db.execute('INSERT INTO user_preferences (user_id, category_id) VALUES (?, ?)', [userId, categoryId]);
      });
      return this.preferences(userId);
    },
    async favoriteIds(userId) {
      const [rows] = await pool.execute('SELECT restaurant_id FROM favorites WHERE user_id = ?', [userId]);
      return new Set(rows.map(r => String(r.restaurant_id)));
    },
    async favorites(userId, p) {
      const [counts] = await pool.execute('SELECT COUNT(*) AS total FROM favorites f JOIN restaurants r ON r.id = f.restaurant_id WHERE f.user_id = ? AND r.is_active = TRUE', [userId]);
      const [rows] = await pool.execute(`SELECT r.id, r.slug, r.name, r.min_price, r.max_price, f.created_at AS saved_at,
        (SELECT image_path FROM restaurant_images WHERE restaurant_id = r.id ORDER BY sort_order, id LIMIT 1) AS image_path
        FROM favorites f JOIN restaurants r ON r.id = f.restaurant_id WHERE f.user_id = ? AND r.is_active = TRUE
        ORDER BY f.created_at DESC, r.id DESC LIMIT ? OFFSET ?`, [userId, String(p.limit), String((p.page - 1) * p.limit)]);
      return { data: rows.map(r => ({ id: String(r.id), slug: r.slug, name: r.name, minPrice: Number(r.min_price), maxPrice: Number(r.max_price),
        coverImageUrl: r.image_path ? `/uploads/${r.image_path}` : null, savedAt: r.saved_at })), pagination: pagination(counts[0].total, p) };
    },
    async setFavorite(userId, slug, saved) {
      await transaction(pool, async db => {
        const restaurantId = await activeRestaurant(db, slug, true);
        if (saved) await db.execute('INSERT INTO favorites (user_id, restaurant_id) VALUES (?, ?) ON DUPLICATE KEY UPDATE user_id = VALUES(user_id)', [userId, restaurantId]);
        else await db.execute('DELETE FROM favorites WHERE user_id = ? AND restaurant_id = ?', [userId, restaurantId]);
      });
    },
    async reviews({ slug, userId, admin = false, p }) {
      const conditions = []; const params = [];
      if (slug) { conditions.push('v.restaurant_id = ?'); params.push(await activeRestaurant(pool, slug)); }
      if (userId) { conditions.push('v.user_id = ?'); params.push(userId); }
      if (!admin && !userId) conditions.push('v.is_visible = TRUE AND r.is_active = TRUE AND u.is_active = TRUE');
      if (!conditions.length) conditions.push('1=1');
      const from = `FROM reviews v JOIN users u ON u.id = v.user_id JOIN restaurants r ON r.id = v.restaurant_id WHERE ${conditions.join(' AND ')}`;
      const [counts] = await pool.execute(`SELECT COUNT(*) AS total ${from}`, params);
      const [rows] = await pool.execute(`SELECT v.*, u.name AS author, r.slug AS restaurant_slug, r.name AS restaurant_name,
        EXISTS(SELECT 1 FROM review_photos p WHERE p.review_id = v.id) AS has_photo,
        (v.is_visible AND r.is_active AND u.is_active) AS photo_public ${from}
        ORDER BY v.updated_at DESC, v.id DESC LIMIT ? OFFSET ?`, [...params, String(p.limit), String((p.page - 1) * p.limit)]);
      return { data: rows.map(reviewRow), pagination: pagination(counts[0].total, p) };
    },
    async reviewPhoto(reviewId) {
      const [rows] = await pool.execute(`SELECT p.photo FROM review_photos p JOIN reviews v ON v.id = p.review_id
        JOIN restaurants r ON r.id = v.restaurant_id JOIN users u ON u.id = v.user_id
        WHERE p.review_id = ? AND v.is_visible = TRUE AND r.is_active = TRUE AND u.is_active = TRUE`, [reviewId]);
      if (!rows.length) notFound('Không tìm thấy ảnh đánh giá.');
      return rows[0].photo;
    },
    async createReview(userId, slug, rating, content, photo) {
      return transaction(pool, async db => {
        const restaurantId = await activeRestaurant(db, slug, true);
        const [result] = await db.execute('INSERT INTO reviews (user_id, restaurant_id, rating, content) VALUES (?, ?, ?, ?)', [userId, restaurantId, rating, content]);
        await saveReviewPhoto(db, String(result.insertId), photo);
        return String(result.insertId);
      });
    },
    async editReview(reviewId, userId, rating, content, photo) {
      await transaction(pool, async db => {
        const [rows] = await db.execute('SELECT v.id FROM reviews v JOIN restaurants r ON r.id = v.restaurant_id WHERE v.id = ? AND v.user_id = ? AND r.is_active = TRUE FOR UPDATE', [reviewId, userId]);
        if (!rows.length) notFound('Không tìm thấy đánh giá của bạn.');
        await db.execute('UPDATE reviews SET rating = ?, content = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?', [rating, content, reviewId]);
        await saveReviewPhoto(db, reviewId, photo);
      });
    },
    async deleteReview(reviewId, userId) {
      const [result] = await pool.execute('DELETE FROM reviews WHERE id = ? AND user_id = ?', [reviewId, userId]);
      if (!result.affectedRows) notFound('Không tìm thấy đánh giá của bạn.');
    },
    async comments(reviewId, p) {
      const [review] = await pool.execute('SELECT v.id FROM reviews v JOIN restaurants r ON r.id = v.restaurant_id JOIN users u ON u.id = v.user_id WHERE v.id = ? AND v.is_visible = TRUE AND r.is_active = TRUE AND u.is_active = TRUE', [reviewId]);
      if (!review.length) notFound('Không tìm thấy đánh giá.');
      const [counts] = await pool.execute('SELECT COUNT(*) AS total FROM comments c JOIN users u ON u.id = c.user_id WHERE c.review_id = ? AND u.is_active = TRUE', [reviewId]);
      const [rows] = await pool.execute(`SELECT c.id, c.user_id, u.name AS author, c.content, c.created_at, c.updated_at FROM comments c JOIN users u ON u.id = c.user_id
        WHERE c.review_id = ? AND u.is_active = TRUE ORDER BY c.created_at, c.id LIMIT ? OFFSET ?`, [reviewId, String(p.limit), String((p.page - 1) * p.limit)]);
      return { data: rows.map(c => ({ id: String(c.id), userId: String(c.user_id), author: c.author, content: c.content, createdAt: c.created_at, updatedAt: c.updated_at })), pagination: pagination(counts[0].total, p) };
    },
    async createComment(reviewId, userId, content) {
      return transaction(pool, async db => {
        const [review] = await db.execute(`SELECT v.id FROM reviews v JOIN restaurants r ON r.id = v.restaurant_id JOIN users u ON u.id = v.user_id
          WHERE v.id = ? AND v.is_visible = TRUE AND r.is_active = TRUE AND u.is_active = TRUE FOR UPDATE`, [reviewId]);
        if (!review.length) notFound('Không tìm thấy đánh giá.');
        const [result] = await db.execute('INSERT INTO comments (review_id, user_id, content) VALUES (?, ?, ?)', [reviewId, userId, content]);
        return String(result.insertId);
      });
    },
    async editComment(commentId, userId, content) {
      const [result] = await pool.execute(`UPDATE comments c JOIN reviews v ON v.id = c.review_id JOIN restaurants r ON r.id = v.restaurant_id
        SET c.content = ? WHERE c.id = ? AND c.user_id = ? AND v.is_visible = TRUE AND r.is_active = TRUE`, [content, commentId, userId]);
      if (!result.affectedRows) {
        const [rows] = await pool.execute(`SELECT c.id FROM comments c JOIN reviews v ON v.id = c.review_id JOIN restaurants r ON r.id = v.restaurant_id
          WHERE c.id = ? AND c.user_id = ? AND v.is_visible = TRUE AND r.is_active = TRUE`, [commentId, userId]);
        if (!rows.length) notFound('Không tìm thấy bình luận của bạn.');
      }
    },
    async deleteComment(commentId, userId) {
      const [result] = await pool.execute('DELETE FROM comments WHERE id = ? AND user_id = ?', [commentId, userId]);
      if (!result.affectedRows) notFound('Không tìm thấy bình luận của bạn.');
    }
  };
}
