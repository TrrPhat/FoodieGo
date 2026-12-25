import '../src/config/config.js';
import { createMailer } from '../src/services/mailer.js';
try {
  const mailer = createMailer();
  if (!mailer) throw new Error('Điền SMTP_HOST, SMTP_USER, SMTP_PASSWORD trong backend/.env trước.');
  if (!process.env.PASSWORD_RESET_SECRET || process.env.PASSWORD_RESET_SECRET.length < 32) throw new Error('Cần PASSWORD_RESET_SECRET có ít nhất 32 ký tự ngẫu nhiên.');
  await mailer.verify();
  console.log('SMTP: kết nối và xác thực thành công. Chưa gửi email nào.');
} catch (error) {
  console.error(error.code ? `SMTP thất bại (${error.code}). Kiểm tra Gmail App Password/cấu hình/mạng.` : error.message);
  process.exitCode = 1;
}
