"""Prepare a reviewable SQL import without connecting to or changing a database."""
import argparse
import csv
import hashlib
import json
import re
import unicodedata
from collections import Counter
from pathlib import Path
from urllib.parse import urlparse

ROOT = Path(__file__).resolve().parents[1]
CATEGORIES = {
    'Mì Quảng': ('mi-quang', 'Mì Quảng', 30000, 60000),
    'Bún chả cá': ('bun-ca', 'Bún cá', 25000, 50000),
    'Bún bò Huế': ('bun-bo-hue', 'Bún bò Huế', 30000, 60000),
    'Bánh mì': ('banh-mi', 'Bánh mì', 15000, 35000),
    'Món chay': ('mon-chay', 'Món chay', 25000, 60000),
}

def clean(text):
    return re.sub(r'\s+', ' ', unicodedata.normalize('NFC', text or '')).strip()

def sql(value):
    # Generated SQL explicitly enables NO_BACKSLASH_ESCAPES for these literals.
    if value is None:
        return 'NULL'
    if isinstance(value, int):
        return str(value)
    return "'" + str(value).replace("'", "''") + "'"

def generate(source, destination):
    destination.mkdir(parents=True, exist_ok=True)
    with source.open(encoding='utf-8-sig', newline='') as handle:
        original = list(csv.DictReader(handle))
    assert original, 'CSV rỗng'
    rows, sources = [], set()
    for index, raw in enumerate(original, 2):
        r = {key: clean(value) for key, value in raw.items()}
        for key in ('ten_quan', 'dia_chi', 'quan_huyen', 'thanh_pho', 'url_foody'):
            assert r[key], f'Dòng {index}: thiếu {key}'
        assert urlparse(r['url_foody']).hostname == 'www.foody.vn'
        assert not r['url_shopeefood'] or urlparse(r['url_shopeefood']).hostname in ('shopeefood.vn', 'www.shopeefood.vn')
        assert r['url_foody'] not in sources, f'Dòng trùng URL: {index}'
        sources.add(r['url_foody'])
        kind = r['loai_mon_tim_kiem']
        issues = []
        # Only two explicit corrections supported by restaurant names. Keep raw data.
        if r['url_foody'].endswith('/banh-mi-thit-xiu-hue-o-linh-chau-thi-vinh-te'):
            kind = 'Bánh mì'
            issues.append('Tên quán ghi Bánh mì, khác từ khóa tìm kiếm Bún chả cá; phân loại theo tên, cần duyệt lại. Địa chỉ nguồn ghi Vĩnh Tuế, tên/link ghi Vĩnh Tế; giữ nguyên địa chỉ nguồn.')
        if r['url_foody'].endswith('/tinh-hien-am-thuc-chay'):
            kind = 'Món chay'
            issues.append('Tên quán ghi Ẩm thực chay; chưa xác minh có bún bò Huế, dùng danh mục Món chay để duyệt lại.')
        if 'online' in (r['ten_quan'] + r['phan_loai_nguon']).lower():
            issues.append('Quán online; địa chỉ không được xem là địa điểm tiếp khách đã xác minh.')
        category, category_name, low, high = CATEGORIES[kind]
        district = re.sub(r'^(Quận|Huyện)\s+', '', r['quan_huyen'])
        digest = hashlib.sha256(r['url_foody'].encode()).hexdigest()
        base_slug = re.sub(r'[^a-z0-9-]', '-', urlparse(r['url_foody']).path.rsplit('/', 1)[-1].lower())
        slug = base_slug[:90].rstrip('-') + '-' + digest[:8]
        assert len(slug) <= 100 and re.fullmatch(r'[a-z0-9]+(?:-[a-z0-9]+)*', slug)
        assert len(r['ten_quan']) <= 150 and len(r['dia_chi']) <= 255
        alias = 'bun-cha-ca' if r['url_foody'].endswith('/bun-cha-ca-109-nguyen-chi-thanh') else None
        if alias:
            issues.append('Có thể là quán Bún chả cá 109 đã có; tái sử dụng khi slug, tên và địa chỉ khớp để giữ ảnh, giá và tọa độ cũ.')
        rows.append(dict(input_row=index, source_key=digest, slug=slug, category_slug=category,
            category_name=category_name, name=r['ten_quan'], address=r['dia_chi'], district=district,
            city=r['thanh_pho'], min_price=low, max_price=high, prices_verified=0,
            description=f"{r['ten_quan']} — địa chỉ theo nguồn: {r['dia_chi']}, {district}, {r['thanh_pho']}. Thực đơn và tình trạng hoạt động chưa xác minh. Khoảng giá là ước tính theo loại món cho một người, không phải giá niêm yết của quán.",
            latitude=None, longitude=None, opening_hours=None, image_path=None,
            source_url=r['url_foody'], shopeefood_url=r['url_shopeefood'],
            collected_at_utc=r['thu_thap_luc_utc'], menu_verification=r['xac_minh_thuc_don'],
            seed_alias=alias, notes=issues, raw_record=raw))

    out = ["""-- FoodieGo: restaurant import prepared from the user-supplied CSV.
-- Prices are ESTIMATES per person, NOT collected menu prices. prices_verified=0.
-- No images, coordinates, opening hours or reviews are invented.
-- Existing restaurant details are never overwritten. Re-import is idempotent.
USE foodiego;
SET NAMES utf8mb4;
SET @foodiego_csv_old_mode = @@SESSION.sql_mode;
SET SESSION sql_mode = IF(FIND_IN_SET('NO_BACKSLASH_ESCAPES', @@SESSION.sql_mode), @@SESSION.sql_mode,
    CONCAT_WS(',', NULLIF(@@SESSION.sql_mode, ''), 'NO_BACKSLASH_ESCAPES'));

-- Provenance keeps ALL source CSV fields, including both URLs and collection time.
-- The sole new permanent table. Existing tables/constraints are preserved.
CREATE TABLE IF NOT EXISTS restaurant_import_sources (
    source_key CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    restaurant_id BIGINT UNSIGNED NOT NULL,
    raw_record JSON NOT NULL,
    review_notes JSON NOT NULL,
    price_estimate JSON NOT NULL,
    imported_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (source_key),
    KEY idx_import_restaurant (restaurant_id),
    CONSTRAINT fk_import_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TEMPORARY TABLE IF EXISTS foodiego_csv_stage;
CREATE TEMPORARY TABLE foodiego_csv_stage (
    input_row INT NOT NULL, source_key CHAR(64) NOT NULL, slug VARCHAR(100) NOT NULL,
    category_slug VARCHAR(80) NOT NULL, name VARCHAR(150) NOT NULL, description TEXT NOT NULL,
    city VARCHAR(100) NOT NULL, district VARCHAR(100) NOT NULL, address VARCHAR(255) NOT NULL,
    min_price DECIMAL(12,0) NOT NULL, max_price DECIMAL(12,0) NOT NULL,
    source_url VARCHAR(1024) NOT NULL, seed_alias VARCHAR(100) NULL,
    raw_record JSON NOT NULL, review_notes JSON NOT NULL, restaurant_id BIGINT UNSIGNED NULL,
    PRIMARY KEY (source_key), UNIQUE KEY (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
START TRANSACTION;
"""]
    for category, name, _, _ in sorted(set(CATEGORIES[r['raw_record']['loai_mon_tim_kiem']] for r in rows)
        | {CATEGORIES['Bánh mì'], CATEGORIES['Món chay']}):
        # Resolve existing category names/slugs without resetting IDs/preferences.
        out.append(f"INSERT INTO categories(slug,name) SELECT {sql(category)},{sql(name)} WHERE NOT EXISTS (SELECT 1 FROM categories WHERE slug={sql(category)} OR name={sql(name)});")
    columns = ['input_row','source_key','slug','category_slug','name','description','city','district','address','min_price','max_price','source_url','seed_alias']
    values = []
    for r in rows:
        values.append('(' + ','.join(sql(r[k]) for k in columns) + ',' + sql(json.dumps(r['raw_record'], ensure_ascii=False)) + ',' + sql(json.dumps(r['notes'], ensure_ascii=False)) + ')')
    out.append('INSERT INTO foodiego_csv_stage (' + ','.join(columns) + ',raw_record,review_notes) VALUES\n' + ',\n'.join(values) + ';')
    out.append("""
-- Known source matches survive reruns and later admin edits.
UPDATE foodiego_csv_stage s JOIN restaurant_import_sources p ON p.source_key=s.source_key
SET s.restaurant_id=p.restaurant_id;
UPDATE foodiego_csv_stage s JOIN restaurants r ON (r.source_url=s.source_url OR
    (r.name=s.name AND (r.address=s.address OR r.address=CONCAT(s.address, ', ', s.district, ', ', s.city)) AND r.city=s.city))
SET s.restaurant_id=r.id WHERE s.restaurant_id IS NULL;
-- Guard the one legacy alias by matching its name and full address too.
UPDATE foodiego_csv_stage s JOIN restaurants r ON r.slug=s.seed_alias
SET s.restaurant_id=r.id WHERE s.restaurant_id IS NULL AND s.seed_alias='bun-cha-ca'
    AND r.name='Bún chả cá 109' AND r.city=s.city
    AND (r.address=s.address OR r.address=CONCAT(s.address, ', ', s.district, ', ', s.city));

INSERT INTO restaurants (slug,category_id,name,description,city,district,address,
    min_price,max_price,prices_verified,latitude,longitude,opening_hours,tags,source_url,is_active)
SELECT s.slug,c.id,s.name,s.description,s.city,s.district,s.address,
    s.min_price,s.max_price,FALSE,NULL,NULL,NULL,
    JSON_ARRAY('Giá ước tính','Chưa xác minh thực đơn'),s.source_url,TRUE
FROM foodiego_csv_stage s JOIN categories c ON c.slug=s.category_slug
WHERE s.restaurant_id IS NULL AND NOT EXISTS (SELECT 1 FROM restaurants existing WHERE existing.slug=s.slug);
SET @foodiego_csv_inserted=ROW_COUNT();
UPDATE foodiego_csv_stage s JOIN restaurants r ON r.slug=s.slug AND r.source_url=s.source_url
SET s.restaurant_id=r.id WHERE s.restaurant_id IS NULL;

INSERT INTO restaurant_import_sources (source_key,restaurant_id,raw_record,review_notes,price_estimate)
SELECT s.source_key,s.restaurant_id,s.raw_record,s.review_notes,
    JSON_OBJECT('minPrice',s.min_price,'maxPrice',s.max_price,'currency','VND','basis','heuristic by category per person; not verified')
FROM foodiego_csv_stage s WHERE s.restaurant_id IS NOT NULL
AND NOT EXISTS (SELECT 1 FROM restaurant_import_sources p WHERE p.source_key=s.source_key);
COMMIT;

SELECT COUNT(*) AS csv_rows, @foodiego_csv_inserted AS inserted_restaurants,
    COUNT(restaurant_id) AS linked_rows, SUM(restaurant_id IS NULL) AS unresolved_rows
FROM foodiego_csv_stage;
SELECT input_row,name,address,category_slug FROM foodiego_csv_stage WHERE restaurant_id IS NULL;
DROP TEMPORARY TABLE foodiego_csv_stage;
SET SESSION sql_mode = @foodiego_csv_old_mode;
""")
    (destination/'import_quan_foodiego.sql').write_text('\n'.join(out), encoding='utf-8')
    fields = [k for k in rows[0] if k not in ('raw_record','notes')]+['notes']
    with (destination/'danh_sach_quan_chuan_hoa.csv').open('w',encoding='utf-8-sig',newline='') as f:
        writer=csv.DictWriter(f,fieldnames=fields); writer.writeheader()
        for row in rows: writer.writerow({k:json.dumps(row[k],ensure_ascii=False) if k=='notes' else row[k] for k in fields})
    audit = dict(source_path=str(source), source_sha256=hashlib.sha256(source.read_bytes()).hexdigest(),
        input_rows=len(rows), categories=dict(Counter(r['category_name'] for r in rows)),
        districts=dict(Counter(r['district'] for r in rows)), estimated_price_ranges={key:dict(min_price=v[2],max_price=v[3]) for key,v in CATEGORIES.items()},
        flagged_rows=[dict(input_row=r['input_row'],name=r['name'],notes=r['notes']) for r in rows if r['notes']],
        raw_records=original)
    (destination/'bao_cao_chuan_hoa.json').write_text(json.dumps(audit,ensure_ascii=False,indent=2),encoding='utf-8')
    print(json.dumps({k:v for k,v in audit.items() if k!='raw_records'},ensure_ascii=False,indent=2))

if __name__ == '__main__':
    parser=argparse.ArgumentParser(); parser.add_argument('source',type=Path)
    parser.add_argument('--output',type=Path,default=ROOT/'database/imports/danh-sach-quan')
    args=parser.parse_args(); generate(args.source,args.output)
