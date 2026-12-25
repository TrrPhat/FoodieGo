import mysql from 'mysql2/promise';
import { loadConfig } from '../src/config/config.js';
import { createRepository } from '../src/repositories/restaurant-repository.js';
import { parseFilters } from '../src/utils/validation.js';

let pool;
try {
  pool = mysql.createPool(loadConfig().database);
  const [server] = await pool.execute('SELECT VERSION() AS version, DATABASE() AS name');
  console.log(`Database: ${server[0].name}; server: ${server[0].version}`);
  const repository = createRepository(pool);
  const categories = await repository.categories();
  const result = await repository.restaurants(parseFilters({}));
  console.log(`Danh mục: ${categories.length}; quán đang hiển thị: ${result.pagination.total}`);
  if (result.data.length) {
    const detail = await repository.restaurant(result.data[0].slug);
    console.log(`Chi tiết quán: OK; số ảnh: ${detail.images.length}`);
  }
} catch (error) {
  console.error(error.code ? `Kiểm tra database thất bại (${error.code}). Kiểm tra server, bảng và backend/.env.` : error.message);
  process.exitCode = 1;
} finally { if (pool) await pool.end(); }
