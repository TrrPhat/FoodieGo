CREATE TABLE IF NOT EXISTS restaurant_checkins (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    place_slug VARCHAR(100) NOT NULL,
    place_name VARCHAR(150) NOT NULL,
    category_slug VARCHAR(80) NOT NULL,
    category_name VARCHAR(80) NOT NULL,
    district VARCHAR(100) NOT NULL,
    mood VARCHAR(20) NULL,
    note VARCHAR(300) NULL,
    visited_on DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_checkin_user_place_day (user_id, place_slug, visited_on),
    KEY idx_checkins_user_date (user_id, visited_on, id),
    CONSTRAINT fk_checkins_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
