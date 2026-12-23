// Die Stadt: Strassennetz, Häuserzeilen, Umland und Hindernisse
import * as T from 'three';
import { tor, torWand, inTorWand, platz as torPlatz, portale } from './tore.js';
import { V, Sammler, zufall, glatt, mix, leinwand, viele, lage, laubK, blattFern, kacheln } from './werkzeug.js';
import { hausBauer, promenade, laubNetz, wasser, ferne } from './stadt.js';
import { gelaende, bodenM, N, kabineBau } from './welten.js';

export const farbe = c => new T.Color(c);
export function schild(text, b, h, grund = '#5a3218', schrift = '#ffe9b8') {
  const t = leinwand(1024, Math.round(1024 * h / b), (c, w, q) => { c.fillStyle = grund; c.fillRect(0, 0, w, q); c.strokeStyle = schrift; c.lineWidth = q * .035; c.strokeRect(q * .09, q * .09, w - q * .18, q * .82); c.fillStyle = schrift; c.textAlign = 'center'; c.textBaseline = 'middle'; let s = q * .62; do c.font = `700 ${s}px Georgia, serif`; while (c.measureText(text).width > w * .86 && (s -= 2)); c.fillText(text, w / 2, q * .53); });
  const m = new T.Mesh(new T.PlaneGeometry(b, h), new T.MeshStandardMaterial({ map: t, roughness: .55 })); m.receiveShadow = true; return m;
}
// Masse der Stadt in Metern. Block 1 und 2 liegen zwischen Quai (x=0) und Marktgasse (x=-28.6)
export const PLAN = { quai: 0, gasse: -28.6, quer: [0, -76.6, -153.2], bloecke: [[-6.3, -70.3], [-82.9, -146.9]] };
export const hindernisse = { kasten: [], kreis: [] };
const gehwege = [];
export function hoehe(x, z) { for (const g of gehwege) if (x > g[0] && x < g[1] && z > g[2] && z < g[3]) return .14; return 0; }
export function schiebe(p, r, hoch = false) { // hält einen Kreis aus Wänden und Hindernissen heraus
  let t = 0; const n = V(), w = torWand('stadt', p, r); if (w) { t = 1; n.copy(w); } if (tor.innen) return t ? n : null; for (const k of hindernisse.kasten) { if (k.niedrig && hoch) continue; const cx = Math.min(Math.max(p.x, k[0]), k[1]), cz = Math.min(Math.max(p.z, k[2]), k[3]); let dx = p.x - cx, dz = p.z - cz, d = Math.hypot(dx, dz); if (d >= r) continue; if (d < 1e-6) { const a = [p.x - k[0], k[1] - p.x, p.z - k[2], k[3] - p.z], i = a.indexOf(Math.min(...a)); dx = i < 2 ? (i ? 1 : -1) : 0; dz = i > 1 ? (i > 2 ? 1 : -1) : 0; d = -a[i]; p.x += dx * (r - d); p.z += dz * (r - d); } else { dx /= d; dz /= d; p.x += dx * (r - d); p.z += dz * (r - d); } t = Math.max(t, r - d); n.set(dx, 0, dz); }
  for (const k of hindernisse.kreis) { const dx = p.x - k[0], dz = p.z - k[1], d = Math.hypot(dx, dz), R = r + k[2]; if (d < R && d > 1e-6) { p.x = k[0] + dx / d * R; p.z = k[1] + dz / d * R; t = Math.max(t, R - d); n.set(dx / d, 0, dz / d); } }
  return t ? n : null;
}
export const imHaus = (x, z, y) => inTorWand('stadt', x, y, z) || y < 9 && hindernisse.kasten.some(k => !k.niedrig && !k.offen && x > k[0] && x < k[1] && z > k[2] && z < k[3]);

