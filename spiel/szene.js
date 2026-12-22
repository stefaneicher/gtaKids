import * as T from 'three';
import { V } from './werkzeug.js';
import { R, S, K, M, ao, sonne, leinw, guete, zeit, zt, richt, groesse, zeichne } from './bild.js';
import { baueVelo } from './velo.js';
import { person } from './person.js';
import { LANG, abschnitt, wasser, ferne, glacewagen } from './stadt.js';
import { schnee, bucht, flug } from './welten.js';

function stadt() {
  const g = new T.Group(), a = abschnitt(M, 21), fernab = abschnitt(M, 21, false); fernab.traverse(o => o.castShadow = false); const teile = [a, a.clone(), fernab, fernab.clone()]; g.add(...teile); // ferne Abschnitte vereinfacht
  const { w, uhr } = wasser(), f = ferne(M), wagen = glacewagen(M), ve = baueVelo(), held = new T.Group(); g.add(w, f, wagen, held); held.add(ve.g);
  const pe = person({ becken: [0, 1.02, .28], brust: [0, 1.42, .02], kopf: [0, 1.7, -.09], haende: [[-.325, 1.1, -.2], [.325, 1.1, -.2]], ellbogen: [.8, -.6, .55], handrichtung: [0, -.25, -1], oben: '#2f7f86', unten: '#2f4a6b', helm: '#e2472f', rucksack: '#f0a928', haar: '#6b3f22' }); held.add(pe); let blick = 0;
  return { g, meer: w, zeit: 'tag', folge: 1.3, bewege(t) {
    const weg = 20 + t * 5.2, z = -weg, ab = Math.floor((weg - 14) / LANG); teile.forEach((e, i) => e.position.z = -(ab + i) * LANG); const x = Math.sin(weg * .06) * .7 + .5, l = Math.cos(weg * .06) * .06; held.position.set(x, 0, z); held.rotation.set(0, -l * .7, -l * .8);
    for (const q of ve.raeder) q.rotation.x = -weg / .343; const k = -weg * .95; ve.kurbel.rotation.x = k; const p = [-1, 1].map((s, i) => { const a = k + (s > 0 ? 0 : Math.PI), v = V(s * .13, ve.K.y + Math.cos(a) * .16, ve.K.z + Math.sin(a) * .16); ve.pedale[i].position.copy(v); return v.add(V(0, .026, .02)); }); pe.userData.beine(p[0], p[1]); blick = Math.sin(t * .5) ** 3 * .6; pe.userData.kopf.rotation.y = blick;
    wagen.position.set(-1.7 + Math.sin(t * .4) * .2, Math.sin(t * 9) * .006, z - 11.5 - Math.sin(t * .3) * 1.5); wagen.rotation.y = -Math.sin(t * .4 + 1.5) * .03; w.position.z = Math.round(z / 15.5556) * 15.5556; f.position.z = z; uhr.value = t; return { p: held.position, gier: 0 }; } };
}
const bauen = { stadt, schnee: () => schnee(M), bucht: () => bucht(M), flug: () => flug(M) }, fertig = {}, sicht = { stadt: [.16, .1, 3.3], schnee: [.24, .2, 4.4], bucht: [.3, .13, 6.2], flug: [.42, .17, 13.5] }, blick = { gier: 0, neig: 0, weit: 1 }; let welt, t = 0;
function zeige(n) { if (welt) S.remove(welt.g); welt = fertig[n] ||= bauen[n](); S.add(welt.g); zeit(welt.zeit); [blick.gier, blick.neig, blick.weit] = sicht[n]; ao.updateGtaoMaterial(n === 'flug' ? { radius: 5, distanceExponent: 1, thickness: 6, scale: 1.2, samples: 12 } : { radius: .55, distanceExponent: 1, thickness: 1, scale: 1.3, samples: 12 }); t = 3; for (const b of document.querySelectorAll('[data-welt]')) b.ariaPressed = b.dataset.welt === n; }
function bild(dt) { t += dt; const o = welt.bewege(t), z = o.p.clone().add(V(0, welt.folge, 0)), g = blick.gier + o.gier, c = Math.cos(blick.neig) * blick.weit; const s = z.clone().add(V(0, 0, -(zt.vor ?? 6))); if (zt.vor) s.y = 0; sonne.position.copy(s).addScaledVector(richt, 45 + zt.weite * 2); sonne.target.position.copy(s); K.position.set(z.x + Math.sin(g) * c, z.y + Math.sin(blick.neig) * blick.weit, z.z + Math.cos(g) * c); K.lookAt(z.add(V(0, blick.weit * .06, 0))); zeichne(welt.meer); }
let zug = null, zwei = 0; const finger = new Map();
leinw.addEventListener('pointerdown', e => { finger.set(e.pointerId, e); leinw.setPointerCapture(e.pointerId); zwei = 0; }); leinw.addEventListener('pointermove', e => { const a = finger.get(e.pointerId); if (!a) return; finger.set(e.pointerId, e); if (finger.size === 1) { blick.gier -= (e.clientX - a.clientX) * .006; blick.neig = Math.min(1.2, Math.max(.02, blick.neig + (e.clientY - a.clientY) * .004)); } else { const [p, q] = [...finger.values()], d = Math.hypot(p.clientX - q.clientX, p.clientY - q.clientY); if (zwei) weite(blick.weit * zwei / d); zwei = d; } }); for (const n of ['pointerup', 'pointercancel']) leinw.addEventListener(n, e => { finger.delete(e.pointerId); zwei = 0; });
const weite = w => blick.weit = Math.min(26, Math.max(1.4, w)); leinw.addEventListener('wheel', e => weite(blick.weit * (1 + e.deltaY * .001)), { passive: true }); void zug;
const laden = document.getElementById('laden'), wechsel = n => { laden.hidden = false; setTimeout(() => { zeige(n); bild(0); laden.hidden = true; }, 60); };
for (const b of document.querySelectorAll('[data-welt]')) b.onclick = () => wechsel(b.dataset.welt);
addEventListener('resize', groesse); window.probe = { R, get dreiecke() { return summeD; }, stelle(o) { zeige(o.welt); Object.assign(blick, o); t = o.t ?? 3; if (o.stufe != null) guete.stufe = o.stufe; groesse(); laden.hidden = true; bild(0); R.info.autoReset = false; R.info.reset(); bild(0); summeD = R.info.render.triangles; } }; let summeD = 0;
if (!window.STANDBILD) { groesse(); setTimeout(() => { zeige('stadt'); laden.hidden = true; let vor = 0, zaehl = 0, summe = 0; const ruhig = matchMedia('(prefers-reduced-motion:reduce)').matches; R.setAnimationLoop(n => { const dt = Math.min(.05, (n - vor) / 1000); vor = n; bild(ruhig ? 0 : dt); zaehl++; summe += dt; if (zaehl === 45) { if (zaehl / summe < 26 && guete.stufe) { guete.stufe--; } zaehl = summe = 0; } }); }, 60); }
