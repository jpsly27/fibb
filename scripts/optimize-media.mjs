// Convertit data/media/** en WebP optimisés dans data/web/** (noms empreintés : un fichier
// servi n'est jamais réécrit sur place, donc pas de cache navigateur périmé).
// Sortie : data/web/manifest.json { "<chemin media>": { src, w, h, thumb, tw, th } }
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { dirname, extname, join, relative } from 'node:path';
import pLimit from 'p-limit';
import sharp from 'sharp';
import { ROOT, MEDIA } from './lib/fetch.mjs';

const WEB = join(ROOT, 'data', 'web');
const MAX = { news: 1600, photos: 1600, teams: 320, national: 720, players: 720, pages: 1200, brand: 800, home: 1920, videos: 960 };
const THUMB = { news: 640, photos: 520, national: 320, players: 320, videos: 480 };

const walk = (d) => readdirSync(d).flatMap((f) => {
  const p = join(d, f);
  return statSync(p).isDirectory() ? walk(p) : [p];
});

const manifestFile = join(WEB, 'manifest.json');
const manifest = existsSync(manifestFile) ? JSON.parse(readFileSync(manifestFile, 'utf8')) : {};
const limit = pLimit(3);
let done = 0;
let failed = 0;

async function convert(file) {
  const rel = relative(MEDIA, file).replaceAll('\\', '/');
  const top = rel.split('/')[0];
  const buf = readFileSync(file);
  const hash = createHash('sha1').update(buf).digest('hex').slice(0, 8);
  if (manifest[rel]?.hash === hash) return;
  const base = rel.slice(0, -extname(rel).length);
  try {
    const img = sharp(buf, { failOn: 'none' }).rotate();
    const meta = await img.metadata();
    const out = async (width, suffix) => {
      const name = `${base}${suffix}.${hash}.webp`;
      const dest = join(WEB, name);
      mkdirSync(dirname(dest), { recursive: true });
      const info = await sharp(buf, { failOn: 'none' }).rotate()
        .resize({ width: Math.min(width, meta.width ?? width), withoutEnlargement: true })
        .webp({ quality: top === 'teams' || top === 'brand' ? 90 : 78, alphaQuality: 100 })
        .toFile(dest);
      return { src: name, w: info.width, h: info.height };
    };
    const main = await out(MAX[top] ?? 1600, '');
    const entry = { hash, src: main.src, w: main.w, h: main.h };
    if (THUMB[top]) {
      const t = await out(THUMB[top], '-sm');
      Object.assign(entry, { thumb: t.src, tw: t.w, th: t.h });
    }
    manifest[rel] = entry;
    done++;
  } catch (e) {
    failed++;
    console.warn('échec', rel, e.message);
  }
}

await Promise.all(walk(MEDIA).map((f) => limit(() => convert(f))));
mkdirSync(WEB, { recursive: true });
writeFileSync(manifestFile, JSON.stringify(manifest, null, 1));
console.log(`OK : ${done} images converties, ${failed} échecs, ${Object.keys(manifest).length} au total`);
