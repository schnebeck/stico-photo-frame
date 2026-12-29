<p align="right"><a href="README.md">English</a></p>

# Stico Photo Frame

**Der Fotorahmen für die Nextcloud**

„Guck mal, Oma!“ Eben erst auf dem Spielplatz aufgenommen, und schon steht das Foto bei ihr im Wohnzimmer. Genau dafür
ist Stico da: **St**ay-**i**n-**co**ntact, in Kontakt bleiben, auch wenn man nicht um die Ecke wohnt.

**Stico Photo Frame** macht aus einem Tablet einen Fotorahmen. Er holt die Fotos der Familie aus der eigenen Nextcloud
und zeigt daneben Uhrzeit, Kalender, Wetter und die nächsten Geburtstage. Nachschub kommt vom Handy: Wer eingeladen
ist, schickt mit **Stico Frame Control** Fotos, kurze Videos und Notizen auf den Rahmen, vom Sofa aus oder aus dem
Urlaub.

Beide Apps kommen ohne Google-Dienste, Werbung und Abo aus. Auch ein fremder Fotodienst ist nicht im Spiel: Die Bilder
bleiben in der eigenen Nextcloud und auf den Geräten der Familie.

<p align="center">
  <img src="docs/screenshots/de/title.png" width="900" alt="Tablet mit Foto, Uhr, Wetter und Monatskalender, daneben ein Handy mit der passenden App">
  <br><sub>Links Stico Photo Frame auf dem Tablet, rechts Stico Frame Control auf dem Handy. Bilder, Namen und Meldungen auf dieser Seite sind erfunden.</sub>
</p>

## 20 Tester gesucht

Stico soll in den Google Play Store. Google verlangt vorher einen geschlossenen Test, bei dem mindestens zwölf Personen
14 Tage am Stück dabeibleiben. Damit es nicht an einem Ausfall scheitert, werden **20 Tester** gesucht.

1. **Melden:** Schick eine Mail an [playstore@schnebeck.de](mailto:playstore@schnebeck.de), und zwar mit der Adresse,
   mit der du im Play Store angemeldet bist. Nur für sie lässt sich der Test freischalten.
2. **Installieren:** Du bekommst einen Zugang und installierst die Testversion von Stico aus dem Play Store.
3. **Dabeibleiben:** Sobald die 14 Tage beginnen, kommt eine zweite Mail. Bleib in dieser Zeit bitte durchgehend beim
   Test angemeldet, lass Stico installiert und benutze es immer wieder.

Getestet werden beide Apps, der Fotorahmen für das Tablet und die App für das Handy. Nötig ist Android 7.0 oder neuer.
Am besten passt es, wenn du ein Tablet, ein Handy und eine eigene Nextcloud hast. Ohne Nextcloud zeigt der Rahmen in
der eingebauten Vorführung, was er kann.

Deine Adresse kommt in die Testerliste bei Google Play und wird nur für diesen Test benutzt. Danach wird sie gelöscht.
Schreib sie bitte nicht in einen Kommentar auf GitHub, dort kann sie jeder lesen.

## Die Projekte

