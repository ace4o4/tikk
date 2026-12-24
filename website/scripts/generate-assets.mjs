import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import QRCode from 'qrcode';
import sharp from 'sharp';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const rootDir = path.resolve(__dirname, '..');
const publicDir = path.join(rootDir, 'public');
const screenshotsOutDir = path.join(publicDir, 'screenshots');
const userScreenshotsDir = path.join(rootDir, 'assets', 'screenshots');
const userSignaturePath = path.join(rootDir, 'assets', 'signature.svg');

fs.mkdirSync(publicDir, { recursive: true });
fs.mkdirSync(screenshotsOutDir, { recursive: true });
fs.mkdirSync(userScreenshotsDir, { recursive: true });

// 1. Copy signature.svg to public/signature.svg
const androidSig = path.resolve(rootDir, '..', 'app', 'src', 'main', 'assets', 'signature.svg');
if (!fs.existsSync(userSignaturePath) && fs.existsSync(androidSig)) {
  fs.copyFileSync(androidSig, userSignaturePath);
}
if (fs.existsSync(userSignaturePath)) {
  fs.copyFileSync(userSignaturePath, path.join(publicDir, 'signature.svg'));
}

// 2. Generate styled high-contrast QR code SVG (errorCorrectionLevel H, rounded modules, accent finders, center Tikk icon)
const downloadUrl = 'https://github.com/ace4o4/tikk/releases';
const qr = QRCode.create(downloadUrl, { errorCorrectionLevel: 'H' });
const size = qr.modules.size;
const quiet = 2; // 16px quiet zone at 8px/module
const cell = 8;
const total = (size + quiet * 2) * cell;
const isFinder = (r, c) =>
  (r < 7 && c < 7) || (r < 7 && c >= size - 7) || (r >= size - 7 && c < 7);
const centerStart = Math.floor(size * 0.38);
const centerEnd = Math.ceil(size * 0.62);
const inCenter = (r, c) => r >= centerStart && r <= centerEnd && c >= centerStart && c <= centerEnd;

let modulesSvg = '';
for (let r = 0; r < size; r++) {
  for (let c = 0; c < size; c++) {
    if (!qr.modules.get(r, c) || inCenter(r, c)) continue;
    const x = (c + quiet) * cell;
    const y = (r + quiet) * cell;
    const fill = isFinder(r, c) ? '#5B7CFF' : '#111113';
    modulesSvg += `<rect x="${x}" y="${y}" width="${cell - 0.6}" height="${cell - 0.6}" rx="2.4" fill="${fill}"/>`;
  }
}
const cSize = (centerEnd - centerStart + 1) * cell;
const cPos = (centerStart + quiet) * cell;
const qrSvg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${total} ${total}">
  <rect width="${total}" height="${total}" rx="18" fill="#FFFFFF"/>
  ${modulesSvg}
  <g transform="translate(${cPos}, ${cPos})">
    <rect width="${cSize}" height="${cSize}" rx="${cSize * 0.28}" fill="#5B7CFF"/>
    <path d="M${cSize * 0.28} ${cSize * 0.52} L${cSize * 0.44} ${cSize * 0.68} L${cSize * 0.74} ${cSize * 0.34}" fill="none" stroke="#FFFFFF" stroke-width="${cSize * 0.11}" stroke-linecap="round" stroke-linejoin="round"/>
  </g>
</svg>`;
fs.writeFileSync(path.join(publicDir, 'qr-download.svg'), qrSvg, 'utf8');

// 3. Favicon SVG + PNGs from Bloop adaptive icon
const faviconSvg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="#8AA8FF"/>
      <stop offset="100%" stop-color="#C9B8FF"/>
    </linearGradient>
    <radialGradient id="clay" cx="35%" cy="30%" r="70%">
      <stop offset="0%" stop-color="#B8CCFF"/>
      <stop offset="55%" stop-color="#8FB0FF"/>
      <stop offset="100%" stop-color="#6F8FF5"/>
    </radialGradient>
  </defs>
  <rect width="108" height="108" rx="26" fill="url(#bg)"/>
  <path d="M54 22 C73 22 83 36 83 56 C83 72 78 82 69 84 C63 85 59 80 54 80 C49 80 45 85 39 84 C30 82 25 72 25 56 C25 36 35 22 54 22 Z" fill="url(#clay)"/>
  <ellipse cx="42" cy="52" rx="4.2" ry="5.8" fill="#1F2433"/>
  <ellipse cx="66" cy="52" rx="4.2" ry="5.8" fill="#1F2433"/>
  <circle cx="40.5" cy="49.8" r="1.4" fill="#FFFFFF"/>
  <circle cx="64.5" cy="49.8" r="1.4" fill="#FFFFFF"/>
  <path d="M48 61 Q54 66 60 61" fill="none" stroke="#1F2433" stroke-width="2.6" stroke-linecap="round"/>
</svg>`;
fs.writeFileSync(path.join(publicDir, 'favicon.svg'), faviconSvg, 'utf8');
await sharp(Buffer.from(faviconSvg)).resize(32, 32).png().toFile(path.join(publicDir, 'favicon-32.png'));
await sharp(Buffer.from(faviconSvg)).resize(180, 180).png().toFile(path.join(publicDir, 'apple-touch-icon.png'));

