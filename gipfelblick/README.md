# Gipfelblick

Android-App, die Gipfel, Bahnen, Pisten und Hütten live ins Kamerabild einblendet.

- **Live:** Standort, Kompass und Höhenmodell bestimmen, was wo im Bild steht. Was hinter einem Berg liegt, ist gestrichelt oder ohne Schild.
- **Virtuell:** dieselbe Sicht als berechnetes Panorama, zum Beispiel vom Männlichen, Gornergrat oder Säntis. Geht zu Hause.
- **Hinführen:** Ziel suchen, ein Pfeil zeigt, wohin du dich drehen musst.
- **Fragen:** Gespräch mit Claude über das, was gerade im Bild ist. Auf «Wo ist der Männlichen?» setzt die KI den Pfeil selbst.
- **Gipfelbuch:** Gipfel draussen ins Fadenkreuz nehmen und sammeln. Pro 100 Höhenmeter ein Punkt.

Die Kabinen an den Bahnen sind Schmuck. Ob eine Bahn läuft oder eine Piste offen ist, weiss die App nicht. Sie eignet sich nicht zur Tourenplanung.

## Installieren

Unter **Actions** den neuesten Lauf öffnen und `gipfelblick-android` herunterladen. Android 8 oder neuer.

Für «Fragen» braucht es einen eigenen API-Schlüssel von [platform.claude.com](https://platform.claude.com). Er wird in der App eingetragen und mit dem Android Keystore verschlüsselt. Für eine Veröffentlichung im Play Store gehört stattdessen ein eigener Server dazwischen, damit niemand einen Schlüssel braucht. Das Modell `claude-opus-5-6` verlangt 30 Tage Datenaufbewahrung bei Anthropic. Lehnt es eine Frage ab, springt automatisch ein anderes Claude-Modell ein.

## Genauigkeit

Der Kompass im Handy liegt oft 5 bis 15° daneben, vor allem in Gondeln und neben Stahlmasten. Mit dem Kreuzpfeil oben zieht man die gelbe Linie auf den echten Horizont, danach stimmt alles.

## Daten

| Was | Woher | Was der Dienst erfährt |
|---|---|---|
| Gipfel, Bahnen, Pisten, Hütten | OpenStreetMap über Overpass, © OpenStreetMap-Mitwirkende, ODbL | Ort auf rund 5 km gerundet |
| Höhen | [Terrain Tiles](https://registry.opendata.aws/terrain-tiles/) auf AWS | welche Kacheln, rund 7 km gross |
| Antworten | Claude API | Frage, Höhe, Blickrichtung, Objekte in der Nähe, Foto nur auf Wunsch |

Einmal geladene Orte bleiben auf dem Gerät und gehen danach ohne Netz.

## Entwickeln

- `kern/` rechnet ohne Android: `Geo` Richtung und Erdkrümmung, `Gelaende` Höhenmodell, `Panorama` Sichtprüfung und Landschaftsbild, `Blick` Projektion, `Szene` alles zusammen
- `Daten` lädt und speichert, `Lage` liest Sensoren, `Bergfuehrer` spricht mit Claude, `ui/Zeichner` malt die Einblendung
- `gradle testDebugUnitTest assembleDebug` prüft und baut. Mit `GIPFEL_BILDER=<Ordner>` rechnet `AussichtTest` zusätzlich die echte Landschaft und legt Bilder ab. Das braucht Internet
