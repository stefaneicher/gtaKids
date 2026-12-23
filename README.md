# Losland

Ein grosses Abenteuerland für Kinder von 8 bis 10 Jahren, für Tablet und Handy.

![Chilbi, Gassen, Riesenrad und der Weg nach Firnwald](docs/etappe5.jpg)
![Fliegen, fahren und entdecken in Grünau](docs/etappe4.jpg)
![Tauchen, Segeln und Windsurfen in Kalinos](docs/etappe3.jpg)
![Abfahrt in Firnwald](docs/etappe2.jpg)
![Velofahrt durch Klimperhafen](docs/etappe1.jpg)

**Stand:** Die ganze Geschichte ist spielbar, bis zum Flug mit der Wolkenfähre. In Klimperhafen: Laufen, Velo, Auto, Bäckerei und die Chilbi auf dem Pier mit Riesenrad und Karussell. Drei Tunnel führen ohne Ladebild nach Grünau, Firnwald und Kalinos. In Firnwald: Gondelbahn, Ski, Snowboard und Bergpost. In Kalinos: Schwimmen, Tauchen, Schlauchboot, Segelboot und Windsurfen. In Grünau, dem grössten Land (1,5 mal 1,2 km ohne Laden): Velo, Autos, Traktor, Helikopter, Segelflugzeug, Fallschirm, Wildwasser, Baden, Klettern, Schloss mit Rätsel, Fluchtraum, Schule, Bauernhof und Baumhaus. Dazu 24 Schatzkisten, 12 Tiere fürs Album, Rennen, Begegnungen am Weg und jeden Tag drei neue Aufgaben. Die Weltkarte im Menü bringt dich überall hin.

## Spielen

- **Android:** unter **Actions** den neuesten Lauf öffnen und `losland-android` herunterladen. Jeder Lauf signiert die Testversion neu. Darum zuerst die alte deinstallieren, dabei geht der Spielstand verloren.
- **Browser:** `python3 -m http.server -d spiel`, dann `http://localhost:8000` öffnen. Die Grafikprobe liegt unter `/probe.html`.

| | Finger | Tastatur |
|---|---|---|
| Laufen, fahren | links ziehen | WASD oder Pfeile |
| Ski, Snowboard | links ziehen, nach hinten bremst, in der Luft dreht es | WASD oder Pfeile |
| Boote | links ziehen, nach hinten bremst | WASD oder Pfeile |
| Helikopter, Wolkenfähre | links ziehen, blauer Knopf steigt, gelber sinkt | WASD, Leertaste steigt, Q sinkt |
| Klettern | in Richtung des nächsten Griffs ziehen | WASD oder Pfeile |
| Tauchen | blauer Knopf, zum Sinken halten | Leertaste, zum Sinken halten |
| Umsehen | rechts ziehen | Maus ziehen |
| Aktion | roter Knopf | E |
| Sprung, Klingel, Hupe | blauer Knopf | Leertaste |
| Menü | «Menü» | Esc |

Ruckelt es? Im Menü unter «Messwerte kopieren» stehen Grafikchip, Bildrate und Rechenzeit zum Weitergeben. Das Spiel verschickt nichts.

## Entwickeln

- `spiel/spiel.js` Ablauf, Aufträge und Steuerung, `ort.js` Stadtplan, `auto.js`, `baeckerei.js`, `person.js`, `ton.js`, `bild.js` Darstellung
- `spiel/berg.js` Gelände, Bahn und Dorf, `bergspiel.js` Fahrgefühl und Aufträge am Berg
- `spiel/bucht.js` Dorf, Meeresgrund und Boote, `buchtspiel.js` Schwimmen, Tauchen, Wind und Aufträge. `land.js` baut Grünau, `landspiel.js` enthält Fahrzeuge, Fliegen, Klettern, Aufträge und Begegnungen, `landfragen.js` die Schulfragen. `tore.js` verbindet die Welten mit Tunneln, `leben.js` bringt Chilbi, Ballone, Schiffe und Tiere
- Die Welten entstehen in kleinen Häppchen, während man spielt (`luft`, `pause` in `werkzeug.js`, `baue` und `vorrat` in `spiel.js`). In der Mitte des Tunnels wird getauscht. Weit weg vom Tor gibt eine Welt ihren Grafikspeicher wieder frei
- Handy und Tablet bekommen eine leichte Fassung (`LEICHT` in `werkzeug.js`, `einfach` in `bild.js`). Am Computer mit `?leicht=1` ansehen, mit `?schoen=1` abschalten
- `npm install && npm test` spielt alle Etappen automatisch durch und prüft die vier Welten der Grafikprobe. `node test/land.mjs fliegen` prüft nur einen Teil von Grünau
- [Storydesign](docs/storydesign/index.html)

Die 3D-Bibliothek [Three.js](https://threejs.org) liegt unter `spiel/vendor` (MIT-Lizenz). Grafik, Klänge und Musik entstehen im Code.
