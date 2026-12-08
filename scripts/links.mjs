import { html } from './lib/fetch.mjs';
import * as cheerio from 'cheerio';
const [u, re] = process.argv.slice(2);
const $ = cheerio.load(await html(u));
const seen = new Set();
$('a[href]').each((_, a) => { const h = $(a).attr('href'); if ((!re || new RegExp(re).test(h)) && !seen.has(h)) { seen.add(h); console.log(h, '|', $(a).text().replace(/\s+/g,' ').trim().slice(0,60)); } });
