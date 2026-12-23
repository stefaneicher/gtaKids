// Gemeinsame Werkzeuge: Zufall, erzeugte Oberflächen, Geometrie-Sammler
import * as T from 'three';
import { mergeGeometries } from './vendor/BufferGeometryUtils.js';

export function zufall(s) { return () => { s |= 0; s = s + 0x6D2B79F5 | 0; let t = Math.imul(s ^ s >>> 15, 1 | s); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; }
export const mix = (a, b, t) => a + (b - a) * t;
export const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
export const glatt = (a, b, x) => { x = clamp((x - a) / (b - a)); return x * x * (3 - 2 * x); };
export const V = (x, y, z) => new T.Vector3(x, y, z);

const R = zufall(5), tab = Float32Array.from({ length: 65536 }, R);
const gitter = (x, y, p) => tab[(((y % p + p) % p) * 251 + ((x % p + p) % p) * 7 + p * 13) & 65535];
export function rausch(x, y, p) { // kachelbar mit Periode p
  const i = Math.floor(x), j = Math.floor(y); let u = x - i, v = y - j; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
  return mix(mix(gitter(i, j, p), gitter(i + 1, j, p), u), mix(gitter(i, j + 1, p), gitter(i + 1, j + 1, p), u), v);
}
export function fbm(u, v, p, okt = 5) { let s = 0, a = .5; for (let o = 0; o < okt; o++) { s += a * rausch(u * p, v * p, p); p *= 2; a *= .5; } return s; }

// f(u,v) -> [höhe, r, g, b, rauheit] mit Farben 0..1 (sRGB)
export function flaeche(n, staerke, f) {
  const h = new Float32Array(n * n), c = new Uint8Array(n * n * 4), r = new Uint8Array(n * n * 4), nn = new Uint8Array(n * n * 4);
  for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) {
    const i = y * n + x, o = f(x / n, y / n); h[i] = o[0];
    for (let k = 0; k < 3; k++) { c[i * 4 + k] = clamp(o[k + 1]) * 255; r[i * 4 + k] = clamp(o[4]) * 255; } c[i * 4 + 3] = r[i * 4 + 3] = 255;
  }
  for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) {
    const i = y * n + x, dx = (h[y * n + (x + n - 1) % n] - h[y * n + (x + 1) % n]) * staerke, dy = (h[((y + n - 1) % n) * n + x] - h[((y + 1) % n) * n + x]) * staerke, l = 1 / Math.hypot(dx, dy, 1);
    nn[i * 4] = (dx * l * .5 + .5) * 255; nn[i * 4 + 1] = (dy * l * .5 + .5) * 255; nn[i * 4 + 2] = (l * .5 + .5) * 255; nn[i * 4 + 3] = 255;
  }
  const tx = (d, srgb) => { const t = new T.DataTexture(d, n, n); t.wrapS = t.wrapT = T.RepeatWrapping; t.magFilter = T.LinearFilter; t.minFilter = T.LinearMipmapLinearFilter; t.generateMipmaps = true; t.anisotropy = 8; if (srgb) t.colorSpace = T.SRGBColorSpace; t.needsUpdate = true; return t; };
  return { map: tx(c, true), normalMap: tx(nn), roughnessMap: tx(r) };
}
export function stoff(tex, meter, extra = {}) { for (const k in tex) tex[k].repeat.set(1 / meter, 1 / meter); return gross(new T.MeshStandardMaterial({ ...tex, roughness: 1, vertexColors: true, ...extra })); }
// Arbeit in Häppchen: Wer viel baut, fragt zwischendurch satt() und wartet mit pause() auf das nächste Bild, damit das Spiel weiterläuft
export const luft = { ms: Infinity, t: 0, warte: [] }, satt = () => performance.now() - luft.t > luft.ms, pause = () => satt() ? new Promise(f => luft.warte.push(f)) : null;
export const weiter = ms => { luft.ms = ms; luft.t = performance.now(); const l = luft.warte; luft.warte = []; for (const f of l) f(); };
// Dieselbe Bau-Funktion (function*) am Stück oder in Häppchen
export const amStueck = g => { let s; while (!(s = g.next()).done); return s.value; }, langsam = async g => { let s; while (!(s = g.next()).done) if (satt()) await pause(); return s.value; };
export function leinwand(w, h, malen) { const c = document.createElement('canvas'); c.width = w; c.height = h; malen(c.getContext('2d'), w, h); const t = new T.CanvasTexture(c); t.colorSpace = T.SRGBColorSpace; t.anisotropy = 8; return t; }

