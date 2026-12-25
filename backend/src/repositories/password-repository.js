import { timingSafeEqual } from 'node:crypto';
import { transaction } from './account-repository.js';
import { verifyPassword } from '../utils/security.js';

async function replacePassword(db, userId, hash) {
  await db.execute('UPDATE users SET password_hash=? WHERE id=?', [hash, userId]);
  await db.execute('DELETE FROM auth_sessions WHERE user_id=?', [userId]);
  await db.execute('DELETE FROM password_resets WHERE user_id=?', [userId]);
}
export function createPasswordRepository(pool) {
  return {
    async request(email, hashForEmail, expiresAt) {
      return transaction(pool, async db => {
        const [users] = await db.execute('SELECT id,email FROM users WHERE email=? AND is_active=TRUE FOR UPDATE', [email]);
        if (!users.length) return false;
        const [previous] = await db.execute('SELECT requested_at FROM password_resets WHERE user_id=?', [users[0].id]);
        if (previous.length && Date.now() - new Date(previous[0].requested_at).getTime() < 60000) return false;
        const codeHash = hashForEmail(users[0].email);
        await db.execute(`INSERT INTO password_resets(user_id,code_hash,expires_at) VALUES(?,?,?)
          ON DUPLICATE KEY UPDATE code_hash=VALUES(code_hash),expires_at=VALUES(expires_at),attempts=0,requested_at=CURRENT_TIMESTAMP`, [users[0].id, codeHash, expiresAt]);
        return { email: users[0].email, hash: codeHash };
      });
    },
    async discard(codeHash) { await pool.execute('DELETE FROM password_resets WHERE code_hash=?', [codeHash]); },
    async reset(email, hashForEmail, newHash) {
      return transaction(pool, async db => {
        const [users] = await db.execute('SELECT id,email FROM users WHERE email=? AND is_active=TRUE FOR UPDATE', [email]);
        if (!users.length) return false;
        const userId = users[0].id;
        const [rows] = await db.execute('SELECT * FROM password_resets WHERE user_id=? FOR UPDATE', [userId]);
        const reset = rows[0];
        if (!reset || reset.attempts >= 5 || new Date(reset.expires_at).getTime() <= Date.now()) return false;
        if (!timingSafeEqual(Buffer.from(reset.code_hash, 'hex'), Buffer.from(hashForEmail(users[0].email), 'hex'))) {
          await db.execute('UPDATE password_resets SET attempts=attempts+1 WHERE user_id=?', [userId]);
          return false; // Commit failed attempts, never roll them back by throwing here.
        }
        await replacePassword(db, userId, newHash);
        return users[0].email;
      });
    },
    async change(userId, currentPassword, newHash) {
      return transaction(pool, async db => {
        const [users] = await db.execute('SELECT password_hash FROM users WHERE id=? AND is_active=TRUE FOR UPDATE', [userId]);
        if (!users.length || !await verifyPassword(currentPassword, users[0].password_hash)) return false;
        await replacePassword(db, userId, newHash);
        return true;
      });
    }
  };
}
