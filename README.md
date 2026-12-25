# FoodieGo — Ứng dụng Khám phá Ẩm thực Đà Nẵng (Android + REST API)

Ứng dụng di động Android xây dựng bằng **Kotlin** và **Jetpack Compose (Material Design 3)** theo kiến trúc **MVVM**, kết nối máy chủ **Node.js / Express REST API** và cơ sở dữ liệu quan hệ **MariaDB / MySQL** (tích hợp bộ dữ liệu mở OpenStreetMap tại Đà Nẵng theo giấy phép ODbL).

---

## Kiến trúc & Cấu trúc thư mục

```text
FoodieGo/
├── app/                        # Ứng dụng Android (Kotlin, Jetpack Compose, MVVM)
│   ├── src/main/java/com/app/foodiego/
│   │   ├── model/              # Kiểu dữ liệu (Restaurant, Category, Profile, Review, Passport...)
│   │   ├── data/               # ApiClient (HTTP/JSON) & TokenVault (Android Keystore AES-GCM)
│   │   ├── domain/             # Lọc tìm kiếm, tâm trạng, Food Tour Planner, Food Roulette
│   │   ├── notifications/      # Lập lịch nhắc giờ ăn (MealReminderScheduler)
│   │   ├── viewmodel/          # FoodieStore (quản lý trạng thái & điều phối API)
│   │   └── ui/                 # screens/ theo tính năng, components/, navigation/, theme/
│   └── proguard-rules.pro      # Quy tắc R8/ProGuard cho bản build release
├── backend/                    # REST API Server (Node.js >= 20.13, Express 5, mysql2)
│   ├── src/                    # config, routes, middleware, repositories, services, utils
│   ├── scripts/                # Migrate SQL, import OpenStreetMap, cấp quyền admin, kiểm thử
│   ├── test/                   # Unit & contract tests (node:test)
│   └── Dockerfile              # Container production (Node 22 Alpine, non-root user, healthcheck)
├── database/                   # Schema chuẩn hóa UTF8MB4, seed và các bản migration SQL (01..11)
├── docs/                       # Sơ đồ mã nguồn Android, hướng dẫn SMTP, tọa độ & giấy phép ODbL
├── scripts/                    # Script tiện ích (preview máy ảo Android, chuẩn bị dữ liệu)
├── docker-compose.yml          # Triển khai trọn gói MariaDB 10.11 + FoodieGo API trên production
└── DESIGN.md                   # Hệ thống thiết kế (Design System)
```

Xem chi tiết phân lớp Android tại [docs/android-source-map.md](docs/android-source-map.md) và hướng dẫn API tại [backend/README.md](backend/README.md).

---

## Tính năng chính

- **Mở đầu & Khảo sát gu ăn cá nhân hóa:** Màn hình chào mừng, 3 bước giới thiệu và khảo sát 4 bước tự động tính mục tiêu quán/tuần, đồng bộ qua API `/api/me/onboarding-profile`.
- **Khám phá & Tìm kiếm đa tiêu chí:** Tìm kiếm tiếng Việt không dấu, lọc theo 13 danh mục, ngân sách và quận tại Đà Nẵng; hiển thị lưới 2 cột thích ứng kèm bình sóng tiến độ tuần (`ChefPinWaveVessel`).
- **Gợi ý theo 5 tâm trạng:** *Buồn, Vui, Hết tiền, Deadline, Hẹn hò* kèm lý do gợi ý rõ ràng.
- **Lộ trình Food Tour 1 ngày:** Tự động ghép 4 buổi (*Sáng – Trưa – Chiều – Tối*) gần nhau và vẽ tuyến polyline trên bản đồ OpenStreetMap.
- **Vòng quay Food Roulette:** Chọn ngẫu nhiên quán phù hợp bộ lọc từ server, tránh lặp lại kết quả liền trước.
- **Bản đồ Quán gần bạn (MapLibre / OpenStreetMap):** Định vị GPS bán kính 1–10 km, xem thẻ nhanh khi chạm ghim, không phụ thuộc khóa trả phí Google Maps API.
- **Chi tiết quán & Cộng đồng:** Thư viện ảnh phóng to 100–400%, trạng thái *Đang mở / Sắp đóng / Đã đóng* thời gian thực, chỉ đường Google Maps (`geo:`), đánh giá 1–5 sao và bình luận.
- **Hộ chiếu Ẩm thực & Linh vật Bếp Pin:** Check-in quán ăn, theo dõi lịch chuỗi ngày theo tháng, 5 thử thách ẩm thực và mở khóa bộ 8 linh vật đồng hành.
- **Cá nhân hóa & Bảo mật:** Quán đã lưu & bộ sưu tập, nhắc giờ ăn thông minh, chuyển đổi **Giao diện Sáng / Tối (Dark Mode)** tức thì, mã hóa token bằng **Android Keystore AES-GCM**, khôi phục mật khẩu bằng mã OTP 8 chữ số qua SMTP ([docs/gmail-smtp.md](docs/gmail-smtp.md)).
- **Ảnh minh họa món:** Quán chưa có ảnh riêng hiện ảnh chụp món cùng loại từ Wikimedia Commons, luôn có nhãn; trang chi tiết ghi tác giả, giấy phép và nguồn. Danh sách đầy đủ: `docs/asset-licenses/dish-photos.json`.
- **Không gian Quản trị (Admin):** Quản lý quán ăn, tải ảnh, duyệt đóng góp cộng đồng, quản lý danh mục, kiểm duyệt đánh giá và khóa/mở khóa tài khoản.

