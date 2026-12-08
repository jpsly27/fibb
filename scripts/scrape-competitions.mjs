// Récupère les championnats publiés sur fibb.basketball : calendrier/résultats, classements,
// équipes, effectifs, staff, statistiques équipes et joueurs, feuilles de match.
// Sortie : data/competitions.json (+ logos dans data/media/teams). Idempotent (cache data/raw).
import { writeFileSync } from 'node:fs';
import { join } from 'node:path';
import pLimit from 'p-limit';
import { BASE, ROOT, html, media } from './lib/fetch.mjs';
import { clean, load, madeAtt, num, slugify, tables } from './lib/parse.mjs';

const COMPETITIONS = [
  { id: 55, slug: 'n1-hommes', season: '2021-2022', level: 'N1', gender: 'H' },
  { id: 199, slug: 'n1-dames', season: '2021-2022', level: 'N1', gender: 'F' },
  { id: 7360, slug: 'n1-hommes', season: '2022-2023', level: 'N1', gender: 'H' },
  { id: 7361, slug: 'n1-dames', season: '2022-2023', level: 'N1', gender: 'F' },
];

const limit = pLimit(4);
const teams = new Map(); // id -> team
const compUrl = (c, page) => `${BASE}/competition/${c.id}/${c.slug}/${c.season}/${page}`;

function upsertTeam(id, patch) {
  const t = teams.get(id) ?? { id, name: null, fullName: null, gender: null, logo: null, logoUrl: null };
  for (const [k, v] of Object.entries(patch)) if (v != null && v !== '' && t[k] == null) t[k] = v;
  teams.set(id, t);
  return t;
}

function parsePhase(raw) {
  const s = clean(raw);
  const m = s.match(/Journ[ée]e\s*(\d+)/i);
  if (m) return { phase: 'SAISON_REGULIERE', label: s.replace(/^-\s*/, '').replace(/\s+-\s+/, ' · '), round: Number(m[1]) };
  if (/finale/i.test(s)) {
    const map = { '1/8 finale': 'HUITIEME', '1/4 finale': 'QUART', '1/2 finale': 'DEMI', Finale: 'FINALE' };
    const key = Object.keys(map).find((k) => s.toLowerCase().startsWith(k.toLowerCase()));
    return { phase: map[key] ?? 'PLAYOFF', label: s, round: null };
  }
  if (/3/.test(s) && /place/i.test(s)) return { phase: 'PETITE_FINALE', label: s, round: null };
  return { phase: 'AUTRE', label: s, round: null };
}