// 4. Open Graph + Twitter card (1200x630)
const ogSvg = `<svg xmlns="http://www.w3.org/2000/svg" width="1200" height="630" viewBox="0 0 1200 630">
  <defs>
    <linearGradient id="ogBg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="#F6F8FF"/>
      <stop offset="55%" stop-color="#E7EEFF"/>
      <stop offset="100%" stop-color="#EDE6FF"/>
    </linearGradient>
    <radialGradient id="ogBloop" cx="35%" cy="30%" r="70%">
      <stop offset="0%" stop-color="#B8CCFF"/>
      <stop offset="55%" stop-color="#8FB0FF"/>
      <stop offset="100%" stop-color="#6F8FF5"/>
    </radialGradient>
  </defs>
  <rect width="1200" height="630" fill="url(#ogBg)"/>
  <circle cx="960" cy="140" r="220" fill="#CFE0FF" opacity="0.45"/>
  <circle cx="240" cy="520" r="240" fill="#E3DBFF" opacity="0.45"/>
  <text x="90" y="250" font-family="sans-serif" font-weight="800" font-size="136" fill="#111113" letter-spacing="-3">TIKK</text>
  <text x="94" y="320" font-family="sans-serif" font-weight="600" font-size="40" fill="#5B7CFF">One tick at a time.</text>
  <text x="94" y="385" font-family="sans-serif" font-size="26" fill="#4B4E5C">A calm Android to-do app with progress, streaks</text>
  <text x="94" y="422" font-family="sans-serif" font-size="26" fill="#4B4E5C">and a tiny friend named Bloop.</text>
  <rect x="94" y="472" width="290" height="58" rx="29" fill="#5B7CFF"/>
  <text x="239" y="509" text-anchor="middle" font-family="sans-serif" font-weight="600" font-size="22" fill="#FFFFFF">Download for Android</text>
  <g transform="translate(760, 120)">
    <rect x="0" y="0" width="280" height="430" rx="42" fill="#FFFFFF" stroke="#D5DDF5" stroke-width="4"/>
    <rect x="24" y="36" width="232" height="106" rx="22" fill="#EEF3FF"/>
    <text x="44" y="84" font-family="sans-serif" font-weight="800" font-size="42" fill="#111113">23</text>
    <text x="104" y="82" font-family="sans-serif" font-size="18" fill="#8E8E93">day streak</text>
    <rect x="44" y="106" width="192" height="10" rx="5" fill="#5B7CFF" opacity="0.25"/>
    <rect x="44" y="106" width="144" height="10" rx="5" fill="#5B7CFF"/>
    <text x="24" y="192" font-family="sans-serif" font-weight="800" font-size="34" fill="#5B7CFF">MONDAY</text>
    <rect x="24" y="212" width="232" height="46" rx="14" fill="#F6F8FF"/>
    <rect x="38" y="226" width="18" height="18" rx="5" fill="#5B7CFF"/>
    <text x="68" y="241" font-family="sans-serif" font-size="17" fill="#8E8E93">Morning pages</text>
    <rect x="24" y="270" width="232" height="46" rx="14" fill="#F6F8FF"/>
    <rect x="38" y="284" width="18" height="18" rx="5" fill="none" stroke="#C7C7CC" stroke-width="2"/>
    <text x="68" y="299" font-family="sans-serif" font-size="17" fill="#111113">Read 15 pages</text>
    <g transform="translate(155, 295)">
      <path d="M60 15 C84 15 96 32 96 56 C96 76 90 88 79 91 C71 92 66 86 60 86 C54 86 49 92 41 91 C30 88 24 76 24 56 C24 32 36 15 60 15 Z" fill="url(#ogBloop)"/>
      <ellipse cx="45" cy="52" rx="5" ry="7" fill="#1F2433"/>
      <ellipse cx="75" cy="52" rx="5" ry="7" fill="#1F2433"/>
      <path d="M52 63 Q60 69 68 63" fill="none" stroke="#1F2433" stroke-width="3" stroke-linecap="round"/>
    </g>
  </g>
</svg>`;
await sharp(Buffer.from(ogSvg)).png().toFile(path.join(publicDir, 'og-image.png'));

