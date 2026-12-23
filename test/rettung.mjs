// Echte Bildschleife statt Standbild: zeichnet das Spiel, und rettet es sich, wenn der Grafikchip aufgibt?
import { chromium } from 'playwright';
import http from 'node:http'; import fs from 'node:fs'; import path from 'node:path';
const wurzel = path.resolve(import.meta.dirname, '../spiel'), typ = { '.js': 'text/javascript', '.html': 'text/html' };
const server = http.createServer((q, r) => fs.readFile(path.join(wurzel, path.normalize(q.url)), (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': typ[path.extname(q.url)] || 'text/plain' }); r.end(d); }));
await new Promise(f => server.listen(0, f)); const url = `http://localhost:${server.address().port}/index.html`;
const b = await chromium.launch({ channel: process.env.BROWSER_KANAL, args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader'] }); let schlecht = 0;
const fall = async (name, opt, f, vorher) => { const c = await b.newContext({ viewport: { width: 320, height: 180 }, ...opt }), p = await c.newPage(), fehler = []; p.setDefaultTimeout(90000); p.on('pageerror', e => fehler.push(e.message)); try { if (vorher) await p.addInitScript(vorher); await p.goto(url); const r = await f(p); console.log(name, r ?? 'ok'); if (fehler.length) throw Error(fehler.join()); } catch (e) { schlecht++; console.log(name, 'FEHLER', e.message.split('\n')[0]); } await c.close(); };
const da = p => p.waitForFunction(() => window.spiel && document.getElementById('laden').hidden), bunt = async p => { await p.waitForTimeout(1500); if (await p.evaluate(() => new Promise(f => requestAnimationFrame(() => { spiel.male(); f(spiel.istLeer()); })))) throw Error('Leinwand ist leer'); };
await Promise.all([
  fall('Bildschleife', {}, async p => { await da(p); await bunt(p); }),
  fall('Touchgerät', { hasTouch: true, isMobile: true }, async p => { await da(p); await bunt(p); }),
  fall('Grafikchip gibt auf', {}, async p => { await da(p); await p.evaluate(() => { window.alt = 1; spiel.R.getContext().getExtension('WEBGL_lose_context').loseContext(); }); await p.waitForFunction(() => /einfacher neu/.test(document.getElementById('stand')?.textContent)); await p.waitForFunction(() => !window.alt && window.spiel && document.getElementById('laden').hidden); await bunt(p); const o = await p.evaluate(() => JSON.parse(localStorage.getItem('losland-opt')).stufe); if (o < 3) throw Error('Grafik nicht vereinfacht'); }),
  fall('Leere Leinwand', {}, async p => { await da(p); await p.waitForFunction(() => spiel.gs === 4); await bunt(p); }, () => { const q = WebGL2RenderingContext.prototype, alt = q.shaderSource; q.shaderSource = function (s, t) { return alt.call(this, s, t.includes('uniform vec2 px') ? t.replace(/gl_FragColor\s*=\s*vec4\(c,\s*1\.\)/, 'gl_FragColor=vec4(0.,0.,1.,1.)') : t); }; }),
  fall('Kein WebGL', {}, async p => { await p.waitForFunction(() => /keine 3D-Grafik/.test(document.getElementById('stand').textContent)); }, () => { HTMLCanvasElement.prototype.getContext = new Proxy(HTMLCanvasElement.prototype.getContext, { apply: (f, t, a) => /webgl/.test(a[0]) ? null : Reflect.apply(f, t, a) }); }),
]);
await b.close(); server.close(); process.exit(schlecht ? 1 : 0);
