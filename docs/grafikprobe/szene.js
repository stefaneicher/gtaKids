import * as T from 'three';
import { V, zufall, flaeche, fbm } from './werkzeug.js';
import { EffectComposer } from './vendor/jsm/postprocessing/EffectComposer.js';
import { RenderPass } from './vendor/jsm/postprocessing/RenderPass.js';
import { ShaderPass } from './vendor/jsm/postprocessing/ShaderPass.js';
import { GTAOPass } from './vendor/jsm/postprocessing/GTAOPass.js';
import { UnrealBloomPass } from './vendor/jsm/postprocessing/UnrealBloomPass.js';
import { OutputPass } from './vendor/jsm/postprocessing/OutputPass.js';
import { baueVelo } from './velo.js';
import { person } from './person.js';
import { LANG, materialien, abschnitt, wasser, ferne, glacewagen } from './stadt.js';
import { schnee, bucht, flug } from './welten.js';

const leinw = document.getElementById('bild'), R = new T.WebGLRenderer({ canvas: leinw, antialias: true, powerPreference: 'high-performance' });
R.shadowMap.enabled = true; R.shadowMap.type = T.PCFSoftShadowMap; R.toneMapping = T.ACESFilmicToneMapping;
const S = new T.Scene(), K = new T.PerspectiveCamera(46, 1, .1, 4500);

// Himmel mit Wolken: einmal in eine Würfeltextur gerechnet, danach gratis
const himmelMat = new T.ShaderMaterial({ side: T.BackSide, depthWrite: false, uniforms: { sonne: { value: V(1, 1, 1) }, oben: { value: new T.Color() }, rand: { value: new T.Color() }, warm: { value: new T.Color() }, wolken: { value: 1 } },
  vertexShader: 'varying vec3 r; void main(){ r=position; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.); }',
  fragmentShader: `varying vec3 r; uniform vec3 sonne,oben,rand,warm; uniform float wolken;
  float h(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);} float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+1.),f.x),f.y);}
  float fb(vec2 p){float s=0.,a=.5;for(int i=0;i<7;i++){s+=a*n(p);p=mat2(1.6,1.2,-1.2,1.6)*p;a*=.5;}return s;}
  void main(){ vec3 d=normalize(r); float y=max(d.y,0.),m=max(dot(d,sonne),0.); vec3 c=mix(rand,oben,pow(y,.48)); c+=warm*(pow(m,6.)*.22+pow(m,60.)*.5);
   if(d.y>.0){ vec2 p=d.xz/(d.y+.14)*1.15+3.7; float q=fb(p),q2=fb(p+sonne.xz*.16),w=smoothstep(.5,.72,q)*smoothstep(.0,.12,d.y)*wolken; vec3 l=mix(rand*.72+oben*.12,vec3(1.18,1.1,1.)*mix(vec3(1.),warm,.45),clamp(.62+(q-q2)*4.5,0.,1.)); c=mix(c,l,w*.93);} else c=mix(rand*.8,vec3(.05,.17,.2),smoothstep(0.,-.12,d.y));
   c+=warm*smoothstep(.9994,.9998,m)*14.; gl_FragColor=vec4(c,1.); }` });
const hs = new T.Scene(); hs.add(new T.Mesh(new T.SphereGeometry(10, 48, 32), himmelMat));
const wz = new T.WebGLCubeRenderTarget(1024, { type: T.HalfFloatType, generateMipmaps: true, minFilter: T.LinearMipmapLinearFilter }), wk = new T.CubeCamera(.1, 50, wz), pm = new T.PMREMGenerator(R);

