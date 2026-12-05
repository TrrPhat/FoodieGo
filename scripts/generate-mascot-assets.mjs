import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { execFile } from 'node:child_process';
import { promisify } from 'node:util';

const run = promisify(execFile);
const root = 'D:/FoodieGo';
const docsAssetDir = path.join(root, 'docs/assets/mascot');
const androidDrawableDir = path.join(root, 'app/src/main/res/drawable-nodpi');
const chromePath = [
  'C:/Program Files/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
].find(p => fs.existsSync(p));

if (!chromePath) throw new Error('Chrome/Edge executable not found for SVG rasterization');

fs.mkdirSync(docsAssetDir, { recursive: true });
fs.mkdirSync(androidDrawableDir, { recursive: true });

const INK = '#3A1F14';
const PIN_MAIN = '#FB6A18';
const PIN_DARK = '#E44820';
const PIN_LIGHT = '#FF9344';
const CREAM = '#FFFBF5';
const GOLD = '#F6B638';
const LEAF = '#65A30D';
const LEAF_LIGHT = '#84CC16';
const TEAL = '#178370';
const TEAL_SOFT = '#D9F4EE';
const PINK = '#FB7185';
const BLUE = '#2E86C1';
const BLUE_SOFT = '#E1F2FE';
const PLUM = '#7E496C';

function chefPinBase({
  bodyFilter = '',
  eyes = 'happy',
  mouth = 'lick',
  cheeks = true,
  hatTilt = -20,
  pinColor = PIN_MAIN,
  pinAccent = PIN_LIGHT,
  decorTop = '',
  decorSide = '',
  decorBadge = '',
  extraHead = ''
} = {}) {
  const eyeSvg = {
    happy: `
      <path d="M 188 266 Q 205 245 222 266" fill="none" stroke="${INK}" stroke-width="11" stroke-linecap="round"/>
      <path d="M 290 266 Q 307 245 324 266" fill="none" stroke="${INK}" stroke-width="11" stroke-linecap="round"/>`,
    wink: `
      <path d="M 188 264 Q 205 244 222 264" fill="none" stroke="${INK}" stroke-width="11" stroke-linecap="round"/>
      <circle cx="307" cy="259" r="11" fill="${INK}"/>
      <circle cx="311" cy="254" r="4" fill="#FFFFFF"/>`,
    sad: `
      <path d="M 185 249 Q 205 242 220 252" fill="none" stroke="${INK}" stroke-width="8" stroke-linecap="round"/>
      <path d="M 327 249 Q 307 242 292 252" fill="none" stroke="${INK}" stroke-width="8" stroke-linecap="round"/>
      <circle cx="206" cy="269" r="11" fill="${INK}"/>
      <circle cx="209" cy="264" r="4" fill="#FFFFFF"/>
      <circle cx="306" cy="269" r="11" fill="${INK}"/>
      <circle cx="309" cy="264" r="4" fill="#FFFFFF"/>
      <ellipse cx="182" cy="285" rx="5" ry="7" fill="#7DD3FC"/>`,
    focused: `
      <circle cx="206" cy="265" r="11.5" fill="${INK}"/>
      <circle cx="210" cy="260" r="4" fill="#FFFFFF"/>
      <circle cx="306" cy="265" r="11.5" fill="${INK}"/>
      <circle cx="310" cy="260" r="4" fill="#FFFFFF"/>
      <path d="M 188 244 L 222 251" stroke="${INK}" stroke-width="8" stroke-linecap="round"/>
      <path d="M 324 244 L 290 251" stroke="${INK}" stroke-width="8" stroke-linecap="round"/>`,
    love: `
      <path d="M 205 273 C 190 262 184 249 193 243 C 200 238 205 246 205 248 C 205 246 210 238 217 243 C 226 249 220 262 205 273 Z" fill="#F43F5E"/>
      <path d="M 307 273 C 292 262 286 249 295 243 C 302 238 307 246 307 248 C 307 246 312 238 319 243 C 328 249 322 262 307 273 Z" fill="#F43F5E"/>`,
    starry: `
      <path d="M 205 243 L 210 256 L 224 257 L 213 266 L 216 280 L 205 272 L 194 280 L 197 266 L 186 257 L 200 256 Z" fill="${GOLD}" stroke="${INK}" stroke-width="4" stroke-linejoin="round"/>
      <path d="M 307 243 L 312 256 L 326 257 L 315 266 L 318 280 L 307 272 L 296 280 L 299 266 L 288 257 L 302 256 Z" fill="${GOLD}" stroke="${INK}" stroke-width="4" stroke-linejoin="round"/>`
  }[eyes];

  const mouthSvg = {
    lick: `
      <path d="M 212 292 Q 256 336 300 292" fill="none" stroke="${INK}" stroke-width="10" stroke-linecap="round"/>
      <path d="M 271 307 Q 290 278 299 293 Q 302 315 277 315 Z" fill="${PINK}" stroke="${INK}" stroke-width="7" stroke-linejoin="round"/>`,
    gentle: `
      <path d="M 228 302 Q 256 314 284 302" fill="none" stroke="${INK}" stroke-width="9" stroke-linecap="round"/>`,
    openSmile: `
      <path d="M 215 292 Q 256 340 297 292 Z" fill="${INK}"/>
      <path d="M 232 309 Q 256 298 280 309 Q 256 325 232 309 Z" fill="${PINK}"/>`,
    determined: `
      <path d="M 222 302 Q 256 322 290 296" fill="none" stroke="${INK}" stroke-width="9" stroke-linecap="round"/>`
  }[mouth];

  const cheekSvg = cheeks ? `
    <ellipse cx="182" cy="291" rx="14" ry="8.5" fill="#FDBA74" opacity="0.72"/>
    <ellipse cx="330" cy="291" rx="14" ry="8.5" fill="#FDBA74" opacity="0.72"/>` : '';

  return `
    ${decorSide}
    <!-- Drop shadow -->
    <ellipse cx="256" cy="444" rx="88" ry="18" fill="#E6D9CB" opacity="0.72"/>
    <!-- Puffy Chef Hat -->
    <g transform="translate(245, 160) rotate(${hatTilt})">
      <path d="M -78 -10 C -112 -22 -114 -72 -74 -84 C -68 -122 -16 -130 8 -104 C 36 -128 88 -114 82 -74 C 114 -58 106 -14 70 -8 L 62 34 L -66 34 Z"
            fill="#FFFFFF" stroke="${pinColor}" stroke-width="12" stroke-linejoin="round" stroke-linecap="round"/>
      <path d="M -60 12 Q 0 -4 60 12" fill="none" stroke="${pinColor}" stroke-width="10" stroke-linecap="round"/>
      <path d="M -22 -74 Q -16 -52 -10 -34" fill="none" stroke="#FED7AA" stroke-width="7" stroke-linecap="round"/>
      <path d="M 24 -76 Q 20 -52 14 -34" fill="none" stroke="#FED7AA" stroke-width="7" stroke-linecap="round"/>
      ${extraHead}
    </g>
    ${decorTop}
    <!-- Map Pin Body -->
    <g ${bodyFilter}>
      <path d="M 256 146 C 174 146 112 208 112 287 C 112 359 208 424 246 442 C 252 445 260 445 266 442 C 304 424 400 359 400 287 C 400 208 338 146 256 146 Z"
            fill="${pinColor}"/>
      <path d="M 142 260 C 148 202 194 166 252 162" fill="none" stroke="${pinAccent}" stroke-width="10" stroke-linecap="round" opacity="0.65"/>
      <!-- Inner Face -->
      <circle cx="256" cy="276" r="102" fill="#FFFFFF"/>
      <circle cx="256" cy="276" r="97" fill="none" stroke="#FFF4EB" stroke-width="4"/>
      ${cheekSvg}
      ${eyeSvg}
      ${mouthSvg}
    </g>
    ${decorBadge}
  `;
}

