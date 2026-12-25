import { bearer } from '../utils/security.js';
import { HttpError } from '../utils/validation.js';

export function authMiddleware(accounts) {
  return async (req, res, next) => {
    req.sessionHash = bearer(req);
    req.user = await accounts.authenticate(req.sessionHash);
    if (!req.user) throw new HttpError(401, 'UNAUTHORIZED', 'Phiên đăng nhập không còn hiệu lực.');
    next();
  };
}
export function adminMiddleware(req, res, next) {
  if (req.user.role !== 'ADMIN') throw new HttpError(403, 'FORBIDDEN', 'Chức năng dành cho quản trị viên.');
  next();
}