async function calendar(c) {
  const $ = load(await html(compUrl(c, 'calendrier-resultats')));
  // Liste des équipes depuis le filtre (id -> nom court)
  $('#edit-field-game-teams-target-id option').each((_, o) => {
    const v = $(o).attr('value');
    if (v && v !== 'All') upsertTeam(Number(v), { name: clean($(o).text()) });
  });
  const games = [];
  const seen = new Set();
  $('.cal-game-row').each((_, row) => {
    const r = $(row);
    const link = r.find('.cal-game-stats a').attr('href') ?? '';
    const m = link.match(/\/game\/(\d+)\/(\d+)\/(\d+)\//);
    if (!m) return;
    const [, gid, home, away] = m.map(Number);
    if (seen.has(gid)) return;
    seen.add(gid);
    const dt = r.find('.cal-game-date .date-display-single').attr('content');
    const time = clean(r.find('.cal-game-time').text());
    const [hs, as] = madeAtt(r.find('.db-game-score').text());
    const status = (r.attr('class').match(/game_status_(\d+)/) ?? [])[1];
    const forfait = !r.find('.cal-game-forfait').hasClass(`hide_${status}`);
    const reporte = !r.find('.cal-game-reporte').hasClass(`hide_${status}`);
    const homeLogo = r.find('.db-home-team img').attr('src');
    const awayLogo = r.find('.db-away-team img').attr('src');
    upsertTeam(home, { name: clean(r.find('.db-home-team .db-team-name').text()), logoUrl: homeLogo, gender: c.gender });
    upsertTeam(away, { name: clean(r.find('.db-away-team .db-team-name').text()), logoUrl: awayLogo, gender: c.gender });
    games.push({
      id: gid,
      competitionId: c.id,
      date: dt ? dt.slice(0, 10) : null,
      time: /^\d{2}:\d{2}$/.test(time) ? time : null,
      ...parsePhase(r.find('.db-phase-info').text()),
      venue: clean(r.find('.db-game-location').text()) || null,
      homeTeamId: home,
      awayTeamId: away,
      homeScore: hs,
      awayScore: as,
      forfeit: forfait,
      postponed: reporte,
      url: link,
    });
  });
  return games;
}

async function standings(c) {
  const $ = load(await html(compUrl(c, 'classement')));
  const groups = $('select option').map((_, o) => clean($(o).text())).get().filter((g) => g && g !== 'Général');
  const parseTable = ($$) =>
    tables($$).filter((t) => t.headers.includes('MJ') && t.headers.includes('POINTS')).flatMap((t) =>
      t.rows.map((cells, i) => {
        const h = (name) => cells[t.headers.indexOf(name)];
        const teamHref = $$(t.rowEls[i]).find('a[href*="/equipe/"]').attr('href') ?? '';
        const teamId = Number((teamHref.match(/\/equipe\/(\d+)\//) ?? [])[1]) || null;
        return {
          rank: num(cells[0]),
          teamName: h('Equipe'),
          teamId,
          played: num(h('MJ')), won: num(h('V')), lost: num(h('D')),
          pointsFor: num(h('PM')), pointsAgainst: num(h('PE')), points: num(h('POINTS')),
        };
      }),
    );
  const general = parseTable($);
  // Groupes : formulaire exposé ?field_..=X (on essaie les valeurs du <select>)
  const byGroup = {};
  const sel = $('select').first();
  const name = sel.attr('name');
  if (name) {
    for (const o of sel.find('option').get()) {
      const v = $(o).attr('value');
      const label = clean($(o).text());
      if (!v || label === 'Général' || v === 'All') continue;
      const $$ = load(await html(`${compUrl(c, 'classement')}?${name}=${encodeURIComponent(v)}`));
      byGroup[label] = parseTable($$);
    }
  }
  return { general, groups, byGroup };
}

async function teamList(c) {
  const $ = load(await html(compUrl(c, 'equipes')));
  const out = [];
  $('a[href*="/joueurs"]').each((_, a) => {
    const href = $(a).attr('href');
    const m = href.match(/\/equipe\/(\d+)\/([^/]+)\/joueurs/);
    if (!m) return;
    const id = Number(m[1]);
    // nom complet = texte du bloc parent avant les liens
    const block = $(a).closest('tr, .views-row');
    const txt = clean(block.text()).replace(/Joueurs.*$/, '').trim();
    const shortName = decodeURIComponent(m[2]);
    const fullName = clean(txt.replace(shortName, '')).replace(/^Groupe\s+[A-Z]\b\s*/, '') || null;
    const groupCell = block.find('td').filter((__, td) => /^Groupe/i.test(clean($(td).text())) || /^[A-D]$/.test(clean($(td).text()))).first();
    out.push({ id, shortName, fullName, group: groupCell.length ? clean(groupCell.text()) : null });
    upsertTeam(id, { name: shortName, fullName, gender: c.gender });
  });
  return out;
}

async function roster(c, team) {
  const base = `${BASE}/competition/${c.id}/${c.slug}/${c.season}/equipe/${team.id}/${team.shortName}`;
  const $ = load(await html(`${base}/joueurs`));
  const players = [];
  for (const t of tables($)) {
    if (!t.headers.some((h) => /Nom/.test(h))) continue;
    t.rows.forEach((cells, i) => {
      const h = (re) => cells[t.headers.findIndex((x) => re.test(x))];
      const img = $(t.rowEls[i]).find('img').attr('src') ?? null;
      players.push({
        number: num(h(/^#$/)),
        name: h(/Nom/),
        position: h(/Position/) || null,
        height: num(h(/Taille/)),
        age: num(h(/Age/)),
        photoUrl: img,
      });
    });
  }
  const people = async (page) => {
    const $$ = load(await html(`${base}/${page}`));
    return tables($$).flatMap((t) => t.rows.map((cells) => Object.fromEntries(t.headers.map((hh, k) => [hh, cells[k]]))));
  };
  const staff = await people('staff');
  const admin = await people('admin');
  // Statistiques joueurs (moyennes) + équipe
  const $s = load(await html(`${base}/stats`));
  const statTables = tables($s).map((t) => ({ headers: t.headers, rows: t.rows }));
  return { players, staff, admin, statTables };
}

// Feuille de match : tableaux joueurs par équipe s'ils sont renseignés.
// Équipe A = domicile (vue fo-game-team-a…), équipe B = extérieur (vue db-game-team-b…).
async function boxScore(game) {
  const $ = load(await html(game.url));
  const side = (sel) => {
    const v = $(sel).first();
    if (!v.length) return null;
    const t = tables($, v)[0];
    if (!t || !t.rows.length) return null;
    return { team: clean(v.find('.team-title').text()) || null, headers: t.headers, rows: t.rows };
  };
  const home = side('.view-fo-game-team-a-players-stats');
  const away = side('.view-db-game-team-b-players-stats');
  const qt = tables($).find((t) => t.headers[0] === 'Q1');
  const quarters = qt
    ? qt.headers.map((period, i) => {
        const [h, a] = madeAtt(qt.rows[0]?.[i]);
        return { period, home: h, away: a };
      }).filter((q) => q.home != null)
    : [];
  return home || away || quarters.length ? { home, away, quarters } : null;
}

async function statsPage(c) {
  const $ = load(await html(compUrl(c, 'statistiques')));
  return tables($).map((t) => ({ headers: t.headers, rows: t.rows }));
}

const out = { source: BASE, scrapedAt: new Date().toISOString(), competitions: [], teams: [] };
for (const c of COMPETITIONS) {
  const name = `${c.level} ${c.gender === 'H' ? 'Hommes' : 'Dames'}`;
  console.log(`→ ${name} ${c.season}`);
  const games = await calendar(c);
  const st = await standings(c);
  const tl = await teamList(c);
  const rosters = {};
  await Promise.all(tl.map((t) => limit(async () => { rosters[t.id] = await roster(c, t); })));
  let withBox = 0;
  await Promise.all(games.map((g) => limit(async () => {
    const b = await boxScore(g);
    if (b) { g.boxScore = b; withBox++; }
  })));
  const teamStats = await statsPage(c);
  console.log(`  ${games.length} matchs (${withBox} feuilles), ${tl.length} équipes, ${Object.values(rosters).reduce((n, r) => n + r.players.length, 0)} joueurs`);
  out.competitions.push({ ...c, name, games, standings: st, teams: tl, rosters, teamStats });
}

// Logos (vignette 100px -> original si possible)
await Promise.all([...teams.values()].map((t) => limit(async () => {
  if (!t.logoUrl) return;
  const original = t.logoUrl.replace(/\/styles\/[^/]+\/public\//, '/').replace(/\?itok=.*$/, '');
  t.logo = (await media(original, 'teams')) ?? (await media(t.logoUrl, 'teams'));
  t.slug = slugify(t.name);
})));
out.teams = [...teams.values()].sort((a, b) => a.id - b.id);
writeFileSync(join(ROOT, 'data', 'competitions.json'), JSON.stringify(out, null, 1));
console.log(`OK : ${out.teams.length} équipes, logos : ${out.teams.filter((t) => t.logo).length}`);
