<p align="right"><a href="README.md">English</a></p>

# Fotorahmen für Nextcloud

Zwei Android-Apps machen aus einem Tablet einen Fotorahmen, den die ganze Familie füllt. Der **Fotorahmen**
läuft auf dem Tablet und zeigt Bilder aus der eigenen Nextcloud, dazu Uhr, Kalender, Wetter und Geburtstage.
Mit dem **Rahmen-Begleiter** auf dem Handy schicken Familie und Freunde Fotos und Notizen dorthin, auch von
unterwegs. Dazwischen steht nur die eigene Nextcloud: kein fremder Fotodienst, kein Abo, keine Werbung, keine
Google-Dienste.

<p align="center">
  <img src="docs/screenshots/de/title.png" width="900" alt="Tablet mit Foto, Uhr, Wetter und Monatskalender, daneben das Handy mit dem Rahmen-Begleiter">
  <br><sub>Links der Fotorahmen, rechts der Rahmen-Begleiter. Alle Bilder, Namen und Meldungen auf dieser Seite sind erfunden.</sub>
</p>

| App | Gerät | Projekt |
| --- | --- | --- |
| Fotorahmen | Tablet, das im Wohnzimmer steht oder hängt | [`photo-frame`](https://github.com/schnebeck/photo-frame) (hier) |
| Rahmen-Begleiter | Handys von Familie und Freunden | [`photo-frame-companion`](https://github.com/schnebeck/photo-frame-companion) |
| gemeinsame Bibliothek | | [`photo-frame-core`](https://github.com/schnebeck/photo-frame-core) |

Der Fotorahmen läuft auch allein. Der Rahmen-Begleiter braucht einen Fotorahmen, der ihn eingeladen hat.

## Für wen

- **Familien mit Eltern oder Großeltern**, die Fotos sehen möchten, ohne ein Konto oder ein Smartphone zu
  brauchen. Der laufende Rahmen ist für Menschen über 80 gestaltet: große Schrift, große Knöpfe mit
  Beschriftung, eine einzige Regel – antippen, was man meint.
- **Wer schon eine Nextcloud betreibt** und seine Fotos dort lassen möchte.
- **Wer ein älteres Tablet weiter nutzen will.** Der Rahmen ist für Geräte ab Android 7 und 1 GB Arbeitsspeicher
  ausgelegt.
- **Wer ein Gerät für andere betreut.** Einrichten geht per QR-Code, vieles danach vom Handy aus.

Nicht gedacht ist der Rahmen für öffentliche Anzeigen, denn Schlagzeilen und Tagesbild sind nur für den privaten
Gebrauch frei. Beides lässt sich abschalten.

## Was der Rahmen zeigt

<table>
  <tr>
    <td align="center" width="50%"><img src="docs/screenshots/de/pair.png" width="410" alt="Zwei Hochkantfotos nebeneinander"><br><sub><b>Fotokalender</b><br>Foto, Uhr, Wetter, Monat und nächstes Ereignis. Zwei Hochkantfotos stehen als Paar nebeneinander.</sub></td>
    <td align="center" width="50%"><img src="docs/screenshots/de/touch.png" width="410" alt="Knöpfe um das Foto"><br><sub><b>Ein Tipp genügt</b><br>Das Foto bleibt zu sehen, darum erscheinen die Nachbarfotos und beschriftete Knöpfe.</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/de/overview.png" width="410" alt="Überblick"><br><sub><b>Überblick</b><br>Uhrzeit, Datum, Wetter und die nächsten Geburtstage und Feiertage</sub></td>
    <td align="center"><img src="docs/screenshots/de/weather.png" width="410" alt="Wetterseite"><br><sub><b>Wetter</b><br>Heute, die nächsten Tage und Messwerte</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/de/notes.png" width="410" alt="Notizen vom Handy"><br><sub><b>Notizen vom Handy</b><br>Sie bleiben stehen, bis jemand tippt. Der Absender sieht, wann das war.</sub></td>
    <td align="center"><img src="docs/screenshots/de/news.png" width="410" alt="Nachrichtenseite"><br><sub><b>Nachrichten</b><br>Schlagzeilen aus dem Bundesland, Deutschland und der Welt</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/de/day.png" width="410" alt="Kalenderblatt"><br><sub><b>Kalenderblatt</b><br>Ein Tipp auf einen Tag zeigt, wer Geburtstag hat und wie lange es noch dauert.</sub></td>
    <td align="center"><img src="docs/screenshots/de/dayline.png" width="410" alt="Tagesleiste unter dem Foto"><br><sub><b>Tagesleiste</b><br>Die schmale Ansicht lässt dem Foto mehr Platz.</sub></td>
  </tr>
</table>

**Fotos**

- Bilder aus frei wählbaren Ordnern der Nextcloud (JPEG, PNG, WebP). Der Rahmen liest diese Ordner nur und
  ändert darin nichts.
- Verkleinerte Kopien liegen auf dem Gerät. Ohne Internet läuft die Diashow weiter.
- Überblenden, über Schwarz oder schieben, dazu ein langsamer Zoom. Bildtexte kommen aus den XMP-Daten.
- Lieblingsfotos erscheinen häufiger, einzelne Fotos lassen sich ausblenden.
- Quer- und Hochformat. Der Rahmen rechnet für jedes Foto aus, wo Kalender und Uhr am wenigsten Platz kosten.

**Kalender und Tagesinhalte**

- Geburtstage aus den Kontakten der Nextcloud, gesetzliche Feiertage nach dem eingestellten Ort
- Wetter von Open-Meteo, ohne Anmeldung und ohne Schlüssel
- Spruch des Tages auf einem Tagesbild, auch mit eigener Sprüchesammlung
- Überblick, Wetter, Nachrichten und Spruch erscheinen ab und zu zwischen den Fotos. Abstand und Dauer sind
  einstellbar, jede Seite lässt sich auf Tippen beschränken.

**Dauerbetrieb**

- Ein und Aus nach Zeitplan oder nach dem Licht im Raum, nachts mit schwacher Uhr oder ganz dunkel
- Start nach dem Einschalten des Geräts, Rückkehr in den Vordergrund, auf Wunsch vollständige Sperre
- Vorführung aller Funktionen in vier Minuten, auch ohne Konto und ohne Internet

## Was das Handy kann

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/de/phone_send.png" width="230" alt="Foto senden"><br><sub><b>Fotos schicken</b><br>Aussuchen oder aus der Galerie teilen, mit Bildtext, auf Wunsch sofort zu sehen</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/de/phone_home.png" width="230" alt="Startseite des Rahmen-Begleiters"><br><sub><b>Fernbedienung</b><br>Seiten zeigen, Notizen schreiben, Lesebestätigung mit Uhrzeit</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/de/phone_photos.png" width="230" alt="Alle Fotos des Rahmens"><br><sub><b>Verwalten</b><br>Fotos, Ordner und Einstellungen des Rahmens, nur für Verwalter</sub></td>
  </tr>
</table>

- Eingeladen wird per QR-Code am Rahmen. Niemand braucht dafür ein Konto in der Nextcloud oder ein VPN.
- Zwei Rollen: **Teilnehmer** schicken Fotos und Notizen und zeigen sie auf dem Rahmen. **Verwalter** pflegen
  zusätzlich Fotos, Ordner und Einstellungen und laden weitere Teilnehmer ein.
- Jede Person hat einen eigenen Zugang, der nur zu ihrem Ordner führt. Geht ein Handy verloren, wird es am
  Rahmen ausgeschlossen.
- Fotos werden vor dem Senden verkleinert. Standort und Angaben zur Kamera bleiben auf dem Handy.
- Ohne Netz warten Fotos und gehen später von selbst hinaus. Ein Handy kann mehrere Rahmen bedienen.

## Voraussetzungen

| | Fotorahmen | mit Rahmen-Begleiter |
| --- | --- | --- |
| Gerät | Tablet mit Android 7.0 oder neuer, ab 1 GB Arbeitsspeicher | Handy mit Android 7.0 oder neuer |
| Nextcloud | eigene oder gemietete Nextcloud, erreichbar über `https`, mit einem App-Passwort für den Rahmen | aus dem Internet erreichbar, mit gültigem Zertifikat; Freigabelinks und Hochladen über Links sind erlaubt |
| Client Push | nicht nötig | empfohlen: Mit der Nextcloud-App [Client Push](https://github.com/nextcloud/notify_push) reagiert der Rahmen in ein bis zwei Sekunden. Ohne sie kommen Fotos und Notizen mit dem nächsten Abgleich an, voreingestellt alle 30 Minuten, und sofort zeigen geht nicht. |

Geprüft sind die Apps mit Nextcloud 35 und mit Android 7 und 14 auf Emulatoren. Beide Apps sollten dieselbe
Version haben. Sie sprechen Deutsch und Englisch, je nach Sprache des Geräts; Schlagzeilen gibt es nur auf
Deutsch.

## In Betrieb nehmen

1. Fotorahmen [bauen](#bauen) und auf dem Tablet installieren. Wer nur schauen will, tippt auf *Vorführung
   ansehen*.
2. In der Nextcloud ein App-Passwort anlegen, am besten für einen eigenen Benutzer, mit dem nur die Fotoordner
   geteilt sind.
3. Adresse, Benutzer, App-Passwort und Ordner eintippen oder als QR-Code vor die Kamera halten.
4. Für das Handy am Rahmen *Einstellungen → Teilnehmer → Teilnehmer einladen* öffnen und den Code mit dem
   Rahmen-Begleiter scannen.

Alle Einzelheiten stehen im [Handbuch des Fotorahmens](docs/handbuch.md) und im
[Handbuch des Rahmen-Begleiters](https://github.com/schnebeck/photo-frame-companion/blob/main/docs/handbuch.md).
Warum die Bedienung so aussieht, erklärt das [Bedienkonzept](docs/bedienkonzept.md).

## Datenschutz

- Fotos, Notizen und Einstellungen liegen nur in der eigenen Nextcloud und auf den beteiligten Geräten.
- Es gibt keine Anmeldung bei den Entwicklern, keine Statistik und keine Werbung.
- Zugangsdaten liegen verschlüsselt auf dem Gerät. Das App-Passwort geht nur an die eigene Nextcloud.
- Für Wetter, Feiertage, Sprüche, Tagesbild und Nachrichten fragt der Rahmen öffentliche Dienste. Welche das
  sind und was sie erfahren, steht im [Handbuch](docs/handbuch.md#daten-auf-dem-gerät). Ohne Ort entfallen
  Wetter und Feiertage, Nachrichten und Spruch lassen sich abschalten.
- Der Rahmen-Begleiter spricht nur mit der Nextcloud des Rahmens.

## Bauen

Nötig sind ein JDK ab Version 17 und das Android-SDK mit der Plattform 37. Fertige Pakete gibt es nicht, die
Apps werden aus dem Quelltext gebaut:

```sh
git clone --recurse-submodules https://github.com/schnebeck/photo-frame.git
cd photo-frame
./gradlew testDebugUnitTest assembleRelease
adb install -r app/build/outputs/apk/release/photo-frame-*-release.apk
```

Der Rahmen-Begleiter wird ebenso gebaut, mit `photo-frame-companion` statt `photo-frame` und dem Ordner
`companion` statt `app`. Die Release-Fassung ist mit dem Debug-Schlüssel des Rechners signiert, auf dem sie
gebaut wurde. Updates lassen sich nur mit demselben Schlüssel installieren.

Geschrieben sind die Apps in Kotlin mit Jetpack Compose. Fehler und Vorschläge sind unter
[Issues](https://github.com/schnebeck/photo-frame/issues) willkommen.

## Lizenz

GNU General Public License, Version 3 oder neuer, siehe `COPYING`. Die Quellen der Tagesinhalte und ihre
Lizenzen nennt das [Handbuch](docs/handbuch.md#lizenz).

Das Projekt ist unabhängig von der Nextcloud GmbH. Nextcloud ist eine Marke der Nextcloud GmbH, Android eine
Marke von Google LLC.