export async function baueOrt(M, melde) {
  const G = new T.Group(), zonen = [], tueren = [], kas = hindernisse.kasten, matr = (x, z, d) => new T.Matrix4().makeRotationY(d).setPosition(x, 0, z), breit = [6.2, 7.4, 5.6, 6.8, 5.8, 7.2, 6.4], bunt = ['#e8a06f', '#efd2a0', '#d9785e', '#9cc4b4', '#f0c25e', '#e8b9a6', '#cfe0d4', '#d98f88', '#f3e3c4', '#8fb3bf']; let baeck, nr = 0;
  // Zeile: von a nach b entlang einer Achse, Fassade schaut in Richtung dreh
  const zeile = (fest, a, b, achse, dreh, o = {}) => {
    const L = Math.abs(b - a), ws = []; let s = 0; for (let i = nr; s < L - 2.8; i++) { ws.push(breit[i % 7]); s += breit[i % 7]; } const n0 = nr, seed = 40 + nr * 7; nr += ws.length;
    for (const fein of [true, false]) {
      const B = new Sammler(), r = zufall(seed), bl = [], bu = [], haus = hausBauer(M, B, r, bl, bu, fein), fr = zufall(seed + 1); let p = 0, alt = -1;
      ws.forEach((w0, i) => { const w = w0 * L / s, m = a + Math.sign(b - a) * (p + w / 2); p += w; let f; do f = fr() * bunt.length | 0; while (f === alt); alt = f; const erst = i === 0, letzt = i === ws.length - 1, links = achse === 'z' ? (dreh > 0 ? 1 : -1) : (dreh ? -1 : 1), steig = Math.sign(b - a) * (achse === 'z' ? -1 : 1) * links, opt = { seite: o.seiten && (erst ? -steig : letzt ? steig : 0) }, ist = o.baeckerei === i; if (ist) Object.assign(opt, { holz: '#7b4a26', markise: '#c8402c' });
        const h = haus(achse === 'z' ? matr(fest, m, dreh) : matr(m, fest, dreh), w, ist ? 2 : 2 + (fr() * 2.4 | 0), ist ? '#f4dcae' : bunt[f], n0 + i, opt); if (fein) { tueren.push(h); if (ist) { baeck = h; h.baeckerei = true; } } });
      const g = B.fertig(fein); g.add(laubNetz(M, r, bl, bu, fein)); g.visible = !fein; G.add(g); if (fein) zonen.push({ fein: g }); else zonen.at(-1).grob = g;
    }
    const v = 7, d = V(Math.sin(dreh), 0, Math.cos(dreh)), vor = .55, z = zonen.at(-1); z.k = achse === 'z' ? [Math.min(fest - d.x * v, fest + d.x * vor), Math.max(fest - d.x * v, fest + d.x * vor), Math.min(a, b), Math.max(a, b)] : [Math.min(a, b), Math.max(a, b), Math.min(fest - d.z * v, fest + d.z * vor), Math.max(fest - d.z * v, fest + d.z * vor)]; kas.push(z.k);
  };
  const O = Math.PI / 2, [b1, b2] = PLAN.bloecke, schritte = [() => zeile(-6.3, b1[0], b1[1], 'z', O, { seiten: 1, baeckerei: 2 }), () => zeile(-22.3, b1[0], b1[1], 'z', -O, { seiten: 1 }), () => zeile(-6.3, b2[0], b2[1], 'z', O, { seiten: 1 }), () => zeile(-22.3, b2[0], b2[1], 'z', -O, { seiten: 1 }), () => zeile(-34.9, -4.6, b1[1], 'z', O), () => zeile(-34.9, b2[0], -148.6, 'z', O), () => zeile(6.3, -34.9, -6.3, 'x', Math.PI), () => zeile(-159.5, -34.9, -6.3, 'x', 0)];
  for (let i = 0; i < schritte.length; i++) { schritte[i](); await melde(.35 + i / schritte.length * .4, 'Häuser'); }
  // Hof zwischen den Rückseiten ist geschlossen
  const B = new Sammler(); for (const [z0, z1] of PLAN.bloecke) { for (const z of [z0 - .2, z1 + .2]) { B.box(2.2, 2.6, .4, -14.3, 1.3, z, M.stein, '#cbbfad'); B.box(2.3, .14, .56, -14.3, 2.66, z, M.stein, '#d8ccb8'); } kas.push([-16, -12.6, z1, z0]); }
  // Strassen, Gehwege, Randsteine
  const ebene = (x0, x1, z0, z1, y, mat, f) => { const b = x1 - x0, l = z1 - z0, g = new T.PlaneGeometry(b, l), u = g.attributes.uv; for (let i = 0; i < 4; i++) u.setXY(i, x0 + u.getX(i) * b, z1 - u.getY(i) * l); B.an(g, (x0 + x1) / 2, y, (z0 + z1) / 2, mat, f, [-Math.PI / 2, 0, 0]); };
  ebene(-34.9, 3.7, -159.5, 6.3, 0, M.pflaster, '#d9d0c6');
  const weg = (x0, x1, z0, z1, f = '#d8cbb8') => { gehwege.push([x0, x1, z0, z1]); ebene(x0, x1, z0, z1, .14, M.platte, f); for (const x of [x0, x1]) B.box(.24, .17, z1 - z0, x, .075, (z0 + z1) / 2, M.stein, '#c9c0b2'); for (const z of [z0, z1]) B.box(x1 - x0, .17, .24, (x0 + x1) / 2, .075, z, M.stein, '#c9c0b2'); };
  for (const [z0, z1] of PLAN.bloecke) weg(-24.9, -3.7, z1 - 2.6, z0 + 2.6); weg(-34.9, -32.3, -70.3, 6.3); weg(-34.9, -32.3, -159.5, -82.9); weg(-32.3, -3.7, 3.7, 6.3); weg(-32.3, -3.7, -159.5, -156.9); weg(3.7, 8.3, -160, 7, '#e0d3bf');
  B.box(.7, .3, 169, 8.3, .1, -76.6, M.stein, '#d3c7b4'); B.box(.5, 3, 169, 8.45, -1.5, -76.6, M.stein, '#8f897d'); kas.push(Object.assign([7.85, 60, -170, 20], { offen: true }));
  // Abschluss der Quaistrasse: Mauer mit Hecke
  const lb = [], lu = [], rl = zufall(77); for (const z of [7.4]) { for (const [x, b] of [[-5.9, 1.4], [6.9, 2.8]]) { B.box(b, 1.5, .5, x, .75, z, M.stein, '#cbbfad'); B.box(b + .2, .14, .7, x, 1.56, z, M.stein, '#e0d5c2'); } for (const x of [7.9]) { B.box(.8, 2.1, .8, x, 1.05, z, M.stein, '#d8ccb8'); B.an(new T.SphereGeometry(.34, 18, 14), x, 2.4, z, M.stein, '#e0d5c2'); } for (let i = 0; i < 160; i++) lb.push({ p: V(5.6 + rl() * 2.6, 1.6 + rl() * .55, z + (rl() - .5) * .7), s: .12, c: farbe('#4b8a3a').multiplyScalar(.7 + rl() * .5) }); kas.push(Object.assign([-7, -5.2, z - .35, z + .35], { offen: true }), Object.assign([5.4, 9, z - .35, z + .35], { offen: true })); } G.add(portale(M, 'stadt'));
  await melde(.78, 'Quai');
  // Zwei Abschnitte Promenade
  for (const [i, z] of [[0, 6], [1, -78]]) { const P = new Sammler(), r = zufall(90 + i), bl = []; promenade(M, P, r, bl); const g = P.fertig(); g.add(laubNetz(M, r, bl, [{ p: V(5, 0, -5), s: .001, c: '#fff' }], true)); g.position.z = z; G.add(g);
    for (let k = 0; k < 6; k++) { const q = z - k * 14 - 5; hindernisse.kreis.push([4.35, q, .2], [5.5, q - 7, .24]); kas.push(Object.assign([6.2, 6.85, q - 3.5, q - 1.7], { niedrig: true })); } for (const [x, q] of [[7.2, -21], [6.9, -52], [7.2, -73]]) { hindernisse.kreis.push([x + .1, z + q - .3, .95], [x - 1, z + q + .3, .34]); } }
  await melde(.84, 'Garage');
  // Autohaus am Ende der mittleren Querstrasse
  { const x = -37.6, z = -76.6, cr = '#f1ead9', ro = '#c8321f'; B.box(9, 5.4, 12.4, x - 4.4, 2.7, z, M.putz, cr); B.box(9.6, .3, 13, x - 4.4, 5.5, z, M.stein, '#d8ccb8'); B.box(.3, 1.15, 12.6, x + .16, 4.65, z, M.lack, ro); ebene(x - .2, -34.8, z - 6.3, z + 6.3, .02, M.platte, '#d8cbb8');
    for (const q of [-3.6, 0]) { B.box(.12, 3.5, 3.2, x + .12, 1.75, z + q, M.glasd); for (const e of [-1.6, -.55, .55, 1.6]) B.box(.16, 3.5, .1, x + .16, 1.75, z + q + e, M.metall, '#5d676c'); for (const e of [.05, 1.2, 2.35, 3.5]) B.box(.16, .1, 3.3, x + .16, e, z + q, M.metall, '#5d676c'); } B.box(.1, 3.3, 2.9, x + .1, 1.65, z + 3.9, M.lack, '#2f6b86'); for (let q = 0; q < 8; q++) B.box(.14, .04, 2.9, x + .12, .4 + q * .4, z + 3.9, M.metall, '#25566c');
    for (const q of [-5.2, 5.6]) { B.an(new T.CylinderGeometry(.33, .33, .22, 24), x + .9, .13, z + q, M.matt, '#1b1c1e'); B.an(new T.CylinderGeometry(.33, .33, .22, 24), x + .9, .36, z + q, M.matt, '#232427'); B.an(new T.CylinderGeometry(.33, .33, .22, 24), x + .9, .59, z + q, M.matt, '#1b1c1e'); }
    const s = schild('GARAGE BENI', 7, .95, ro, '#fff6e2'); s.position.set(x + .33, 4.65, z); s.rotation.y = O; G.add(s); kas.push([x - 9, x + .3, z - 6.4, z + 6.4]); kas.push([-60, -41.7, -170, 20]); }
  // Bäckereischild und Bretzel
  { const s = schild('BÄCKEREI ROSA', baeck.lb, .42); s.position.copy(baeck.schild).addScaledVector(baeck.d, .02); s.rotation.y = O; G.add(s); const pt = baeck.tuer, sg = Math.sign(baeck.schild.z - pt.z); const kn = new T.CatmullRomCurve3([[-.1, -.3], [-.33, -.1], [-.4, .15], [-.22, .36], [0, .16], [.14, -.08], [.3, -.3], [.1, -.34], [-.1, -.08], [0, .16], [.22, .36], [.4, .15], [.33, -.1], [.1, -.3]].map((q, i) => V((i % 5 - 2) * .012, q[1], q[0]))); const y = 3.75, xx = pt.x + .75, zz = pt.z + sg * .95; B.an(new T.TubeGeometry(kn, 120, .058, 12), xx, y - .55, zz, M.lack, '#b8692a', [0, O, 0]); B.rohr(V(pt.x, y, zz), V(pt.x + 1.25, y, zz), .024, M.metall, '#2a2a2c'); for (const q of [-.22, .22]) B.rohr(V(xx + q, y, zz), V(xx + q, y - .22, zz), .01, M.metall, '#2a2a2c'); }
  const g0 = B.fertig(); g0.add(laubNetz(M, rl, lb, [{ p: V(5, 0, -5), s: .001, c: '#fff' }], true)); G.add(g0); await melde(.88, 'Hügel');
  // Umland
  const H = (x, z) => { if (x > -9 && x < 11 && z > -172 && z < -150) return -.6; const d = Math.max(-43 - x, z - 9, -162 - z, 0), im = d === 0 ? -.6 : 0, h = mix(-.6, glatt(0, 90, d) * 26 + (N(x * .02, z * .02, 5) - .4) * 9 * glatt(4, 40, d) - .1, torPlatz('stadt', x, z, 17, 34)); return mix(-7, im || h, glatt(17, 5, x)); };
  G.add(kacheln(gelaende(-330, 40, -380, 200, 150, 200, H, (x, y, z) => { const k = N(x * .05, z * .05, 5); return y < .2 && x > 0 ? farbe('#e2cf9f') : farbe('#7ea04c').lerp(farbe('#4f7f3a'), k).multiplyScalar(.75 + N(x * .3, z * .3, 3) * .5); }, bodenM(5))));
  { const K1 = new Sammler(), r = zufall(12), bm = new T.MeshStandardMaterial({ ...laubK(), vertexColors: true, roughness: .8, side: T.DoubleSide }), l = [], st = []; for (let q = 0; q < 22; q++) { const y = 1 - 2 * (q + .5) / 22, a = q * 2.4, s = Math.sqrt(1 - y * y), n = V(Math.cos(a) * s, y * .8 + .25, Math.sin(a) * s).normalize(); K1.add(blattFern, bm, farbe('#fff').multiplyScalar(.62 + .38 * glatt(-.8, .8, y)), lage(n.clone().multiplyScalar(.52), V(r() - .5, .8, r() - .5), n, 1.05, 1.05)); } for (let i = 0; i < 9000 && l.length < 620; i++) { const x = -250 + r() * 262, z = -300 + r() * 420, y = H(x, z), d = Math.max(-47 - x, z - 13, -166 - z); if (d < 0 || y < .4 || torPlatz('stadt', x, z, 15, 22) < 1 || r() > .25 + N(x * .02 + 9, z * .02, 4)) continue; const s = 3 + r() * 2.4; l.push({ m: new T.Matrix4().compose(V(x, y + s * .85, z), new T.Quaternion().setFromAxisAngle(V(0, 1, 0), r() * 6), V(s, s, s)), c: farbe('#fff').setHSL(.25 + r() * .06, .4, .24 + r() * .1) }); st.push({ m: new T.Matrix4().compose(V(x, y + s * .25, z), new T.Quaternion(), V(1, s * .8, 1)), c: '#6d553c' }); } const m = K1.fertig().children[0], b = viele(m.geometry, bm, l), c = viele(new T.CylinderGeometry(.14, .2, 1, 6), new T.MeshStandardMaterial({ roughness: .9 }), st); b.castShadow = c.castShadow = false; G.add(b, c); }
  // Gondelbahn nach Firnwald am Ende des Quais
  const bahn = { p: V(1, 0, -158.7), kab: [], seil: null };
  { const Q = new Sammler(), z = -160.9, ro = '#c8321f'; Q.box(13.4, .5, 9, 1, 5.75, z - 3.6, M.stein, '#d8ccb8'); Q.box(13.8, .18, 9.4, 1, 6.05, z - 3.6, M.metall, '#5d676c'); Q.box(13, 5.6, .3, 1, 2.8, z - 7.8, M.putz, '#f1ead9'); for (const x of [-5.3, 7.3]) { Q.box(.4, 5.6, 8, x, 2.8, z - 3.8, M.putz, '#f1ead9'); Q.box(.7, 5.6, .7, x, 2.8, z + .55, M.stein, '#d8ccb8'); }
    Q.box(12.2, .9, .35, 1, 5.05, z + .7, M.lack, ro); for (const x of [-3.2, 5.2]) { Q.box(3.4, 3.4, .1, x, 2.3, z + .5, M.scheibe); Q.box(3.5, .7, .3, x, .35, z + .5, M.holz, '#8a5a34'); for (const e of [-1.7, 0, 1.7]) Q.box(.1, 4, .16, x + e, 2.5, z + .52, M.metall, '#5d676c'); Q.box(3.5, .1, .18, x, 4.05, z + .52, M.metall, '#5d676c'); } Q.box(3.3, .06, 7.6, 1, .03, z - 3.4, M.platte, '#d8cbb8'); Q.an(new T.TorusGeometry(1.9, .12, 10, 48), 1, 4.5, z - 4.6, M.metall, '#c9a23a', [Math.PI / 2, 0, 0]); for (let i = 0; i < 4; i++) Q.box(3.7, .08, .14, 1, 4.5, z - 4.6, M.metall, '#c9a23a', [0, i * Math.PI / 4, 0]);
    const s = schild('GONDELBAHN FIRNWALD', 9.6, .72, ro, '#fff6e2'); s.position.set(1, 5.05, z + .89); G.add(s); const pk = [V(1, 4.6, z - 4), V(1, 7.2, z - 10)]; for (let i = 1; i <= 4; i++) { const zz = z - 10 - i * 34, y = H(1, zz) + 13; Q.rohr(V(1, H(1, zz) - 1, zz), V(1, y + .8, zz), .5, M.metall, '#a9b4ba', .3, 16); Q.box(4.6, .3, .4, 1, y + .7, zz, M.metall, '#8f9ba2'); pk.push(V(1, y - 1.2 + i * .1, zz + 17), V(1, y, zz)); } bahn.seil = new T.CatmullRomCurve3(pk); for (const x of [-1.8, 1.8]) Q.an(new T.TubeGeometry(bahn.seil, 90, .045, 6), x, 0, 0, M.metall, '#3b4044'); G.add(Q.fertig()); const ka = kabineBau(M); for (let i = 0; i < 6; i++) { const k = i ? ka.clone() : ka; G.add(k); bahn.kab.push(k); } kas.push([-5.6, 7.6, z - 8, z + .75]); }
  bahn.bewege = t => bahn.kab.forEach((k, i) => { const w = ((i / 6 + t * .012) % 1 + 1) % 1 * 2, u = w < 1 ? w : 2 - w, p = bahn.seil.getPoint(u); k.position.set(p.x + (w < 1 ? 1.8 : -1.8), p.y, p.z); });
  const { w, uhr } = wasser(); G.add(w, ferne(M));
  // Nur nahe Häuserzeilen in voller Feinheit zeichnen
  const waehle = (p, weit) => { for (const z of zonen) { const d = Math.hypot(Math.max(z.k[0] - p.x, p.x - z.k[1], 0), Math.max(z.k[2] - p.z, p.z - z.k[3], 0)), f = d < weit; z.fein.visible = f; z.grob.visible = !f; } };
  return { g: G, meer: w, uhr, tueren, baeck, waehle, bahn };
}
