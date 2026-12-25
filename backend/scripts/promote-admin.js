import mysql from 'mysql2/promise';
import { loadConfig } from '../src/config/config.js';
import { email } from '../src/utils/input.js';
let db;
try {
  const address = email(process.argv[2]);
  if (process.argv[3] !== '--confirm') throw new Error('Cách dùng: npm run promote:admin -- email --confirm (chỉ chạy cho tài khoản admin bạn chọn).');
  db = await mysql.createConnection(loadConfig().database);
  const [result] = await db.execute("UPDATE users SET role = 'ADMIN' WHERE email = ? AND is_active = TRUE", [address]);
  if (!result.affectedRows) throw new Error('Chưa có tài khoản đang hoạt động với email này. Hãy đăng ký trước.');
  console.log('Đã cấp vai trò ADMIN cho tài khoản được chỉ định.');
} catch (error) { console.error(error.code ? `Thao tác thất bại (${error.code}).` : error.message); process.exitCode = 1; }
finally { if (db) await db.end(); }
