export class HttpError extends Error {
  constructor(status, code, message) { super(message); this.status = status; this.code = code; }
}

const invalid = message => { throw new HttpError(400, 'INVALID_QUERY', message); };
function text(value, name, max) {
  if (value === undefined) return '';
  if (typeof value !== 'string' || value.length > max) invalid(`${name} phải là chuỗi tối đa ${max} ký tự.`);
  return value.trim();
}
function integer(value, name, fallback, min, max) {
  if (value === undefined) return fallback;
  if (typeof value !== 'string' || !/^\d+$/.test(value)) invalid(`${name} phải là số nguyên.`);
  const n = Number(value);
  if (!Number.isSafeInteger(n) || n < min || n > max) invalid(`${name} phải từ ${min} đến ${max}.`);
  return n;
}

export function parseFilters(query) {
  const allowed = new Set(['q', 'category', 'district', 'city', 'budget', 'sort', 'page', 'limit']);
  for (const key of Object.keys(query)) if (!allowed.has(key)) invalid(`Tham số không hỗ trợ: ${key}`);
  const budget = text(query.budget, 'budget', 20) || 'all';
  const sort = text(query.sort, 'sort', 20) || 'suggested';
  if (!['all', 'under50', '50to100'].includes(budget)) invalid('budget: all, under50 hoặc 50to100.');
  if (!['suggested', 'rating', 'price', 'name'].includes(sort)) invalid('sort: suggested, rating, price hoặc name.');
  const q = text(query.q, 'q', 150);
  if (q.split(/\s+/).filter(Boolean).length > 8) invalid('q tối đa 8 từ.');
  const category = text(query.category, 'category', 80);
  if (category && !/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(category)) invalid('category phải là slug, ví dụ mi-quang.');
  return {
    q, category, district: text(query.district, 'district', 100), city: text(query.city, 'city', 100),
    budget, sort, page: integer(query.page, 'page', 1, 1, 100000), limit: integer(query.limit, 'limit', 20, 1, 100)
  };
}

export function parseSlug(value) {
  if (typeof value !== 'string' || value.length > 100 || !/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(value)) {
    throw new HttpError(400, 'INVALID_SLUG', 'Slug quán không hợp lệ.');
  }
  return value;
}
