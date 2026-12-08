// Kareleri başsız Chrome'dan alır: node render.mjs <çıktı klasörü> [dil] [fps] [yalnızca şu saniyeler, virgüllü]
import { spawn } from 'node:child_process';
import { mkdirSync, writeFileSync, mkdtempSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
const here = dirname(fileURLToPath(import.meta.url));
const [outDir, lang = 'tr', fpsArg = '30', only] = process.argv.slice(2);
const fps = +fpsArg, port = 9300 + Math.floor(Math.random() * 600);
mkdirSync(outDir, { recursive: true });
const chrome = spawn('/Applications/Google Chrome.app/Contents/MacOS/Google Chrome', ['--headless=new', `--remote-debugging-port=${port}`,
  `--user-data-dir=${mkdtempSync(join(tmpdir(), 'film-'))}`, '--window-size=1920,1080', '--hide-scrollbars', '--allow-file-access-from-files', `file://${here}/index.html`], { stdio: 'ignore' });
const sleep = ms => new Promise(r => setTimeout(r, ms));
let target;
for (let i = 0; i < 50 && !target; i++) { await sleep(300); try { target = (await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find(p => p.type === 'page'); } catch {} }
const ws = new WebSocket(target.webSocketDebuggerUrl); await new Promise(r => ws.onopen = r);
let id = 0; const wait = new Map();
ws.onmessage = e => { const m = JSON.parse(e.data); if (wait.has(m.id)) { wait.get(m.id)(m); wait.delete(m.id); } };
const ev = expression => new Promise(r => { wait.set(++id, r); ws.send(JSON.stringify({ id, method: 'Runtime.evaluate', params: { expression, awaitPromise: true, returnByValue: true } })); });
for (let i = 0; i < 60; i++) { if ((await ev(`typeof frameAt === 'function'`)).result.result.value) break; await sleep(250); }
const r0 = await ev('window.ready'); if (r0.result?.exceptionDetails) { console.error(JSON.stringify(r0.result.exceptionDetails)); process.exit(1); }
const fontsOk = (await ev(`document.fonts.check('500 40px "IBM Plex Mono"') && document.fonts.check('400 40px "IBM Plex Sans"')`)).result.result.value;
console.log('fonts loaded:', fontsOk);
const times = only ? only.split(',').map(Number) : Array.from({ length: 90 * fps }, (_, i) => i / fps);
let n = 0;
for (const t of times) {
  const m = await ev(`frameAt(${t}, '${lang}')`);
  if (m.result.exceptionDetails) { console.error('t=' + t, m.result.exceptionDetails.exception?.description); process.exit(1); }
  const name = only ? `t${String(t).replace('.', '_')}.jpg` : `f${String(n).padStart(5, '0')}.jpg`;
  writeFileSync(join(outDir, name), Buffer.from(m.result.result.value.split(',')[1], 'base64')); n++;
  if (!only && n % 300 === 0) console.log(n + ' / ' + times.length);
}
console.log('frames:', n); await ev('1').catch(() => {}); ws.send(JSON.stringify({ id: ++id, method: 'Browser.close' })); await sleep(500); chrome.kill('SIGKILL'); process.exit(0);