---

## 1. Chạy môi trường phát triển (Local Development)

### Bước 1: Khởi chạy Database & Backend API

1. Bật MySQL 8.0+ hoặc MariaDB 10.11+, tạo cấu hình môi trường từ file mẫu:

```powershell
cd backend
Copy-Item .env.example .env
# Cập nhật DB_PASSWORD (và cấu hình SMTP nếu dùng tính năng quên mật khẩu)
```

2. **Chỉ khi máy chưa có database `foodiego`**: chạy từ thư mục gốc của project để tạo bảng và ba quán gốc. Nếu PowerShell không tìm thấy `mysql`, dùng đường dẫn đầy đủ, ví dụ `C:\xampp\mysql\bin\mysql.exe`.

```powershell
mysql --default-character-set=utf8mb4 -u root -p -e "source database/01_schema.sql"
mysql --default-character-set=utf8mb4 -u root -p -e "source database/02_seed.sql"
```

3. Cài thư viện, cập nhật bảng và tọa độ của ba quán gốc:

```powershell
cd backend
npm.cmd install
npm.cmd run migrate
npm.cmd run migrate:coordinates
cd ..
```

4. Nạp dữ liệu quán (chạy lại không tạo quán trùng):

```powershell
mysql --default-character-set=utf8mb4 -u root -p foodiego -e "source database/imports/danh-sach-quan/import_quan_foodiego.sql"
cd backend
npm.cmd run import:openstreetmap
```

5. Kiểm tra rồi chạy server. `check:db` cần báo 13 danh mục và 2903 quán đang hiển thị:

```powershell
npm.cmd run check:db
npm.cmd start
```

### Bước 2: Build & Chạy ứng dụng Android

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\preview.ps1
```

Script tự động build `app-debug.apk`, chọn thiết bị/máy ảo Android đang sẵn có, cài đặt ứng dụng và thiết lập `adb reverse tcp:3000 tcp:3000` nối về `http://127.0.0.1:3000`.

Để cấp quyền quản trị viên cho một tài khoản đã đăng ký:

```powershell
cd backend
npm.cmd run promote:admin -- email-cua-ban@domain.com --confirm
```

---

## 2. Triển khai Production (Docker & Bản Release Android)

### Triển khai Backend + MariaDB bằng Docker Compose

1. Tạo file `.env` ở thư mục gốc từ `.env.docker.example` và điền mật khẩu mạnh cùng `PASSWORD_RESET_SECRET` (tối thiểu 32 ký tự ngẫu nhiên):

```bash
cp .env.docker.example .env
docker compose up -d --build
```

2. Đặt Reverse Proxy HTTPS (Nginx / Caddy / Cloudflare) phía trước cổng `3000` (biến `TRUST_PROXY=1` đã được bật sẵn để bộ giới hạn tần suất đăng nhập nhận đúng IP thực của người dùng). Kiểm tra trạng thái tại `GET /api/health`.

### Build bản Release Android (APK / AAB)

Bản `release` chặn hoàn toàn giao thức HTTP không mã hóa (`usesCleartextTraffic="false"`), bật tối ưu hóa R8/ProGuard và bắt buộc cấu hình địa chỉ API HTTPS:

```powershell
.\gradlew.bat :app:assembleRelease -PfoodiegoApiUrl=https://api.ten-mien-cua-ban.vn
# Hoặc tạo Android App Bundle đưa lên Google Play:
.\gradlew.bat :app:bundleRelease -PfoodiegoApiUrl=https://api.ten-mien-cua-ban.vn
```

---

## 3. Kiểm thử & Đảm bảo chất lượng

### Backend Unit & Contract Tests

```powershell
cd backend
npm.cmd test
```

### Android Unit Tests, Lint & Build Verification

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-configuration-cache
```

---

## Giấy phép dữ liệu

Dữ liệu địa điểm mở tại Đà Nẵng được trích xuất từ **OpenStreetMap** theo giấy phép **ODbL**; ứng dụng hiển thị ghi nhận nguồn `© OpenStreetMap contributors` trực tiếp trên bản đồ và trang chi tiết địa điểm. Xem thêm tại [database/imports/openstreetmap/README.md](database/imports/openstreetmap/README.md).
