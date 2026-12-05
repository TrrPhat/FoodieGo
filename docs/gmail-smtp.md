# Cấu hình Gmail gửi mã khôi phục FoodieGo

Backend đã có gửi mã 8 chữ số qua Gmail SMTP. Đổi mật khẩu khi đang đăng nhập không cần SMTP; quên/đặt lại mật khẩu cần cấu hình gửi thư.

## 1. Tạo Gmail App Password

1. Đăng nhập Gmail bạn muốn dùng làm địa chỉ gửi thư.
2. Mở [bảo mật tài khoản Google](https://myaccount.google.com/security), bật **2-Step Verification / Xác minh 2 bước**.
3. Mở [App passwords / Mật khẩu ứng dụng](https://myaccount.google.com/apppasswords).
4. Đặt tên `FoodieGo backend`, tạo mật khẩu ứng dụng và sao chép mã 16 ký tự. Đây là mật khẩu ứng dụng, không dùng mật khẩu đăng nhập Gmail thông thường.

Nếu không thấy App passwords, xem [điều kiện và giới hạn của Google](https://support.google.com/accounts/answer/185833?hl=vi): tài khoản tổ chức hoặc một số thiết lập bảo mật có thể hạn chế tính năng này. Khi thay đổi mật khẩu tài khoản Google, App Password cũ có thể bị thu hồi.

## 2. Điền vào file trên máy

Mở **`D:\FoodieGo\backend\.env`**. Các khóa SMTP và một `PASSWORD_RESET_SECRET` ngẫu nhiên đã được chuẩn bị trong đợt triển khai. Chỉ sửa các giá trị SMTP:

```dotenv
SMTP_HOST=smtp.gmail.com
SMTP_PORT=465
SMTP_USER=email-gui-thu-cua-ban@gmail.com
SMTP_PASSWORD=mat-khau-ung-dung-16-ky-tu
SMTP_FROM="FoodieGo <email-gui-thu-cua-ban@gmail.com>"
```

Nhập App Password liền 16 ký tự, bỏ dấu cách Google dùng để chia nhóm. Giữ nguyên `PASSWORD_RESET_SECRET` đã tạo; không gửi mật khẩu ứng dụng, mã khôi phục hoặc nội dung `.env` lên chat. File `.env` đã được loại khỏi Git. Không đặt thông tin SMTP vào Android.

## 3. Kiểm tra kết nối

```powershell
cd D:\FoodieGo\backend
npm.cmd run check:smtp
```

Kết quả cần là **SMTP: kết nối và xác thực thành công. Chưa gửi email nào.** Lệnh này chỉ kiểm tra kết nối/xác thực, chưa xác nhận email vào hộp thư. Nếu báo EAUTH, kiểm tra App Password và tài khoản gửi; nếu lỗi mạng, kiểm tra kết nối Internet/cổng 465.

## 4. Khởi động lại backend

Backend localhost hiện đã chạy nền sau khi cập nhật. Dùng lệnh sau để nạp lại `.env` sau khi bạn điền Gmail:

```powershell
cd D:\FoodieGo\backend
npm.cmd run migrate
npm.cmd run restart:local
```

Migration thêm bảng `password_resets`, giữ dữ liệu tài khoản/quán cũ. Đợt triển khai đã chạy migration này trên database hiện tại; chạy lại vẫn được.

`restart:local` chỉ dừng tiến trình Node đã xác nhận là backend FoodieGo, rồi chạy nền và ghi log vào `backend/server.log`, `backend/server-error.log`. Nếu bạn chạy `npm.cmd start` thủ công trong terminal riêng, có thể Ctrl+C trong terminal đó rồi chạy `npm.cmd start` lại.

## 5. Thử trong ứng dụng

1. Dùng tài khoản FoodieGo đã đăng ký bằng một email bạn truy cập được.
2. Đăng nhập → Cá nhân → **Đổi mật khẩu**: nhập mật khẩu hiện tại và nhập mật khẩu mới hai lần. App yêu cầu đăng nhập lại khi thành công.
3. Tại Đăng nhập → **Quên mật khẩu?** → nhập email → **Gửi mã khôi phục**.
4. Kiểm tra Inbox và Spam. App luôn hiển thị thông báo trung lập dù email chưa đăng ký, để không tiết lộ danh sách tài khoản.
5. Nhập mã 8 chữ số, nhập mật khẩu mới hai lần và lưu. Sau đó đăng nhập bằng mật khẩu mới.

Mã có hạn 10 phút, chỉ dùng một lần. Sau 5 lần nhập sai, yêu cầu mã mới; mỗi tài khoản chờ ít nhất 60 giây trước khi cấp lại mã. Yêu cầu mới thay mã cũ. Đổi/đặt lại mật khẩu thu hồi tất cả phiên đăng nhập và mã khôi phục còn lại. Mã được băm HMAC với secret trên server, không lưu hoặc log mã thô. IP cũng được giới hạn số lần gọi.

Nếu email chưa đến, kiểm tra log backend: `PASSWORD_RESET_EMAIL_FAILED` báo gửi thư thất bại. API không trả mã qua response. Khi chưa cấu hình SMTP, app hiển thị chức năng gửi email chưa sẵn sàng.

Nguồn cấu hình SMTP: [Nodemailer SMTP](https://nodemailer.com/smtp). Kết nối port 465 dùng TLS; port 587 dùng STARTTLS bắt buộc.
