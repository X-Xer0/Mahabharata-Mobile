// Extract the PDF text layer page-by-page (pdftotext -raw) and pack it as
// one form-feed-joined UTF-8 file, gzipped, for the Android Text mode + search.
// Fidelity: words and reading order come straight from the source PDF text
// layer; only trailing blank lines per page are trimmed. Page count must be
// exactly 3723 or this script aborts.
const { execFileSync } = require('child_process');
const fs = require('fs');
const zlib = require('zlib');
const path = require('path');

const root = path.join(__dirname, '..');
const pdf = path.join(root, '..', 'The Mahabharata Set of 10 Volumes.pdf');
const rawPath = '/tmp/opencode/mb_raw.txt';
const outPath = path.join(root, 'app/src/main/assets/pages.txt.gz');

execFileSync('pdftotext', ['-raw', '-enc', 'UTF-8', pdf, rawPath], { stdio: 'inherit', maxBuffer: 1 << 28 });
let text = fs.readFileSync(rawPath, 'utf8');
const segments = text.split('\f');
// pdftotext terminates every page with \f, so a well-formed dump of a
// 3723-page PDF yields 3723 page segments plus one trailing empty segment.
if (segments.length > 0 && segments[segments.length - 1].trim() === '') segments.pop();
console.log('segments:', segments.length);
if (segments.length !== 3723) { console.error('FAIL: expected 3723 pages'); process.exit(1); }

const pages = segments.map(s => s.replace(/\r\n/g, '\n').replace(/[ \t]+\n/g, '\n').replace(/^\n+/, '').replace(/\s+$/, ''));
const joined = pages.join('\f');
fs.mkdirSync(path.dirname(outPath), { recursive: true });
fs.writeFileSync(outPath, zlib.gzipSync(Buffer.from(joined, 'utf8'), { level: 9 }));

const nonEmpty = pages.filter(p => p.trim().length > 0).length;
const tiny = pages.filter(p => p.trim().length < 40).length;
const words = pages.reduce((a, p) => a + (p.trim() ? p.trim().split(/\s+/).length : 0), 0);
console.log(`pages with text: ${nonEmpty}, near-empty (<40 chars): ${tiny}, total words: ${words}`);
console.log('raw bytes:', joined.length, 'gz bytes:', fs.statSync(outPath).size);
fs.writeFileSync('/tmp/opencode/mb_text_stats.json', JSON.stringify({ pages: 3723, nonEmpty, tiny, words }, null, 2));
