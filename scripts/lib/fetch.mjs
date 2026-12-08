// Téléchargement avec cache disque (data/raw) : relancer le script ne re-télécharge rien.
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

export const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..', '..');
export const RAW = join(ROOT, 'data', 'raw');
export const MEDIA = join(ROOT, 'data', 'media');
export const BASE = 'https://fibb.basketball';
const UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131 Safari/537.36';

mkdirSync(RAW, { recursive: true });
mkdirSync(MEDIA, { recursive: true });

export function abs(url) {
  if (!url) return url;
  const u = new URL(url, BASE + '/');
  // Drupal produit des URL avec espaces non encodés : on normalise.
  return u.href;
}

const key = (url) => createHash('sha1').update(url).digest('hex').slice(0, 16);

// Requête avec abandon après 45 s (AbortController à minuterie active : AbortSignal.timeout ne suffit pas
// quand le serveur laisse un flux ouvert sans rien envoyer).
async function telecharger(url) {
  const ac = new AbortController();
  const t = setTimeout(() => ac.abort(), 45000);
  try {
    const res = await fetch(url, { headers: { 'user-agent': UA }, redirect: 'follow', signal: ac.signal });
    if (res.status === 404) return { status: 404, buf: Buffer.alloc(0) };
    if (!res.ok) throw new Error(`HTTP ${res.status} ${url}`);
    return { status: res.status, buf: Buffer.from(await res.arrayBuffer()), type: res.headers.get('content-type') };
  } finally {
    clearTimeout(t);
  }
}

// Filet de sécurité : quoi qu'il arrive, une requête rend la main.
function delai(promesse, ms, url) {
  let t;
  const garde = new Promise((_, rej) => { t = setTimeout(() => rej(new Error(`délai dépassé ${url}`)), ms); });
  return Promise.race([promesse, garde]).finally(() => clearTimeout(t));
}

async function get(url, tries = 3) {
  let last;
  for (let i = 0; i < tries; i++) {
    try {
      return await delai(telecharger(url), 60000, url);
    } catch (e) {
      last = e;
      await new Promise((r) => setTimeout(r, 800 * (i + 1)));
    }
  }
  throw last;
}

export async function html(url) {
  const u = abs(url);
  const file = join(RAW, key(u) + '.html');
  if (existsSync(file)) return readFileSync(file, 'utf8');
  const { status, buf } = await get(u);
  const text = status === 404 ? '' : buf.toString('utf8');
  writeFileSync(file, text);
  return text;
}

function nomMedia(url) {
  const u = abs(url);
  const clean = decodeURIComponent(new URL(u).pathname.split('/').pop() || 'file')
    .normalize('NFD').replace(/[̀-ͯ]/g, '')
    .replace(/[^a-zA-Z0-9._-]+/g, '-').toLowerCase();
  return { u, name: `${key(u).slice(0, 6)}-${clean}` };
}

// Original déjà téléchargé ? Sinon la version affichée par le site (bien plus légère, le serveur est lent).
export async function mediaPrefere(original, affiche, sub) {
  if (original) {
    const { name } = nomMedia(original);
    if (existsSync(join(MEDIA, sub, name))) return `${sub}/${name}`;
  }
  return media(affiche ?? original, sub);
}

// Télécharge un média dans data/media/<sub>/<nom>; renvoie le chemin relatif (ou null).
export async function media(url, sub) {
  if (!url) return null;
  const { u, name } = nomMedia(url);
  const dir = join(MEDIA, sub);
  mkdirSync(dir, { recursive: true });
  const file = join(dir, name);
  if (!existsSync(file)) {
    try {
      const { status, buf } = await get(u);
      if (status === 404 || !buf.length) return null;
      writeFileSync(file, buf);
    } catch {
      return null;
    }
  }
  return `${sub}/${name}`;
}