// Nachbearbeitung: Umgebungsschatten, Lichtschein, Farbstimmung
const puffer = new T.WebGLRenderTarget(4, 4, { type: T.HalfFloatType, samples: 4 }), E = new EffectComposer(R, puffer), ao = new GTAOPass(S, K, 4, 4), schein = new UnrealBloomPass(new T.Vector2(4, 4), .2, .7, .92);
ao.blendIntensity = .95; E.addPass(new RenderPass(S, K)); E.addPass(ao); E.addPass(schein); E.addPass(new OutputPass());
const farbe = new ShaderPass({ uniforms: { tDiffuse: { value: null }, px: { value: new T.Vector2() } }, vertexShader: 'varying vec2 v; void main(){v=uv;gl_Position=vec4(position.xy,0.,1.);}', fragmentShader: `varying vec2 v; uniform sampler2D tDiffuse; uniform vec2 px; void main(){ vec3 c=texture2D(tDiffuse,v).rgb; vec3 n=(texture2D(tDiffuse,v+vec2(px.x,0)).rgb+texture2D(tDiffuse,v-vec2(px.x,0)).rgb+texture2D(tDiffuse,v+vec2(0,px.y)).rgb+texture2D(tDiffuse,v-vec2(0,px.y)).rgb)*.25; c+=(c-n)*.35; c=clamp(c,0.,1.); c=mix(c,c*c*(3.-2.*c),.32); float l=dot(c,vec3(.3,.59,.11)); c=mix(vec3(l),c,1.08); c*=mix(vec3(.97,1.,1.04),vec3(1.03,1.,.97),l); vec2 q=v-.5; c*=1.-dot(q,q)*.42; gl_FragColor=vec4(c,1.); }` }); E.addPass(farbe);
let stufe = 2; // 2 = alles, 1 = ohne Umgebungsschatten, 0 = nur Grundbild
const spZiel = new T.WebGLRenderTarget(4, 4, { type: T.HalfFloatType }), spK = new T.PerspectiveCamera();
function spiegeln(m) { const u = m.userData.spiegel, h = m.position.y; u.an.value = stufe ? 1 : 0; if (!stufe) return; const z = K.position.clone().add(K.getWorldDirection(V())); spK.copy(K); spK.position.y = 2 * h - K.position.y; z.y = 2 * h - z.y; spK.up.set(0, 1, 0); spK.lookAt(z); spK.updateMatrixWorld(); m.visible = false; R.clippingPlanes = [new T.Plane(V(0, 1, 0), -h + .02)]; const s = R.shadowMap.autoUpdate; R.shadowMap.autoUpdate = false; R.setRenderTarget(spZiel); R.clear(); R.render(S, spK); R.setRenderTarget(null); R.shadowMap.autoUpdate = s; R.clippingPlanes = []; m.visible = true; u.t.value = spZiel.texture; R.getDrawingBufferSize(u.g.value); }
const sonne = new T.DirectionalLight('#fff', 1), hemi = new T.HemisphereLight('#bcd9ff', '#c9a27c', .5); sonne.castShadow = true; sonne.shadow.mapSize.set(2048, 2048); sonne.shadow.bias = -.0004; sonne.shadow.radius = 3; S.add(sonne, sonne.target, hemi);
const M = materialien(); M.scheibe = new T.MeshPhysicalMaterial({ vertexColors: true, color: '#33505c', roughness: .04, metalness: .3, clearcoat: 1, transparent: true, opacity: .62, envMapIntensity: 1.8 }); M.schnee = new T.MeshStandardMaterial({ vertexColors: true, color: '#f4f9ff', roughness: .75 }); M.lichtf = new T.MeshStandardMaterial({ vertexColors: true, color: '#5a4632', emissive: '#ffb45a', emissiveIntensity: .35, roughness: .15 }); M.segel = new T.MeshStandardMaterial({ vertexColors: true, roughness: .75, side: T.DoubleSide }); M.stroh = new T.MeshStandardMaterial({ ...flaeche(256, 5, (u, v) => { const h = fbm(u * 1, v * 1, 64, 2), t = .6 + h * .5; return [h, t, t, t, .95]; }), vertexColors: true });
const zeiten = {
  tag: { d: [.74, .62, .42], oben: '#2f7fd0', rand: '#cfe4ee', warm: '#ffe2b0', licht: '#ffe6c2', st: 3.7, nebel: '#cfdfe6', hemi: .35, env: .75, bel: .92, dicht: .0021, weite: 14, wolken: 1 },
  schnee: { d: [.62, .5, .3], oben: '#1f63b8', rand: '#bcd8ee', warm: '#fff0d2', licht: '#fff0da', st: 3.1, nebel: '#c3d9ec', hemi: .2, env: .55, bel: .78, dicht: .00062, weite: 17, wolken: .75 },
  bucht: { d: [.6, .72, .55], oben: '#1d6fc9', rand: '#bfe0f0', warm: '#ffeec8', licht: '#fff0d4', st: 3.6, nebel: '#c4dfec', hemi: .3, env: .7, bel: .84, dicht: .0012, weite: 75, vor: 48, wolken: .55 },
  flug: { d: [.72, .55, .35], oben: '#2a74c8', rand: '#cadfea', warm: '#ffe6b8', licht: '#ffe8c4', st: 3.6, nebel: '#bcd4e4', hemi: .35, env: .7, bel: .9, dicht: .00085, weite: 190, vor: 175, wolken: 1 } };
