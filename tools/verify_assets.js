// Independent smoke over the exact assets bundled in the APK:
// counts, ranges, and spot fidelity against the Continuity reader data.
const fs = require('fs');
const zlib = require('zlib');
const vm = require('vm');
const path = require('path');

const root = path.join(__dirname, '..');
const assets = path.join(root, 'app/src/main/assets');
const reader = path.join(root, '..', 'mahabharata_reader', 'data');
const fail = m => { console.error('FAIL:', m); process.exit(1); };
const readGz = n => JSON.parse(zlib.gunzipSync(fs.readFileSync(path.join(assets, n))).toString('utf8'));

// summaries: 3723, sequential, verbatim vs web reader data
const summaries = readGz('summaries.json.gz');
if (summaries.length !== 3723) fail('summaries count ' + summaries.length);
const ctx = { window: {} }; vm.createContext(ctx);
let checked = 0;
for (let i = 1; i <= 10; i++) {
  const key = 'MB_VOL' + String(i).padStart(2, '0');
  vm.runInContext(fs.readFileSync(path.join(reader, `vol${String(i).padStart(2, '0')}.js`), 'utf8'), ctx);
  for (const p of ctx.window[key].pages) {
    const row = summaries[p.n - 1];
    if (!row || row[0] !== p.heading || row[1] !== p.kind || row[2] !== p.summary) fail('summary mismatch page ' + p.n);
    checked++;
  }
}
console.log('summaries verbatim:', checked);

// ledger vs source counts
const ledger = readGz('ledger.json.gz');
if (ledger.characters.length !== 483) fail('people ' + ledger.characters.length);
if (ledger.places.length !== 186) fail('places ' + ledger.places.length);
if (ledger.timeline.length !== 347) fail('timeline ' + ledger.timeline.length);
if (ledger.mainLine.length !== 13 || ledger.mainLine[0] !== 'Soma' || ledger.mainLine[12] !== 'Janamejaya') fail('main line');
for (const c of [...ledger.characters, ...ledger.places]) {
  for (const pg of c.on) if (pg < 1 || pg > 3723) fail('ledger page out of range ' + pg);
}
console.log('ledger ok: 483/186/347, main line Soma..Janamejaya');

// gita
const gita = readGz('gita.json.gz');
const verses = gita.chapters.reduce((a, c) => a + c.verses.length, 0);
if (gita.chapters.length !== 18 || verses !== 700) fail('gita ' + gita.chapters.length + '/' + verses);
for (const [i, chapter] of gita.chapters.entries()) {
  if (chapter.n !== i + 1) fail('unexpected chapter ' + chapter.n);
  for (const [j, verse] of chapter.verses.entries()) {
    if (verse[0] !== j + 1 || ![2, 4, 5].every(field => verse[field]?.trim())) {
      fail('missing verse or narration source ' + chapter.n + '.' + (j + 1));
    }
  }
}
console.log('gita ok: 18 chapters, 700 verses with Sanskrit, English and Hindi');
const crypto = require('crypto');
for (const [name, digest] of [
  ['model_quantized.onnx', '3aff8c3530e6bd28b0c764b96779c28a7815adb91a41bf8cc356b9fb450eddea'],
  ['vocab.json', 'd05a5d2160a22b00ef5113bee8815aa96d95e65e08134a7f20abf86d3fbb57de'],
]) {
  const hash = crypto.createHash('sha256').update(fs.readFileSync(path.join(assets, 'sntts', name)));
  if (hash.digest('hex') !== digest) fail('unexpected sntts file ' + name);
}
console.log('sntts model and vocabulary verified');

// original texts
const texts = zlib.gunzipSync(fs.readFileSync(path.join(assets, 'pages.txt.gz'))).toString('utf8').split('\f');
if (texts.length !== 3723) fail('text pages ' + texts.length);
const nonEmpty = texts.filter(t => t.trim().length > 0).length;
if (nonEmpty < 3600) fail('too few text pages ' + nonEmpty);
if (!texts[99] || !texts[99].includes('Duhshanta')) fail('page 100 spot check');
if (!texts[3722] || !texts[3722].includes('PENGUIN BOOKS')) fail('final page spot check');
if (!texts[1246].includes('Bhagavad Gita')) fail('page 1247 Gita spot check');
console.log('texts ok:', texts.length, 'pages,', nonEmpty, 'with text layer');

// bundled pdf size sanity (exact bytes verified against source in build step)
const pdfSize = fs.statSync(path.join(assets, 'mahabharata.pdf')).size;
console.log('bundled pdf bytes:', pdfSize);
if (pdfSize !== 57040021) fail('pdf size mismatch ' + pdfSize);
console.log('ASSETS SMOKE PASSED');
