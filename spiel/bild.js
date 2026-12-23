// Darstellung: Renderer, Himmel, Sonne, Wasserspiegelung und Nachbearbeitung
import * as T from 'three';
import { V, flaeche, fbm, LEICHT } from './werkzeug.js';
import { EffectComposer } from './vendor/jsm/postprocessing/EffectComposer.js';
import { RenderPass } from './vendor/jsm/postprocessing/RenderPass.js';
import { ShaderPass } from './vendor/jsm/postprocessing/ShaderPass.js';
import { GTAOPass } from './vendor/jsm/postprocessing/GTAOPass.js';
import { UnrealBloomPass } from './vendor/jsm/postprocessing/UnrealBloomPass.js';
import { OutputPass } from './vendor/jsm/postprocessing/OutputPass.js';
import { materialien } from './stadt.js';

const leinw = document.getElementById('bild'), R = new T.WebGLRenderer({ canvas: leinw, antialias: true, powerPreference: 'high-performance' });
R.shadowMap.enabled = true; R.shadowMap.type = LEICHT ? T.PCFShadowMap : T.PCFSoftShadowMap; R.toneMapping = T.ACESFilmicToneMapping;
// Auf dem Handy liest jeder Bildpunkt das Schattenbild 4-mal statt 17-mal
if (LEICHT) { const c = T.ShaderChunk.shadowmap_pars_fragment, a = c.indexOf('#if defined( SHADOWMAP_TYPE_PCF )'), b = c.indexOf('#elif defined( SHADOWMAP_TYPE_PCF_SOFT )'); if (a < 0 || b < a) console.error('Schatten-Anpassung passt nicht mehr'); else T.ShaderChunk.shadowmap_pars_fragment = c.slice(0, a) + `#if defined( SHADOWMAP_TYPE_PCF )
  vec2 pt = shadowCoord.xy * shadowMapSize - .5, pf = fract(pt), pe = 1. / shadowMapSize; pt = (floor(pt) + .5) * pe; float pz = shadowCoord.z;
  shadow = mix(mix(texture2DCompare(shadowMap, pt, pz), texture2DCompare(shadowMap, pt + vec2(pe.x, 0.), pz), pf.x), mix(texture2DCompare(shadowMap, pt + vec2(0., pe.y), pz), texture2DCompare(shadowMap, pt + pe, pz), pf.x), pf.y);
` + c.slice(b); }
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
// Umgebungsschatten in der Ferne ausblenden, dort reicht die Tiefengenauigkeit nicht
{ const m = ao.gtaoMaterial, f = '#define FRAGMENT_OUTPUT vec4(vec3(ao), 1.)'; if (!m.fragmentShader.includes(f)) console.error('GTAO-Anpassung passt nicht mehr'); m.fragmentShader = m.fragmentShader.replace(f, '#define FRAGMENT_OUTPUT vec4(vec3(mix(ao, 1., smoothstep(45., 110., -viewPos.z))), 1.)'); m.needsUpdate = true; }
{ const m = schein.materialHighPassFilter, f = 'vec4 texel = texture2D( tDiffuse, vUv );'; if (!m.fragmentShader.includes(f)) console.error('Lichtschein-Anpassung passt nicht mehr'); m.fragmentShader = m.fragmentShader.replace(f, f + ' texel = clamp(texel, 0., 60.);'); } // ein kaputter Bildpunkt darf nicht das ganze Bild verschlucken
ao.blendIntensity = .95; E.addPass(new RenderPass(S, K)); E.addPass(ao); E.addPass(schein); E.addPass(new OutputPass());
const farbe = new ShaderPass({ uniforms: { tDiffuse: { value: null }, px: { value: new T.Vector2() } }, vertexShader: 'varying vec2 v; void main(){v=uv;gl_Position=vec4(position.xy,0.,1.);}', fragmentShader: `varying vec2 v; uniform sampler2D tDiffuse; uniform vec2 px; void main(){ vec3 c=texture2D(tDiffuse,v).rgb; vec3 n=(texture2D(tDiffuse,v+vec2(px.x,0)).rgb+texture2D(tDiffuse,v-vec2(px.x,0)).rgb+texture2D(tDiffuse,v+vec2(0,px.y)).rgb+texture2D(tDiffuse,v-vec2(0,px.y)).rgb)*.25; c+=(c-n)*.35; c=clamp(c,0.,1.); c=mix(c,c*c*(3.-2.*c),.32); float l=dot(c,vec3(.3,.59,.11)); c=mix(vec3(l),c,1.08); c*=mix(vec3(.97,1.,1.04),vec3(1.03,1.,.97),l); vec2 q=v-.5; c*=1.-dot(q,q)*.42; gl_FragColor=vec4(c,1.); }` }); E.addPass(farbe);
export const guete = { stufe: 2, schaerfe: 1.75, leicht: false }; // 2 = alles, 1 = ohne Umgebungsschatten und Spiegelung, 0 = nur Grundbild
const spZiel = new T.WebGLRenderTarget(4, 4, { type: T.HalfFloatType }), spK = new T.PerspectiveCamera();
function spiegeln(m) { const u = m.userData.spiegel, h = m.position.y; u.an.value = guete.stufe > 1 ? 1 : 0; if (guete.stufe < 2) return; const z = K.position.clone().add(K.getWorldDirection(V())); spK.copy(K); spK.position.y = 2 * h - K.position.y; z.y = 2 * h - z.y; spK.up.set(0, 1, 0); spK.lookAt(z); spK.updateMatrixWorld(); m.visible = false; R.clippingPlanes = [new T.Plane(V(0, 1, 0), -h + .02)]; const s = R.shadowMap.autoUpdate; R.shadowMap.autoUpdate = false; R.setRenderTarget(spZiel); R.clear(); R.render(S, spK); R.setRenderTarget(null); R.shadowMap.autoUpdate = s; R.clippingPlanes = []; m.visible = true; u.t.value = spZiel.texture; R.getDrawingBufferSize(u.g.value); }
const sonne = new T.DirectionalLight('#fff', 1), hemi = new T.HemisphereLight('#bcd9ff', '#c9a27c', .5); sonne.castShadow = true; sonne.shadow.mapSize.set(2048, 2048); sonne.shadow.bias = -.0004; sonne.shadow.radius = 3; S.add(sonne, sonne.target, hemi);
const M = materialien(); M.scheibe = new T.MeshPhysicalMaterial({ vertexColors: true, color: '#33505c', roughness: .04, metalness: .3, clearcoat: 1, transparent: true, opacity: .62, envMapIntensity: 1.8 }); M.schnee = new T.MeshStandardMaterial({ vertexColors: true, color: '#f4f9ff', roughness: .75 }); M.lichtf = new T.MeshStandardMaterial({ vertexColors: true, color: '#5a4632', emissive: '#ffb45a', emissiveIntensity: .35, roughness: .15 }); M.segel = new T.MeshStandardMaterial({ vertexColors: true, roughness: .75, side: T.DoubleSide }); M.stroh = new T.MeshStandardMaterial({ ...flaeche(256, 5, (u, v) => { const h = fbm(u * 1, v * 1, 64, 2), t = .6 + h * .5; return [h, t, t, t, .95]; }), vertexColors: true });
const zeiten = {
  spiel: { d: [.74, .62, .42], oben: '#2f7fd0', rand: '#cfe4ee', warm: '#ffe2b0', licht: '#ffe6c2', st: 3.7, nebel: '#cfdfe6', hemi: .35, env: .75, bel: .95, dicht: .0021, weite: 20, wolken: 1 },
  tag: { d: [.74, .62, .42], oben: '#2f7fd0', rand: '#cfe4ee', warm: '#ffe2b0', licht: '#ffe6c2', st: 3.7, nebel: '#cfdfe6', hemi: .35, env: .75, bel: .92, dicht: .0021, weite: 14, wolken: 1 },
  schnee: { d: [.62, .5, .3], oben: '#1f63b8', rand: '#bcd8ee', warm: '#fff0d2', licht: '#fff0da', st: 3.1, nebel: '#c3d9ec', hemi: .2, env: .55, bel: .78, dicht: .00062, weite: 17, wolken: .75 },
  bucht: { d: [.6, .72, .55], oben: '#1d6fc9', rand: '#bfe0f0', warm: '#ffeec8', licht: '#fff0d4', st: 3.6, nebel: '#c4dfec', hemi: .3, env: .7, bel: .84, dicht: .0012, weite: 75, vor: 48, wolken: .55 },
  flug: { d: [.72, .55, .35], oben: '#2a74c8', rand: '#cadfea', warm: '#ffe6b8', licht: '#ffe8c4', st: 3.6, nebel: '#bcd4e4', hemi: .35, env: .7, bel: .9, dicht: .00085, weite: 190, vor: 175, wolken: 1 } }; zeiten.berg = { ...zeiten.schnee, weite: 24, bel: 1.02, st: 3.5, env: .7, hemi: .3 }; zeiten.meer = { ...zeiten.bucht, weite: 30 }; zeiten.land = { ...zeiten.flug, weite: 26, dicht: .0008, bel: .92 };
