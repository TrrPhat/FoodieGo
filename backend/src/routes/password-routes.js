import { Router } from 'express';
import { createHmac, randomInt } from 'node:crypto';
import { bodyObject, email, password, requiredText } from '../utils/input.js';
import { authThrottle, hashPassword } from '../utils/security.js';
import { authMiddleware } from '../middleware/auth.js';
import { HttpError } from '../utils/validation.js';

export const resetHash = (secret, address, code) => createHmac('sha256', secret).update(`${address}\0${code}`).digest('hex');
export function passwordRoutes(accounts, passwords, { mailer, resetSecret, logger = console } = {}) {
  const router = Router();
  const throttle = authThrottle();
  const unavailable = () => { throw new HttpError(503, 'EMAIL_UNAVAILABLE', 'Chức năng gửi mã qua email chưa sẵn sàng. Vui lòng thử lại sau.'); };
  const enabled = () => { if (!mailer || typeof resetSecret !== 'string' || resetSecret.length < 32) unavailable(); };
  const changed = address => { if (mailer) void mailer.sendChanged(address).catch(() => logger.error('PASSWORD_NOTIFICATION_FAILED')); };
  router.post('/auth/forgot-password', throttle, async (req, res) => {
    bodyObject(req.body, ['email']); const address = email(req.body.email);
    enabled();
    const code = String(randomInt(100000000)).padStart(8, '0');
    const issued = await passwords.request(address, canonical => resetHash(resetSecret, canonical.toLowerCase(), code), new Date(Date.now() + 10 * 60000));
    // Uniform response and asynchronous delivery avoid SMTP timing enumeration.
    // Send only to the address stored on the account, never the submitted alias.
    if (issued) setImmediate(() => { void mailer.sendReset(issued.email, code).catch(async () => {
      logger.error('PASSWORD_RESET_EMAIL_FAILED');
      try { await passwords.discard(issued.hash); } catch { logger.error('PASSWORD_RESET_CLEANUP_FAILED'); }
    }); });
    res.status(202).json({ message: 'Nếu email thuộc tài khoản đang hoạt động, mã khôi phục sẽ được gửi. Kiểm tra cả thư rác; có thể yêu cầu lại sau 60 giây.' });
  });
  router.post('/auth/reset-password', throttle, async (req, res) => {
    bodyObject(req.body, ['email', 'code', 'newPassword']);
    const address = email(req.body.email); const code = requiredText(req.body.code, 'Mã', 8, 8);
    if (!/^\d{8}$/.test(code)) throw new HttpError(400, 'INVALID_RESET_CODE', 'Nhập mã gồm 8 chữ số trong email.');
    const pass = password(req.body.newPassword); enabled();
    const ok = await passwords.reset(address, canonical => resetHash(resetSecret, canonical.toLowerCase(), code), await hashPassword(pass));
    if (!ok) throw new HttpError(400, 'INVALID_RESET_CODE', 'Mã không hợp lệ, đã dùng, hết hạn hoặc đã nhập sai quá nhiều lần.');
    changed(ok); res.status(204).end();
  });
  router.post('/me/password', throttle, authMiddleware(accounts), async (req, res) => {
    bodyObject(req.body, ['currentPassword', 'newPassword']);
    const current = password(req.body.currentPassword); const next = password(req.body.newPassword);
    if (current === next) throw new HttpError(400, 'SAME_PASSWORD', 'Mật khẩu mới phải khác mật khẩu hiện tại.');
    if (!await passwords.change(req.user.id, current, await hashPassword(next))) throw new HttpError(400, 'WRONG_PASSWORD', 'Mật khẩu hiện tại chưa đúng.');
    changed(req.user.email); res.status(204).end();
  });
  return router;
}
