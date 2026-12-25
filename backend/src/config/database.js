import mysql from 'mysql2/promise';

/**
 * mysql2 reads and writes dates as UTC (timezone 'Z'), so every session has to use UTC as well.
 * Without this, a server running in Việt Nam time returns TIMESTAMP values seven hours ahead.
 */
export function createPool(options) {
  const pool = mysql.createPool(options);
  pool.on('connection', connection => connection.query("SET time_zone = '+00:00'"));
  return pool;
}