function wrapSvg(content, width = 512, height = 512) {
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${width} ${height}" width="${width}" height="${height}">${content}</svg>`;
}

const assets = {
  // 1. Clean transparent-background brand logo (Chef Pin + FoodieGo wordmark)
  chef_pin_logo_clean: wrapSvg(`
    <g transform="translate(0, -18) scale(0.84) translate(48, 0)">
      ${chefPinBase({
        eyes: 'happy',
        mouth: 'lick',
        hatTilt: -20,
        decorSide: `
          <rect x="44" y="238" width="54" height="12" rx="6" fill="${PIN_MAIN}"/>
          <rect x="24" y="262" width="66" height="12" rx="6" fill="${PIN_MAIN}"/>
          <rect x="52" y="286" width="42" height="12" rx="6" fill="${PIN_MAIN}"/>`
      })}
    </g>
    <g transform="translate(0, 6)">
      <text x="68" y="446" font-family="Arial Rounded MT Bold, Nunito, Segoe UI, sans-serif" font-weight="900" font-size="84" letter-spacing="-2" fill="${INK}">Foodie</text>
      <text x="330" y="446" font-family="Arial Rounded MT Bold, Nunito, Segoe UI, sans-serif" font-weight="900" font-size="84" letter-spacing="-2" fill="${PIN_MAIN}">Go</text>
      <!-- Green basil leaf over 'i' -->
      <path d="M 278 386 C 276 362 298 352 312 364 C 314 382 294 392 278 386 Z" fill="${LEAF}"/>
      <path d="M 282 384 Q 294 373 305 367" fill="none" stroke="#D9F99D" stroke-width="3" stroke-linecap="round"/>
      <!-- Smile arc under wordmark -->
      <path d="M 164 466 Q 256 496 346 466" fill="none" stroke="${PIN_MAIN}" stroke-width="10" stroke-linecap="round"/>
      <!-- Speed lines next to Go -->
      <rect x="448" y="408" width="24" height="8" rx="4" fill="${PIN_MAIN}"/>
      <rect x="452" y="424" width="32" height="8" rx="4" fill="${PIN_MAIN}"/>
      <rect x="448" y="440" width="20" height="8" rx="4" fill="${PIN_MAIN}"/>
    </g>
  `),

  // 2. Mascot Happy (default & Vui mood)
  chef_pin_happy: wrapSvg(chefPinBase({
    eyes: 'happy',
    mouth: 'lick',
    hatTilt: -18,
    decorTop: `
      <path d="M 416 142 L 424 162 L 444 170 L 424 178 L 416 198 L 408 178 L 388 170 L 408 162 Z" fill="${GOLD}"/>
      <circle cx="96" cy="186" r="10" fill="${GOLD}"/>
      <circle cx="428" cy="252" r="8" fill="${LEAF_LIGHT}"/>`,
    decorSide: `
      <rect x="52" y="252" width="44" height="12" rx="6" fill="${PIN_LIGHT}"/>
      <rect x="34" y="276" width="54" height="12" rx="6" fill="${PIN_MAIN}"/>`
  })),

  // 3. Mascot Sad (Buồn mood — comforting warm noodle bowl)
  chef_pin_sad: wrapSvg(chefPinBase({
    eyes: 'sad',
    mouth: 'gentle',
    hatTilt: -12,
    pinColor: '#E57A44',
    pinAccent: '#FDBA74',
    decorBadge: `
      <g transform="translate(332, 304)">
        <path d="M 46 8 Q 36 -8 48 -24" fill="none" stroke="#94A3B8" stroke-width="6" stroke-linecap="round"/>
        <path d="M 76 6 Q 66 -12 78 -28" fill="none" stroke="#94A3B8" stroke-width="6" stroke-linecap="round"/>
        <path d="M 10 38 H 126 C 126 78 96 98 68 98 C 40 98 10 78 10 38 Z" fill="#FFFFFF" stroke="${INK}" stroke-width="8" stroke-linejoin="round"/>
        <path d="M 18 38 H 118 C 118 48 96 54 68 54 C 40 54 18 48 18 38 Z" fill="#FDE68A"/>
        <rect x="44" y="98" width="48" height="10" rx="5" fill="${INK}"/>
        <line x1="94" y1="6" x2="54" y2="42" stroke="${PIN_MAIN}" stroke-width="7" stroke-linecap="round"/>
        <line x1="112" y1="12" x2="66" y2="42" stroke="${PIN_MAIN}" stroke-width="7" stroke-linecap="round"/>
      </g>`
  })),

  // 4. Mascot Broke (Hết tiền mood — cute <30k coin badge & determined grin)
  chef_pin_broke: wrapSvg(chefPinBase({
    eyes: 'wink',
    mouth: 'determined',
    hatTilt: -16,
    pinColor: '#E97724',
    decorBadge: `
      <g transform="translate(316, 304)">
        <circle cx="72" cy="72" r="56" fill="${GOLD}" stroke="${INK}" stroke-width="8"/>
        <circle cx="72" cy="72" r="44" fill="#FDE68A"/>
        <text x="72" y="84" text-anchor="middle" font-family="Arial Rounded MT Bold, Segoe UI, sans-serif" font-weight="900" font-size="34" fill="${INK}">&lt;30k</text>
      </g>`
  })),

  // 5. Mascot Deadline (energetic headband + iced phin coffee)
  chef_pin_deadline: wrapSvg(chefPinBase({
    eyes: 'focused',
    mouth: 'determined',
    hatTilt: -22,
    extraHead: `
      <rect x="-66" y="4" width="132" height="22" rx="8" fill="${TEAL}" stroke="${INK}" stroke-width="6"/>`,
    decorTop: `
      <path d="M 392 128 L 368 176 L 392 176 L 376 220 L 424 164 L 398 164 Z" fill="${GOLD}" stroke="${INK}" stroke-width="6" stroke-linejoin="round"/>`,
    decorBadge: `
      <g transform="translate(324, 306)">
        <path d="M 28 38 L 96 38 L 86 116 L 38 116 Z" fill="#C27D48" stroke="${INK}" stroke-width="8" stroke-linejoin="round"/>
        <path d="M 33 66 L 91 66 L 86 116 L 38 116 Z" fill="#6F4E37"/>
        <rect x="44" y="44" width="18" height="18" rx="4" fill="#E0F2FE"/>
        <rect x="64" y="48" width="16" height="16" rx="4" fill="#E0F2FE"/>
        <line x1="74" y1="6" x2="62" y2="54" stroke="${TEAL}" stroke-width="8" stroke-linecap="round"/>
      </g>`
  })),

  // 6. Mascot Date (Hẹn hò mood — heart eyes, blush, bow tie & floating hearts)
  chef_pin_date: wrapSvg(chefPinBase({
    eyes: 'love',
    mouth: 'openSmile',
    hatTilt: -14,
    pinColor: '#EE5253',
    pinAccent: '#FF9F9F',
    decorTop: `
      <path d="M 96 176 C 78 162 72 146 82 138 C 90 132 96 142 96 146 C 96 142 102 132 110 138 C 120 146 114 162 96 176 Z" fill="${PINK}"/>
      <path d="M 412 162 C 392 146 384 128 396 118 C 406 110 412 122 412 126 C 412 122 418 110 428 118 C 440 128 432 146 412 162 Z" fill="${PINK}"/>`,
    decorBadge: `
      <g transform="translate(256, 392)">
        <path d="M 0 0 L -34 -18 L -34 18 Z" fill="${PLUM}" stroke="${INK}" stroke-width="6" stroke-linejoin="round"/>
        <path d="M 0 0 L 34 -18 L 34 18 Z" fill="${PLUM}" stroke="${INK}" stroke-width="6" stroke-linejoin="round"/>
        <circle cx="0" cy="0" r="10" fill="#FDE68A" stroke="${INK}" stroke-width="6"/>
      </g>`
  })),

  // 7. Mascot Celebrate (Roulette Winner & Passport Milestone)
  chef_pin_celebrate: wrapSvg(chefPinBase({
    eyes: 'starry',
    mouth: 'openSmile',
    hatTilt: -22,
    decorTop: `
      <circle cx="88" cy="150" r="11" fill="${GOLD}"/>
      <circle cx="426" cy="144" r="12" fill="${PINK}"/>
      <rect x="114" y="96" width="18" height="10" rx="5" transform="rotate(-25 114 96)" fill="${TEAL}"/>
      <rect x="382" y="102" width="18" height="10" rx="5" transform="rotate(30 382 102)" fill="${BLUE}"/>
      <path d="M 74 220 Q 94 200 106 230" fill="none" stroke="${PLUM}" stroke-width="8" stroke-linecap="round"/>
      <path d="M 432 216 Q 416 198 404 228" fill="none" stroke="${GOLD}" stroke-width="8" stroke-linecap="round"/>`
  })),

  // --- FOOD CATEGORY STICKERS ---
  sticker_mi_quang: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#FFF4DC"/>
    <!-- Crispy rice cracker -->
    <ellipse cx="328" cy="184" rx="54" ry="48" fill="#FDE68A" stroke="${INK}" stroke-width="9"/>
    <circle cx="314" cy="176" r="4" fill="${INK}"/><circle cx="340" cy="168" r="4" fill="${INK}"/><circle cx="336" cy="194" r="4" fill="${INK}"/>
    <!-- Bowl -->
    <path d="M 96 244 H 416 C 416 356 346 408 256 408 C 166 408 96 356 96 244 Z" fill="#FFFFFF" stroke="${INK}" stroke-width="11" stroke-linejoin="round"/>
    <path d="M 116 254 Q 256 306 396 254" fill="none" stroke="${TEAL}" stroke-width="10" stroke-linecap="round"/>
    <!-- Turmeric noodles -->
    <ellipse cx="256" cy="240" rx="146" ry="42" fill="${GOLD}" stroke="${INK}" stroke-width="9"/>
    <path d="M 148 238 Q 204 214 256 238 Q 308 260 364 236" fill="none" stroke="#D97706" stroke-width="8" stroke-linecap="round"/>
    <!-- Shrimp + egg + herbs -->
    <path d="M 178 236 C 172 204 216 196 232 222 C 216 226 198 232 178 236 Z" fill="${PIN_MAIN}" stroke="${INK}" stroke-width="7" stroke-linejoin="round"/>
    <ellipse cx="288" cy="222" rx="28" ry="20" fill="#FFFFFF" stroke="${INK}" stroke-width="7"/>
    <circle cx="288" cy="222" r="11" fill="#F59E0B"/>
    <path d="M 224 216 Q 238 188 260 208 Q 240 228 224 216 Z" fill="${LEAF}" stroke="${INK}" stroke-width="6"/>
    <!-- Chopsticks -->
    <line x1="178" y1="112" x2="296" y2="226" stroke="${PIN_DARK}" stroke-width="10" stroke-linecap="round"/>
    <line x1="214" y1="102" x2="318" y2="220" stroke="${PIN_DARK}" stroke-width="10" stroke-linecap="round"/>
    <rect x="184" y="408" width="144" height="16" rx="8" fill="${INK}"/>
  `),

  sticker_banh_xeo: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#FFEFE3"/>
    <!-- Plate -->
    <ellipse cx="256" cy="296" rx="184" ry="104" fill="#FFFFFF" stroke="${INK}" stroke-width="11"/>
    <ellipse cx="256" cy="296" rx="152" ry="82" fill="#FFF9EF" stroke="#E5D5C3" stroke-width="5"/>
    <!-- Fresh lettuce leaves -->
    <circle cx="170" cy="260" r="44" fill="${LEAF_LIGHT}" stroke="${INK}" stroke-width="8"/>
    <circle cx="212" cy="236" r="38" fill="${LEAF}" stroke="${INK}" stroke-width="8"/>
    <!-- Crispy golden folded crepe -->
    <path d="M 152 288 C 166 196 346 196 368 292 C 304 340 202 336 152 288 Z" fill="#FACC15" stroke="${INK}" stroke-width="10" stroke-linejoin="round"/>
    <path d="M 178 278 Q 256 234 342 276" fill="none" stroke="#CA8A04" stroke-width="8" stroke-linecap="round"/>
    <circle cx="232" cy="248" r="10" fill="${PIN_MAIN}"/>
    <circle cx="288" cy="252" r="9" fill="${PIN_MAIN}"/>
    <!-- Dipping bowl -->
    <circle cx="352" cy="330" r="40" fill="#FFFFFF" stroke="${INK}" stroke-width="8"/>
    <circle cx="352" cy="330" r="27" fill="#EA580C"/>
    <circle cx="346" cy="326" r="5" fill="#FDE047"/>
  `),

  sticker_bun_ca: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="${TEAL_SOFT}"/>
    <!-- Steam -->
    <path d="M 208 158 Q 194 134 210 112" fill="none" stroke="#FFFFFF" stroke-width="10" stroke-linecap="round"/>
    <path d="M 256 148 Q 242 122 258 98" fill="none" stroke="#FFFFFF" stroke-width="10" stroke-linecap="round"/>
    <path d="M 304 158 Q 290 134 306 112" fill="none" stroke="#FFFFFF" stroke-width="10" stroke-linecap="round"/>
    <!-- Soup bowl -->
    <path d="M 96 244 H 416 C 416 356 346 408 256 408 C 166 408 96 356 96 244 Z" fill="#FFFFFF" stroke="${INK}" stroke-width="11" stroke-linejoin="round"/>
    <ellipse cx="256" cy="242" rx="146" ry="42" fill="#FB923C" stroke="${INK}" stroke-width="9"/>
    <!-- Fishcake slices + tomato + herbs -->
    <ellipse cx="204" cy="238" rx="36" ry="20" fill="#FDE68A" stroke="${INK}" stroke-width="7"/>
    <ellipse cx="282" cy="244" rx="34" ry="18" fill="#FDE68A" stroke="${INK}" stroke-width="7"/>
    <circle cx="322" cy="224" r="20" fill="#EF4444" stroke="${INK}" stroke-width="7"/>
    <path d="M 238 220 Q 254 196 270 218 Z" fill="${LEAF}" stroke="${INK}" stroke-width="6"/>
    <rect x="184" y="408" width="144" height="16" rx="8" fill="${INK}"/>
  `),

  sticker_ca_phe: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#F3EAE2"/>
    <!-- Glass of ca phe sua da -->
    <path d="M 164 176 H 348 L 326 404 H 186 Z" fill="#FFFFFF" stroke="${INK}" stroke-width="11" stroke-linejoin="round"/>
    <!-- Coffee & condensed milk gradient layers -->
    <path d="M 176 238 H 336 L 326 354 H 186 Z" fill="#7C4A2D"/>
    <path d="M 186 354 H 326 L 321 394 H 191 Z" fill="#FDE6C4"/>
    <!-- Ice cubes -->
    <rect x="200" y="202" width="46" height="44" rx="10" transform="rotate(-10 200 202)" fill="#E0F2FE" stroke="${INK}" stroke-width="7"/>
    <rect x="256" y="196" width="48" height="46" rx="10" transform="rotate(12 256 196)" fill="#BAE6FD" stroke="${INK}" stroke-width="7"/>
    <!-- Phin filter lid on top -->
    <rect x="148" y="156" width="216" height="22" rx="10" fill="#94A3B8" stroke="${INK}" stroke-width="8"/>
    <rect x="186" y="106" width="140" height="50" rx="8" fill="#CBD5E1" stroke="${INK}" stroke-width="8"/>
    <path d="M 176 106 H 336" stroke="${INK}" stroke-width="10" stroke-linecap="round"/>
    <circle cx="256" cy="92" r="12" fill="#94A3B8" stroke="${INK}" stroke-width="7"/>
  `),

  sticker_banh_mi: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#FEF3C7"/>
    <g transform="rotate(-16 256 256)">
      <!-- Baguette body -->
      <path d="M 88 262 C 88 188 168 158 256 158 C 344 158 424 188 424 262 C 424 314 352 344 256 344 C 160 344 88 314 88 262 Z"
            fill="#F59E0B" stroke="${INK}" stroke-width="11"/>
      <!-- Crust cuts -->
      <path d="M 164 186 Q 192 204 206 232" fill="none" stroke="#B45309" stroke-width="9" stroke-linecap="round"/>
      <path d="M 244 180 Q 272 198 286 226" fill="none" stroke="#B45309" stroke-width="9" stroke-linecap="round"/>
      <path d="M 322 188 Q 346 206 358 232" fill="none" stroke="#B45309" stroke-width="9" stroke-linecap="round"/>
      <!-- Filling peeking out -->
      <path d="M 118 272 Q 168 250 220 272 Q 268 250 318 272 Q 362 252 394 272" fill="none" stroke="${LEAF_LIGHT}" stroke-width="16" stroke-linecap="round"/>
      <circle cx="192" cy="282" r="16" fill="#EF4444" stroke="${INK}" stroke-width="6"/>
      <circle cx="304" cy="282" r="16" fill="#EF4444" stroke="${INK}" stroke-width="6"/>
    </g>
  `),

  sticker_bun_bo_hue: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#FFE4E6"/>
    <path d="M 96 248 H 416 C 416 360 346 410 256 410 C 166 410 96 360 96 248 Z" fill="#FFFFFF" stroke="${INK}" stroke-width="11"/>
    <ellipse cx="256" cy="246" rx="146" ry="42" fill="#EA580C" stroke="${INK}" stroke-width="9"/>
    <ellipse cx="210" cy="242" rx="34" ry="20" fill="#B45309" stroke="${INK}" stroke-width="7"/>
    <ellipse cx="292" cy="244" rx="32" ry="18" fill="#FCA5A5" stroke="${INK}" stroke-width="7"/>
    <circle cx="252" cy="222" r="14" fill="${LEAF}" stroke="${INK}" stroke-width="6"/>
    <path d="M 328 194 Q 348 164 374 176 Q 354 208 328 194 Z" fill="#EF4444" stroke="${INK}" stroke-width="6"/>
    <rect x="184" y="410" width="144" height="16" rx="8" fill="${INK}"/>
  `),

  sticker_mon_chay: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#ECFDF5"/>
    <path d="M 104 252 H 408 C 408 358 342 406 256 406 C 170 406 104 358 104 252 Z" fill="#FFFFFF" stroke="${INK}" stroke-width="11"/>
    <path d="M 148 250 C 148 190 218 162 256 196 C 294 162 364 190 364 250 Z" fill="${LEAF_LIGHT}" stroke="${INK}" stroke-width="9" stroke-linejoin="round"/>
    <circle cx="204" cy="232" r="20" fill="#FDBA74" stroke="${INK}" stroke-width="7"/>
    <circle cx="304" cy="232" r="20" fill="#F87171" stroke="${INK}" stroke-width="7"/>
    <path d="M 256 130 C 228 158 232 198 256 212 C 280 198 284 158 256 130 Z" fill="${TEAL}" stroke="${INK}" stroke-width="7"/>
    <rect x="184" y="406" width="144" height="16" rx="8" fill="${INK}"/>
  `),

  sticker_nha_hang: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#F7ECF3"/>
    <!-- Cloche dome -->
    <circle cx="256" cy="148" r="20" fill="${GOLD}" stroke="${INK}" stroke-width="9"/>
    <path d="M 112 318 C 112 214 176 168 256 168 C 336 168 400 214 400 318 Z" fill="#FFFFFF" stroke="${INK}" stroke-width="11" stroke-linejoin="round"/>
    <path d="M 152 268 C 160 222 194 196 232 190" fill="none" stroke="#E2E8F0" stroke-width="11" stroke-linecap="round"/>
    <!-- Platter base -->
    <rect x="86" y="318" width="340" height="28" rx="14" fill="${PLUM}" stroke="${INK}" stroke-width="10"/>
    <path d="M 358 144 L 364 160 L 380 166 L 364 172 L 358 188 L 352 172 L 336 166 L 352 160 Z" fill="${GOLD}"/>
  `),

  sticker_do_an_nhanh: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#FFEFE9"/>
    <!-- Burger -->
    <path d="M 116 234 C 116 144 396 144 396 234 Z" fill="#F59E0B" stroke="${INK}" stroke-width="11" stroke-linejoin="round"/>
    <circle cx="196" cy="186" r="6" fill="#FEF3C7"/><circle cx="256" cy="176" r="6" fill="#FEF3C7"/><circle cx="314" cy="188" r="6" fill="#FEF3C7"/>
    <path d="M 106 254 Q 156 234 206 254 Q 256 234 306 254 Q 356 234 406 254" fill="none" stroke="${LEAF_LIGHT}" stroke-width="18" stroke-linecap="round"/>
    <rect x="114" y="268" width="284" height="38" rx="18" fill="#78350F" stroke="${INK}" stroke-width="10"/>
    <path d="M 184 268 L 220 302 L 256 268 Z" fill="#FACC15" stroke="${INK}" stroke-width="6" stroke-linejoin="round"/>
    <path d="M 122 308 H 390 C 390 356 350 374 256 374 C 162 374 122 356 122 308 Z" fill="#F59E0B" stroke="${INK}" stroke-width="11" stroke-linejoin="round"/>
  `),

  sticker_khu_am_thuc: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#FFF7ED"/>
    <!-- Lantern + skewers -->
    <rect x="228" y="88" width="56" height="18" rx="6" fill="${INK}"/>
    <ellipse cx="256" cy="196" rx="84" ry="96" fill="${PIN_MAIN}" stroke="${INK}" stroke-width="11"/>
    <ellipse cx="256" cy="196" rx="44" ry="96" fill="none" stroke="#FED7AA" stroke-width="8"/>
    <rect x="228" y="286" width="56" height="18" rx="6" fill="${INK}"/>
    <!-- Skewers crossed below -->
    <g transform="translate(0, 44)">
      <line x1="150" y1="364" x2="236" y2="294" stroke="${INK}" stroke-width="9" stroke-linecap="round"/>
      <circle cx="190" cy="332" r="18" fill="${GOLD}" stroke="${INK}" stroke-width="7"/>
      <circle cx="222" cy="306" r="18" fill="#EF4444" stroke="${INK}" stroke-width="7"/>
      <line x1="362" y1="364" x2="276" y2="294" stroke="${INK}" stroke-width="9" stroke-linecap="round"/>
      <circle cx="322" cy="332" r="18" fill="${LEAF_LIGHT}" stroke="${INK}" stroke-width="7"/>
      <circle cx="290" cy="306" r="18" fill="${GOLD}" stroke="${INK}" stroke-width="7"/>
    </g>
  `),

  sticker_kem_trang_mieng: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#FCE7F3"/>
    <!-- Ice cream scoops & cone -->
    <circle cx="212" cy="204" r="56" fill="#F9A8D4" stroke="${INK}" stroke-width="10"/>
    <circle cx="300" cy="204" r="56" fill="#A7F3D0" stroke="${INK}" stroke-width="10"/>
    <circle cx="256" cy="154" r="58" fill="#FDE68A" stroke="${INK}" stroke-width="10"/>
    <circle cx="256" cy="96" r="18" fill="#EF4444" stroke="${INK}" stroke-width="7"/>
    <path d="M 164 238 H 348 L 256 426 Z" fill="#F59E0B" stroke="${INK}" stroke-width="11" stroke-linejoin="round"/>
    <line x1="204" y1="268" x2="288" y2="352" stroke="#B45309" stroke-width="7" stroke-linecap="round"/>
    <line x1="308" y1="268" x2="224" y2="352" stroke="#B45309" stroke-width="7" stroke-linecap="round"/>
  `),

  sticker_bar_pub: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="${BLUE_SOFT}"/>
    <!-- Mocktail / drink glass with citrus slice -->
    <circle cx="342" cy="166" r="44" fill="${GOLD}" stroke="${INK}" stroke-width="9"/>
    <circle cx="342" cy="166" r="30" fill="#FEF08A"/>
    <path d="M 144 166 H 368 L 256 294 Z" fill="#FFFFFF" stroke="${INK}" stroke-width="11" stroke-linejoin="round"/>
    <path d="M 172 198 H 340 L 256 294 Z" fill="#38BDF8"/>
    <line x1="256" y1="294" x2="256" y2="394" stroke="${INK}" stroke-width="11" stroke-linecap="round"/>
    <line x1="192" y1="394" x2="320" y2="394" stroke="${INK}" stroke-width="12" stroke-linecap="round"/>
    <line x1="286" y1="108" x2="246" y2="230" stroke="${PIN_MAIN}" stroke-width="10" stroke-linecap="round"/>
  `),

  sticker_tiem_banh: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#FEF2F2"/>
    <!-- Croissant / pastry -->
    <path d="M 110 296 C 110 202 184 156 256 156 C 328 156 402 202 402 296 C 392 328 346 332 326 306 C 304 336 208 336 186 306 C 166 332 120 328 110 296 Z"
          fill="#F59E0B" stroke="${INK}" stroke-width="11" stroke-linejoin="round"/>
    <path d="M 192 178 Q 204 246 186 304" fill="none" stroke="${INK}" stroke-width="8" stroke-linecap="round"/>
    <path d="M 320 178 Q 308 246 326 304" fill="none" stroke="${INK}" stroke-width="8" stroke-linecap="round"/>
    <path d="M 256 160 V 324" fill="none" stroke="${INK}" stroke-width="8" stroke-linecap="round"/>
    <path d="M 218 124 L 224 136 L 236 142 L 224 148 L 218 160 L 212 148 L 200 142 L 212 136 Z" fill="${GOLD}"/>
  `),

  sticker_default_food: wrapSvg(`
    <circle cx="256" cy="256" r="218" fill="#F6EFE6"/>
    <path d="M 104 246 H 408 C 408 356 340 404 256 404 C 172 404 104 356 104 246 Z" fill="#FFFFFF" stroke="${INK}" stroke-width="11"/>
    <path d="M 140 244 C 146 184 366 184 372 244 Z" fill="${GOLD}" stroke="${INK}" stroke-width="9"/>
    <line x1="176" y1="116" x2="294" y2="232" stroke="${PIN_MAIN}" stroke-width="11" stroke-linecap="round"/>
    <line x1="214" y1="106" x2="322" y2="224" stroke="${PIN_MAIN}" stroke-width="11" stroke-linecap="round"/>
    <rect x="184" y="404" width="144" height="16" rx="8" fill="${INK}"/>
  `)
};

// Write all SVG files
for (const [name, svg] of Object.entries(assets)) {
  fs.writeFileSync(path.join(docsAssetDir, `${name}.svg`), svg, 'utf8');
}

// Rasterize all SVGs to transparent 512x512 PNGs via headless Chrome Canvas + local HTTP server
const entries = Object.entries(assets);
let doneResolve;
const done = new Promise(resolve => { doneResolve = resolve; });

const html = `<!doctype html><html><body style="margin:0;background:transparent">
<script>
const ITEMS = ${JSON.stringify(entries)};
async function renderAll() {
  for (const [name, svg] of ITEMS) {
    const img = new Image();
    const blob = new Blob([svg], { type: 'image/svg+xml;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    await new Promise((res, rej) => { img.onload = res; img.onerror = rej; img.src = url; });
    const canvas = document.createElement('canvas');
    canvas.width = 512;
    canvas.height = 512;
    const ctx = canvas.getContext('2d');
    ctx.clearRect(0, 0, 512, 512);
    ctx.drawImage(img, 0, 0, 512, 512);
    URL.revokeObjectURL(url);
    const dataUrl = canvas.toDataURL('image/png');
    await fetch('/save/' + name, { method: 'POST', body: dataUrl });
  }
  await fetch('/finish', { method: 'POST' });
}
renderAll().catch(err => fetch('/error', { method: 'POST', body: String(err) }));
</script></body></html>`;

const server = http.createServer(async (req, res) => {
  if (req.method === 'GET' && req.url === '/') {
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    res.end(html);
    return;
  }
  const chunks = [];
  for await (const c of req) chunks.push(c);
  const body = Buffer.concat(chunks).toString('utf8');
  if (req.method === 'POST' && req.url.startsWith('/save/')) {
    const name = req.url.slice('/save/'.length).replace(/[^a-z0-9_]/g, '');
    const b64 = body.replace(/^data:image\/png;base64,/, '');
    const buf = Buffer.from(b64, 'base64');
    fs.writeFileSync(path.join(docsAssetDir, `${name}.png`), buf);
    fs.writeFileSync(path.join(androidDrawableDir, `${name}.png`), buf);
    res.writeHead(200); res.end('ok');
    return;
  }
  if (req.method === 'POST' && req.url === '/finish') {
    res.writeHead(200); res.end('done');
    doneResolve();
    return;
  }
  if (req.method === 'POST' && req.url === '/error') {
    res.writeHead(500); res.end('err');
    throw new Error(body);
  }
  res.writeHead(404); res.end();
});

await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
const { port } = server.address();
const tmpProfile = fs.mkdtempSync('D:/FoodieGo/.tmp-chrome-');
try {
  await Promise.all([
    done,
    run(chromePath, [
      '--headless=new',
      '--disable-gpu',
      '--no-sandbox',
      `--user-data-dir=${tmpProfile}`,
      '--virtual-time-budget=15000',
      `http://127.0.0.1:${port}/`
    ], { timeout: 30000 }).catch(() => {})
  ]);
  console.log(`Generated ${entries.length} SVGs and PNGs in ${docsAssetDir} and ${androidDrawableDir}`);
} finally {
  server.close();
  fs.rmSync(tmpProfile, { recursive: true, force: true });
}
