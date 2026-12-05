INSERT IGNORE INTO categories (slug, name) VALUES
    ('nha-hang', 'Nhà hàng'),
    ('do-an-nhanh', 'Đồ ăn nhanh'),
    ('khu-am-thuc', 'Khu ẩm thực'),
    ('kem-trang-mieng', 'Kem & tráng miệng'),
    ('bar-pub', 'Bar & Pub'),
    ('tiem-banh', 'Tiệm bánh');

CREATE TABLE IF NOT EXISTS osm_places (
    osm_type VARCHAR(8) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    osm_id BIGINT UNSIGNED NOT NULL,
    slug VARCHAR(100) NOT NULL,
    name VARCHAR(150) NOT NULL,
    category_slug VARCHAR(80) NOT NULL,
    category_name VARCHAR(80) NOT NULL,
    cuisine VARCHAR(160) NULL,
    city VARCHAR(100) NOT NULL DEFAULT 'Đà Nẵng',
    district VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    opening_hours VARCHAR(255) NULL,
    source_url VARCHAR(255) NOT NULL,
    raw_tags JSON NOT NULL,
    duplicate_of VARCHAR(100) NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    synced_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (osm_type, osm_id),
    UNIQUE KEY uq_osm_place_slug (slug),
    KEY idx_osm_places_filter (city, district, category_slug, name),
    CONSTRAINT chk_osm_place_coordinates CHECK (
        (latitude IS NULL AND longitude IS NULL) OR
        (latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