// Sammelt viele Teile und verschmilzt sie je Material zu einem Netz
// Handy und Tablet: weniger Ecken, einfachere Oberflächen. Am Computer mit ?leicht=1 ausprobierbar, mit ?schoen=1 abschaltbar
export const LEICHT = !/[?&]schoen=1/.test(location.search) && (matchMedia('(pointer:coarse)').matches || /[?&]leicht=1/.test(location.search));
// Gleiche Zeilen (je w ganze Zahlen) finden: gibt zu jeder Zeile die Nummer der ersten gleichen
let tafel = new Int32Array(1 << 12); function erste(K, n, w) { let gr = 1 << 12; while (gr < n * 2) gr *= 2; if (tafel.length < gr) tafel = new Int32Array(gr); tafel.fill(0, 0, gr); const id = new Int32Array(n), mk = gr - 1; for (let i = 0; i < n; i++) { let h = 7; for (let k = 0; k < w; k++) { h = Math.imul(h ^ K[i * w + k], 0x9E3779B1); h ^= h >>> 15; } h &= mk; for (;;) { const j = tafel[h] - 1; if (j < 0) { tafel[h] = i + 1; id[i] = i; break; } let k = 0; while (k < w && K[j * w + k] === K[i * w + k]) k++; if (k === w) { id[i] = j; break; } h = h + 1 & mk; } } return id; }
// Gemeinsame Ecken nur einmal speichern und rechnen (sieht genau gleich aus)
export function indiziere(g) { if (g.index) return g; const A = Object.entries(g.attributes), n = g.attributes.position.count, w = A.reduce((s, [, a]) => s + a.itemSize, 0), K = new Int32Array(n * w); let o = 0; for (const [, a] of A) { const q = new Int32Array(new Float32Array(a.array).buffer), s = a.itemSize; for (let i = 0; i < n; i++) for (let k = 0; k < s; k++) K[i * w + o + k] = q[i * s + k]; o += s; }
  const id = erste(K, n, w), neu = new Int32Array(n); let m = 0; for (let i = 0; i < n; i++) if (id[i] === i) neu[i] = m++; const r = new T.BufferGeometry(); for (const [k, a] of A) { const s = a.itemSize, z = new Float32Array(m * s); for (let i = 0; i < n; i++) if (id[i] === i) for (let c = 0; c < s; c++) z[neu[i] * s + c] = a.array[i * s + c]; r.setAttribute(k, new T.BufferAttribute(z, s)); } const ix = m < 65536 ? new Uint16Array(n) : new Uint32Array(n); for (let i = 0; i < n; i++) ix[i] = neu[id[i]]; r.setIndex(new T.BufferAttribute(ix, 1)); return r; }
