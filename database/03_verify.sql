-- Read-only checks after schema and seed import.
USE foodiego;
SET NAMES utf8mb4;

SELECT VERSION() AS server_version, DATABASE() AS current_database;
SHOW TABLES;

-- Expected: 8 tables, 4 categories, 3 restaurants, 3 images, 0 users/reviews.
SELECT COUNT(*) AS table_count
FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE';

SELECT 'categories' AS entity, COUNT(*) AS row_count FROM categories
UNION ALL SELECT 'restaurants', COUNT(*) FROM restaurants
UNION ALL SELECT 'restaurant_images', COUNT(*) FROM restaurant_images
UNION ALL SELECT 'users', COUNT(*) FROM users
UNION ALL SELECT 'reviews', COUNT(*) FROM reviews;

SELECT r.id, r.slug, r.name, c.name AS category,
       r.district, r.min_price, r.max_price, r.prices_verified,
       r.latitude, r.longitude
FROM restaurants r
JOIN categories c ON c.id = r.category_id
ORDER BY r.id;

-- Inspect foreign keys and checks in Workbench's result panes.
SHOW CREATE TABLE restaurants;
SHOW CREATE TABLE reviews;
