import { HttpError, parseSlug } from './validation.js';

export const badInput = message => { throw new HttpError(400, 'INVALID_INPUT', message); };
export const notFound = message => { throw new HttpError(404, 'NOT_FOUND', message); };
export function bodyObject(body, allowed) {
  if (!body || typeof body !== 'object' || Array.isArray(body)) badInput('Cần JSON object.');
  for (const key of Object.keys(body)) if (!allowed.includes(key)) badInput(`Trường không hỗ trợ: ${key}`);
  return body;
}
export function requiredText(value, label, min, max) {
  if (typeof value !== 'string' || value.trim().length < min || value.trim().length > max) badInput(`${label} cần từ ${min} đến ${max} ký tự.`);
  return value.trim();
}
export function password(value) {
  if (typeof value !== 'string' || value.length < 8 || value.length > 128) badInput('Mật khẩu cần từ 8 đến 128 ký tự.');
  return value;
}
export function email(value) {
  const result = requiredText(value, 'Email', 3, 254).toLowerCase();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(result)) badInput('Email không hợp lệ.');
  return result;
}
export function id(value) {
  const s = typeof value === 'number' && Number.isSafeInteger(value) ? String(value) : value;
  if (typeof s !== 'string' || !/^[1-9]\d{0,19}$/.test(s) || BigInt(s) > 18446744073709551615n) badInput('ID không hợp lệ.');
  return s;
}
export function boolean(value, label) {
  if (typeof value !== 'boolean') badInput(`${label} phải là true hoặc false.`);
  return value;
}
export function number(value, label, min, max) {
  if (typeof value !== 'number' || !Number.isFinite(value) || value < min || value > max) badInput(`${label} phải từ ${min} đến ${max}.`);
  return value;
}
export function pageQuery(query, extras = []) {
  for (const key of Object.keys(query)) if (!['page', 'limit', ...extras].includes(key)) badInput(`Tham số không hỗ trợ: ${key}`);
  const parse = (value, fallback, max) => {
    if (value === undefined) return fallback;
    if (typeof value !== 'string' || !/^[1-9]\d*$/.test(value) || Number(value) > max) badInput('page/limit không hợp lệ.');
    return Number(value);
  };
  return { page: parse(query.page, 1, 100000), limit: parse(query.limit, 20, 100) };
}
export const pagination = (total, p) => ({ page: p.page, limit: p.limit, total: Number(total), totalPages: Math.ceil(Number(total) / p.limit) });
export function relativeImagePath(value) {
  const path = requiredText(value, 'imagePath', 1, 255);
  if (!/^restaurants\/[a-zA-Z0-9_-]+\.(jpg|jpeg|png|webp)$/.test(path)) badInput('imagePath cần dạng restaurants/ten-anh.jpg (png/webp cũng được).');
  return path;
}
export function url(value, label = 'sourceUrl') {
  if (value == null || value === '') return null;
  const result = requiredText(value, label, 1, 1024);
  try { if (!['http:', 'https:'].includes(new URL(result).protocol)) badInput(`${label} cần URL HTTP/HTTPS.`); }
  catch { badInput(`${label} không hợp lệ.`); }
  return result;
}
export function restaurantInput(body, partial = false) {
  const validators = {
    slug: parseSlug, categoryId: id,
    name: v => requiredText(v, 'Tên quán', 2, 150), description: v => requiredText(v, 'Giới thiệu', 10, 10000),
    city: v => requiredText(v, 'Thành phố', 2, 100), district: v => requiredText(v, 'Khu vực', 2, 100),
    address: v => requiredText(v, 'Địa chỉ', 8, 255),
    minPrice: v => { number(v, 'minPrice', 0, 999999999999); if (!Number.isInteger(v)) badInput('Giá VND phải là số nguyên.'); return v; },
    maxPrice: v => { number(v, 'maxPrice', 0, 999999999999); if (!Number.isInteger(v)) badInput('Giá VND phải là số nguyên.'); return v; },
    pricesVerified: v => boolean(v, 'pricesVerified'), isActive: v => boolean(v, 'isActive'),
    latitude: v => v === null ? null : number(v, 'latitude', -90, 90),
    longitude: v => v === null ? null : number(v, 'longitude', -180, 180),
    openingHours: v => v === null ? null : requiredText(v, 'Giờ mở cửa', 1, 255), sourceUrl: url,
    tags: v => {
      if (!Array.isArray(v) || v.length > 15) badInput('tags cần mảng tối đa 15 nhãn.');
      return [...new Set(v.map(t => requiredText(t, 'Nhãn', 1, 40)))];
    }
  };
  bodyObject(body, Object.keys(validators));
  const result = {};
  for (const [key, value] of Object.entries(body)) result[key] = validators[key](value);
  if (!partial) for (const key of ['slug', 'categoryId', 'name', 'description', 'city', 'district', 'address', 'minPrice', 'maxPrice']) if (!(key in result)) badInput(`Thiếu ${key}.`);
  if (!Object.keys(result).length) badInput('Chưa có trường cần cập nhật.');
  return result;
}
