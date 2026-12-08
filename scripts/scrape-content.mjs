// Récupère les contenus éditoriaux de fibb.basketball : actualités, FIBB TV, photothèque,
// sélection nationale, pages institutionnelles. Sortie : data/content.json + data/media/*.
import { writeFileSync } from 'node:fs';
import { join } from 'node:path';
import pLimit from 'p-limit';
import { BASE, ROOT, html, media, mediaPrefere } from './lib/fetch.mjs';
import { clean, load, num, slugify, tables } from './lib/parse.mjs';

const limit = pLimit(4);
// Démo : 24 photos par album suffisent (le serveur actuel est lent) ; à relever pour la mise en production.
const PHOTOS_PAR_ALBUM = 24;
const full = (src) => src?.replace(/\/styles\/[^/]+\/public\//, '/').replace(/\?itok=.*$/, '');

// Corps d'article : on garde une structure simple (paragraphes, gras, liens, listes).
function bodyOf($, el) {
  const blocks = [];
  $(el).find('p, li, h2, h3, h4, blockquote').each((_, n) => {
    const tag = n.tagName.toLowerCase();
    if (tag === 'p' && $(n).closest('li').length) return;
    const text = clean($(n).text());
    if (!text) return;
    const strong = $(n).children('strong, b').length === 1 && clean($(n).children('strong, b').text()) === text;
    blocks.push({ type: tag === 'li' ? 'li' : /^h/.test(tag) ? 'h' : tag === 'blockquote' ? 'quote' : strong ? 'strong' : 'p', text });
  });
  if (!blocks.length) {
    const text = clean($(el).text());
    if (text) blocks.push({ type: 'p', text });
  }
  return blocks;
}

async function listPages(path, max) {
  const items = [];
  for (let p = 0; p <= max; p++) {
    const $ = load(await html(`${BASE}${path}${p ? `?page=${p}` : ''}`));
    const rows = $('.view-content .views-row');
    if (!rows.length) break;
    rows.each((_, r) => {
      const a = $(r).find('.post-title a, a[href]').filter((__, x) => clean($(x).text())).first();
      const href = a.attr('href') ?? $(r).find('a[href]').first().attr('href');
      if (!href) return;
      items.push({
        url: new URL(href, BASE).href,
        title: clean(a.text()) || null,
        thumb: $(r).find('img').attr('src') ?? null,
        dateText: clean($(r).find('.post_details').text()) || null,
      });
    });
  }
  const seen = new Set();
  return items.filter((i) => !seen.has(i.url) && seen.add(i.url));
}

async function article(item) {
  const $ = load(await html(item.url));
  const node = $('#block-system-main article').first();
  const title = clean(node.find('h1.node-title').text()) || item.title;
  const date = node.find('[property~="dc:date"]').last().attr('content') ?? null;
  const imgs = node.find('.field-name-field-image img, .image-region img').map((_, i) => $(i).attr('src')).get().filter(Boolean);
  const body = bodyOf($, node.find('.field-name-body .field-item').first());
  const tags = node.find('.field-name-field-tags a').map((_, a) => clean($(a).text())).get();
  const image = imgs[0] ? await mediaPrefere(full(imgs[0]), imgs[0], 'news') : item.thumb ? await mediaPrefere(full(item.thumb), item.thumb, 'news') : null;
  return { slug: slugify(title).slice(0, 90), title, date, image, body, tags, sourceUrl: item.url };
}

async function video(item) {
  const h = await html(item.url);
  const $ = load(h);
  const title = clean($('h1.node-title').text()) || clean($('title').text()).replace(/\s*\|\s*FIBB$/, '');
  const date = $('[property~="dc:date"]').last().attr('content') ?? $('meta[property="article:published_time"]').attr('content') ?? null;
  const yt = (h.match(/youtube(?:-nocookie)?\.com\/embed\/([A-Za-z0-9_-]{11})/) ?? h.match(/files\/youtube\/([A-Za-z0-9_-]{11})\.jpg/) ?? h.match(/[?&]v=([A-Za-z0-9_-]{11})/) ?? [])[1] ?? null;
  const description = clean($('meta[property="og:description"]').attr('content')) || null;
  const thumb = yt ? await media(`${BASE}/sites/default/files/youtube/${yt}.jpg`, 'videos') : null;
  return { slug: slugify(title).slice(0, 90), title, date, youtubeId: yt, description, thumb, sourceUrl: item.url };
}

async function gallery(item) {
  const $ = load(await html(item.url));
  const node = $('#block-system-main article').first();
  const title = clean(node.find('h1.node-title').text()) || item.title;
  const date = node.find('[property~="dc:date"]').last().attr('content') ?? null;
  const description = clean(node.find('.field-name-body').text()) || null;
  const urls = node.find('.field-name-field-photos-album a').map((_, a) => $(a).attr('href')).get().slice(0, PHOTOS_PAR_ALBUM);
  const photos = (await Promise.all(urls.map((u) => limit(() => media(u, `photos/${slugify(title).slice(0, 40)}`))))).filter(Boolean);
  return { slug: slugify(title).slice(0, 90), title, date, description, photos, sourceUrl: item.url };
}

async function nationalTeam(path, gender) {
  const $ = load(await html(`${BASE}${path}`));
  const players = [];
  for (const t of tables($)) {
    if (!t.headers.includes('Nom')) continue;
    for (const [i, cells] of t.rows.entries()) {
      const tr = $(t.rowEls[i]);
      const h = (name) => cells[t.headers.indexOf(name)];
      const big = tr.find('a.colorbox').attr('href') ?? tr.find('img').attr('src');
      const numTxt = clean(tr.find('.db-player-info > div').last().text());
      players.push({
        name: clean(tr.find('.db-player-name').text()) || h('Nom'),
        number: num(numTxt),
        position: h('Position') || null,
        height: num(h('Taille (cm)')),
        age: num(h('Age')),
        club: h('Club') || null,
      // Style « large » (~40 Ko) : les originaux font plusieurs Mo et le serveur actuel est très lent.
      photo: big ? await media(big, 'national') : null,
      });
    }
  }
  return { gender, category: 'SENIORS', players };
}

async function page(path) {
  const $ = load(await html(`${BASE}${path}`));
  const node = $('#block-system-main article, #block-system-main').first();
  const imgs = node.find('img').map((_, i) => $(i).attr('src')).get().filter((u) => u && !/share_save|addtoany/i.test(u));
  const images = (await Promise.all(imgs.map((u) => media(u, 'pages')))).filter(Boolean);
  return { title: clean(node.find('h1').first().text()) || null, body: bodyOf($, node.find('.field-name-body .field-item').first().length ? node.find('.field-name-body .field-item').first() : node), images };
}

async function homeExtras() {
  const $ = load(await html(`${BASE}/`));
  // Leaders statistiques avec photos de joueurs + logos/partenaires
  const playerPhotos = [];
  $('img[src*="players-photos"]').each((_, i) => {
    const row = $(i).closest('.views-row, tr, li');
    // Format affiché par le site (400×268) : les originaux font plusieurs Mo et le serveur est très lent.
    playerPhotos.push({ src: $(i).attr('src'), context: clean(row.text()).slice(0, 120) });
  });
  for (const p of playerPhotos) p.file = await media(p.src, 'players');
  const logos = {
    main: await media(`${BASE}/sites/all/themes/fibb/logo.png`, 'brand'),
    vertical: await media(`${BASE}/sites/default/files/logo-fibb-v.png`, 'brand'),
    basketIvoire: await media(`${BASE}/sites/default/files/logo-basket-ivoire.jpg`, 'brand'),
  };
  const slider = [];
  $('.carousel img, .slider img, .view-slider img, [class*="slide"] img').each((_, i) => slider.push($(i).attr('src')));
  const sliderFiles = (await Promise.all([...new Set(slider.filter(Boolean))].map((u) => media(u, 'home')))).filter(Boolean);
  const footer = clean($('footer, .footer').text());
  return { playerPhotos, logos, slider: sliderFiles, footerText: footer.slice(0, 600) };
}

const out = { source: BASE, scrapedAt: new Date().toISOString() };

console.log('→ actualités');
const newsItems = await listPages('/actualite', 30);
out.news = (await Promise.all(newsItems.map((i) => limit(() => article(i).catch((e) => ({ error: String(e), sourceUrl: i.url }))))))
  .sort((a, b) => String(b.date).localeCompare(String(a.date)));
console.log(`  ${out.news.length} articles, ${out.news.filter((n) => n.image).length} avec image`);

console.log('→ FIBB TV');
const vids = await listPages('/fibb-tv', 10);
out.videos = await Promise.all(vids.map((i) => limit(() => video(i))));
console.log(`  ${out.videos.length} vidéos, ${out.videos.filter((v) => v.youtubeId).length} YouTube`);

console.log('→ photothèque');
const gals = await listPages('/photos', 5);
out.galleries = [];
for (const [i, g] of gals.entries()) {
  const album = await gallery(g);
  out.galleries.push(album);
  console.log(`  [${i + 1}/${gals.length}] ${album.photos.length} photos — ${album.title}`);
}
console.log(`  ${out.galleries.length} albums, ${out.galleries.reduce((n, g) => n + g.photos.length, 0)} photos`);

console.log('→ sélection nationale');
out.nationalTeams = [await nationalTeam('/selection-nationale-hommes', 'H')];
console.log(`  ${out.nationalTeams[0].players.length} joueurs`);

console.log('→ pages FIBB');
out.pages = {
  presentation: await page('/présentation-de-la-fibb'),
  president: await page('/mot-du-président'),
  organisation: await page('/organisation'),
};
out.contact = { address: 'Palais des sports de Treichville, Abidjan', phone: '+225 05 05 80 37 51', email: 'secretariat@fibb.basketball' };
out.home = await homeExtras();

writeFileSync(join(ROOT, 'data', 'content.json'), JSON.stringify(out, null, 1));
console.log('OK');
