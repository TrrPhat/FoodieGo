const category = row => ({ id: String(row.category_id), slug: row.category_slug, name: row.category_name });
const sourceName = row => row.data_source === 'OpenStreetMap' ? row.data_source : null;
function tags(value) {
  if (Array.isArray(value)) return value;
  try { const parsed = JSON.parse(value || '[]'); return Array.isArray(parsed) ? parsed : []; }
  catch { return []; }
}
function imageUrl(path) {
  if (!path || path.startsWith('/') || path.includes('\\') || path.split('/').some(s => s === '..' || s === '.')) return null;
  return `/uploads/${path.split('/').map(encodeURIComponent).join('/')}`;
}
export function restaurant(row) {
  return {
    id: String(row.id), slug: row.slug, name: row.name, description: row.description,
    category: category(row), city: row.city, district: row.district, address: row.address,
    minPrice: row.min_price == null ? 0 : Number(row.min_price), maxPrice: row.max_price == null ? 0 : Number(row.max_price),
    pricesUnknown: row.min_price == null || row.max_price == null, pricesVerified: Boolean(row.prices_verified),
    latitude: row.latitude == null ? null : Number(row.latitude), longitude: row.longitude == null ? null : Number(row.longitude),
    openingHours: row.opening_hours, tags: tags(row.tags), sourceUrl: row.source_url,
    coverImageUrl: imageUrl(row.cover_image_path),
    averageRating: row.average_rating == null ? null : Number(row.average_rating), reviewCount: Number(row.review_count), dataSource: sourceName(row)
  };
}

export function buildWhere(filters) {
  const clauses = ['r.is_active = TRUE'];
  const params = [];
  for (const [key, column] of [['category', 'c.slug'], ['city', 'r.city'], ['district', 'r.district']]) {
    if (filters[key]) { clauses.push(`${column} = ?`); params.push(filters[key]); }
  }
  if (filters.budget === 'under50') clauses.push('r.min_price IS NOT NULL AND r.min_price < 50000');
  if (filters.budget === '50to100') clauses.push('r.min_price IS NOT NULL AND r.max_price IS NOT NULL AND r.min_price <= 100000 AND r.max_price >= 50000');
  // Accent-insensitive comparison, with explicit đ/d mapping for Vietnamese input.
  for (const token of filters.q.split(/\s+/).filter(Boolean)) {
    clauses.push("REPLACE(LOWER(CONCAT_WS(' ', r.name, c.name, r.address)), 'đ', 'd') COLLATE utf8mb4_unicode_ci LIKE ? ESCAPE '!'");
    const value = token.toLocaleLowerCase('vi').normalize('NFD').replace(/\p{M}/gu, '').replaceAll('đ', 'd');
    params.push(`%${value.replace(/[!%_]/g, c => `!${c}`)}%`);
  }
  return { sql: clauses.join(' AND '), params };
}

function buildOpenStreetMapWhere(filters) {
  const where = buildWhere({ ...filters, budget: 'all' });
  where.sql = where.sql.replaceAll('r.', 'o.');
  if (filters.budget !== 'all') where.sql += ' AND 1 = 0';
  return where;
}

export const selectRestaurant = `SELECT r.id, r.slug, r.name, r.description, r.city, r.district, r.address, r.is_active,
  r.min_price, r.max_price, r.prices_verified, r.latitude, r.longitude, r.opening_hours, r.tags, r.source_url,
  c.id AS category_id, c.slug AS category_slug, c.name AS category_name,
  (SELECT ri.image_path FROM restaurant_images ri WHERE ri.restaurant_id = r.id ORDER BY ri.sort_order, ri.id LIMIT 1) AS cover_image_path,
  (SELECT ROUND(AVG(v.rating), 1) FROM reviews v WHERE v.restaurant_id = r.id AND v.is_visible = TRUE) AS average_rating,
  (SELECT COUNT(*) FROM reviews v WHERE v.restaurant_id = r.id AND v.is_visible = TRUE) AS review_count
  FROM restaurants r JOIN categories c ON c.id = r.category_id`;

