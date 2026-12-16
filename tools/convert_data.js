// Convert the web reader data (vol01..10.js, ledger.js, gita.js) into the
// compact gzipped JSON the Android app ships. Lossless: every summary,
// heading and kind is carried verbatim; counts are asserted.
const fs = require('fs');
const vm = require('vm');
const zlib = require('zlib');
const path = require('path');

const root = path.join(__dirname, '..');
const assets = path.join(root, 'app/src/main/assets');
const readerData = path.join(root, '..', 'mahabharata_reader', 'data');
const ctx = { window: {} };
vm.createContext(ctx);
const load = f => vm.runInContext(fs.readFileSync(path.join(readerData, f), 'utf8'), ctx);
const writeGz = (name, obj) => {
  const raw = JSON.stringify(obj);
  fs.writeFileSync(path.join(assets, name), zlib.gzipSync(Buffer.from(raw, 'utf8'), { level: 9 }));
  console.log(name, 'raw', raw.length, 'gz', fs.statSync(path.join(assets, name)).size);
};

// --- summaries: index i holds PDF page i+1 as [heading, kind, summary]
const summaries = new Array(3723).fill(null);
for (let i = 1; i <= 10; i++) {
  const key = 'MB_VOL' + String(i).padStart(2, '0');
  load(`vol${String(i).padStart(2, '0')}.js`);
  const V = ctx.window[key];
  for (const p of V.pages) {
    if (summaries[p.n - 1]) { console.error('FAIL duplicate page', p.n); process.exit(1); }
    summaries[p.n - 1] = [p.heading, p.kind, p.summary];
  }
}
if (summaries.some(s => !s)) { console.error('FAIL missing summary pages'); process.exit(1); }
writeGz('summaries.json.gz', summaries);

// --- ledger verbatim
load('ledger.js');
const L = ctx.window.MB_LEDGER;
console.log('ledger:', L.characters.length, L.places.length, L.timeline.length, L.mainLine.length);
if (L.characters.length !== 483 || L.places.length !== 186 || L.timeline.length !== 347 || L.mainLine.length !== 13) {
  console.error('FAIL ledger counts'); process.exit(1);
}
writeGz('ledger.json.gz', L);

// --- gita compact: chapters [{n, en, hi, sa, verses:[[vn, speaker, sa, tr, en, hi]}]}
load('gita.js');
const G = ctx.window.MB_GITA;
const chapters = G.chapters.map(c => ({
  n: c.n,
  en: c.title.english, hi: c.title.hindi, sa: c.title.sanskrit, iast: c.title.iast || '',
  verses: c.verses.map(v => [v.n, v.sp || '', v.sa, v.tr || '', v.en || '', v.hi || '']),
}));
const verseCount = chapters.reduce((a, c) => a + c.verses.length, 0);
console.log('gita:', chapters.length, 'chapters,', verseCount, 'verses');
if (chapters.length !== 18 || verseCount !== 700) { console.error('FAIL gita counts'); process.exit(1); }
writeGz('gita.json.gz', { chapters });
console.log('OK convert_data');
