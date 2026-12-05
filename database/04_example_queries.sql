-- Read-only examples. Backend endpoints should bind parameters, not concatenate SQL.
USE foodiego;
SET NAMES utf8mb4;

-- 1. Restaurant list with cover, actual visible-review aggregate, and category.
-- Separate subqueries avoid multiplying review counts by the number of photos.
SELECT r.id, r.slug, r.name, c.name AS category, r.district,
       r.min_price, r.max_price, r.prices_verified,
       (SELECT ri.image_path FROM restaurant_images ri
        WHERE ri.restaurant_id = r.id ORDER BY ri.sort_order, ri.id LIMIT 1) AS cover_image_path,
       (SELECT ROUND(AVG(v.rating), 1) FROM reviews v
        WHERE v.restaurant_id = r.id AND v.is_visible = TRUE) AS average_rating,
       (SELECT COUNT(*) FROM reviews v
        WHERE v.restaurant_id = r.id AND v.is_visible = TRUE) AS review_count
FROM restaurants r
JOIN categories c ON c.id = r.category_id
WHERE r.is_active = TRUE
ORDER BY r.id;

-- 2. Same meaning as Android's "Có món dưới 50.000đ" range filter.
-- This filters an indicative per-person minimum, not a verified menu-item price.
SELECT r.id, r.name, r.min_price, r.max_price
FROM restaurants r
WHERE r.is_active = TRUE AND r.district = 'Hải Châu' AND r.min_price < 50000;

-- 3. Ranges overlapping 50,000..100,000 VND, matching the Android preview.
SELECT id, name, min_price, max_price
FROM restaurants
WHERE is_active = TRUE AND min_price <= 100000 AND max_price >= 50000;

-- 4. Restaurant detail and its photos.
SELECT r.*, c.name AS category_name, c.slug AS category_slug
FROM restaurants r JOIN categories c ON c.id = r.category_id
WHERE r.slug = 'mi-quang' AND r.is_active = TRUE;

SELECT ri.* FROM restaurant_images ri
JOIN restaurants r ON r.id = ri.restaurant_id
WHERE r.slug = 'mi-quang' ORDER BY ri.sort_order, ri.id;

-- 5. Example account id only; no user is created by the seed.
SET @example_user_id = 1;
SELECT r.id, r.slug, r.name, f.created_at AS saved_at
FROM favorites f JOIN restaurants r ON r.id = f.restaurant_id
WHERE f.user_id = @example_user_id AND r.is_active = TRUE
ORDER BY f.created_at DESC;

-- 6. Coordinate-ready restaurants. Initial seed intentionally returns zero rows.
SELECT id, name, latitude, longitude
FROM restaurants
WHERE is_active = TRUE AND latitude IS NOT NULL AND longitude IS NOT NULL;
