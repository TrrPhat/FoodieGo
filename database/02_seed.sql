-- Initial SAMPLE data from FoodieGo's existing Android/OpenDesign prototype.
-- Run once after 01_schema.sql, in the new database. Not a real-world price list.
-- Coordinates/hours remain NULL until verified. No accounts or fake reviews seeded.
USE foodiego;
SET NAMES utf8mb4;
SET time_zone = '+00:00';
START TRANSACTION;

INSERT INTO categories (id, slug, name) VALUES
    (1, 'mi-quang', 'Mì Quảng'),
    (2, 'banh-xeo', 'Bánh xèo'),
    (3, 'bun-ca', 'Bún cá'),
    (4, 'ca-phe', 'Cà phê');

INSERT INTO restaurants
    (id, slug, category_id, name, description, city, district, address,
     min_price, max_price, prices_verified, latitude, longitude, opening_hours, tags, source_url)
VALUES
    (1, 'mi-quang', 1, 'Mì Quảng Bà Mua',
     'Sợi mì vàng, rau thơm và đậu phộng giòn bùi. Một điểm dừng để khám phá hương vị miền Trung giữa lòng thành phố.',
     'Đà Nẵng', 'Hải Châu', '19–21 Trần Bình Trọng, Hải Châu, Đà Nẵng',
     35000, 65000, FALSE, NULL, NULL, NULL, JSON_ARRAY('Đặc sản', 'Mì tôm thịt'),
     'https://visitdanang.travel/mi-quang-ba-mua'),
    (2, 'banh-xeo', 2, 'Bánh xèo Bà Dưỡng',
     'Bánh xèo vàng giòn ăn cùng rau sống và nước chấm đậm vị. Thử một cuốn đầy đủ rau, bánh và một chút nước chấm cho bữa ăn thêm trọn vẹn.',
     'Đà Nẵng', 'Hải Châu', 'K280/23 Hoàng Diệu, Hải Châu, Đà Nẵng',
     30000, 80000, FALSE, NULL, NULL, NULL, JSON_ARRAY('Đặc sản', 'Bánh xèo'),
     'https://visitdanang.travel/vi/banh-xeo-ba-duong'),
    (3, 'bun-cha-ca', 3, 'Bún chả cá 109',
     'Một tô bún chả cá cho buổi khám phá Đà Nẵng. Món nước quen thuộc để thêm vào danh sách những hương vị bạn muốn thử.',
     'Đà Nẵng', 'Hải Châu', '109 Nguyễn Chí Thanh, Hải Châu, Đà Nẵng',
     30000, 55000, FALSE, NULL, NULL, NULL, JSON_ARRAY('Món nước', 'Bún chả cá'),
     'https://monandanang.vn/restaurant/g_ChIJuRo-ujAYQjER1Zn689p6UQQ-bun-cha-ca-109');

INSERT INTO restaurant_images (restaurant_id, image_path, alt_text, credit, source_url, sort_order) VALUES
    (1, 'restaurants/mi-quang.jpg', 'Món ăn tại Mì Quảng Bà Mua', 'Visit Da Nang',
     'https://visitdanang.travel/mi-quang-ba-mua', 0),
    (2, 'restaurants/banh-xeo.jpg', 'Món ăn tại Bánh xèo Bà Dưỡng', 'Visit Da Nang',
     'https://visitdanang.travel/vi/banh-xeo-ba-duong', 0),
    (3, 'restaurants/bun-cha-ca.webp', 'Món ăn tại Bún chả cá 109', 'Món Ăn Đà Nẵng',
     'https://monandanang.vn/restaurant/g_ChIJuRo-ujAYQjER1Zn689p6UQQ-bun-cha-ca-109', 0);

COMMIT;
