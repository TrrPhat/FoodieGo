import express from 'express';
import { fileURLToPath } from 'node:url';
import { HttpError, parseFilters, parseSlug } from './utils/validation.js';
import { accountRoutes } from './routes/account-routes.js';
import { adminRoutes } from './routes/admin-routes.js';
import { discoveryRoutes } from './routes/discovery-routes.js';
import { passwordRoutes } from './routes/password-routes.js';
import { communityRoutes } from './routes/community-routes.js';
import { passportRoutes } from './routes/passport-routes.js';

export function createApp(
  repository,
  { logger = console, accounts, admin, passwords, mailer, resetSecret, communityPool, trustProxy = false, isProduction = false } = {}
) {
  const app = express();
  app.disable('x-powered-by');
  app.set('query parser', 'simple');
  if (trustProxy !== false) app.set('trust proxy', trustProxy);

  app.use((req, res, next) => {
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('X-Frame-Options', 'DENY');
    res.setHeader('Referrer-Policy', 'no-referrer');
    res.setHeader('Cross-Origin-Resource-Policy', 'same-site');
    res.setHeader('Permissions-Policy', 'geolocation=(), camera=(), microphone=()');
    if (isProduction || req.secure) {
      res.setHeader('Strict-Transport-Security', 'max-age=31536000; includeSubDomains');
    }
    next();
  });

  const reviewJson = express.json({ limit: '1400kb' });
  app.post('/api/restaurants/:slug/reviews', reviewJson);
  app.patch('/api/reviews/:id', reviewJson);
  app.use(express.json({ limit: '64kb' }));
  app.use('/api', (req, res, next) => {
    res.setHeader('Cache-Control', 'no-store');
    next();
  });

  if (accounts) {
    app.use('/api', discoveryRoutes(repository, accounts));
    app.use('/api', accountRoutes(accounts));
    if (passwords) app.use('/api', passwordRoutes(accounts, passwords, { mailer, resetSecret, logger }));
    if (communityPool) app.use('/api', passportRoutes(communityPool, repository, accounts));
    if (communityPool && admin) app.use('/api', communityRoutes(communityPool, accounts, admin));
    if (admin) app.use('/api', adminRoutes(admin, accounts));
  }

  app.get('/api/health', async (req, res) => {
    await repository.health();
    res.json({ status: 'ok', database: 'connected' });
  });
  app.get('/api/categories', async (req, res) => res.json({ data: await repository.categories() }));
  app.get('/api/restaurants', async (req, res) => res.json(await repository.restaurants(parseFilters(req.query))));
  app.get('/api/restaurants/:slug', async (req, res) => {
    const result = await repository.restaurant(parseSlug(req.params.slug));
    if (!result) throw new HttpError(404, 'RESTAURANT_NOT_FOUND', 'Không tìm thấy quán.');
    res.json({ data: result });
  });

  app.use(
    '/uploads',
    express.static(fileURLToPath(new URL('../uploads/', import.meta.url)), {
      dotfiles: 'deny',
      index: false,
      redirect: false,
      maxAge: isProduction ? '7d' : 0
    })
  );

  app.use((req, res) => res.status(404).json({ error: { code: 'NOT_FOUND', message: 'Đường dẫn không tồn tại.' } }));
  app.use((error, req, res, next) => {
    if (res.headersSent) return next(error);
    if (error instanceof HttpError) return res.status(error.status).json({ error: { code: error.code, message: error.message } });
    if (error.type === 'entity.parse.failed') return res.status(400).json({ error: { code: 'INVALID_JSON', message: 'JSON không hợp lệ.' } });
    if (error.type === 'entity.too.large') return res.status(413).json({ error: { code: 'PAYLOAD_TOO_LARGE', message: 'Nội dung vượt kích thước cho phép.' } });
    if (error.code === 'ER_DUP_ENTRY') return res.status(409).json({ error: { code: 'CONFLICT', message: 'Dữ liệu đã tồn tại (email, slug, thứ tự ảnh hoặc đánh giá quán).' } });
    if (['ER_ROW_IS_REFERENCED_2', 'ER_ROW_IS_REFERENCED'].includes(error.code)) {
      return res.status(409).json({ error: { code: 'IN_USE', message: 'Dữ liệu đang được sử dụng, chưa thể xóa.' } });
    }
    if (['ER_NO_REFERENCED_ROW_2', 'ER_CHECK_CONSTRAINT_VIOLATED', 'ER_CONSTRAINT_FAILED', 'WARN_DATA_TRUNCATED', 'ER_DATA_TOO_LONG'].includes(error.code)) {
      return res.status(400).json({ error: { code: 'INVALID_DATA', message: 'Dữ liệu không hợp lệ hoặc liên kết không tồn tại.' } });
    }
    // Never expose SQL, database credentials or stack traces to clients/logs.
    logger.error('Database request failed', { code: error.code || 'UNKNOWN' });
    res.status(503).json({ error: { code: 'DATABASE_UNAVAILABLE', message: 'Chưa truy cập được dữ liệu. Vui lòng thử lại sau.' } });
  });
  return app;
}
