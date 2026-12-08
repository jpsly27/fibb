import { html } from './lib/fetch.mjs';
import * as cheerio from 'cheerio';
const urls = process.argv.slice(2);
for (const u of urls) {
  const h = await html(u);
  const $ = cheerio.load(h);
  $('script,style,noscript,header,footer,nav,#navbar,.region-footer').remove();
  const main = $('#main-content').length ? $('#main-content').parent() : $('body');
  const t = main.text().replace(/\s+/g, ' ').trim();
  console.log('=====', u, h.length, '\n', t.slice(0, 2500));
}
