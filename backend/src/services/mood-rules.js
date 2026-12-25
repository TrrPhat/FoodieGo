const words = {
  sad: ['bun', 'mi', 'chao', 'sup', 'lau', 'che'],
  happy: ['banh xeo', 'an vat', 'nuong', 'tra sua', 'pizza', 'ga ran', 'lau'],
  deadline: ['ca phe', 'cafe', 'coffee', 'banh mi', 'com', 'mi', 'bun'],
  date: ['ca phe', 'cafe', 'nha hang', 'bbq', 'pizza', 'lau', 'nuong', 'dessert', 'kem']
};
export const moodNames = ['', 'sad', 'happy', 'broke', 'deadline', 'date', 'comfort', 'explore', 'surprise'];
const normalize = value => String(value || '').toLowerCase().normalize('NFD').replace(/\p{M}/gu, '').replaceAll('đ', 'd').replace(/[^a-z0-9]+/g, ' ').trim();
export function moodMatches(r, mood, saved = new Set()) {
  // Old clients retain their original rules; new Android UI exposes five moods.
  if (mood === 'comfort') return ['mi-quang', 'bun-ca'].includes(r.category.slug);
  if (mood === 'explore') return !saved.has(r.id);
  if (mood === 'broke') return Number.isFinite(r.minPrice) && r.minPrice < 30000;
  if (!words[mood]) return true;
  const text = ` ${normalize(`${r.name || ''} ${r.category.name || ''} ${r.category.slug || ''}`)} `;
  return words[mood].some(word => text.includes(` ${word} `));
}