// 5. Screenshots: convert user-provided PNGs to WebP, or generate authentic Tikk UI screens
const bloopMiniSvg = (x, y, s = 1) => `<g transform="translate(${x},${y}) scale(${s})">
  <path d="M24 4 C34 4 39 11 39 21 C39 29 36 34 31 35 C28 35 26 33 24 33 C22 33 20 35 17 35 C12 34 9 29 9 21 C9 11 14 4 24 4 Z" fill="#8FB0FF"/>
  <ellipse cx="18" cy="19" rx="2" ry="2.8" fill="#1F2433"/>
  <ellipse cx="30" cy="19" rx="2" ry="2.8" fill="#1F2433"/>
  <path d="M21 24 Q24 26.5 27 24" fill="none" stroke="#1F2433" stroke-width="1.4" stroke-linecap="round"/>
</g>`;

const homeBase = (withIsland) => `<svg xmlns="http://www.w3.org/2000/svg" width="360" height="780" viewBox="0 0 360 780">
  <rect width="360" height="780" fill="#F6F8FF"/>
  <circle cx="300" cy="90" r="140" fill="#CFE0FF" opacity="0.55"/>
  <circle cx="60" cy="480" r="150" fill="#E3DBFF" opacity="0.45"/>
  <text x="24" y="64" font-family="sans-serif" font-size="14" fill="#686870">Good morning, <tspan fill="#111113" font-weight="600">Cyber Soulz</tspan></text>
  <rect x="24" y="80" width="128" height="26" rx="13" fill="#111113"/>
  <text x="88" y="97" text-anchor="middle" font-family="sans-serif" font-size="10" font-weight="700" fill="#FFFFFF">WEEK 52 · DEC 2026</text>
  <circle cx="318" cy="93" r="16" fill="#FFFFFF" stroke="#E5E5EA"/>
  <circle cx="318" cy="93" r="6" fill="none" stroke="#111113" stroke-width="1.5"/>

  <!-- Glass Streak Card -->
  <rect x="24" y="120" width="312" height="162" rx="26" fill="#FFFFFF" fill-opacity="0.78" stroke="#FFFFFF"/>
  <path d="M50 144 C54 150 60 154 60 162 A10 10 0 1 1 40 162 C40 156 44 152 47 148 Z" fill="#FF7A3D"/>
  <text x="68" y="170" font-family="sans-serif" font-weight="800" font-size="44" fill="#111113">23</text>
  <text x="122" y="166" font-family="sans-serif" font-size="13" fill="#686870">day streak</text>
  ${bloopMiniSvg(40, 184, 1.05)}
  <rect x="94" y="190" width="160" height="28" rx="14" fill="#FFFFFF" stroke="#E5E5EA"/>
  <text x="108" y="208" font-family="sans-serif" font-size="11" fill="#111113">23 days in a row!</text>
  <!-- 7 week flame circles -->
  <circle cx="50" cy="252" r="13" fill="#FF8E3C"/><circle cx="88" cy="252" r="13" fill="#FF8E3C"/>
  <circle cx="126" cy="252" r="13" fill="#FF8E3C"/><circle cx="164" cy="252" r="13" fill="#FF8E3C"/>
  <circle cx="202" cy="252" r="13" fill="none" stroke="#5B7CFF" stroke-width="2"/>
  <circle cx="240" cy="252" r="13" fill="none" stroke="#E5E5EA"/>
  <circle cx="278" cy="252" r="13" fill="none" stroke="#E5E5EA"/>

  <!-- Today Expanded -->
  <rect x="24" y="302" width="312" height="296" rx="24" fill="#FFFFFF" fill-opacity="0.72" stroke="#FFFFFF"/>
  <text x="42" y="344" font-family="sans-serif" font-weight="800" font-size="34" fill="#5B7CFF">MONDAY</text>
  <text x="42" y="364" font-family="sans-serif" font-size="12" fill="#686870">21 Dec 2026 · Today</text>
  <rect x="42" y="376" width="276" height="2" rx="1" fill="#E5E5EA"/>
  <rect x="42" y="376" width="196" height="2" rx="1" fill="#5B7CFF"/>

  <rect x="42" y="396" width="18" height="18" rx="5" fill="#5B7CFF"/>
  <path d="M46 405 L49.5 408.5 L55.5 402" fill="none" stroke="#FFF" stroke-width="2" stroke-linecap="round"/>
  <text x="72" y="410" font-family="sans-serif" font-size="15" fill="#8E8E93" text-decoration="line-through">Morning pages</text>

  <rect x="42" y="438" width="18" height="18" rx="5" fill="none" stroke="#C7C7CC" stroke-width="1.6"/>
  <text x="72" y="452" font-family="sans-serif" font-size="15" fill="#111113">Read 15 pages</text>

  <rect x="42" y="480" width="18" height="18" rx="5" fill="none" stroke="#C7C7CC" stroke-width="1.6"/>
  <text x="72" y="494" font-family="sans-serif" font-size="15" fill="#111113">Evening walk</text>

  <text x="42" y="542" font-family="sans-serif" font-size="14" fill="#8E8E93">Add a new task…</text>

  <!-- Floating Bottom Nav -->
  <rect x="24" y="694" width="246" height="54" rx="27" fill="#FFFFFF" fill-opacity="0.86" stroke="#FFFFFF"/>
  <rect x="30" y="700" width="60" height="42" rx="21" fill="#5B7CFF" fill-opacity="0.14"/>
  <text x="60" y="726" text-anchor="middle" font-family="sans-serif" font-size="11" font-weight="600" fill="#5B7CFF">Home</text>
  <text x="120" y="726" text-anchor="middle" font-family="sans-serif" font-size="11" fill="#8E8E93">Plans</text>
  <text x="178" y="726" text-anchor="middle" font-family="sans-serif" font-size="11" fill="#8E8E93">Stats</text>
  <text x="234" y="726" text-anchor="middle" font-family="sans-serif" font-size="11" fill="#8E8E93">Settings</text>
  <circle cx="308" cy="721" r="27" fill="#FFFFFF" fill-opacity="0.90"/>
  <path d="M308 712 V730 M299 721 H317" stroke="#111113" stroke-width="2" stroke-linecap="round"/>

  ${withIsland ? `
  <rect x="26" y="34" width="308" height="66" rx="20" fill="#EEF3FF" stroke="#FFFFFF"/>
  ${bloopMiniSvg(40, 46, 0.9)}
  <text x="92" y="60" font-family="sans-serif" font-size="13" font-weight="600" fill="#111113">Done: Read 15 pages</text>
  <rect x="92" y="72" width="144" height="8" rx="4" fill="#5B7CFF" fill-opacity="0.18"/>
  <rect x="92" y="72" width="108" height="8" rx="4" fill="#5B7CFF"/>
  <text x="244" y="80" font-family="sans-serif" font-size="11" fill="#686870">Today · 75%</text>
  ` : ''}
</svg>`;