export const selectOpenStreetMapPlace = `SELECT CONCAT('osm-', o.osm_type, '-', o.osm_id) AS id, o.slug, o.name,
  CONCAT('Địa điểm từ OpenStreetMap. Giá và ảnh chưa có trong nguồn. ', o.name) AS description, o.city, o.district, o.address, TRUE AS is_active,
  NULL AS min_price, NULL AS max_price, FALSE AS prices_verified, o.latitude, o.longitude, o.opening_hours,
  CASE WHEN o.cuisine IS NULL THEN JSON_ARRAY(o.category_name) ELSE JSON_ARRAY(o.category_name, o.cuisine) END AS tags,
  o.source_url, 'OpenStreetMap' AS data_source,
  c.id AS category_id, c.slug AS category_slug, c.name AS category_name, NULL AS cover_image_path, NULL AS average_rating, 0 AS review_count
  FROM osm_places o JOIN categories c ON c.slug = o.category_slug`;

function byOrder(a, b, sort) {
  if (sort === 'price') return Number(a.min_price == null) - Number(b.min_price == null) ||
    Number(a.min_price ?? 0) - Number(b.min_price ?? 0) || a.slug.localeCompare(b.slug);
  if (sort === 'rating') return Number(b.average_rating != null) - Number(a.average_rating != null) ||
    Number(b.average_rating ?? 0) - Number(a.average_rating ?? 0) || Number(b.review_count) - Number(a.review_count) || a.slug.localeCompare(b.slug);
  if (sort === 'name') return a.name.localeCompare(b.name) || a.slug.localeCompare(b.slug);
  return Number(a.data_source != null) - Number(b.data_source != null) || String(a.id).localeCompare(String(b.id), 'en', { numeric: true });
}

export function createRepository(pool) {
  return {
    async health() { await pool.execute('SELECT 1'); },
    async categories() {
      const [rows] = await pool.execute('SELECT id, slug, name FROM categories ORDER BY id');
      return rows.map(row => ({ id: String(row.id), slug: row.slug, name: row.name }));
    },
    async restaurants(filters) {
      const where = buildWhere(filters);
      const osmWhere = buildOpenStreetMapWhere(filters);
      const [counts, core, osm] = await Promise.all([
        pool.execute(`SELECT COUNT(*) AS total FROM restaurants r JOIN categories c ON c.id = r.category_id WHERE ${where.sql}`, where.params),
        pool.execute(`${selectRestaurant} WHERE ${where.sql}`, where.params),
        pool.execute(`${selectOpenStreetMapPlace} WHERE ${osmWhere.sql} AND o.duplicate_of IS NULL`, osmWhere.params)
      ]);
      const rows = [...core[0], ...osm[0]].sort((a, b) => byOrder(a, b, filters.sort));
      const total = Number(counts[0][0].total) + osm[0].length;
      const offset = (filters.page - 1) * filters.limit;
      return { data: rows.slice(offset, offset + filters.limit).map(restaurant), pagination: { page: filters.page, limit: filters.limit, total, totalPages: Math.ceil(total / filters.limit) } };
    },
    async restaurant(slug) {
      const [rows] = await pool.execute(`${selectRestaurant} WHERE r.slug = ? AND r.is_active = TRUE`, [slug]);
      if (!rows.length) {
        const [places] = await pool.execute(`${selectOpenStreetMapPlace} WHERE o.slug = ? AND o.is_active = TRUE AND o.duplicate_of IS NULL`, [slug]);
        return places.length ? { ...restaurant(places[0]), images: [] } : null;
      }
      if (!rows.length) return null;
      const [images] = await pool.execute('SELECT id, image_path, alt_text, credit, source_url, sort_order FROM restaurant_images WHERE restaurant_id = ? ORDER BY sort_order, id', [rows[0].id]);
      return { ...restaurant(rows[0]), images: images.map(i => ({ id: String(i.id), url: imageUrl(i.image_path), altText: i.alt_text, credit: i.credit, sourceUrl: i.source_url, sortOrder: i.sort_order })) };
    },
    async discoveryCandidates(filters) {
      const where = buildWhere(filters);
      const osmWhere = buildOpenStreetMapWhere(filters);
      const [core, osm] = await Promise.all([
        pool.execute(`${selectRestaurant} WHERE ${where.sql} ORDER BY r.id`, where.params),
        pool.execute(`${selectOpenStreetMapPlace} WHERE ${osmWhere.sql} AND o.duplicate_of IS NULL ORDER BY o.osm_type, o.osm_id`, osmWhere.params)
      ]);
      return [...core[0], ...osm[0]].map(restaurant);
    }
  };
}
