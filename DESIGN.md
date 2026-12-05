# FoodieGo UI v5 — Appllama Anti-Slop Editorial Design System

## Nguồn cảm hứng & Triết lý thiết kế

FoodieGo UI v5 kế thừa nền tảng trải nghiệm ẩm thực Đà Nẵng và tinh chỉnh toàn diện theo nguyên tắc **Appllama / iOS Editorial Craft** (90–8–2 tỷ lệ màu sắc, phẳng có ranh giới `1dp`, không lạm dụng đổ bóng hay khung nhiều màu gây nhiễu thị giác):

- **Tỷ lệ 90–8–2:** 90% nền trung tính thoáng (`#F8F9FB` / `#FFFFFF` ở chế độ Sáng, `#0A101A` / `#121B28` ở chế độ Tối) + viền mảnh `#E6EBF1` / `#243245`; 8% màu ngữ nghĩa dịu (`CoralTile`, `MintTile`, `SunnyTile`, `BlueTile`, `LavenderTile`); 2% điểm nhấn Coral `#FF5A36` cho CTA chính và trạng thái đang chọn.
- **Một họ chữ duy nhất (`PlusJakartaSans`) + `tnum`:** Loại bỏ hoàn toàn font phụ trộn lẫn (`Quicksand`), chuẩn hóa thang kích thước chữ số nguyên (`34 / 28 / 22 / 20 / 17 / 15 / 14 / 12 / 11 sp`) và bật `fontFeatureSettings = "tnum"` để căn thẳng hàng mọi thông số đánh giá (`★ 4.8`), giá tiền (`35.000đ`), bán kính (`450m`) và bộ đếm chuỗi.
- **Hierarchy & Above-the-Fold trên Trang Khám phá (`DiscoveryScreen.kt`):** Thu gọn Hero mở đầu thành dải chào 1 dòng kết hợp bình sóng `ChefPinWaveVessel` `56.dp`, đưa cụm **Gợi ý quán kèm ảnh thật** lên ngay vùng hiển thị đầu tiên phía trên `RouletteTeaser` và nhóm lối tắt.
- **Một tiêu đề `headlineLarge` duy nhất trên các tab gốc:** Xóa `AppHeader` tĩnh trùng lặp ở `Lộ trình`, `Bản đồ`, `Đã lưu`, `Cá nhân` để mỗi tab tự hiển thị tiêu đề biên tập lớn sắc nét.
- **Real UI as Illustration (`OnboardingFlowScreen.kt`):** Thẻ minh họa Onboarding dùng trực tiếp thẻ quán thu nhỏ, tiến trình GPS và huy hiệu Hộ chiếu phẳng trên nền `SurfaceVariant` + viền `1dp`, kèm thanh tiến trình 3 phân đoạn `3.dp`.

## Tương thích đa kích cỡ màn hình & Thanh 5 tab (`AdaptiveLayout`, `FoodieBottomTabBar`)

- **`AdaptiveLayout.kt` (`rememberAdaptiveMetrics`):** Cân chỉnh lề ngang (`14dp` dưới `360dp`, `16dp` từ `360..409dp`, `20dp` từ `410..599dp`, `28dp` từ `600dp+`), chiều rộng nội dung tối đa `720–820dp`, tự động xếp Bento 2+1 hoặc 2×2 trên màn hình hẹp (`< 390dp`).
- **`restaurantGridColumns()`:** Hiển thị 2 cột ổn định trên điện thoại `330..639dp`, 1 cột nếu `< 330dp` hoặc cỡ chữ lớn (`>= 1.35x`).
- **Thanh điều hướng 5 tab phẳng (`FoodieBottomTabBar`):** `Khám phá · Lộ trình · Bản đồ · Đã lưu · Cá nhân` — sử dụng nền `Surface` phẳng cùng đường phân cách `0.5dp` phía trên (`Border`) thay vì đổ bóng nặng.

## Luồng mở đầu, Dark Mode & Nhắc giờ ăn

- **Mở đầu (`OnboardingFlowScreen.kt`, `SurveyProfile.kt`):** Splash -> Onboarding 3 trang -> Khảo sát gu ăn 4 bước -> Tính toán ăn mừng (`CalculatingRevealStage`) và đồng bộ server qua `GET/PUT /api/me/onboarding-profile` ([11_foodie_survey.sql](database/11_foodie_survey.sql)).
- **Dark Mode (`FoodieColors.darkThemeActive`, `FoodieGoTheme`):** Chọn *Sáng / Tối / Theo hệ thống* tại trang Cá nhân (`Giao diện`), đồng bộ màu thanh trạng thái/điều hướng Android (`#121B28` ở Dark Mode).
- **Nhắc giờ ăn (`MealReminderScheduler` & `MealReminderReceiver`):** Lập lịch `AlarmManager` và nút **Gửi thử thông báo ngay** gợi ý quán phù hợp khung giờ Sáng (`07:30`), Trưa (`11:15`), Tối (`18:00`).

## Kiểu chữ & Hệ thống Token (`Type.kt`, `Theme.kt`, `Color.kt`)

- **Font duy nhất (`app/src/main/res/font/`):** `PlusJakartaSans` (`Regular 400` đến `ExtraBold 800`, kết hợp `tnum`).

| Thành phần | Giá trị Sáng / Tối |
| --- | --- |
| Nền chính (`Background`) | `#F8F9FB` / `#0A101A` |
| Bề mặt thẻ (`Surface` / `SurfaceVariant`) | `#FFFFFF` / `#121B28` & `#F1F5F9` / `#1B2738` |
| Viền phẳng (`Border`) | `#E6EBF1` / `#243245` (`1dp`, `shadowElevation = 0.dp`) |
| Chữ chính / phụ / mờ (`Ink` / `InkSecondary` / `Muted`) | `#0F172A` / `#F8FAFC` |
| Chính Coral (`Primary`) | `#FF5A36` / `#FF785A` |
| Tích cực Mint (`Secondary`) | `#10B981` / `#34D399` |
| Vàng Xoài (`Tertiary`) & Tím (`Accent`) | `#FFB703` & `#6C63FF` |
| Biển Cyan (`Blue`) | `#00BBE4` / `#38BDF8` |
| Bo góc (`FoodieShapes`) | `12dp`, `16dp`, `20dp`, `24dp`, `28dp` |

## Bộ minh họa linh vật & sticker món ăn

SVG nguồn và PNG nền trong suốt (`512×512`) sinh từ `scripts/generate-mascot-assets.mjs`, lưu tại `docs/assets/mascot/` và `app/src/main/res/drawable-nodpi/` (7 biến thể **Bếp Pin** và 14 sticker món ăn).
