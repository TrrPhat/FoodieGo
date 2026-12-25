import express, { Router } from 'express';
import { randomUUID } from 'node:crypto';
import { mkdir, writeFile, access } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { authMiddleware, adminMiddleware } from '../middleware/auth.js';
import { bodyObject, id, requiredText, boolean, number, url, relativeImagePath, restaurantInput, pageQuery, badInput } from '../utils/input.js';
import { parseSlug } from '../utils/validation.js';

export function adminRoutes(admin, accounts) {
  const router = Router();
  router.use('/admin', authMiddleware(accounts), adminMiddleware);
  router.get('/admin/restaurants', async (req, res) => res.json(await admin.restaurants(pageQuery(req.query))));
  router.post('/admin/restaurants', async (req, res) => res.status(201).json({ data: await admin.createRestaurant(restaurantInput(req.body)) }));
  router.patch('/admin/restaurants/:id', async (req, res) => { await admin.editRestaurant(id(req.params.id), restaurantInput(req.body, true)); res.status(204).end(); });
  router.delete('/admin/restaurants/:id', async (req, res) => { await admin.hideRestaurant(id(req.params.id)); res.status(204).end(); });
  const categoryInput = body => { bodyObject(body, ['slug', 'name']); return { slug: parseSlug(body.slug), name: requiredText(body.name, 'Tên danh mục', 2, 80) }; };
  router.post('/admin/categories', async (req, res) => { const b = categoryInput(req.body); res.status(201).json({ data: await admin.createCategory(b.slug, b.name) }); });
  router.patch('/admin/categories/:id', async (req, res) => { const b = categoryInput(req.body); await admin.editCategory(id(req.params.id), b.slug, b.name); res.status(204).end(); });
  router.delete('/admin/categories/:id', async (req, res) => { await admin.deleteCategory(id(req.params.id)); res.status(204).end(); });
  router.get('/admin/restaurants/:id/images', async (req, res) => res.json({ data: await admin.images(id(req.params.id)) }));
  router.post('/admin/restaurants/:id/images', async (req, res) => {
    const restaurantId = id(req.params.id);
    bodyObject(req.body, ['imagePath', 'altText', 'credit', 'sourceUrl', 'sortOrder']);
    const path = relativeImagePath(req.body.imagePath);
    try { await access(fileURLToPath(new URL(`../../uploads/${path}`, import.meta.url))); }
    catch { badInput('Ảnh chưa được upload.'); }
    const order = number(req.body.sortOrder ?? 0, 'sortOrder', 0, 65535);
    if (!Number.isInteger(order)) badInput('sortOrder cần số nguyên.');
    res.status(201).json({ data: await admin.addImage(restaurantId, { imagePath: path, altText: requiredText(req.body.altText, 'Mô tả ảnh', 2, 255),
      credit: req.body.credit == null ? null : requiredText(req.body.credit, 'Nguồn ảnh', 1, 150), sourceUrl: url(req.body.sourceUrl), sortOrder: order }) });
  });
  router.delete('/admin/restaurants/:id/images/:imageId', async (req, res) => { await admin.deleteImage(id(req.params.id), id(req.params.imageId)); res.status(204).end(); });
  router.patch('/admin/restaurants/:id/images/:imageId', async (req, res) => {
    bodyObject(req.body, ['altText', 'credit', 'sourceUrl', 'sortOrder']);
    if (!Object.keys(req.body).length) badInput('Chưa có trường cần cập nhật.');
    const data = {};
    if ('altText' in req.body) data.altText = requiredText(req.body.altText, 'Mô tả ảnh', 2, 255);
    if ('credit' in req.body) data.credit = req.body.credit === null ? null : requiredText(req.body.credit, 'Nguồn ảnh', 1, 150);
    if ('sourceUrl' in req.body) data.sourceUrl = url(req.body.sourceUrl);
    if ('sortOrder' in req.body) {
      data.sortOrder = number(req.body.sortOrder, 'sortOrder', 0, 65535);
      if (!Number.isInteger(data.sortOrder)) badInput('sortOrder cần số nguyên.');
    }
    await admin.editImage(id(req.params.id), id(req.params.imageId), data); res.status(204).end();
  });
  router.get('/admin/reviews', async (req, res) => res.json(await accounts.reviews({ admin: true, p: pageQuery(req.query) })));
  router.patch('/admin/reviews/:id', async (req, res) => { bodyObject(req.body, ['isVisible']); await admin.moderateReview(id(req.params.id), boolean(req.body.isVisible, 'isVisible')); res.status(204).end(); });
  router.get('/admin/users', async (req, res) => res.json(await admin.users(pageQuery(req.query))));
  router.patch('/admin/users/:id', async (req, res) => { bodyObject(req.body, ['isActive']); await admin.setUserActive(id(req.params.id), boolean(req.body.isActive, 'isActive'), req.user.id); res.status(204).end(); });
  // Raw binary upload avoids multipart dependency. The separate image API attaches it to a restaurant.
  router.post('/admin/uploads', express.raw({ type: ['image/jpeg', 'image/png', 'image/webp'], limit: '5mb' }), async (req, res) => {
    const b = req.body;
    if (!Buffer.isBuffer(b) || b.length < 12) badInput('Gửi nội dung nhị phân JPEG, PNG hoặc WebP (tối đa 5 MB).');
    const mime = req.get('content-type').split(';')[0].trim().toLowerCase();
    const isJpeg = b[0] === 255 && b[1] === 216 && b[2] === 255;
    const isPng = b.subarray(0, 8).equals(Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]));
    const isWebp = b.subarray(0, 4).toString() === 'RIFF' && b.subarray(8, 12).toString() === 'WEBP';
    if (!((mime === 'image/jpeg' && isJpeg) || (mime === 'image/png' && isPng) || (mime === 'image/webp' && isWebp))) badInput('Nội dung ảnh không khớp Content-Type.');
    const ext = { 'image/jpeg': 'jpg', 'image/png': 'png', 'image/webp': 'webp' }[mime];
    const imagePath = `restaurants/${randomUUID()}.${ext}`;
    await mkdir(fileURLToPath(new URL('../../uploads/restaurants', import.meta.url)), { recursive: true });
    await writeFile(fileURLToPath(new URL(`../../uploads/${imagePath}`, import.meta.url)), b, { flag: 'wx' });
    res.status(201).json({ data: { imagePath, url: `/uploads/${imagePath}` } });
  });
  return router;
}
