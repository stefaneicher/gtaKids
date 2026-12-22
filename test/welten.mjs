// Startet jede Welt in einem echten Browser und prüft, dass sie fehlerfrei ein Bild zeichnet
import { chromium } from 'playwright';
import http from 'node:http'; import fs from 'node:fs'; import path from 'node:path';
const wurzel = path.resolve(import.meta.dirname, '../docs/grafikprobe'), typ = { '.js': 'text/javascript', '.html': 'text/html' };
const server = http.createServer((q, r) => fs.readFile(path.join(wurzel, path.normalize(q.url)), (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': typ[path.extname(q.url)] || 'text/plain' }); r.end(d); }));
await new Promise(f => server.listen(0, f));
const b = await chromium.launch({ channel: process.env.BROWSER_KANAL, args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader'] }); let schlecht = 0; fs.mkdirSync('bilder', { recursive: true });
await Promise.all(['stadt', 'schnee', 'bucht', 'flug'].map(async welt => {
  const p = await b.newPage({ viewport: { width: 640, height: 360 } }), fehler = []; p.setDefaultTimeout(150000);
  p.on('pageerror', e => fehler.push(e.message)); p.on('console', m => { if (m.type() === 'error' && !/favicon|404/.test(m.text())) fehler.push(m.text()); });
  try {
    await p.addInitScript(() => { window.STANDBILD = 1; }); await p.goto(`http://localhost:${server.address().port}/index.html`); await p.waitForFunction(() => window.probe);
    const n = await p.evaluate(w => { probe.stelle({ welt: w }); return probe.dreiecke; }, welt); await p.screenshot({ path: `bilder/${welt}.png` });
    if (n < 100000) fehler.push(`nur ${n} Dreiecke`); console.log(welt, n, fehler.length ? fehler : 'ok');
  } catch (e) { fehler.push(e.message); console.log(welt, fehler); } schlecht += fehler.length;
}));
await b.close(); server.close(); process.exit(schlecht ? 1 : 0);