// Kleine Rundungen zusammenziehen: Ecken im gleichen Kästchen fallen zusammen, leere Dreiecke weg
export function vereinfache(g, zelle) { if (g.index) g = g.toNonIndexed(); const p = g.attributes.position, n = p.count; if (n < 90) return g; g.computeBoundingBox(); const s = g.boundingBox.getSize(V()), c = Math.min(zelle, Math.min(s.x, s.y, s.z) * .5); if (c < .001) return g; const P = new Int32Array(n * 3), N = g.attributes.normal, U = g.attributes.uv, F = g.attributes.color, w = 11, K = new Int32Array(n * w); for (let i = 0; i < n; i++) { const a = [Math.round(p.getX(i) / c), Math.round(p.getY(i) / c), Math.round(p.getZ(i) / c)]; P.set(a, i * 3); K.set(a, i * w); if (N) { K[i * w + 3] = Math.round(N.getX(i) * 1.5); K[i * w + 4] = Math.round(N.getY(i) * 1.5); K[i * w + 5] = Math.round(N.getZ(i) * 1.5); } if (U) { K[i * w + 6] = Math.round(U.getX(i) * 2); K[i * w + 7] = Math.round(U.getY(i) * 2); } if (F) { K[i * w + 8] = F.getX(i) * 12; K[i * w + 9] = F.getY(i) * 12; K[i * w + 10] = F.getZ(i) * 12; } }
  const po = erste(P, n, 3), vo = erste(K, n, w), z = []; for (let i = 0; i < n; i += 3) if (po[i] !== po[i + 1] && po[i + 1] !== po[i + 2] && po[i] !== po[i + 2]) z.push(i, i + 1, i + 2); if (!z.length) return g; const r = new T.BufferGeometry(); for (const [k, a] of Object.entries(g.attributes)) { const q = a.itemSize, l = new Float32Array(z.length * q), von = k === 'position' ? po : vo; z.forEach((i, j) => { for (let e = 0; e < q; e++) l[j * q + e] = a.array[von[i] * q + e]; }); r.setAttribute(k, new T.BufferAttribute(l, q)); } return r; }
