import { Router } from 'express';
import { bodyObject, requiredText, password, email, id, number, badInput, pageQuery } from './input.js';
import { hashPassword, verifyPassword, newToken, tokenHash, bearer, publicUser, authThrottle } from './security.js';
import { HttpError, parseSlug } from './validation.js';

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

export function accountRoutes(accounts) {
  const router = Router();
  const auth = authMiddleware(accounts);
  const throttle = authThrottle();
  router.post('/auth/register', throttle, async (req, res) => {
    const body = bodyObject(req.body, ['name', 'email', 'password']);
    const name = requiredText(body.name, 'Tên', 2, 50); const address = email(body.email); const pass = password(body.password);
    const token = newToken(); const expiresAt = new Date(Date.now() + 7 * 86400000);
    const user = await accounts.register({ name, email: address, passwordHash: await hashPassword(pass), tokenHash: tokenHash(token), expiresAt });
    res.status(201).json({ data: { user, token, expiresAt } });
  });
  router.post('/auth/login', throttle, async (req, res) => {
    const body = bodyObject(req.body, ['email', 'password']);
    const address = email(body.email); const pass = password(body.password);
    const user = await accounts.userByEmail(address);
    const valid = await verifyPassword(pass, user?.password_hash);
    if (!valid || !user.is_active) throw new HttpError(401, 'INVALID_CREDENTIALS', 'Email hoặc mật khẩu chưa đúng.');
    const token = newToken(); const expiresAt = new Date(Date.now() + 7 * 86400000);
    await accounts.login(String(user.id), tokenHash(token), expiresAt, user.password_hash);
    res.json({ data: { user: publicUser(user), token, expiresAt } });
  });
  router.post('/auth/logout', auth, async (req, res) => { await accounts.logout(req.sessionHash); res.status(204).end(); });
  router.get('/me', auth, (req, res) => res.json({ data: req.user }));
  router.patch('/me', auth, async (req, res) => {
    bodyObject(req.body, ['name']);
    res.json({ data: await accounts.profile(req.user.id, requiredText(req.body.name, 'Tên', 2, 50)) });
  });
  router.get('/me/preferences', auth, async (req, res) => res.json({ data: await accounts.preferences(req.user.id) }));
  router.put('/me/preferences', auth, async (req, res) => {
    bodyObject(req.body, ['categoryIds']);
    if (!Array.isArray(req.body.categoryIds) || req.body.categoryIds.length > 50) badInput('categoryIds cần mảng tối đa 50 ID.');
    res.json({ data: await accounts.setPreferences(req.user.id, [...new Set(req.body.categoryIds.map(id))]) });
  });
  router.get('/me/favorites', auth, async (req, res) => res.json(await accounts.favorites(req.user.id, pageQuery(req.query))));
  for (const method of ['put', 'delete']) router[method]('/me/favorites/:slug', auth, async (req, res) => {
    await accounts.setFavorite(req.user.id, parseSlug(req.params.slug), method === 'put'); res.status(204).end();
  });
  router.get('/me/reviews', auth, async (req, res) => res.json(await accounts.reviews({ userId: req.user.id, p: pageQuery(req.query) })));
  router.get('/restaurants/:slug/reviews', async (req, res) => res.json(await accounts.reviews({ slug: parseSlug(req.params.slug), p: pageQuery(req.query) })));
  const reviewBody = body => {
    bodyObject(body, ['rating', 'content', 'photo']); const rating = number(body.rating, 'Số sao', 1, 5);
    if (!Number.isInteger(rating)) badInput('Số sao phải là số nguyên.');
    let photo = body.photo;
    if (photo != null) {
      const maxBytes = 1024 * 1024;
      if (typeof photo !== 'string' || photo.length > Math.ceil(maxBytes / 3) * 4 || !/^[A-Za-z0-9+/]+={0,2}$/.test(photo)) {
        badInput('Ảnh đánh giá cần định dạng JPEG và tối đa 1 MB.');
      }
      const encoded = photo;
      photo = Buffer.from(encoded, 'base64');
      if (photo.length < 12 || photo.length > maxBytes || photo.toString('base64') !== encoded ||
          photo[0] !== 255 || photo[1] !== 216 || photo[2] !== 255 ||
          photo[photo.length - 2] !== 255 || photo[photo.length - 1] !== 217) {
        badInput('Ảnh đánh giá cần định dạng JPEG hợp lệ và tối đa 1 MB.');
      }
    }
    return { rating, content: requiredText(body.content, 'Đánh giá', 10, 1200), photo };
  };
  router.post('/restaurants/:slug/reviews', auth, async (req, res) => {
    const body = reviewBody(req.body);
    res.status(201).json({ data: { id: await accounts.createReview(req.user.id, parseSlug(req.params.slug), body.rating, body.content, body.photo) } });
  });
  router.patch('/reviews/:id', auth, async (req, res) => {
    const body = reviewBody(req.body); await accounts.editReview(id(req.params.id), req.user.id, body.rating, body.content, body.photo); res.status(204).end();
  });
  router.get('/reviews/:id/photo', async (req, res) => {
    const photo = await accounts.reviewPhoto(id(req.params.id));
    res.type('image/jpeg').send(photo);
  });
  router.delete('/reviews/:id', auth, async (req, res) => { await accounts.deleteReview(id(req.params.id), req.user.id); res.status(204).end(); });
  router.get('/reviews/:id/comments', async (req, res) => res.json(await accounts.comments(id(req.params.id), pageQuery(req.query))));
  const commentBody = body => { bodyObject(body, ['content']); return requiredText(body.content, 'Bình luận', 2, 500); };
  router.post('/reviews/:id/comments', auth, async (req, res) => {
    res.status(201).json({ data: { id: await accounts.createComment(id(req.params.id), req.user.id, commentBody(req.body)) } });
  });
  router.patch('/comments/:id', auth, async (req, res) => { await accounts.editComment(id(req.params.id), req.user.id, commentBody(req.body)); res.status(204).end(); });
  router.delete('/comments/:id', auth, async (req, res) => { await accounts.deleteComment(id(req.params.id), req.user.id); res.status(204).end(); });
  return router;
}