const statsSvg = `<svg xmlns="http://www.w3.org/2000/svg" width="360" height="780" viewBox="0 0 360 780">
  <rect width="360" height="780" fill="#F6F8FF"/>
  <circle cx="290" cy="110" r="130" fill="#CFE0FF" opacity="0.5"/>
  <text x="24" y="92" font-family="sans-serif" font-weight="800" font-size="42" fill="#111113">STATS</text>
  <rect x="188" y="62" width="148" height="32" rx="16" fill="#FFFFFF"/>
  <rect x="192" y="66" width="46" height="24" rx="12" fill="#5B7CFF" fill-opacity="0.16"/>
  <text x="215" y="82" text-anchor="middle" font-family="sans-serif" font-size="11" font-weight="600" fill="#5B7CFF">Week</text>
  <text x="262" y="82" text-anchor="middle" font-family="sans-serif" font-size="11" fill="#686870">Month</text>
  <text x="310" y="82" text-anchor="middle" font-family="sans-serif" font-size="11" fill="#686870">Year</text>
  <rect x="24" y="120" width="312" height="128" rx="26" fill="#FFFFFF"/>
  <text x="46" y="182" font-family="sans-serif" font-weight="800" font-size="52" fill="#111113">23</text>
  <text x="46" y="206" font-family="sans-serif" font-size="13" fill="#686870">day streak</text>
  ${bloopMiniSvg(244, 146, 1.5)}
  <rect x="24" y="268" width="312" height="210" rx="24" fill="#FFFFFF"/>
  <text x="42" y="302" font-family="sans-serif" font-weight="600" font-size="15" fill="#111113">Tasks Done This Week</text>
  <rect x="46" y="350" width="22" height="90" rx="9" fill="#5B7CFF" fill-opacity="0.55"/>
  <rect x="86" y="330" width="22" height="110" rx="9" fill="#5B7CFF" fill-opacity="0.55"/>
  <rect x="126" y="368" width="22" height="72" rx="9" fill="#5B7CFF" fill-opacity="0.55"/>
  <rect x="166" y="320" width="22" height="120" rx="9" fill="#5B7CFF"/>
  <rect x="206" y="388" width="22" height="52" rx="9" fill="#E5E5EA"/>
  <rect x="246" y="388" width="22" height="52" rx="9" fill="#E5E5EA"/>
  <rect x="286" y="388" width="22" height="52" rx="9" fill="#E5E5EA"/>
</svg>`;

