import * as cheerio from 'cheerio';

export const clean = (s) => (s ?? '').replace(/ /g, ' ').replace(/\s+/g, ' ').trim();

// Tableau HTML -> { headers: [...], rows: [[cell...]], rowEls }
export function tables($, scope) {
  const out = [];
  (scope ? $(scope).find('table') : $('table')).each((_, t) => {
    const headers = $(t).find('thead th').map((__, th) => clean($(th).text())).get();
    const rows = [];
    const rowEls = [];
    $(t).find('tbody tr').each((__, tr) => {
      rows.push($(tr).children('td').map((___, td) => clean($(td).text())).get());
      rowEls.push(tr);
    });
    out.push({ headers, rows, rowEls, el: t });
  });
  return out;
}

export const num = (s) => {
  if (s == null) return null;
  const v = String(s).replace(',', '.').replace(/[^0-9.+-]/g, '');
  if (v === '' || v === '-' || v === '+') return null;
  const n = Number(v);
  return Number.isFinite(n) ? n : null;
};

// "12 - 30" -> [12, 30]
export const madeAtt = (s) => {
  const m = String(s ?? '').match(/(-?[0-9.]+)\s*-\s*(-?[0-9.]+)/);
  return m ? [Number(m[1]), Number(m[2])] : [null, null];
};

export const load = (h) => cheerio.load(h);

export function slugify(s) {
  return clean(s).normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()
    .replace(/['’]/g, '-').replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
}