// Leichte Fassung: jede Oberfläche bekommt einen einfachen Zwilling ohne Rauheit, Körnung und Klarlack. Die Farben sind dieselben Objekte, Änderungen wirken also in beiden
const zwilling = new Map(), urbild = new Map(); let unterW = false;
function einfach(m) { if (!m.isMeshStandardMaterial) return m; let b = zwilling.get(m); if (b) return b; const key = m.customProgramCacheKey?.() || '', eigen = Object.hasOwn(m, 'onBeforeCompile') && !key.startsWith('gross'), o = {}; for (const k of ['map', 'alphaMap', 'alphaTest', 'side', 'transparent', 'opacity', 'depthWrite', 'depthTest', 'blending', 'vertexColors', 'emissiveIntensity', 'emissiveMap', 'polygonOffset', 'polygonOffsetFactor', 'polygonOffsetUnits', 'flatShading', 'fog']) if (m[k] != null) o[k] = m[k];
  if (m.userData.wasser) { b = new T.MeshPhongMaterial({ ...o, normalMap: m.normalMap, normalScale: m.normalScale, shininess: 90, specular: '#fff2d8', envMap: wz.texture, combine: T.MixOperation, reflectivity: 1 }); b.onBeforeCompile = (s, r) => { m.onBeforeCompile(s, r); s.fragmentShader = s.fragmentShader.replace('normal = normalize( tbn * mapN );', 'normal = normalize( tbn * mapN ); specularStrength = .08 + .62 * pow(1. - clamp(dot(normal, normalize(vViewPosition)), 0., 1.), 3.);'); }; b.customProgramCacheKey = () => 'wasser-einfach'; }
  else { b = new T.MeshLambertMaterial(o); if (key === 'bergschnee') { b.normalMap = m.normalMap; b.normalScale = m.normalScale; } if (eigen) { b.onBeforeCompile = (s, r) => m.onBeforeCompile(s, r); b.customProgramCacheKey = () => 'einfach-' + key; } if (m.metalness > .5 || m.clearcoat > .7) { b.envMap = wz.texture; b.combine = T.MixOperation; b.reflectivity = m.metalness > .5 ? .4 : m.transparent ? .35 : .14; } }
  b.color = m.color; b.emissive = m.emissive; b.name = m.name; zwilling.set(m, b); urbild.set(b, m); return b; }
