CREATE TABLE IF NOT EXISTS restaurant_contributions (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    restaurant_id BIGINT UNSIGNED NULL,
    kind ENUM('suggestion', 'report') NOT NULL,
    status ENUM('pending', 'accepted', 'rejected') NOT NULL DEFAULT 'pending',
    details JSON NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_contributions_queue (status, id),
    KEY idx_contributions_user (user_id, id),
    CONSTRAINT fk_contributions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_contributions_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS review_photos (
    review_id BIGINT UNSIGNED NOT NULL PRIMARY KEY,
    photo MEDIUMBLOB NOT NULL,
    CONSTRAINT fk_review_photo_review FOREIGN KEY (review_id) REFERENCES reviews(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS saved_collections (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    name VARCHAR(60) NOT NULL,
    UNIQUE KEY uq_saved_collection_name (user_id, name),
    UNIQUE KEY uq_saved_collection_owner (user_id, id),
    CONSTRAINT fk_saved_collection_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS saved_collection_items (
    collection_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    restaurant_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (collection_id, restaurant_id),
    CONSTRAINT fk_collection_item_owner FOREIGN KEY (user_id, collection_id) REFERENCES saved_collections(user_id, id) ON DELETE CASCADE,
    CONSTRAINT fk_collection_item_favorite FOREIGN KEY (user_id, restaurant_id) REFERENCES favorites(user_id, restaurant_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
