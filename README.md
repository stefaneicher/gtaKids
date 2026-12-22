# Losland

Ein grosses Abenteuerland für Kinder von 8 bis 10 Jahren, für Tablet und Handy.

![Helikopter über Losland](docs/storydesign/flug.jpg)

**Stand:** Storydesign und Grafikprobe im Review. Es gibt noch keine Spielmechanik.

- Storydesign: [`docs/storydesign/index.html`](docs/storydesign/index.html)
- Grafikprobe: `python3 -m http.server -d docs/grafikprobe`, dann `http://localhost:8000` öffnen
- Android-App: unter **Actions** den neuesten Lauf öffnen und `losland-android` herunterladen. Es ist eine Testversion. Jeder Lauf signiert sie neu, darum vor einer neueren Version die alte deinstallieren.
- Prüfen: `npm install && npm test`

Die 3D-Bibliothek [Three.js](https://threejs.org) liegt unter `docs/grafikprobe/vendor` (MIT-Lizenz).