| Projekt | Inhalt |
| --- | --- |
| [`stico-photo-frame`](https://github.com/schnebeck/stico-photo-frame) | Stico Photo Frame, der Fotorahmen für das Tablet (dieses Projekt) |
| [`stico-frame-control`](https://github.com/schnebeck/stico-frame-control) | Stico Frame Control, die App für das Handy |
| [`stico-core`](https://github.com/schnebeck/stico-core) | Programmteile, die beide Apps gemeinsam nutzen |

Der Rahmen funktioniert auch ohne Handy. Die Handy-App dagegen braucht einen Rahmen, der sie einlädt.

## Für wen ist das gedacht?

- **Für Eltern und Großeltern.** Sie sehen neue Fotos, ohne sich mit Konten, Passwörtern oder einem Smartphone
  herumzuschlagen. Schrift und Knöpfe sind so groß, dass man auch mit über 80 gut damit zurechtkommt. Merken muss man
  sich nur eines: Was einen interessiert, tippt man an.
- **Für alle, die schon eine Nextcloud haben** und ihre Fotos nicht noch irgendwo anders hochladen wollen.
- **Für das alte Tablet in der Schublade.** Android 7 und 1 GB Arbeitsspeicher sollten es mindestens sein.
- **Für diejenigen, die sich um die Technik kümmern.** Eingerichtet ist der Rahmen mit einem QR-Code. Fotos, Ordner und
  die meisten Einstellungen lassen sich danach vom Handy aus pflegen.

Für Schaufenster oder Wartezimmer ist der Rahmen nicht gemacht, denn die Schlagzeilen und das Bild des Tages sind nur
für den privaten Gebrauch frei. Beides lässt sich abschalten.

## So sieht das aus

<table>
  <tr>
    <td align="center" width="50%"><img src="docs/screenshots/de/slideshow.gif" width="410" alt="Animation: Zwei Hochkantfotos, ein Video und ein Foto werden ineinander überblendet"><br><sub><b>Diashow</b><br>Neben dem Foto stehen Uhrzeit, Wetter, Kalender und der nächste Geburtstag. Hochkantfotos kommen zu zweit, Videos laufen stumm.</sub></td>
    <td align="center" width="50%"><img src="docs/screenshots/de/touch.gif" width="410" alt="Animation: Ein Tipp auf das Foto bringt die Knöpfe, das nächste Foto rückt in die Mitte"><br><sub><b>Bedienung</b><br>Ein Tipp auf das Foto holt die Knöpfe hervor. Das Foto bleibt dabei zu sehen.</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/de/overview.png" width="410" alt="Überblick"><br><sub><b>Überblick</b><br>Wie spät ist es, wie wird das Wetter, wer hat bald Geburtstag?</sub></td>
    <td align="center"><img src="docs/screenshots/de/weather.png" width="410" alt="Wetterseite"><br><sub><b>Wetter</b><br>Heute, die nächsten fünf Tage und die Messwerte für alle, die es genau wissen wollen</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/de/notes.png" width="410" alt="Notizen vom Handy"><br><sub><b>Notizen</b><br>Kurze Nachrichten vom Handy. Sie bleiben stehen, bis jemand auf den Bildschirm tippt, und wer sie geschickt hat, sieht das.</sub></td>
    <td align="center"><img src="docs/screenshots/de/news.png" width="410" alt="Nachrichtenseite"><br><sub><b>Nachrichten</b><br>Schlagzeilen aus dem eigenen Bundesland, aus Deutschland und aus aller Welt</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/de/day.png" width="410" alt="Kalenderblatt"><br><sub><b>Kalenderblatt</b><br>Tippt man auf einen Tag, stehen dort Geburtstage und Feiertage. Die Notizen des Tages kleben als Stapel daneben.</sub></td>
    <td align="center"><img src="docs/screenshots/de/dayline.png" width="410" alt="Tagesleiste unter dem Foto"><br><sub><b>Tagesleiste</b><br>Für alle, denen das Foto wichtiger ist als der Kalender</sub></td>
  </tr>
</table>

## Was der Rahmen kann

**Fotos**

- Welche Ordner der Nextcloud laufen, legt man selbst fest, auf Wunsch mit allen Unterordnern. Gelesen werden JPEG, PNG
  und WebP. An den Originalen ändert der Rahmen nichts.
- **Videos laufen mit, aber ohne Ton.** So redet im Wohnzimmer niemand unvermittelt dazwischen. Nach 15 Sekunden kommt
  das nächste Bild. Wer mehr sehen und hören will, tippt auf den durchgestrichenen Lautsprecher: Dann läuft dieses eine
  Video ganz und mit Ton. Der nächste Tipp macht es wieder still.
- Fällt das Internet aus, läuft die Diashow einfach weiter, denn verkleinerte Kopien liegen auf dem Tablet.
- Lieblingsfotos kommen öfter dran. Was man nicht mehr sehen mag, blendet man aus. Beides liegt als Kopie in der
  Nextcloud und ist nach einem Tabletwechsel gleich wieder da.
- Die Fotos werden überblendet oder weitergeschoben, wenn man möchte mit langsamem Zoom. Ist im Foto ein Bildtext
  gespeichert, steht er dabei.
- Das Tablet kann quer oder hochkant stehen. Uhr und Kalender haben ihren festen Platz, den Rest des Bildschirms bekommt
  das Foto.

**Kalender, Wetter und mehr**

- Die Geburtstage stammen aus den Kontakten der Nextcloud. Die Feiertage richten sich nach dem eingestellten Ort.
- Das Wetter kommt von Open-Meteo, ganz ohne Anmeldung.
- Jeden Tag gibt es einen Spruch auf einem neuen Bild. Wer mag, nimmt dafür seine eigene Sprüchesammlung.
- Überblick, Wetter, Nachrichten und Spruch erscheinen ab und zu zwischen den Fotos. Wie oft und wie lange, stellt man
  ein. Auf Wunsch kommen sie nur, wenn man sie antippt.

**Im Alltag**

- Abends geht der Rahmen aus und morgens wieder an, entweder nach der Uhr oder danach, wie hell es im Zimmer ist. Nachts
  kann eine gedimmte Uhr stehen bleiben.
- Nach dem Einschalten des Tablets startet er von selbst, und schiebt sich etwas anderes davor, kommt er zurück. Wer
  ganz sichergehen will, sperrt das Tablet für alles andere.
- Die eingebaute Vorführung zeigt in vier Minuten, was alles geht. Sie braucht weder Nextcloud noch Internet.

## Was vom Handy aus geht

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/de/phone_send.png" width="230" alt="Foto senden"><br><sub><b>Fotos schicken</b><br>Foto aussuchen, ein paar Worte dazu, abschicken. Mit Client Push erscheint es sofort auf dem Rahmen.</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/de/phone_home.png" width="230" alt="Startseite von Stico Frame Control"><br><sub><b>Fernbedienung</b><br>Notizen schreiben, Wetter oder Nachrichten einblenden, nachsehen, ob die Notiz gelesen ist</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/de/phone_photos.png" width="230" alt="Alle Fotos des Rahmens"><br><sub><b>Aufräumen</b><br>Fotos, Ordner und Einstellungen pflegen. Das dürfen nur Verwalter.</sub></td>
  </tr>
</table>

- Zum Einladen zeigt der Rahmen einen QR-Code, den das Handy scannt. Ein Konto in der Nextcloud braucht dafür niemand,
  ein VPN auch nicht.
- Es gibt Teilnehmer und Verwalter. Teilnehmer schicken Fotos, Videos und Notizen. Verwalter kümmern sich außerdem um
  den Fotobestand, die Ordner und die Einstellungen und dürfen weitere Teilnehmer einladen.
- Alle bekommen einen eigenen Zugang. Geht ein Handy verloren, sperrt man es am Rahmen aus. Für die anderen ändert sich
  dadurch nichts.
- Bevor ein Foto hinausgeht, wird es verkleinert. Aufnahmeort und Kameradaten werden dabei entfernt. Bei Videos ist es
  genauso, von ihnen kommt höchstens die erste Minute an.
- Ohne Empfang wartet das Foto auf dem Handy und geht später von selbst hinaus.
- Ein Handy kann auch mehrere Rahmen versorgen, etwa den der Eltern und den der Schwiegereltern.

## Was man dafür braucht

- **Für den Rahmen** ein Tablet mit Android 7.0 oder neuer und eine Nextcloud, die über `https` erreichbar ist. Ob sie
  zu Hause läuft oder gemietet ist, spielt keine Rolle.
- **Für die Handys** ebenfalls Android 7.0 oder neuer. Die Nextcloud muss dann aus dem Internet erreichbar sein und ein
  gültiges Zertifikat haben. Außerdem müssen in ihr Freigabelinks und das Hochladen über solche Links erlaubt sein.
- **Sehr zu empfehlen** ist die Nextcloud-App [Client Push](https://github.com/nextcloud/notify_push). Mit ihr ist ein
  Foto nach ein bis zwei Sekunden auf dem Rahmen. Ohne sie sieht der Rahmen nur von Zeit zu Zeit nach, normalerweise
  alle 30 Minuten, und vom Handy aus lässt sich nichts sofort einblenden.

Getestet sind die Apps mit Nextcloud 35 sowie mit Android 7, 14 und 16 im Emulator. Auf Tablet und Handy sollte dieselbe
Version laufen. Ist das Gerät auf Deutsch eingestellt, sprechen die Apps Deutsch, sonst Englisch. Die Schlagzeilen gibt
es nur auf Deutsch.

## Herunterladen

- [Stico Photo Frame für das Tablet](https://github.com/schnebeck/stico-photo-frame/releases/latest)
  (`stico-photo-frame-….apk`)
- [Stico Frame Control für das Handy](https://github.com/schnebeck/stico-frame-control/releases/latest)
  (`stico-frame-control-….apk`)

Die Datei auf dem Gerät öffnen und installieren. Beim ersten Mal fragt Android, ob es Apps aus dieser Quelle zulassen
soll.

## Erste Schritte

Wer sich nur umsehen will, installiert Stico Photo Frame auf dem Tablet und tippt auf *Vorführung ansehen*. Für den
eigenen Rahmen gibt es eine [Anleitung mit Bildern](docs/einrichtung/README.md):

1. [**Nextcloud vorbereiten:**](docs/einrichtung/nextcloud.md) ein Konto für den Rahmen anlegen, die Fotoordner mit ihm
   teilen und ein App-Passwort erstellen
2. [**Rahmen einrichten:**](docs/einrichtung/rahmen.md) den QR-Code der Nextcloud vor die Kamera halten, die Fotoordner
   antippen und den Ort für das Wetter wählen
3. [**Handys einladen:**](docs/einrichtung/handy.md) am Rahmen einen Code anzeigen und mit Stico Frame Control scannen

Zum Nachschlagen sind die Handbücher für das [Tablet](docs/handbuch.md) und für das
[Handy](https://github.com/schnebeck/stico-frame-control/blob/main/docs/handbuch.md) da. Warum Knöpfe, Schrift und
Abläufe so aussehen, wie sie aussehen, steht im [Bedienkonzept](docs/bedienkonzept.md).

## Datenschutz

- Fotos, Videos, Notizen und Einstellungen bleiben in der eigenen Nextcloud und auf den beteiligten Geräten.
  Registrieren muss sich niemand, und die Apps melden nichts über ihre Nutzung.
- Die Zugangsdaten sind auf dem Gerät verschlüsselt. Das App-Passwort bekommt nur die eigene Nextcloud.
- Wetter, Feiertage, Sprüche, Tagesbild und Nachrichten holt der Rahmen bei öffentlichen Diensten. Welche das sind und
  was sie dabei erfahren, listet das [Handbuch](docs/handbuch.md#daten-auf-dem-gerät) auf. Ohne Ortsangabe gibt es weder
  Wetter noch Feiertage, Nachrichten und Spruch lassen sich einzeln abschalten.
- Die Handy-App verbindet sich nur mit der Nextcloud des Rahmens.

Ausführlich steht das in der
[Datenschutzerklärung](https://schnebeck.github.io/stico-core/privacy/de.html) für beide Apps.

## Selbst bauen

Dazu braucht man ein JDK ab Version 17 und das Android-SDK mit der Plattform 37:

```sh
git clone --recurse-submodules https://github.com/schnebeck/stico-photo-frame.git
cd stico-photo-frame
./gradlew testDebugUnitTest assembleRelease
adb install -r app/build/outputs/apk/release/stico-photo-frame-*-release.apk
```

Bei der Handy-App geht es genauso, nur heißt das Projekt `stico-frame-control` und der Ordner `companion` statt
`app`. Ein selbst gebautes Paket lässt sich nicht über ein heruntergeladenes installieren, weil es anders signiert ist.
Näheres dazu steht im [Handbuch](docs/handbuch.md#signatur-und-updates).

Die Apps sind in Kotlin mit Jetpack Compose geschrieben. Fehler und Ideen nehmen die
[Issues](https://github.com/schnebeck/stico-photo-frame/issues) auf.

## Lizenz

Beide Apps sind freie Software unter der GNU General Public License, Version 3 oder neuer (siehe `COPYING`). Woher
Wetter, Feiertage, Sprüche und Bilder kommen und unter welchen Bedingungen, steht im
[Handbuch](docs/handbuch.md#lizenz).

Das Projekt hat mit der Nextcloud GmbH nichts zu tun. Nextcloud ist eine Marke der Nextcloud GmbH, Android eine Marke
von Google LLC.
