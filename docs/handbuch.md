# Handbuch zu Stico Photo Frame

Was die beiden Apps können, für wen sie gedacht sind und was sie brauchen, steht in der
[README](../README.de.md). Dieses Handbuch beschreibt Einrichten, Bedienen und Bauen der App für das
Tablet, kurz: des Rahmens. *Stico Frame Control* hat ein eigenes
[Handbuch](https://github.com/schnebeck/stico-frame-control/blob/main/docs/handbuch.md).

## Einrichten

Schritt für Schritt und mit Bildern erklärt das die [Anleitung zum Einrichten](einrichtung/README.md). Hier stehen die
Einzelheiten zum Nachschlagen.

1. In der Nextcloud unter *Einstellungen → Sicherheit* ein App-Passwort für den Rahmen anlegen. Ein
   eigener Benutzer, mit dem nur die Fotoordner geteilt sind, ist die sicherste Wahl.
2. Den QR-Code, den die Nextcloud dazu anzeigt, vor die Kamera halten und die Fotoordner antippen. Von Hand
   lässt sich alles auch eintippen.

Diese QR-Codes liest der Rahmen:

| Code | Inhalt |
| --- | --- |
| App-Passwort, unter *Einstellungen → Sicherheit* der Nextcloud | Adresse, Benutzername und Passwort (`nc://login/…`). Die Fotoordner fragt der Rahmen danach ab. |
| Anmeldung für mobile Apps, im Kontomenü der Nextcloud neben dem Namen | dasselbe mit einem Einmalpasswort (`nc://onetime-login/…`), das zwei Minuten gilt. Der Rahmen tauscht es gegen ein App-Passwort. Es steht dann in der Nextcloud unter *Geräte & Sitzungen*. |
| Anderer Fotorahmen | Konto, Ordner, Ort und alle Einstellungen |
| Eigener Code | der JSON-Text unten |

Zur Auswahl stehen die Ordner, die im Konto ganz oben liegen. Tiefere kommen als Pfad in das Feld *Weitere
Ordner*. Gehört der Code zu dem Konto, das der Rahmen schon benutzt, sind seine Ordner bereits angehakt, und
Einstellungen und Teilnehmer bleiben erhalten.

Für einen eigenen Code sind nur die ersten drei Angaben nötig. Ohne `folders` fragt der Rahmen nach den Ordnern:

```json
{
  "url": "https://cloud.example.com",
  "user": "fotorahmen",
  "appPassword": "xxxxx-xxxxx-xxxxx-xxxxx-xxxxx",
  "folders": ["/Fotos/Alle", "/Fotos/Wohnzimmer"],
  "weather": "Berlin",
  "birthdayIcsUrl": "https://cloud.example.com/remote.php/dav/public-calendars/xxxxxxxx?export",
  "quotesPath": "/Fotos/sprueche.txt"
}
```

Den Code am besten auf dem eigenen Rechner erzeugen, denn er enthält das App-Passwort. Mit dem
Programm `qrencode` geht das so:

```sh
qrencode -r rahmen.json -o rahmen.png -s 8 -l L
```

Bild und JSON-Datei nach dem Einrichten löschen. Geht das Tablet verloren, genügt es, das
App-Passwort in der Nextcloud zu widerrufen.

### Auf ein anderes Gerät übertragen

*Einstellungen → Nextcloud → Auf ein anderes Gerät übertragen* zeigt einen QR-Code mit Konto, Ordnern,
Ort und allen Einstellungen. Das andere Gerät liest ihn beim Einrichten mit der Kamera. Läuft dort schon
ein Rahmen, führt *Neu einrichten* zur Kamera.

Der Code enthält das App-Passwort. Er lässt sich deshalb nicht als Bildschirmfoto speichern und
verschwindet nach drei Minuten. Erlaubnisse, Startbildschirm und Sperre gelten je Gerät und werden dort
eingestellt.

### Was die Angaben bedeuten

| Angabe | Bedeutung |
| --- | --- |
| `url` | Adresse der Nextcloud, immer mit `https`. Ein eigenes Zertifikat muss in Android installiert sein. |
| `folders` | Ordner mit JPEG-, PNG- oder WebP-Bildern und mit Videos. |
| `withSubfolders` | Diejenigen dieser Ordner, deren Unterordner mitlaufen, zum Beispiel `["/Fotos"]`. |
| `weather` | Name des Ortes für Wetter, Feiertage und regionale Nachrichten. Bei gleichnamigen Orten gilt der erste Treffer, in den Einstellungen lässt sich ein anderer wählen. |
| `birthdayIcsUrl` | Anderer Kalender als ICS-Datei. Ohne diese Angabe gilt der Geburtstagskalender der Nextcloud. |
| `quotesPath` | Eigene Sprüche: Textdatei mit einem Spruch pro Zeile, als Pfad in der Nextcloud oder als https-Adresse. Ohne diese Angabe kommt der Spruch von zitat-service.de. |

Die Bildunterschrift stammt aus den XMP-Daten des Bildes, zuerst aus `dc:description`, sonst aus
`dc:title`. Fehlt beides, erscheint auf Wunsch der Monat der Aufnahme.

### Unterordner

Ohne weitere Angabe laufen nur die Fotos und Videos, die direkt in einem gewählten Ordner liegen. Der Schalter
*Unterordner einbeziehen* nimmt alles darunter dazu. Es gibt ihn für jeden Ordner beim Einrichten, unter
*Einstellungen → Nextcloud* und für Verwalter in der Handy-App unter *Ordner*.

- **Ein Ordner, ein Name:** Fotos aus Unterordnern zählen zu dem Ordner, der gewählt ist. Wer in der Diashow nur
  `/Fotos` laufen lässt, sieht also auch `/Fotos/2024/Sommer`.
- **Ordner in einem Ordner:** Ist `/Fotos/Familie` zusätzlich gewählt, bleiben die Fotos darin ein eigener Ordner.
- **Wie viele:** So viele, wie auf das Gerät passen. Die neuesten kommen zuerst, gerechnet nach dem Datum der Datei. Ist
  der Platz verbraucht, weichen für jedes neue Foto die ältesten aus diesem Ordner. In der Nextcloud bleiben sie
  liegen, und sobald wieder Platz ist, kehren sie zurück. Fotos mit Herz weichen nie.
- **Was als voll gilt:** 2 GB Speicher bleiben frei, für die anderen Ordner und für das, was Teilnehmer schicken. Auf
  kleinen Geräten kommen trotzdem die neuesten 1.000 Fotos, solange überhaupt Speicher da ist. Auch der Arbeitsspeicher
  zählt: Gesteht das Gerät jeder App 192 MB zu, ist bei rund 19.600 Fotos Schluss. Ob ältere Fotos fehlen, steht unter
  *Einstellungen → Nextcloud*.
- **Was fehlt:** Versteckte Ordner, deren Name mit einem Punkt beginnt, und der Ordner `Stico-Photoframe` laufen nie
  mit.

Der Rahmen fragt dafür die Suche der Nextcloud (WebDAV `SEARCH`). Steht davor ein eigener Proxy, muss er diese Methode
durchlassen.

## Teilnehmer und Stico Frame Control

### Voraussetzungen

- Die Nextcloud ist aus dem Internet über `https` mit einem gültigen Zertifikat erreichbar.
- In der Nextcloud ist die App [Client Push](https://github.com/nextcloud/notify_push) eingerichtet. Sie
  braucht Redis, einen kleinen eigenen Dienst und einen Eintrag im Reverse Proxy. Ihre Adresse liegt auf
  demselben Server wie die Nextcloud, denn der Rahmen schickt sein Passwort an keinen anderen.
- In den Verwaltungseinstellungen der Nextcloud sind unter *Teilen* Freigabelinks und das Hochladen über
  Links erlaubt.
- Der Rahmen hat am besten einen eigenen Benutzer mit einem Speicherlimit. Teilnehmer können dann nicht
  mehr Platz belegen, als dieses Limit erlaubt.
- Beide Apps haben dieselbe Version.

### Einladen

*Einstellungen → Teilnehmer → Teilnehmer einladen* zeigt einen QR-Code, den die eingeladene Person mit
Stico Frame Control scannt. Ein Handy kann mehrere Rahmen kennen. Das Passwort der Nextcloud verlässt den
Rahmen dabei nicht: Jede Person bekommt einen eigenen Freigabelink mit eigenem Passwort, der nur zu ihrem
Ordner führt.

| Das darf | Teilnehmer | Verwalter |
| --- | --- | --- |
| Fotos und Videos schicken und die eigenen wieder löschen | ja | ja |
| eigene Fotos, Überblick, Wetter, Nachrichten oder Spruch sofort zeigen | ja | ja |
| Notizen schreiben und sehen, wann die eigenen gelesen wurden | ja | ja |
| alle Fotos des Rahmens sehen und zeigen | | ja |
| Lieblingsfotos verwalten, Fotos ausblenden und wieder zeigen | | ja |
| Fotos der Teilnehmer löschen und aus dem Papierkorb zurückholen | | ja |
| den laufenden Ordner wählen, Ordner der Nextcloud hinzunehmen oder herausnehmen | | ja |
| Diashow, Darstellung, Einblendungen, Ein und Aus einstellen | | ja |
| weitere Teilnehmer einladen | | ja |

Verwalter ernennt nur der Rahmen selbst. Wer das Handy eines Verwalters in die Hand bekommt, kann sich
also keinen zweiten Verwalterzugang schaffen. Beim Hinzunehmen eines Ordners sieht ein Verwalter die Namen
aller Ordner des Kontos. Auch deshalb ist ein eigener Benutzer für den Rahmen die bessere Wahl.

Konto, Ort, Geburtstagskalender, Quelle der Sprüche und die Einstellungen des Geräts lassen sich nur am
Rahmen ändern.

### Ausschließen

Geht ein Handy verloren, genügt *Einstellungen → Teilnehmer → Ausschließen* am Rahmen. Der Freigabelink
wird gelöscht, und der Zugang ist sofort ungültig. Die anderen Teilnehmer merken davon nichts. Bei einem
Verwalter bietet der Rahmen an, auch die von ihm eingeladenen Personen auszuschließen. Die geschickten
Fotos bleiben oder werden mitgelöscht.

Ausschließen geht nur am Rahmen, damit ein gestohlenes Handy nicht seinerseits alle anderen aussperrt.

### Fotos vom Handy

Wie man Fotos und Videos schickt und verwaltet, beschreibt das [Handbuch zu Stico Frame
Control](https://github.com/schnebeck/stico-frame-control/blob/main/docs/handbuch.md). Aus dem Ordner eines
Teilnehmers übernimmt der Rahmen die 500 neuesten Aufnahmen.

### Notizen vom Handy

Eine Notiz hat höchstens 300 Zeichen in höchstens zehn Zeilen. Sie erscheint auf dem Rahmen wie ein gelber
Zettel mit Absender und Empfangszeit und bleibt stehen, bis jemand auf den Bildschirm tippt. Der Absender
sieht auf dem Handy, wann das war.

- Mehrere Notizen stehen untereinander, die älteste oben. Passen nicht alle auf den Bildschirm, folgen die
  späteren nach dem Bestätigen der ersten. Ein Tipp bestätigt nur, was gerade zu sehen ist.
- In den ersten zwei Sekunden zählt ein Tipp nicht. So bestätigt niemand eine Notiz, die gerade erst
  erschienen ist.
- Gelesene Notizen bleiben ein Jahr auf dem Rahmen. Sie liegen unter *Mehr … → Notizen*, und im Kalender klebt an
  jedem Tag, an dem eine Notiz ankam, ein kleiner gelber Zettel. Ein Tipp auf den Tag öffnet das Kalenderblatt, daneben
  kleben die Notizen dieses Tages. Sind es mehrere, liegen sie auf einem Stapel: Ein Tipp oder ein Wisch nimmt die
  oberste ab und bringt die nächste zum Vorschein.
- Von selbst erscheint eine gelesene Notiz nicht wieder. Wer sie geschrieben hat, kann sie vom Handy aus noch einmal
  zeigen. Sie steht dann wie jede andere Seite 45 Sekunden da und muss nicht bestätigt werden.
- Von einem Teilnehmer nimmt der Rahmen höchstens zehn ungelesene Notizen an.
- Die Notizen liegen auf dem Gerät und überstehen einen Neustart. Wird ein Teilnehmer ausgeschlossen,
  verschwinden auch seine Notizen.

### Wie schnell der Rahmen reagiert

Der Rahmen hält eine Verbindung zu Client Push offen und wird benachrichtigt, sobald etwas ankommt. Er
reagiert in ein bis zwei Sekunden. Zur Sicherheit sieht er außerdem einmal in der Stunde selbst nach.

Eine Anmeldung bei Client Push beweist noch nicht, dass Meldungen ankommen: Der Dienst kann von Redis oder von
der Datenbank getrennt sein. Der Rahmen prüft deshalb nach dem Anmelden die ganze Strecke. Er schreibt die
kleine Datei `probe.json` in seinen Ordner, löscht sie gleich wieder und wartet 15 Sekunden auf die Meldung
dazu. Bricht die Verbindung oft ab, prüft er erst zehn Minuten nach der letzten Meldung wieder.

Ohne Meldungen kommen Fotos und Notizen erst mit dem nächsten Abgleich an, voreingestellt alle 30 Minuten, und
sofort zeigen geht nicht. *Einstellungen → Teilnehmer* nennt den Grund, ebenso die Handy-App:

| Hinweis | Ursache | Der Rahmen versucht es wieder |
| --- | --- | --- |
| „Client Push“ fehlt oder ist nicht eingerichtet | Die Nextcloud nennt keine Adresse. Die App fehlt, oder `occ notify_push:setup` steht noch aus. | alle fünf Minuten |
| „Client Push“ antwortet nicht | Unter der Adresse gelingt keine Anmeldung. Der Dienst läuft nicht, oder der Reverse Proxy leitet nicht weiter. | alle zwei Minuten |
| „Client Push“ meldet keine Änderungen | Die Anmeldung gelingt, aber die Meldung zur Testdatei bleibt aus. `occ notify_push:self-test` nennt die Ursache. | alle 30 Minuten und nach jedem Neustart des Dienstes |

Tagsüber weckt ein Auftrag auch einen dunklen Rahmen, für fünf Minuten wie ein Tipp. Nachts bleibt er
dunkel, und das Handy meldet, bis wann er ruht. Als Nacht gilt die Zeit außerhalb des Zeitplans, ohne
Zeitplan 22:30 bis 7:00 Uhr. Was nachts geschickt wird, läuft am Morgen in der Diashow, und Notizen stehen
dann auf dem Bildschirm.

### Was in der Nextcloud liegt

Der Rahmen legt im Konto den Ordner `Stico-Photoframe` an und schreibt nur dort:

| Ordner | Inhalt |
| --- | --- |
| `Stico-Photoframe/<Rahmen>/clients/<Teilnehmer>/photos` | geschickte Fotos und Videos |
| `Stico-Photoframe/<Rahmen>/clients/<Teilnehmer>/commands` und `replies` | Aufträge und Antworten, nur für kurze Zeit |
| `Stico-Photoframe/<Rahmen>/catalog` | Liste und kleine Vorschaubilder aller Fotos, lesbar nur für Verwalter |
| `Stico-Photoframe/<Rahmen>/marks.json` | Liste der Lieblingsfotos und der ausgeblendeten Fotos |
| `Stico-Photoframe/<Rahmen>/probe.json` | Testdatei für Client Push, nur für einen Augenblick |

Ohne Teilnehmer und ohne Lieblingsfotos oder ausgeblendete Fotos schreibt der Rahmen nichts in die Nextcloud.

## Fotokalender

In der Ansicht *Fotokalender* teilen sich Foto und Kalender den Bildschirm. Unter *Einstellungen → Darstellung* gibt
es dazu:

- **Tagesleiste**: ein schmaler Streifen unter dem Foto mit Monat, Wochentag, Uhrzeit und allen Tagen.
  Wetter und Ereignisse stehen im Überblick.
- **Monatsblatt**: eine Zeile je Woche, dazu Uhr, Wetter und das nächste Ereignis. Im Querformat steht es immer
  links und nimmt ein Viertel der Breite ein, im Hochformat steht es unten auf einem Drittel der Höhe.
- helles oder dunkles Papier
- **Hintergrund**: Kein Foto passt immer genau auf seinen Platz. Was daneben, darüber oder darunter frei bleibt, füllt
  der Rahmen mit der *Randfarbe* oder mit einem weichgezeichneten Ausschnitt des Fotos.
- **Foto auf dem ganzen Bildschirm**: Die Angaben liegen dann auf dem Foto, jede an einem wählbaren
  Platz.

Auf Wunsch zeigt der Rahmen klein links oben im Kalender, das wievielte Bild der Serie läuft, etwa
„Bild 12 / 348“. Der *Bildzähler* lässt sich unter *Einstellungen → Einblendungen* und vom Handy aus
einschalten. Eine Serie ist ein Durchlauf durch alle Bilder des gewählten Ordners. Bei zufälliger
Reihenfolge zählt ein Lieblingsfoto so oft, wie es darin vorkommt, und ein Paar aus zwei Hochformaten
zählt als ein Bild.

Im Kalender steht der heutige Tag in einem roten Rahmen, der sanft leuchtet. Geburtstage sind wie mit
einem Textmarker angestrichen, Feiertage haben ein rotes Feld, und an Tagen mit einer Notiz klebt ein kleiner
gelber Zettel.

### Geburtstage

Die Nextcloud führt für jeden Benutzer einen Geburtstagskalender aus den Kontakten. Der Rahmen findet
ihn selbst und zeigt daraus nur Geburtstage, keine Sterbe- und Jahrestage. Hat der Rahmen einen
eigenen Benutzer, muss das Adressbuch mit diesem Benutzer geteilt sein.

### Feiertage

Die gesetzlichen Feiertage richten sich nach dem Ort, der auch für das Wetter gilt. Der Rahmen bestimmt
daraus Land und Region, in Deutschland also das Bundesland. Er speichert die Feiertage und zeigt sie
auch ohne Verbindung. Ohne Ort gibt es keine Feiertage.

### Wetter

Den Ort sucht man in den Einstellungen nach seinem Namen. Alternativ nimmt der Rahmen den ungefähren
Standort, den Android kennt. Google-Dienste sind dafür nicht nötig. Bis Android 11 braucht der
Standort einen Netzwerk-Ortungsdienst auf dem Gerät; ohne ihn bleibt die Suche nach dem Ortsnamen.
Android selbst bietet Apps keine Wetterdaten an, deshalb kommen sie von Open-Meteo.

Neben dem Foto stehen Himmel und Temperatur. Die Wetterseite zeigt den Rest in drei Schritten:

- **Heute**: Temperatur, ein Satz wie „Es bleibt trocken.“ und die nächsten Tagesabschnitte
- **Nächste Tage**: fünf Tage mit Höchst- und Nachttemperatur und Regenrisiko
- **Messwerte**: Luftfeuchte, Luftdruck mit Tendenz, Wind, Regenrisiko, Sonnenaufgang und -untergang

## Seiten zwischen den Fotos

Zwischen zwei Fotos erscheint ab und zu eine Seite. Sie ist ein Bild ohne Knöpfe und füllt den ganzen
Bildschirm. Erst ein Tipp bringt die Knöpfe:

| Seite | Abstand | Inhalt |
| --- | --- | --- |
| Überblick | 10 Minuten | Uhrzeit, Datum, Wetter und die nächsten Geburtstage und Feiertage |
| Wetter | 15 Minuten | die Wetterseite, solange ein aktueller Bericht vorliegt |
| Nachrichten | 20 Minuten | Schlagzeilen, nacheinander aus dem Bundesland, Deutschland und der Welt |
| Spruch des Tages | 60 Minuten | der Spruch, Wort für Wort auf dem Bild des Tages |

Eine Seite bleibt 45 Sekunden, bei den Nachrichten jeder Teil 15 Sekunden. Dazwischen laufen immer
mindestens zwei Fotos. Abstände und beide Zeiten stehen unter *Einstellungen → Diashow*; mit *nur auf
Tippen* erscheint eine Seite nie von selbst.

Der fertige Spruch bleibt sechs Sekunden stehen und blendet aus. Danach ist das Bild mindestens zehn
Sekunden frei zu sehen.

### Nachrichten

Die Nachrichten haben drei Teile, zwischen denen man auf der Seite wechselt:

| Teil | Inhalt | Quelle |
| --- | --- | --- |
| Bundesland | bis zu vier Meldungen aus dem Bundesland des gewählten Ortes | tagesschau.de |
| Deutschland | je zwei Schlagzeilen aus der Politik und über bekannte Menschen | tagesschau.de, spiegel.de |
| Welt | dasselbe aus dem Ausland | tagesschau.de, spiegel.de |

- Die Reihenfolge der Redaktionen entscheidet, was oben steht. Politik und Bundesland zeigen Meldungen der
  letzten 36 Stunden, die Meldungen über Menschen sind höchstens vier Tage alt.
- Fragen, Quiz, Podcasts, Liveblogs und Werbung lässt der Rahmen aus. Sie ergeben nur einen Sinn, wenn man
  weiterlesen kann.
- Ob eine Meldung über einen Menschen nach Deutschland oder in die Welt gehört, entscheidet die
  Kurzbeschreibung dieser Person in der deutschen Wikipedia. Antwortet Wikipedia nicht, stehen bis zu vier
  dieser Meldungen als letzter Teil auf einer eigenen Seite *Menschen*.
- Der Rahmen fragt etwa einmal in der Stunde nach, und schon beim nächsten Abruf wieder, wenn eine der Quellen
  nicht geantwortet hat. Ist der Bericht älter als sechs Stunden, entfällt die
  Seite, bis es einen frischen gibt.
- Die Schlagzeilen sind immer deutsch. Ohne Ort in Deutschland fehlt der Teil über das Bundesland.
- Auf einem Gerät, das bei der ersten Einrichtung nicht auf Deutsch steht, sind die Nachrichten zunächst
  ausgeschaltet.

Unter *Einstellungen → Diashow* lassen sich die Nachrichten ganz abschalten. Der Rahmen ruft sie dann auch
nicht ab. Die Schlagzeilen gehören den Redaktionen. Die Tagesschau erlaubt die private, nicht kommerzielle
Nutzung ihrer Feeds, eine Veröffentlichung nicht. Wer den Rahmen öffentlich aufstellt, schaltet die
Nachrichten ab oder klärt das mit den Redaktionen.

## Videos

Videos aus den gewählten Ordnern laufen in der Diashow mit, und zwar **immer ohne Ton**. So redet im Wohnzimmer niemand
unvermittelt dazwischen. Nach 15 Sekunden kommt das nächste Bild; ein sehr kurzes Video läuft in dieser Zeit bis zu
dreimal. Unter *Einstellungen → Diashow → Videos* lassen sich Videos auch ganz zeigen oder abschalten.

Hat ein Video Ton, steht in der Ecke ein durchgestrichener Lautsprecher:

- Ein Tipp darauf spielt das Video **mit Ton**, von Anfang an und in voller Länge. Denselben Zweck hat der Knopf *Mit
  Ton*, der nach einem Tipp auf das Bild erscheint.
- Ein Tipp irgendwo auf den Bildschirm macht es **sofort wieder still**.
- Nach dem Ende geht die Diashow stumm weiter. Der Ton gilt immer nur für dieses eine Mal.

Wie laut es wird, bestimmen die Tasten des Tablets. Steht es ganz auf stumm, stellt der Rahmen es auf ein Drittel, wenn
jemand den Ton einschaltet. Ein Auftrag vom Handy kann ein Video zeigen, den Ton aber nicht einschalten.

Der Rahmen lädt Videos vorher herunter und spielt sie vom Gerät ab. Das hat Grenzen:

| Grenze | Was der Rahmen auslässt |
| --- | --- |
| 400 MB je Video | größere Videos, das ist etwa eine Minute in der besten Qualität eines Handys |
| 2 GB je Ordner | die älteren Videos, die neuesten gehen vor |
| 1 GB freier Speicher | weitere Videos, damit das Tablet nicht vollläuft |
| Format | Videos, für die das Tablet keinen Decoder hat. MP4 mit H.264 läuft überall, H.265 auf den meisten Geräten. |

Manche Handys legen zu einem Foto einen kurzen Film mit demselben Namen ab. Dann zeigt der Rahmen nur das Foto.

## Lieblingsfotos und ausgeblendete Fotos

Ein Tipp auf das Foto bringt die Knöpfe. Mit ihnen bekommt es ein Herz oder wird ausgeblendet:

- **Lieblingsfoto**: Fotos mit Herz erscheinen bei zufälliger Reihenfolge dreimal so oft wie andere. Der
  Faktor ist einstellbar. Sobald es ein Herz gibt, steht bei den Ordnern auch *Lieblingsfotos*.
- **Nicht mehr zeigen**: Das Foto verschwindet nach einer Rückfrage aus der Diashow. In der Nextcloud
  bleibt es unverändert. Unter *Einstellungen → Diashow* lässt es sich wieder zeigen.

Verwalter können beides vom Handy aus setzen und zurücknehmen. Wer ein Foto geschickt hat, sieht auf dem Handy, ob es
am Rahmen ein Herz bekommen hat.

Herzen und ausgeblendete Fotos stehen auf dem Gerät und als Kopie in der Nextcloud. Wird ein Tablet mit demselben
Konto neu eingerichtet, holt es sie sich von dort, noch bevor das erste Foto läuft. Gemerkt wird der Platz eines
Fotos: Wer es in der Nextcloud verschiebt oder umbenennt, muss das Herz neu vergeben. Meldet sich der Rahmen mit
einem anderen Konto an, gelten die Markierungen dieses Kontos.

## Bedienen

Es gibt eine Regel: antippen, was man meint.

| Tippen auf | Es erscheint |
| --- | --- |
| das Foto | die Knöpfe um das Foto |
| Monat oder Uhrzeit | der Überblick |
| einen Tag im Kalender | das Kalenderblatt dieses Tages mit Geburtstagen, Feiertagen und Notizen |
| das Wetter | die Wetterseite |
| das nächste Ereignis | das Kalenderblatt seines Tages |

Das Foto bleibt dabei zu sehen und wird nur kleiner. Von links und rechts kommen das vorige und das nächste
Foto herein, von unten zwei Leisten:

- **oben** das Herz, *Voriges Foto*, *Anhalten*, *Nächstes Foto* und *Nicht mehr zeigen*, bei Videos auch *Mit Ton*
- **unten** Wetter, Termine, Nachrichten, Spruch des Tages, *Mehr …* und *Zurück zum Foto*. Überblick,
  Ordner, gelesene Notizen und Einstellungen liegen hinter *Mehr …*.

Mit *Voriges Foto* und *Nächstes Foto* rücken alle drei Fotos einen Platz weiter: Das kleine wächst in die
Mitte, das große wird klein, und vom Rand kommt ein weiteres herein. Beim Wischen ist es ebenso.

Ein Tipp auf das Foto in der Mitte macht es wieder groß. Auf einer Seite, die von selbst zwischen den Fotos
erscheint, bringt ein Tipp dieselben Leisten, nur ohne Herz und *Nicht mehr zeigen*.

Wer mag, blättert durch Wischen: Nach links kommt das nächste Foto, nach rechts das vorige. Das geht auch auf
Seiten mit mehreren Teilen, etwa bei Wetter und Nachrichten. Nötig ist es nie, denn dafür gibt es
auch Knöpfe.

Auf dem Kalenderblatt führt Wischen nach links oder rechts zum nächsten oder vorigen Tag, an dem etwas ist. Wischt man
auf dem Blatt nach oben, schlägt es zum nächsten Tag um, nach unten zum vorigen. So kommt man vom Anfang des Monats bis
ein Jahr voraus, und zurück bis in den Monat der ältesten Notiz.

Jede Seite hat unten den Knopf *Zurück zum Foto*. Seiten und Leisten verschwinden ohne Berührung von selbst.
Nur eine ungelesene Notiz bleibt stehen, bis jemand auf den Bildschirm tippt.

Unter dem Foto wächst eine feine Linie, bis das nächste Foto kommt. Ist die Diashow angehalten, fehlt die
Linie und das Foto steht still.

Die Listen beginnen mit dem heutigen Tag und reichen ein Jahr voraus. Ein Geburtstag, der in diesem Jahr
vorbei ist, steht im nächsten Jahr. Die Gründe für Größen, Abstände und Zeiten stehen im
[Bedienkonzept](bedienkonzept.md).

## Ein und Aus

Nach dem Zeitplan oder bei Dunkelheit im Raum wird der Rahmen schwarz und stellt die kleinste Helligkeit
ein. Ein Tipp weckt ihn für fünf Minuten.

Mit *Bildschirm nachts ganz ausschalten* unter *Einstellungen → Ein und Aus* geht der Bildschirm nachts
wirklich aus, und das Tablet darf schlafen. Morgens schaltet ihn ein Wecker von Android zur eingestellten
Zeit wieder ein. In der Nacht weckt ihn die Einschalttaste, ein Tipp dagegen nicht.

- Der Schalter braucht den Zeitplan. Nachtuhr und Lichtsensor schließen ihn aus, denn beide brauchen
  einen laufenden Bildschirm.
- Ab Android 10 ist die Erlaubnis „Über anderen Apps einblenden“ nötig, damit der Rahmen morgens
  zurückkommt.
- Pünktlich weckt Android nur mit der Erlaubnis „Wecker und Erinnerungen“. Ab Android 14 muss man sie selbst
  erteilen. Fehlt sie, steht unter dem Schalter *Pünktlich wecken erlauben*. Ohne sie geht der Rahmen am
  Ladegerät bis zu zehn Minuten zu spät an, im Akkubetrieb bis zu einer Stunde.
- Der Bildschirm geht nach der Zeit aus, die in Android als *Ruhezustand* oder *Automatische
  Bildschirmsperre* eingestellt ist.
- Eine Sperre mit PIN oder Muster gehört nicht auf das Tablet.

## Vorführung

*Einstellungen → Gerät → Vorführung* spielt alle Funktionen in kurzen Schritten ab, in etwa vier Minuten.
Ein Rahmen, der noch nicht eingerichtet ist, bietet dieselbe Vorführung auf dem ersten Bildschirm an. Sie
braucht kein Konto und keine Verbindung und geht dort von den Voreinstellungen aus.

Der Rahmen erscheint dabei etwas kleiner. Die Leiste darunter nennt die Einstellung, die gerade zu sehen
ist, und kennzeichnet den Wert, der auf diesem Gerät gilt. Die Knöpfe der Leiste führen einen Schritt vor
oder zurück, halten die Vorführung an oder beenden sie. Nach dem letzten Schritt beginnt sie von vorn.

Fotos, Wetter, Nachrichten, Notizen, Geburtstage und Feiertage der Vorführung sind erfunden. Die Bilder
malt die App selbst und löscht sie am Ende wieder. Einstellungen, Herzen und ausgeblendete Fotos bleiben unverändert.

## Im Vordergrund bleiben

Android erlaubt keiner gewöhnlichen App, die Home-Taste abzuschalten. Deshalb gibt es drei Stufen:

1. **Zurückkommen** (voreingestellt): Verdeckt etwas den Rahmen, kommt er nach etwa sechs Sekunden
   zurück. Ab Android 10 ist dafür die Erlaubnis „Über anderen Apps einblenden“ nötig. Die
   Einstellungen weisen darauf hin, solange sie fehlt. Der Start nach dem Einschalten braucht sie auch.
2. **Startbildschirm**: In den Einstellungen des Rahmens anbieten und in Android als Standard wählen.
   Die Home-Taste führt dann immer zum Rahmen.
3. **Vollständige Sperre**: Home-Taste, Benachrichtigungen und andere Apps sind gesperrt. Dafür wird
   die App einmalig über USB als Geräteverwalter eingetragen. Auf dem Gerät darf dabei kein Konto
   angemeldet sein, notfalls hilft das Zurücksetzen auf Werkseinstellungen:

   ```sh
   adb shell dpm set-device-owner de.schnebeck.stico.frame/de.schnebeck.photoframe.system.FrameAdminReceiver
   ```

   Aufgehoben wird die Sperre in den Einstellungen des Rahmens unter *Gerät*. Das muss vor dem
   Deinstallieren geschehen.

## Daten auf dem Gerät

Welche Daten beide Apps verarbeiten, erklärt die
[Datenschutzerklärung](https://github.com/schnebeck/stico-core/blob/main/docs/privacy/de.md). In der App steht sie unter
*Einstellungen → Über*, zusammen mit der Version und den Lizenzen.

Die Zugangsdaten liegen verschlüsselt auf dem Gerät, der Schlüssel im Schlüsselspeicher von Android.
Von Sicherungen sind sie ausgenommen, ebenso Fotos und Videos. Das App-Passwort geht nur an die
eingerichtete Nextcloud, nie an andere Adressen für Kalender oder Sprüche.

Ohne Anmeldung und ohne Schlüssel fragt der Rahmen diese Dienste. Ohne gewählten Ort entfallen Wetter,
Feiertage und regionale Meldungen. Zitat-Service, Bing und Lorem Picsum fragt er nur für den Spruch des
Tages, Tagesschau, SPIEGEL und Wikipedia nur für die Nachrichten:

| Dienst | Zweck | Was er erfährt |
| --- | --- | --- |
| [Open-Meteo](https://open-meteo.com/) | Wetter und Ortssuche | gesuchter Ortsname, Position auf etwa einen Kilometer gerundet |
| [Nominatim](https://nominatim.org/) von OpenStreetMap | Land und Region des Ortes | Position auf etwa einen Kilometer gerundet, Sprache |
| [OpenHolidays](https://www.openholidaysapi.org/) | Feiertage | Land, Sprache |
| [zitat-service.de](https://www.zitat-service.de/) | Spruch des Tages | Sprache |
| [Bing](https://www.bing.com/) | Bild des Tages, einmal am Tag | Sprache |
| [Lorem Picsum](https://picsum.photos/) | Bild des Tages, wenn Bing keines liefert | nichts |
| [tagesschau.de](https://www.tagesschau.de/) | Politik und regionale Meldungen | Bundesland |
| [spiegel.de](https://www.spiegel.de/) | Meldungen über bekannte Menschen | nichts |
| [Wikipedia](https://de.wikipedia.org/) | Herkunft der Menschen in den Schlagzeilen | Namen aus den Schlagzeilen |

## Bauen

Nötig sind ein JDK ab Version 17 und das Android-SDK mit der Plattform 37. Was der Rahmen mit der Handy-App teilt,
liegt in der Bibliothek [`stico-core`](https://github.com/schnebeck/stico-core). Sie ist als Git-Submodul im Ordner
`core` eingebunden:

```sh
git clone --recurse-submodules https://github.com/schnebeck/stico-photo-frame.git
cd stico-photo-frame
./gradlew testDebugUnitTest assembleDebug   # Tests und Testfassung
./gradlew assembleRelease                   # verkleinerte Fassung für das Gerät
python3 core/tools/check_l10n.py            # Rechtschreibung der Umlaute und Zeichensatz
adb install -r app/build/outputs/apk/release/stico-photo-frame-*-release.apk
```

Wer an der Bibliothek arbeitet, baut mit einer Arbeitskopie an anderer Stelle:

```sh
./gradlew -Pphotoframe.core=../stico-core testDebugUnitTest
```

Beide Apps tragen dieselbe Versionsnummer. Sie steht in `app/build.gradle.kts`.

Bleibt `adb install` unter Android 7 stehen, hilft die zusätzliche Angabe `--no-streaming`.

## Signatur und Updates

Android spielt ein Update nur ein, wenn es mit demselben Schlüssel signiert ist wie die installierte App.

- Die [Pakete zum Herunterladen](https://github.com/schnebeck/stico-photo-frame/releases) sind mit dem Schlüssel des
  Projekts signiert. Der SHA-256-Fingerabdruck seines Zertifikats lautet
  `B1:DE:51:CF:2B:3F:B4:C0:0D:76:E9:CA:9E:E0:E4:2D:5C:C2:79:29:C7:6B:F9:96:B3:8C:A3:39:18:5D:EC:CC`. Prüfen lässt er
  sich mit `apksigner verify --print-certs <Paket>`.
- Selbst gebaute Pakete sind mit dem Debug-Schlüssel des Rechners signiert, auf dem sie entstanden sind.

Wer vom einen zum anderen wechselt, muss die App vorher deinstallieren. Auf dem Tablet gehen dabei Zugang,
Einstellungen und Notizen verloren, in der Nextcloud bleibt alles, wie es ist. Herzen und ausgeblendete Fotos kommen von
dort zurück. So gelingt der Umzug:

1. Unter *Einstellungen → Teilnehmer* alle Teilnehmer ausschließen, ihre Fotos aber nicht löschen. Damit verschwinden
   die Freigabelinks aus der Nextcloud, die sonst übrig blieben.
2. Ist das Tablet vollständig gesperrt, die Sperre unter *Einstellungen → Gerät* aufheben.
3. *Einstellungen → Nextcloud → Auf ein anderes Gerät übertragen* öffnen und den QR-Code mit dem Handy abfotografieren.
4. Die App deinstallieren, das andere Paket installieren und das Foto vor die Kamera des Tablets halten.
5. Das Foto löschen, denn der Code enthält das App-Passwort.
6. Die Teilnehmer neu einladen. Fotos, die sie geschickt haben, liegen in der Nextcloud im Ordner `Stico-Photoframe`.
   Sollen sie weiter laufen, verschiebt man sie in einen der Fotoordner.

## Aufbau

| Paket | Inhalt |
| --- | --- |
| `domain` | Regeln ohne Android: Reihenfolge, Bildverbesserung, besondere Tage, Wetterabschnitte, Auswahl der Schlagzeilen, Notizen, Zeitplan, Lichtsensor |
| `data` | Abgleich, Teilnehmer und ihre Aufträge, Bilddaten, Datenbank, Einstellungen, Wetter, Kalender, Feiertage, Nachrichten, Notizen, Sprüche, Bild des Tages |
| `system` | Fenster, Vordergrund, Sperre, Lichtsensor, Nachtruhe, Start nach dem Einschalten und am Morgen |
| `ui` | Diashow, Fotokalender, Einblendungen, Seiten auf Tippen, Notizen, Tagesspruch, Ruhezustand, Vorführung, Einrichtung, Einstellungen |

## Lizenz

GNU General Public License, Version 3 oder neuer, siehe [`COPYING`](../COPYING).

Wetterdaten von [Open-Meteo.com](https://open-meteo.com/), Ortsnamen von
[GeoNames](https://www.geonames.org/), Sprüche der Gemeinschaft von
[zitat-service.de](https://www.zitat-service.de/), alle CC BY 4.0.

Feiertage von [OpenHolidays](https://www.openholidaysapi.org/), Regionen von
© [OpenStreetMap-Mitwirkenden](https://www.openstreetmap.org/copyright), beide ODbL 1.0.

Das Bild des Tages ist das Tagesbild von [Bing](https://www.bing.com/). Die Rechte liegen bei den
Fotografen und Agenturen, die am Bild genannt sind. Microsoft erlaubt nur die Verwendung als
Hintergrundbild; wer den Rahmen öffentlich aufstellt, schaltet den Spruch des Tages ab oder klärt das mit
Microsoft. Liefert Bing kein Bild, kommt eines aus der Sammlung [Unsplash](https://unsplash.com/license),
deren Fotos frei verwendet werden dürfen.
