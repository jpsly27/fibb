// Bilan des données récupérées + contrôles de cohérence (sert d'argumentaire : erreurs du site actuel).
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { ROOT } from './lib/fetch.mjs';
import { madeAtt } from './lib/parse.mjs';

const comp = JSON.parse(readFileSync(join(ROOT, 'data', 'competitions.json'), 'utf8'));
const content = JSON.parse(readFileSync(join(ROOT, 'data', 'content.json'), 'utf8'));
const teamName = (id) => comp.teams.find((t) => t.id === id)?.name ?? id;

const lines = [];
const log = (s = '') => lines.push(s);

log('# Bilan des données récupérées sur fibb.basketball');
log(`Récupéré le ${comp.scrapedAt.slice(0, 10)}`);
log();
log('## Championnats');
let issues = { mismatch: 0, impossiblePct: 0, duplicates: 0, games: 0, sheets: 0 };
for (const c of comp.competitions) {
  const g = c.games;
  const sheets = g.filter((x) => x.boxScore?.home && x.boxScore?.away);
  let mismatch = 0;
  let impossible = 0;
  for (const x of sheets) {
    for (const side of ['home', 'away']) {
      const s = x.boxScore[side];
      const iPts = s.headers.indexOf('PTS');
      const sum = s.rows.reduce((n, r) => n + (Number(r[iPts]) || 0), 0);
      if (sum !== x[`${side}Score`]) mismatch++;
      for (const r of s.rows) {
        for (const h of ['Tirs', '2PTS', '3PTS', 'LF']) {
          const cell = r[s.headers.indexOf(h)] ?? '';
          const [m, a] = madeAtt(cell);
          const pct = Number((cell.match(/([0-9.]+)%/) ?? [])[1]);
          if (m > a || (a > 0 && Math.abs(pct - (100 * m) / a) > 1) || (a === 0 && pct > 0)) impossible++;
        }
      }
    }
  }
  const keys = new Map();
  for (const x of g) {
    const k = `${x.date}|${x.homeTeamId}|${x.awayTeamId}|${x.homeScore}|${x.awayScore}`;
    keys.set(k, (keys.get(k) ?? 0) + 1);
  }
  const dups = [...keys.values()].filter((n) => n > 1).length;
  const finals = g.filter((x) => x.phase === 'FINALE');
  const wins = {};
  for (const f of finals) {
    const w = f.homeScore > f.awayScore ? f.homeTeamId : f.awayTeamId;
    wins[w] = (wins[w] ?? 0) + 1;
  }
  const champion = Object.entries(wins).sort((a, b) => b[1] - a[1])[0];
  const players = Object.values(c.rosters).reduce((n, r) => n + r.players.length, 0);
  const clubs = new Set([...g.flatMap((x) => [x.homeTeamId, x.awayTeamId])]).size;
  log(`- **${c.name} ${c.season}** : ${g.length} matchs (${g[g.length - 1].date} → ${g[0].date}), ${clubs} équipes, ${players} joueurs, ${sheets.length} feuilles de match ; champion : ${champion ? teamName(Number(champion[0])) : '?'}`);
  log(`  - feuilles dont le total des points ≠ score officiel : ${mismatch} équipes ; pourcentages incohérents : ${impossible} cellules ; doublons : ${dups}`);
  issues.mismatch += mismatch;
  issues.impossiblePct += impossible;
  issues.duplicates += dups;
  issues.games += g.length;
  issues.sheets += sheets.length;
}
log(`- Logos d'équipes : ${comp.teams.filter((t) => t.logo).length}/${comp.teams.length}`);
log();
log('## Contenus');
const news = content.news.filter((n) => !n.error);
const years = {};
for (const n of news) years[String(n.date).slice(0, 4)] = (years[String(n.date).slice(0, 4)] ?? 0) + 1;
log(`- Actualités : ${news.length} (${content.news.length - news.length} en erreur), dernière publiée le ${news[0]?.date?.slice(0, 10)} ; par année : ${Object.entries(years).sort().map(([y, n]) => `${y} : ${n}`).join(', ')}`);
log(`- FIBB TV : ${content.videos.length} vidéos (${content.videos.filter((v) => v.youtubeId).length} YouTube), dernière le ${content.videos.map((v) => v.date).sort().pop()?.slice(0, 10)}`);
log(`- Photothèque : ${content.galleries.length} albums, ${content.galleries.reduce((n, g) => n + g.photos.length, 0)} photos (dernier album : ${content.galleries.map((g) => g.date).sort().pop()?.slice(0, 10)})`);
for (const t of content.nationalTeams) log(`- Sélection nationale ${t.gender === 'H' ? 'Hommes' : 'Dames'} ${t.category} : ${t.players.length} joueurs, ${t.players.filter((p) => p.photo).length} photos`);
log(`- Pages : présentation, mot du président, organisation (${content.pages.organisation.body.length} blocs), contact`);
log();
log('## Constats sur le site actuel (argumentaire)');
log(`- Dernier match publié : ${comp.competitions.map((c) => c.games[0].date).sort().pop()} ; dernière actualité : ${news[0]?.date?.slice(0, 10)} — plus rien depuis.`);
log(`- ${issues.mismatch} feuilles d'équipe dont la somme des points ne correspond pas au score, ${issues.impossiblePct} pourcentages faux, ${issues.duplicates} match(s) en double.`);
log('- Sélections Dames et Jeunes : liens vides (« # ») ; aucune page N2/N3/N4/Espoirs.');
console.log(lines.join('\n'));