export function kleidung() { const an = guete.leicht; umgebung(); S.traverse(o => { if (o.isMesh && o.material) o.material = an ? einfach(o.material) : urbild.get(o.material) || o.material; }); hemi.intensity = unterW ? 1.25 + (an ? .15 : 0) : zt ? zt.hemi + (an ? zt.env * 1.5 : 0) : .5; }
// Das Umgebungslicht braucht nur die schöne Fassung, und es zu rechnen kostet Zeit
let umVon = null; function umgebung() { if (guete.leicht && S.environment || umVon === zt || !zt) return; umVon = zt; const alt = S.environment; S.environment = pm.fromCubemap(wz.texture).texture; alt?.dispose(); }
export let richt = V(), zt; export function zeit(n) {
  const z = zt = zeiten[n], u = himmelMat.uniforms; richt = V(...z.d).normalize(); u.sonne.value.copy(richt); u.oben.value.set(z.oben); u.rand.value.set(z.rand); u.warm.value.set(z.warm); u.wolken.value = z.wolken; wk.update(R, hs); S.background = wz.texture;
  S.environmentIntensity = z.env; sonne.color.set(z.licht); sonne.intensity = z.st; S.fog = new T.FogExp2(z.nebel, z.dicht); R.toneMappingExposure = z.bel; unterW = false; kleidung();
  const w = z.weite; Object.assign(sonne.shadow.camera, { left: -w, right: w, top: w, bottom: -w, near: 1, far: 90 + w * 5 }); sonne.shadow.camera.updateProjectionMatrix(); sonne.shadow.normalBias = .02 + w * .0016;
}
// Unter Wasser: dichter türkisfarbener Dunst und weiches Licht, darüber wieder das normale Wetter
export function unterWasser(an) { const z = zt; unterW = an; if (an) { S.fog.color.set('#127d95'); S.fog.density = .038; S.background = new T.Color('#127d95'); sonne.color.set('#c9f3ee'); sonne.intensity = z.st * .75; hemi.color.set('#8fe6ea'); hemi.groundColor.set('#7a9a80'); S.environmentIntensity = .35; R.toneMappingExposure = 1; } else { S.fog.color.set(z.nebel); S.fog.density = z.dicht; S.background = wz.texture; sonne.color.set(z.licht); sonne.intensity = z.st; hemi.color.set('#bcd9ff'); hemi.groundColor.set('#c9a27c'); S.environmentIntensity = z.env; R.toneMappingExposure = z.bel; } kleidung(); }
const finger = matchMedia('(pointer:coarse)').matches;
export function groesse() {
  const b = Math.max(1, innerWidth), h = Math.max(1, innerHeight), hoechst = finger ? 1.5e6 : 3e6; // Bildpunkte begrenzen, sonst geht kleinen Geräten der Grafikspeicher aus
  R.setPixelRatio(window.STANDBILD ? devicePixelRatio : Math.min(devicePixelRatio, guete.schaerfe, Math.sqrt(hoechst / (b * h)))); R.setSize(b, h, false); const pr = R.getPixelRatio();
  if (guete.stufe) { E.setPixelRatio(pr); E.setSize(b, h); } else { E.setPixelRatio(1); E.setSize(4, 4); } if (guete.stufe < 2) ao.setSize(4, 4); // Zwischenbilder nur so gross wie nötig
  if (guete.stufe > 1) spZiel.setSize(b * pr * .5 | 0, h * pr * .5 | 0); else spZiel.setSize(4, 4); farbe.uniforms.px.value.set(1 / (b * pr), 1 / (h * pr)); K.aspect = b / h; K.fov = b < h ? 62 : 46; K.updateProjectionMatrix(); }
