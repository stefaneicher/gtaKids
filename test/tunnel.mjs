// Läuft und fährt durch alle Tunnel hin und zurück und prüft, dass Welten im Hintergrund entstehen, ohne Ladebild
import { chromium } from 'playwright';
import http from 'node:http'; import fs from 'node:fs'; import path from 'node:path';
const wurzel = path.resolve(import.meta.dirname, '../spiel'), typ = { '.js': 'text/javascript', '.html': 'text/html' };
const server = http.createServer((q, r) => fs.readFile(path.join(wurzel, path.normalize(q.url.split('?')[0])), (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': typ[path.extname(q.url.split('?')[0])] || 'text/plain' }); r.end(d); }));
await new Promise(f => server.listen(0, f));
const b = await chromium.launch({ channel: process.env.BROWSER_KANAL, args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader'] }), fehler = [], nur = process.argv.slice(2);
async function lauf(name, still, f) {
  if (nur.length && !nur.includes(name)) return; const p = await b.newPage({ viewport: { width: 560, height: 260 }, isMobile: true, hasTouch: true }); p.setDefaultTimeout(110000);
  p.on('pageerror', e => fehler.push(`${name}: ${e.message}`)); p.on('console', m => { if (m.type() === 'error' && !/favicon|404/.test(m.text())) fehler.push(`${name}: ${m.text()}`); else if (/^· /.test(m.text())) console.log(m.text()); });
  await p.addInitScript(still => { if (still) window.STANDBILD = 1; localStorage.setItem('losland-0', JSON.stringify({ v: 1, m: 8, muenzen: 9, sterne: [1], medaillen: {}, b: 8, u: 9, land: { g: 8, teile: [0, 1, 2, 3], orte: ['dorf'], pruef: 1 } })); }, still);
  await p.goto(`http://localhost:${server.address().port}/index.html?leicht=1`); await p.waitForFunction(() => window.spiel);
  try { await p.evaluate(f); } catch (e) { fehler.push(`${name}: ${e.message}`); } await p.close();
}
const hinher = `async ziel => { const s = spiel, dt = 1 / 30, muss = (w, t) => { if (!w) throw Error(t + ' (' + [s.hier, s.held.p.x.toFixed(1), s.held.p.z.toFixed(1), s.held.y.toFixed(1), 'Tunnel ' + (s.tor.innen ? s.tor.i : '-'), 'Kamera ' + s.cam.g.toFixed(2)].join(' ') + ')'); };
  document.querySelector('#menue .haupt').click(); let n = 0; while (s.offen) { muss(n++ < 40, 'Gespräch endet nicht'); document.querySelector('#rede button').click(); } if (s.offen === undefined) throw Error('spiel fehlt');
  await s.baue(ziel); const gehe = nach => { s.tasten.clear(); s.tasten.add('w'); let i = 0, y = s.held.y; while (s.hier !== nach || s.tor.innen) { muss(i++ < 1100, 'Kommt nicht nach ' + nach); s.tick(dt); muss(document.querySelector('#laden').hidden, 'Ladebild erscheint'); } s.tasten.clear(); return i / 30; };
  return { s, muss, gehe }; }`;
const fuss = (ziel, name) => new Function(`return (async () => { const { s, muss, gehe } = await (${hinher})('${ziel}');
  s.setzeZuTor('${ziel}'); const a = gehe('${ziel}'); for (let i = 0; i < 20; i++) s.tick(1 / 30); muss(Math.abs(s.held.y - s.TORE.${ziel}[0].y) < 1.2, 'Falsche Höhe'); s.setzeZuTor('stadt'); const z = gehe('stadt'); console.log('· ${name}: hin ' + a.toFixed(0) + ' s, zurück ' + z.toFixed(0) + ' s'); })()`);
const fahrt = new Function(`return (async () => { const { s, muss, gehe } = await (${hinher})('land'); for (const art of ['velo', 'auto']) { s.setzeZuTor('land'); s.fahrzeug(art); s.tick(1 / 30); muss(s.held.fz?.art === art, 'Sitzt nicht auf: ' + art); const a = gehe('land'); muss(s.BG.fz?.art === art, 'In Grünau fehlt: ' + art);
  for (let i = 0; i < 10; i++) s.tick(1 / 30); s.zumTor(); const z = gehe('stadt'); muss(s.held.fz?.art === art, 'In der Stadt fehlt: ' + art); s.steigAus(); console.log('· Mit ' + art + ': hin ' + a.toFixed(0) + ' s, zurück ' + z.toFixed(0) + ' s'); }
  s.setzeZuTor('berg'); s.fahrzeug('velo'); s.tasten.add('w'); for (let i = 0; i < 90; i++) s.tick(1 / 30); muss(!s.tor.innen, 'Velo fährt in den Eistunnel'); })()`);
// Mit laufendem Bild: Die Welt entsteht im Hintergrund, kein Bild darf lange stehen
const echt = new Function(`return (async () => { const s = spiel; while (!document.querySelector('#laden').hidden) await new Promise(f => setTimeout(f, 100)); document.querySelector('#menue .haupt').click(); while (s.offen) document.querySelector('#rede button').click(); s.setzeZuTor('berg'); s.held.p.x += 14; const t0 = performance.now(), l = []; let bau = 0; const ob = new PerformanceObserver(e => { for (const q of e.getEntries()) l.push(Math.round(q.duration)); }); ob.observe({ type: 'longtask' });
  while (!s.warm.includes('berg')) { if (performance.now() - t0 > 85000) throw Error('Firnwald wird nicht im Hintergrund fertig: ' + s.warm); if (!document.querySelector('#laden').hidden) throw Error('Ladebild erscheint: ' + document.querySelector('#stand').textContent); await new Promise(f => setTimeout(f, 200)); } l.sort((a, b) => b - a); console.log('· Firnwald im Hintergrund gebaut in ' + ((performance.now() - t0) / 1000).toFixed(0) + ' s, längste Arbeitsblöcke ' + l.slice(0, 6).join(', ') + ' ms'); })()`);
await Promise.all([lauf('fahren', 1, fahrt), lauf('echt', 0, echt), lauf('gruenau', 1, fuss('land', 'Zu Fuss nach Grünau')), lauf('firnwald', 1, fuss('berg', 'Zu Fuss nach Firnwald')), lauf('kalinos', 1, fuss('bucht', 'Zu Fuss nach Kalinos'))]);
await b.close(); server.close(); if (fehler.length) { console.error(fehler.join('\n')); process.exit(1); } console.log('Tunnel in Ordnung');
