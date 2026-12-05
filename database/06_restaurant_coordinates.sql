-- Coordinate sources recorded in docs/restaurant-coordinates.md (2026-10-29).
-- Fill only unchanged original addresses with no coordinates; preserve admin edits.
UPDATE restaurants SET latitude=16.0660130, longitude=108.2188160
WHERE slug='mi-quang' AND address='19–21 Trần Bình Trọng, Hải Châu, Đà Nẵng'
  AND latitude IS NULL AND longitude IS NULL;
UPDATE restaurants SET latitude=16.0588034, longitude=108.2160349
WHERE slug='banh-xeo' AND address='K280/23 Hoàng Diệu, Hải Châu, Đà Nẵng'
  AND latitude IS NULL AND longitude IS NULL;
UPDATE restaurants SET latitude=16.0743887, longitude=108.2207958
WHERE slug='bun-cha-ca' AND address='109 Nguyễn Chí Thanh, Hải Châu, Đà Nẵng'
  AND latitude IS NULL AND longitude IS NULL;