// Grosses Gelände in Kacheln teilen, damit nur gezeichnet wird, was im Bild ist
export const kacheln = (m, n) => amStueck(kachelnG(m, n)); export function* kachelnG(m, n = 6) { const g = m.geometry, p = g.attributes.position, ix = g.index.array, G = new T.Group(); g.computeBoundingBox(); const b = g.boundingBox, s = b.getSize(V()), l = Array.from({ length: n * n }, () => []); for (let i = 0; i < ix.length; i += 3) l[Math.min(n - 1, (p.getX(ix[i]) - b.min.x) / s.x * n | 0) + n * Math.min(n - 1, (p.getZ(ix[i]) - b.min.z) / s.z * n | 0)].push(ix[i], ix[i + 1], ix[i + 2]); for (const k of l) if (k.length) { yield; const q = new T.BufferGeometry(), box = new T.Box3(), v = V(); for (const [a, w] of Object.entries(g.attributes)) q.setAttribute(a, w); q.setIndex(k); for (const i of k) box.expandByPoint(v.fromBufferAttribute(p, i)); q.boundingBox = box; q.boundingSphere = box.getBoundingSphere(new T.Sphere()); const o = new T.Mesh(q, m.material); o.receiveShadow = m.receiveShadow; o.castShadow = m.castShadow; G.add(o); } return G; }
export class Sammler {
  constructor() { this.t = new Map(); this.m = new T.Matrix4(); }
  add(geo, mat, farbe = '#fff', m) {
    let g = geo.index ? geo.toNonIndexed() : geo.clone();
    for (const k of Object.keys(g.attributes)) if (!['position', 'normal', 'uv', 'color'].includes(k)) g.deleteAttribute(k);
    const n = g.attributes.position.count; if (!g.attributes.uv) g.setAttribute('uv', new T.BufferAttribute(new Float32Array(n * 2), 2));
    if (!g.attributes.color) { const c = new T.Color(farbe), a = new Float32Array(n * 3); for (let i = 0; i < n; i++) c.toArray(a, i * 3); g.setAttribute('color', new T.BufferAttribute(a, 3)); }
    if (m) g.applyMatrix4(m); g.applyMatrix4(this.m);
    if (!this.t.has(mat)) this.t.set(mat, []); this.t.get(mat).push(g); return g;
  }
  box(w, h, d, x, y, z, mat, farbe, rot) {
    const g = new T.BoxGeometry(w, h, d), u = g.attributes.uv, s = [[d, h], [d, h], [w, d], [w, d], [w, h], [w, h]];
    for (let i = 0; i < 24; i++) { const [a, b] = s[i >> 2]; u.setXY(i, u.getX(i) * a, u.getY(i) * b); }
    const m = new T.Matrix4(); if (rot) m.makeRotationFromEuler(new T.Euler(...rot)); m.setPosition(x, y, z); return this.add(g, mat, farbe, m);
  }
  rohr(a, b, r, mat, farbe, r2 = r, seg = 10) {
    const d = b.clone().sub(a), g = new T.CylinderGeometry(r2, r, d.length(), seg, 1);
    const m = new T.Matrix4().compose(a.clone().add(b).multiplyScalar(.5), new T.Quaternion().setFromUnitVectors(V(0, 1, 0), d.normalize()), V(1, 1, 1)); return this.add(g, mat, farbe, m);
  }
  an(geo, x, y, z, mat, farbe, rot = [0, 0, 0], s = [1, 1, 1]) { return this.add(geo, mat, farbe, new T.Matrix4().compose(V(x, y, z), new T.Quaternion().setFromEuler(new T.Euler(...rot)), V(...s))); }
  fertig(schatten = true) { return amStueck(this.fertigG(schatten)); }
  *fertigG(schatten = true) {
    const g = new T.Group(); for (const [mat, l] of this.t) { const t = []; for (const q of l) { t.push(LEICHT ? vereinfache(q, schatten ? .035 : .12) : q); yield; } const z = mergeGeometries(t); yield; const m = new T.Mesh(indiziere(z), mat); m.castShadow = schatten && !mat.userData.ohneSchatten; m.receiveShadow = true; g.add(m); yield; } return g;
  }
}
// Schlauch entlang von Punkten [x,y,z,rx,ry]
// Weiche Normalen auch über Dreiecke ohne gemeinsame Ecken hinweg
export const weich = g => { g.computeVertexNormals(); const p = g.attributes.position, n = g.attributes.normal, m = new Map(), k = i => Math.round(p.getX(i) * 500) + ',' + Math.round(p.getY(i) * 500) + ',' + Math.round(p.getZ(i) * 500); for (let i = 0; i < p.count; i++) { const s = m.get(k(i)) || [0, 0, 0]; s[0] += n.getX(i); s[1] += n.getY(i); s[2] += n.getZ(i); m.set(k(i), s); } for (let i = 0; i < p.count; i++) { const [a, b, c] = m.get(k(i)), l = Math.hypot(a, b, c) || 1; n.setXYZ(i, a / l, b / l, c / l); } return g; };
export function schlauch(p, nu = 40, nv = 20) {
  const c = new T.CatmullRomCurve3(p.map(q => V(q[0], q[1], q[2]))), r = new T.CatmullRomCurve3(p.map(q => V(q[3], q[4] ?? q[3], 0)));
  const ort = (u, v) => {
    const o = c.getPoint(u), t = c.getTangent(u), s = V(1, 0, 0); s.addScaledVector(t, -s.dot(t)).normalize(); const n = V(0, 0, 0).crossVectors(s, t).normalize(), q = r.getPoint(u), a = v * Math.PI * 2, rx = Math.max(q.x, .001), ry = Math.max(q.y, .001);
    return { p: o.addScaledVector(s, Math.cos(a) * rx).addScaledVector(n, Math.sin(a) * ry), n: s.clone().multiplyScalar(Math.cos(a) / rx).addScaledVector(n, Math.sin(a) / ry).normalize(), t, r: rx };
  };
  const pos = [], uv = [], idx = [];
  for (let i = 0; i <= nu; i++) for (let j = 0; j <= nv; j++) { pos.push(...ort(i / nu, j / nv).p); uv.push(j / nv, i / nu); }
  for (let i = 0; i < nu; i++) for (let j = 0; j < nv; j++) { const a = i * (nv + 1) + j, b = a + nv + 1; idx.push(a, a + 1, b, a + 1, b + 1, b); }
  const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute(pos, 3)); g.setAttribute('uv', new T.Float32BufferAttribute(uv, 2)); g.setIndex(idx); g.computeVertexNormals();
  const N = g.attributes.normal, q = ort(.5, 0); if (V().fromBufferAttribute(N, (nu >> 1) * (nv + 1)).dot(q.n) < 0) { idx.reverse(); g.setIndex(idx); g.computeVertexNormals(); }
  for (let i = 0; i <= nu; i++) { const a = i * (nv + 1), b = a + nv, n = V().fromBufferAttribute(N, a).add(V().fromBufferAttribute(N, b)).normalize(); N.setXYZ(a, n.x, n.y, n.z); N.setXYZ(b, n.x, n.y, n.z); }
  return { g, ort };
}
// Eine gewölbte Feder: Wurzel im Ursprung, zeigt nach +Y, Oberseite +Z
export function federGeo(spitz = .6, seg = 6) {
  const pos = [], uv = [], col = [], idx = [];
  for (let i = 0; i <= seg; i++) {
    const t = i / seg, w = .5 * Math.pow(Math.sin(Math.PI * Math.pow(clamp(t * .93 + .055), spitz)), .62), z = -.16 * t * t + .02, s = .5 + .5 * glatt(0, .55, t);
    for (const k of [-1, 0, 1]) { pos.push(k * w, t, z - (k ? .07 : 0)); uv.push(.5 + k * w, t); col.push(s, s, s); }
    if (i < seg) { const a = i * 3; for (const k of [0, 1]) idx.push(a + k, a + k + 1, a + k + 3, a + k + 1, a + k + 4, a + k + 3); }
  }
  const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute(pos, 3)); g.setAttribute('uv', new T.Float32BufferAttribute(uv, 2)); g.setAttribute('color', new T.Float32BufferAttribute(col, 3)); g.setIndex(idx); g.computeVertexNormals(); return g;
}
const _x = V(), _y = V(), _z = V();
export function lage(p, richtung, oben, b, l) { _y.copy(richtung).normalize(); _z.copy(oben).addScaledVector(_y, -oben.dot(_y)).normalize(); _x.crossVectors(_y, _z); const m = new T.Matrix4().makeBasis(_x, _y, _z); m.scale(V(b, l, l)); m.setPosition(p); return m; }
export function viele(geo, mat, liste) { const m = new T.InstancedMesh(geo, mat, liste.length), c = new T.Color(); liste.forEach((e, i) => { m.setMatrixAt(i, e.m); m.setColorAt(i, c.set(e.c)); }); m.castShadow = m.receiveShadow = true; m.computeBoundingSphere(); return m; }
// Grossflächige Farbschwankung, damit sich Muster nicht sichtbar wiederholen
export function gross(m, skala = .35, st = .3) {
  m.onBeforeCompile = s => { s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nvarying vec3 vGr;').replace('#include <begin_vertex>', '#include <begin_vertex>\nvGr=(modelMatrix*vec4(position,1.)).xyz;');
    s.fragmentShader = s.fragmentShader.replace('#include <common>', `#include <common>\nvarying vec3 vGr; float gh(vec3 p){p=fract(p*.3183+.1);p*=17.;return fract(p.x*p.y*p.z*(p.x+p.y+p.z));} float gn(vec3 x){vec3 i=floor(x),f=fract(x);f=f*f*(3.-2.*f);return mix(mix(mix(gh(i),gh(i+vec3(1,0,0)),f.x),mix(gh(i+vec3(0,1,0)),gh(i+vec3(1,1,0)),f.x),f.y),mix(mix(gh(i+vec3(0,0,1)),gh(i+vec3(1,0,1)),f.x),mix(gh(i+vec3(0,1,1)),gh(i+vec3(1,1,1)),f.x),f.y),f.z);}`).replace('#include <map_fragment>', `#include <map_fragment>\nfloat gm=gn(vGr*${skala.toFixed(3)})*.6+gn(vGr*${(skala * 3.7).toFixed(3)})*.4; diffuseColor.rgb*=1.+(gm-.5)*${(st * 2).toFixed(3)};`).replace('#include <roughnessmap_fragment>', '#include <roughnessmap_fragment>\nroughnessFactor=clamp(roughnessFactor+(gm-.5)*.35,.05,1.);'); };
  m.customProgramCacheKey = () => 'gross' + skala + '_' + st; return m;
}
// Laub: eine Karte zeigt ein ganzes Büschel Blätter
function karte(malen) { const mk = alpha => leinwand(512, 512, (c, w, h) => { c.fillStyle = alpha ? '#000' : '#a8a8a8'; c.fillRect(0, 0, w, h); malen(c, alpha, zufall(6)); }); const map = mk(false), alphaMap = mk(true); alphaMap.colorSpace = T.NoColorSpace; return { map, alphaMap, alphaTest: .42 }; }
let _l, _n, _w;
export const laubK = () => _l ||= karte((c, alpha, r) => { for (let i = 0; i < 46; i++) { const a = r() * 6.283, q = Math.sqrt(r()) * 185, L = 58 + r() * 40, W = L * .3; c.save(); c.translate(256 + Math.cos(a) * q, 256 + Math.sin(a) * q); c.rotate(a + (r() - .5) * 2); const g = 185 + r() * 70 | 0; c.fillStyle = alpha ? '#fff' : `rgb(${g},${g},${g * .92 | 0})`; c.beginPath(); c.moveTo(-L / 2, 0); c.quadraticCurveTo(-L * .1, -W, L / 2, 0); c.quadraticCurveTo(-L * .1, W, -L / 2, 0); c.fill(); if (!alpha) { c.strokeStyle = 'rgba(255,255,235,.5)'; c.lineWidth = 2; c.beginPath(); c.moveTo(-L / 2, 0); c.lineTo(L / 2, 0); c.stroke(); c.fillStyle = 'rgba(0,0,0,.16)'; c.beginPath(); c.moveTo(-L / 2, 0); c.quadraticCurveTo(-L * .1, W, L / 2, 0); c.fill(); } c.restore(); } });
const zweig = (c, alpha, r, dick) => { c.lineCap = 'round'; const strich = (x, y, a, L, tiefe) => { const n = Math.floor(L / 5); for (let i = 0; i < n; i++) { const t = i / n, px = x + Math.cos(a) * L * t, py = y + Math.sin(a) * L * t; for (const s of [-1, 1]) { const w = a + s * (.75 + r() * .35), l = (dick ? 13 : 25) * (1 - t * .45), g = 120 + r() * 135 | 0; c.strokeStyle = alpha ? '#fff' : `rgb(${g},${g},${g})`; c.lineWidth = dick || 3.4; c.beginPath(); c.moveTo(px, py); c.lineTo(px + Math.cos(w) * l, py + Math.sin(w) * l); c.stroke(); } if (tiefe && i % 7 === 3) for (const s of [-1, 1]) strich(px, py, a + s * .85, (1 - t) * 190 + 34, 0); } }; strich(256, 508, -Math.PI / 2, 480, 1); };
export const nadelK = () => _n ||= karte((c, a, r) => zweig(c, a, r, 0));
export const schneeK = () => _w ||= karte((c, a, r) => zweig(c, a, r, 17));
const karteGeo = n0 => { const g = new T.PlaneGeometry(1, 1, n0, n0), p = g.attributes.position; g.translate(0, .5, 0); for (let i = 0; i < p.count; i++) p.setZ(i, -.5 * (p.getX(i) ** 2 + (p.getY(i) - .5) ** 2)); const n = g.attributes.normal; for (let i = 0; i < n.count; i++) { const v = V(p.getX(i) * .8, (p.getY(i) - .5) * .8, 1).normalize(); n.setXYZ(i, v.x, v.y, v.z); } const c = new Float32Array(p.count * 3).fill(1); g.setAttribute('color', new T.BufferAttribute(c, 3)); return g; };
export const blattGeo = karteGeo(2), blattFern = karteGeo(1);
