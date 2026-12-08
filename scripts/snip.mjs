import { html } from './lib/fetch.mjs';
const [u, needle, before = 300, after = 2500] = process.argv.slice(2);
const h = await html(u);
const i = h.indexOf(needle);
console.log(i, h.slice(Math.max(0, i - +before), i + +after).replace(/\s+/g, ' '));
