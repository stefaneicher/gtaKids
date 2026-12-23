# Losland

Ein grosses Abenteuerland für Kinder von 8 bis 10 Jahren, für Tablet und Handy.

![Tauchen, Segeln und Windsurfen in Kalinos](docs/etappe3.jpg)
![Abfahrt in Firnwald](docs/etappe2.jpg)
![Velofahrt durch Klimperhafen](docs/etappe1.jpg)

**Stand:** Drei Etappen sind spielbar. In Klimperhafen: Laufen, Velo, Auto und Bäckerei. In Firnwald: Gondelbahn, Ski, Snowboard und Bergpost. In Kalinos: Schwimmen, Tauchen, Schlauchboot, Segelboot und Windsurfen. Den Himmel gibt es erst als Grafikprobe.

## Spielen

- **Android:** unter **Actions** den neuesten Lauf öffnen und `losland-android` herunterladen. Jeder Lauf signiert die Testversion neu. Darum zuerst die alte deinstallieren, dabei geht der Spielstand verloren.
- **Browser:** `python3 -m http.server -d spiel`, dann `http://localhost:8000` öffnen. Die Grafikprobe liegt unter `/probe.html`.

| | Finger | Tastatur |
|---|---|---|
| Laufen, fahren | links ziehen | WASD oder Pfeile |
| Ski, Snowboard | links ziehen, nach hinten bremst, in der Luft dreht es | WASD oder Pfeile |
| Boote | links ziehen, nach hinten bremst | WASD oder Pfeile |
| Tauchen | blauer Knopf, zum Sinken halten | Leertaste, zum Sinken halten |
| Umsehen | rechts ziehen | Maus ziehen |
| Aktion | roter Knopf | E |
| Sprung, Klingel, Hupe | blauer Knopf | Leertaste |
| Menü | «Menü» | Esc |

Ruckelt es? Im Menü unter «Messwerte kopieren» stehen Grafikchip, Bildrate und Rechenzeit zum Weitergeben. Das Spiel verschickt nichts.

## Entwickeln

- `spiel/spiel.js` Ablauf, Aufträge und Steuerung, `ort.js` Stadtplan, `auto.js`, `baeckerei.js`, `person.js`, `ton.js`, `bild.js` Darstellung
- `spiel/berg.js` Gelände, Bahn und Dorf, `bergspiel.js` Fahrgefühl und Aufträge am Berg. Der Berg lädt erst bei der ersten Fahrt
- `spiel/bucht.js` Dorf, Meeresgrund und Boote, `buchtspiel.js` Schwimmen, Tauchen, Wind und Aufträge. Beide Welten geben ihren Grafikspeicher frei, wenn man abreist
- Handy und Tablet bekommen eine leichte Fassung (`LEICHT` in `werkzeug.js`, `einfach` in `bild.js`). Am Computer mit `?leicht=1` ansehen, mit `?schoen=1` abschalten
- `npm install && npm test` spielt alle Etappen automatisch durch und prüft die vier Welten
- [Storydesign](docs/storydesign/index.html)

Die 3D-Bibliothek [Three.js](https://threejs.org) liegt unter `spiel/vendor` (MIT-Lizenz). Grafik, Klänge und Musik entstehen im Code.
