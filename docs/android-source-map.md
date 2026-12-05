# Cấu trúc Android theo lớp và MVVM

Mã Kotlin nằm tại `app/src/main/java/com/app/foodiego/`. Mở `D:\FoodieGo` trong Android Studio như trước.

Thư mục được tổ chức theo lớp (package by layer), áp dụng MVVM đơn giản:

- **Model**: các kiểu dữ liệu Restaurant, Category, Profile, Review và Comment trong `model/`.
- **View**: các màn hình Jetpack Compose trong `ui/`.
- **ViewModel**: `FoodieStore` kế thừa AndroidViewModel, giữ trạng thái và xử lý thao tác của người dùng.

Luồng chính: giao diện gọi ViewModel → ViewModel gọi API hoặc logic → cập nhật trạng thái → Compose vẽ lại giao diện.

```text
com.app.foodiego/
├── MainActivity.kt
├── model/                 # Kiểu dữ liệu và giá hiển thị của Restaurant
├── data/
│   ├── remote/            # ApiClient, chuyển JSON thành model
│   └── local/             # TokenVault, lưu token bằng Android Keystore
├── viewmodel/             # FoodieStore: trạng thái và điều phối API
├── domain/                # Quy tắc tâm trạng, tìm kiếm và Roulette
└── ui/
    ├── screens/           # Màn hình và route tải dữ liệu đi kèm
    ├── components/        # Nút, icon, avatar, thẻ quán và bottom sheet
    ├── navigation/        # FoodieGoApp: khung ứng dụng và điều hướng
    └── theme/             # Màu, font và theme
```

`MainActivity.kt` khởi động Android, thiết lập splash screen và lấy ViewModel.

| Công việc | Vị trí |
| --- | --- |
| Sửa dữ liệu quán, tài khoản hoặc đánh giá | `model/` |
| Sửa cách gọi API hoặc đọc JSON | `data/remote/ApiClient.kt` |
| Sửa lưu token | `data/local/TokenVault.kt` |
| Sửa trạng thái đăng nhập, yêu thích, hồ sơ hoặc thao tác API | `viewmodel/FoodieStore.kt` |
| Sửa quy tắc tâm trạng | `domain/DiscoveryMood.kt` |
| Sửa bộ lọc tìm kiếm | `domain/RestaurantSearch.kt` |
| Sửa chọn ngẫu nhiên và góc quay | `domain/RouletteLogic.kt` |
| Sửa một màn hình | `ui/screens/`, tìm theo tên màn hình |
| Sửa nút, thẻ, ảnh, trạng thái tải/lỗi hoặc bottom sheet | `ui/components/` |
| Sửa tab hoặc điều hướng | `ui/navigation/FoodieGoApp.kt` |
| Sửa màu và font | `ui/theme/` |

Đây là MVVM đơn giản hiện có: `FoodieStore` gọi ApiClient trực tiếp, một số route giữ trạng thái tải dữ liệu cục bộ trong Compose. Đợt chuyển thư mục giữ nguyên luồng xử lý; chưa tách repository và ViewModel riêng cho từng màn hình.

Dữ liệu quán mẫu chỉ nằm trong `app/src/test/java/com/app/foodiego/model/Fixtures.kt`. Unit test ở `app/src/test/`, mã UI test ở `app/src/androidTest/`.

Chạy kiểm tra trong PowerShell tại `D:\FoodieGo`:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME=Join-Path $env:USERPROFILE '.gradle'
.\gradlew.bat :app:assembleDebug :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest --no-configuration-cache
```

Lệnh build APK, biên dịch mã kiểm thử Android và chạy unit test. UI test trên emulator cần chạy riêng theo README.

Kết quả ngày 29/10/2026: build APK thành công, 9 unit test đạt và mã UI test biên dịch thành công. Đối chiếu bản lưu trước khi chuyển xác nhận các dòng mã ngoài package/import được giữ nguyên. Chưa chạy lại UI test trên emulator trong đợt chuyển này.
