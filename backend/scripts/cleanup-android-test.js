import mysql from 'mysql2/promise';
import { loadConfig } from '../src/config/config.js';
const names = process.argv.slice(2);
if (!names.length || names.some(name => !/^foodiego_android_test_\d+_[a-f0-9]{8}$/.test(name))) {
  console.error('Chỉ nhận tên đầy đủ database thử do android-test-server tạo. Dừng server thử trước khi dọn.'); process.exitCode = 1;
} else {
  let connection;
  try {
    const config = loadConfig();
    if (names.includes(config.database.database)) throw new Error('Không dọn database ứng dụng đang cấu hình.');
    connection = await mysql.createConnection(config.database);
    for (const name of names) {
      await connection.query(`DROP DATABASE IF EXISTS \`${name}\``);
      console.log(`Removed isolated test database: ${name}`);
    }
  } catch (failure) { console.error(`Cleanup failed (${failure.code || failure.name}).`); process.exitCode = 1; }
  finally { if (connection) await connection.end(); }
}