let richt = V(), zt; function zeit(n) {
  const z = zt = zeiten[n], u = himmelMat.uniforms; richt = V(...z.d).normalize(); u.sonne.value.copy(richt); u.oben.value.set(z.oben); u.rand.value.set(z.rand); u.warm.value.set(z.warm); u.wolken.value = z.wolken; wk.update(R, hs); S.background = wz.texture; const alt = S.environment; S.environment = pm.fromCubemap(wz.texture).texture; alt?.dispose();
  S.environmentIntensity = z.env; sonne.color.set(z.licht); sonne.intensity = z.st; S.fog = new T.FogExp2(z.nebel, z.dicht); hemi.intensity = z.hemi; R.toneMappingExposure = z.bel;
  const w = z.weite; Object.assign(sonne.shadow.camera, { left: -w, right: w, top: w, bottom: -w, near: 1, far: 90 + w * 5 }); sonne.shadow.camera.updateProjectionMatrix(); sonne.shadow.normalBias = .02 + w * .0016;
}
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
function groesse() { const b = innerWidth, h = innerHeight; R.setPixelRatio(window.STANDBILD ? devicePixelRatio : Math.min(devicePixelRatio, 1.75)); R.setSize(b, h, false); const pr = R.getPixelRatio(); E.setPixelRatio(pr); E.setSize(b, h); spZiel.setSize(b * pr * .5 | 0, h * pr * .5 | 0); farbe.uniforms.px.value.set(1 / (b * pr), 1 / (h * pr)); K.aspect = b / h; K.fov = b < h ? 62 : 46; K.updateProjectionMatrix(); }
function bild(dt) { t += dt; const o = welt.bewege(t), z = o.p.clone().add(V(0, welt.folge, 0)), g = blick.gier + o.gier, c = Math.cos(blick.neig) * blick.weit; const s = z.clone().add(V(0, 0, -(zt.vor ?? 6))); if (zt.vor) s.y = 0; sonne.position.copy(s).addScaledVector(richt, 45 + zt.weite * 2); sonne.target.position.copy(s); K.position.set(z.x + Math.sin(g) * c, z.y + Math.sin(blick.neig) * blick.weit, z.z + Math.cos(g) * c); K.lookAt(z.add(V(0, blick.weit * .06, 0))); K.updateMatrixWorld(); if (welt.meer) spiegeln(welt.meer); ao.enabled = stufe > 1; if (stufe) E.render(); else R.render(S, K); }
let zug = null, zwei = 0; const finger = new Map();
leinw.addEventListener('pointerdown', e => { finger.set(e.pointerId, e); leinw.setPointerCapture(e.pointerId); zwei = 0; }); leinw.addEventListener('pointermove', e => { const a = finger.get(e.pointerId); if (!a) return; finger.set(e.pointerId, e); if (finger.size === 1) { blick.gier -= (e.clientX - a.clientX) * .006; blick.neig = Math.min(1.2, Math.max(.02, blick.neig + (e.clientY - a.clientY) * .004)); } else { const [p, q] = [...finger.values()], d = Math.hypot(p.clientX - q.clientX, p.clientY - q.clientY); if (zwei) weite(blick.weit * zwei / d); zwei = d; } }); for (const n of ['pointerup', 'pointercancel']) leinw.addEventListener(n, e => { finger.delete(e.pointerId); zwei = 0; });
const weite = w => blick.weit = Math.min(26, Math.max(1.4, w)); leinw.addEventListener('wheel', e => weite(blick.weit * (1 + e.deltaY * .001)), { passive: true }); void zug;
const laden = document.getElementById('laden'), wechsel = n => { laden.hidden = false; setTimeout(() => { zeige(n); bild(0); laden.hidden = true; }, 60); };
for (const b of document.querySelectorAll('[data-welt]')) b.onclick = () => wechsel(b.dataset.welt);
addEventListener('resize', groesse); window.probe = { R, get dreiecke() { return summeD; }, stelle(o) { zeige(o.welt); Object.assign(blick, o); t = o.t ?? 3; if (o.stufe != null) stufe = o.stufe; groesse(); laden.hidden = true; bild(0); R.info.autoReset = false; R.info.reset(); bild(0); summeD = R.info.render.triangles; } }; let summeD = 0;
if (!window.STANDBILD) { groesse(); setTimeout(() => { zeige('stadt'); laden.hidden = true; let vor = 0, zaehl = 0, summe = 0; const ruhig = matchMedia('(prefers-reduced-motion:reduce)').matches; R.setAnimationLoop(n => { const dt = Math.min(.05, (n - vor) / 1000); vor = n; bild(ruhig ? 0 : dt); zaehl++; summe += dt; if (zaehl === 45) { if (zaehl / summe < 26 && stufe) { stufe--; } zaehl = summe = 0; } }); }, 60); }