const plansSvg = `<svg xmlns="http://www.w3.org/2000/svg" width="360" height="780" viewBox="0 0 360 780">
  <rect width="360" height="780" fill="#F6F8FF"/>
  <circle cx="80" cy="110" r="130" fill="#E3DBFF" opacity="0.5"/>
  <text x="24" y="92" font-family="sans-serif" font-weight="800" font-size="42" fill="#111113">PLANS</text>
  <rect x="226" y="62" width="110" height="36" rx="18" fill="#FFFFFF"/>
  <text x="281" y="85" text-anchor="middle" font-family="sans-serif" font-size="12" font-weight="600" fill="#5B7CFF">+ New plan</text>
  <rect x="24" y="124" width="312" height="132" rx="24" fill="#FFFFFF"/>
  <text x="44" y="164" font-family="sans-serif" font-weight="600" font-size="18" fill="#111113">Launch Tikk v1.0</text>
  <text x="44" y="188" font-family="sans-serif" font-size="13" fill="#686870">Next: Publish GitHub Release</text>
  <rect x="44" y="212" width="228" height="7" rx="3.5" fill="#E5E5EA"/>
  <rect x="44" y="212" width="182" height="7" rx="3.5" fill="#5B7CFF"/>
  <text x="282" y="220" font-family="sans-serif" font-weight="600" font-size="13" fill="#111113">80%</text>
  <rect x="24" y="276" width="312" height="132" rx="24" fill="#FFFFFF"/>
  <text x="44" y="316" font-family="sans-serif" font-weight="600" font-size="18" fill="#111113">Half Marathon Prep</text>
  <text x="44" y="340" font-family="sans-serif" font-size="13" fill="#686870">Next: 12 km Sunday run</text>
  <rect x="44" y="364" width="228" height="7" rx="3.5" fill="#E5E5EA"/>
  <rect x="44" y="364" width="114" height="7" rx="3.5" fill="#5B7CFF"/>
  <text x="282" y="372" font-family="sans-serif" font-weight="600" font-size="13" fill="#111113">50%</text>
</svg>`;

const screenSvgs = {
  'home-light': homeBase(false),
  'island': homeBase(true),
  'stats': statsSvg,
  'plans': plansSvg,
  'home-dark': homeBase(false).replace('#F6F8FF', '#0C0F1A').replaceAll('#FFFFFF', '#161618').replaceAll('#111113', '#F5F5F7'),
  'playground': statsSvg
};

for (const [name, svg] of Object.entries(screenSvgs)) {
  const userPng = path.join(userScreenshotsDir, `${name}.png`);
  const outWebp = path.join(screenshotsOutDir, `${name}.webp`);
  if (fs.existsSync(userPng)) {
    await sharp(userPng).resize(360, 780, { fit: 'cover' }).webp({ quality: 86 }).toFile(outWebp);
  } else {
    await sharp(Buffer.from(svg)).webp({ quality: 86 }).toFile(outWebp);
  }
}

// 6. robots.txt & sitemap.xml
const siteUrl = 'https://ace4o4.github.io/tikk';
fs.writeFileSync(
  path.join(publicDir, 'robots.txt'),
  `User-agent: *\nAllow: /\nSitemap: ${siteUrl}/sitemap.xml\n`,
  'utf8'
);
fs.writeFileSync(
  path.join(publicDir, 'sitemap.xml'),
  `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
  <url><loc>${siteUrl}/</loc><priority>1.0</priority></url>
  <url><loc>${siteUrl}/privacy/</loc><priority>0.6</priority></url>
  <url><loc>${siteUrl}/changelog/</loc><priority>0.7</priority></url>
</urlset>
`,
  'utf8'
);

console.log('Generated website assets in public/.');
