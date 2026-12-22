// Das Velo. Fahrtrichtung -Z, Masse in Metern
import * as T from 'three';
import { V, Sammler, schlauch, flaeche, fbm, rausch } from './werkzeug.js';
const phys = o => new T.MeshPhysicalMaterial(o);
export function baueVelo() {
  const g = new T.Group(), B = new Sammler();
  const lack = phys({ color: '#c81e12', roughness: .32, metalness: .35, clearcoat: 1, clearcoatRoughness: .05 }), chrom = phys({ color: '#dfe5e8', metalness: 1, roughness: .16 }), gummi = new T.MeshStandardMaterial({ color: '#1b1c1e', roughness: .86 }), creme = phys({ color: '#efe3c4', roughness: .4, clearcoat: .7 });
  const leder = new T.MeshPhysicalMaterial({ ...flaeche(256, 3, (u, v) => { const h = fbm(u, v, 32, 3); return [h, .42 + h * .12, .22 + h * .07, .1 + h * .04, .5]; }), roughness: 1, clearcoat: .25 });
  const korbT = flaeche(256, 5, (u, v) => { const a = u * 16, b = v * 20, i = Math.floor(a) + Math.floor(b), h = i % 2 ? Math.sin(a % 1 * 3.14) * .5 : Math.sin(b % 1 * 3.14), f = .55 + h * .4 + rausch(a, b * 4, 64) * .12; return [h, .8 * f, .56 * f, .3 * f, .7]; });
  const holz = new T.MeshStandardMaterial({ ...flaeche(256, 2, (u, v) => { const h = fbm(u, v, 24, 4); return [h * .4, .67 + h * .1, .47 + h * .09, .28 + h * .07, .85]; }) });
  const A = V(0, .34, .54), F = V(0, .34, -.6), K = V(0, .3, .08), S = V(0, .82, .26), H1 = V(0, .9, -.33), H0 = V(0, .73, -.385);
  for (const [a, b, r] of [[K, S, .017], [K, H0, .021], [S.clone().lerp(K, .1), H1.clone().lerp(H0, .2), .0175], [H0, H1, .024]]) B.rohr(a, b, r, lack);
  for (const s of [-1, 1]) { const x = V(s * .055, 0, 0); B.rohr(A.clone().add(x), K.clone().add(V(s * .03, 0, 0)), .0105, lack); B.rohr(A.clone().add(x), S.clone().lerp(K, .14).add(V(s * .014, 0, 0)), .009, lack); B.rohr(H0.clone().add(V(s * .035, -.02, 0)), F.clone().add(V(s * .05, 0, 0)), .012, lack, '#fff', .009); B.rohr(A.clone().add(x), V(s * .07, .735, .62), .005, chrom); B.rohr(V(s * .07, .74, .3), V(s * .07, .74, .82), .006, chrom); }
  for (const q of [K, S, H0, H1]) B.an(new T.SphereGeometry(.024, 14, 10), q.x, q.y, q.z, lack);
  B.rohr(V(-.045, .3, .08), V(.045, .3, .08), .025, chrom); B.rohr(S, V(0, .9, .285), .013, chrom); B.rohr(H1, V(0, 1.03, -.36), .013, chrom);
  B.add(schlauch([[0, 1.03, -.36, .012], [.14, 1.075, -.4, .012], [.27, 1.08, -.34, .012], [.33, 1.06, -.2, .012]], 24, 10).g, chrom); B.add(schlauch([[0, 1.03, -.36, .012], [-.14, 1.075, -.4, .012], [-.27, 1.08, -.34, .012], [-.33, 1.06, -.2, .012]], 24, 10).g, chrom);
  B.an(new T.SphereGeometry(.03, 18, 12, 0, 6.3, 0, 1.7), .12, 1.09, -.385, chrom);
  B.add(schlauch([[0, .915, .42, .015, .01], [0, .93, .38, .1, .028], [0, .925, .28, .085, .026], [0, .92, .15, .03, .02], [0, .91, .1, .012, .012]], 24, 16).g, leder);
  for (const [c, m] of [[A, 1], [F, -1]]) { const t = new T.TorusGeometry(.366, .03, 8, 40, m > 0 ? 2.5 : 1.75); B.add(t, lack, '#fff', new T.Matrix4().makeRotationY(Math.PI / 2).multiply(new T.Matrix4().makeRotationZ(m > 0 ? .75 : 1.05)).scale(V(1, 1, .9)).setPosition(c)); }
  // Paket mit Schnur
  B.box(.3, .2, .27, 0, .85, .69, holz); const sch = new T.MeshStandardMaterial({ color: '#f3ead2', roughness: .9 }); B.box(.012, .207, .277, .02, .85, .69, sch); B.box(.307, .207, .012, 0, .85, .7, sch);
  B.rohr(V(-.04, 0, 0).add(V(0, .69, .86)), V(.04, .69, .86), .018, phys({ color: '#ff1a10', emissive: '#ff1206', emissiveIntensity: .9, roughness: .15 }));
  // Korb
  const korb = new T.MeshStandardMaterial({ ...korbT, side: T.DoubleSide }); const kg = new T.CylinderGeometry(.19, .15, .2, 32, 1, true); kg.scale(1, 1, .72); B.an(kg, 0, .98, -.55, korb); B.an(new T.TorusGeometry(.19, .014, 8, 40), 0, 1.08, -.55, korb, '#fff', [Math.PI / 2, 0, 0], [1, .72, 1]); B.an(new T.CircleGeometry(.15, 24), 0, .885, -.55, korb, '#fff', [-Math.PI / 2, 0, 0], [1, .72, 1]);
  for (const m of B.t.keys()) m.vertexColors = true;
  g.add(B.fertig());
  const rad = () => {
    const W = new Sammler(), q = new T.Matrix4().makeRotationY(Math.PI / 2);
    W.add(new T.TorusGeometry(.32, .023, 14, 72), gummi, '#fff', q); W.add(new T.TorusGeometry(.303, .016, 10, 72), creme, '#fff', q); W.add(new T.TorusGeometry(.291, .011, 8, 72), chrom, '#fff', q); W.rohr(V(-.05, 0, 0), V(.05, 0, 0), .018, chrom);
    for (let i = 0; i < 32; i++) { const a = i / 32 * 6.283, b = a + (i % 4 < 2 ? .5 : -.5), x = i % 2 ? .035 : -.035; W.rohr(V(x, Math.cos(b) * .02, Math.sin(b) * .02), V(0, Math.cos(a) * .29, Math.sin(a) * .29), .0013, chrom, '#fff', .0013, 4); }
    for (const m of W.t.keys()) m.vertexColors = true; return W.fertig();
  };
  const r1 = rad(), r2 = r1.clone(); r1.position.copy(A); r2.position.copy(F); g.add(r1, r2);
  const C = new Sammler(); C.an(new T.TorusGeometry(.085, .007, 6, 40), .055, 0, 0, chrom, '#fff', [0, Math.PI / 2, 0]); for (let i = 0; i < 5; i++) { const a = i * 1.2566; C.rohr(V(.055, 0, 0), V(.055, Math.cos(a) * .085, Math.sin(a) * .085), .006, chrom); }
  for (const s of [-1, 1]) C.rohr(V(s * .06, 0, 0), V(s * .075, s * .16, 0), .011, chrom); const kurbel = C.fertig(); kurbel.position.copy(K); g.add(kurbel);
  const pedale = [-1, 1].map(s => { const m = new T.Mesh(new T.BoxGeometry(.1, .018, .075), gummi); m.castShadow = true; g.add(m); return m; });
  return { g, raeder: [r1, r2], kurbel, pedale, K };
}