// Für schwache Geräte: kleinere Schatten- und Himmelsbilder. Vor zeit() aufrufen
export function sparsam(stark) { sonne.shadow.mapSize.setScalar(1024); wz.setSize(stark ? 256 : 512, stark ? 256 : 512); }
// Schattenbild nur in ganzen Schattenpunkten verschieben, sonst flimmern die Kanten beim Gehen
const obenV = V(0, 1, 0), sr = V(), su = V();
export function schattenRaster(p) { const t = 2 * sonne.shadow.camera.right / sonne.shadow.mapSize.x; sr.crossVectors(obenV, richt).normalize(); su.crossVectors(richt, sr); const a = p.dot(sr), b = p.dot(su); p.addScaledVector(sr, Math.round(a / t) * t - a).addScaledVector(su, Math.round(b / t) * t - b); }
// Ist auf der Leinwand wirklich etwas zu sehen? Direkt nach dem Zeichnen aufrufen
export function istLeer() { const g = R.getContext(), w = g.drawingBufferWidth, h = g.drawingBufferHeight, p = new Uint8Array(4); const lo = [255, 255, 255], hi = [0, 0, 0]; R.setRenderTarget(null); for (let i = 1; i < 8; i++) for (let j = 1; j < 8; j++) { g.readPixels(w * i / 8 | 0, h * j / 8 | 0, 1, 1, g.RGBA, g.UNSIGNED_BYTE, p); for (let k = 0; k < 3; k++) { lo[k] = Math.min(lo[k], p[k]); hi[k] = Math.max(hi[k], p[k]); } } return Math.max(hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]) < 12; }
// Im Tunnel: weniger Sonne, gleiche Belichtung in beiden Welten. k = 0 draussen bis 1 in der Mitte
export function dunkel(k) { if (!zt || unterW) return; sonne.intensity = zt.st * (1 - .72 * k); R.toneMappingExposure = zt.bel + (.92 - zt.bel) * k; }
// Lädt Formen und Farben einer noch unsichtbaren Welt in kleinen Mengen in den Grafikspeicher, höchstens ms Millisekunden je Aufruf
const wK = new T.PerspectiveCamera(), vp = new T.Vector4(); wK.layers.set(7); for (const l of [sonne, hemi]) l.layers.enable(7);
export const ladeListe = g => { const l = []; g.traverseVisible(o => { if (o.isMesh || o.isPoints || o.isLine) l.push(o); }); return l; };
export function waerme(g, liste, ms) { const t = performance.now(), sicht = S.children.map(o => [o, o.visible]), auto = R.shadowMap.autoUpdate, neu = R.shadowMap.needsUpdate; for (const [o] of sicht) if (!o.isLight && o !== sonne.target) o.visible = o === g; g.visible = true; R.shadowMap.autoUpdate = R.shadowMap.needsUpdate = false; if (guete.stufe) R.setRenderTarget(spZiel); else { R.getViewport(vp); R.setViewport(0, 0, 4, 4); } const bg = S.background; S.background = null;
  try { do { const teil = liste.splice(0, 3), alt = teil.map(o => [o.layers.mask, o.frustumCulled]); for (const o of teil) { o.layers.set(7); o.frustumCulled = false; } R.render(S, wK); teil.forEach((o, i) => { [o.layers.mask, o.frustumCulled] = alt[i]; }); } while (liste.length && performance.now() - t < ms); } finally { for (const [o, v] of sicht) o.visible = v; S.background = bg; R.shadowMap.autoUpdate = auto; R.shadowMap.needsUpdate = neu; if (guete.stufe) R.setRenderTarget(null); else R.setViewport(vp); } return !liste.length; }
let bildNr = 0; export function zeichne(meer) { K.updateMatrixWorld(); const l = guete.leicht; if (l && (window.STANDBILD || bildNr % 30 === 0)) kleidung(); R.shadowMap.autoUpdate = !l; if (l && (window.STANDBILD || bildNr % 2 === 0)) R.shadowMap.needsUpdate = true; bildNr++; if (meer) spiegeln(meer); ao.enabled = guete.stufe > 1; if (guete.stufe) E.render(); else R.render(S, K); }
export { R, S, K, M, ao, sonne, hemi, leinw };
