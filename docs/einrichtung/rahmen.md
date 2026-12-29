<p align="right"><a href="../setup/frame.md">English</a></p>

# 2. Rahmen einrichten

[Übersicht](README.md) | [Nextcloud](nextcloud.md) | **Rahmen** | [Handys](handy.md)

## 1. Die App installieren

Lade auf dem Tablet das Paket `stico-photo-frame-….apk` von der
[Download-Seite](https://github.com/schnebeck/stico-photo-frame/releases/latest) und öffne es. Beim ersten Mal fragt
Android, ob es Apps aus dieser Quelle zulassen soll.

## 2. Mit der Nextcloud verbinden

Beim ersten Start wartet der Rahmen auf einen QR-Code.

<p align="center">
  <img src="../screenshots/de/setup_first.png" width="760" alt="Erster Start: links das Bild der Kamera, rechts Von Hand eingeben und Vorführung ansehen">
</p>

**Mit dem Code der Nextcloud:** Halte den QR-Code, den die Nextcloud
[zum App-Passwort](nextcloud.md#3-ein-app-passwort-anlegen) anzeigt, vor die Kamera. Der Rahmen meldet sich an und zeigt
die Ordner des Kontos. Tippe alle an, deren Fotos du sehen möchtest, und dann auf *Verbinden*.

<p align="center">
  <img src="../screenshots/de/setup_folders.png" width="760" alt="Welche Fotos soll der Rahmen zeigen? Die Ordner Familie und Urlaub sind angehakt">
</p>

Unter *Unterordner einbeziehen* erscheint für jeden angetippten Ordner ein Schalter. Er lohnt sich, wenn deine Fotos
nach Jahren oder Anlässen sortiert sind: Dann laufen auch alle Bilder darunter, und neue Unterordner kommen von selbst
dazu. Passt nicht alles auf das Gerät, nimmt der Rahmen die neuesten. Willst du nur einen bestimmten Unterordner, trage
ihn unter *Weitere Ordner* ein, zum Beispiel `/Fotos/Familie`.

**Von Hand:** Tippe auf *Von Hand eingeben* und trage ein, was du in der Nextcloud angelegt hast. Hat das Tablet keine
Kamera, steht das Formular gleich da. Mehrere Ordner trennst du mit Kommas. Lässt du das Feld leer, kannst du sie danach
antippen.

<p align="center">
  <img src="../screenshots/de/setup_form.png" width="760" alt="Formular mit Adresse, Benutzername, App-Passwort und Fotoordnern">
</p>

**Mit einem eigenen Code:** Das lohnt sich, wenn mehrere Rahmen dieselben Ordner zeigen sollen. Schreibe die Angaben auf
deinem Rechner in eine Datei `rahmen.json`:

```json
{
  "url": "https://cloud.example.com",
  "user": "fotorahmen",
  "appPassword": "xxxxx-xxxxx-xxxxx-xxxxx-xxxxx",
  "folders": ["/Familie", "/Urlaub"],
  "weather": "Berlin"
}
```

Mache daraus mit dem Programm `qrencode` ein Bild und halte es vor die Kamera des Tablets:

```sh
qrencode -r rahmen.json -o rahmen.png -s 8 -l L
```

Nimm dafür keinen Dienst im Internet, denn der Code enthält das App-Passwort. Lösche danach beide Dateien. Was sich noch
alles hineinschreiben lässt, steht im [Handbuch](../handbuch.md#was-die-angaben-bedeuten).

**Von einem anderen Rahmen:** Läuft schon einer, zeigt er unter *Einstellungen → Nextcloud → Auf ein anderes Gerät
übertragen* einen Code mit allen Einstellungen.

Sobald die ersten Fotos geladen sind, läuft die Diashow.

Braucht der Rahmen später ein neues App-Passwort, tippe auf *Einstellungen → Nextcloud → Neu einrichten* und scanne den
Code dazu. Seine Ordner sind dann schon angehakt, und alle Einstellungen bleiben.

## 3. Den Ort eintragen

Wetter, Feiertage und regionale Nachrichten richten sich nach dem Ort. Tippe auf das Foto, dann auf *Mehr … →
Einstellungen → Quellen*, und suche deine Stadt.

## 4. Für den Dauerbetrieb

Unter *Einstellungen → Gerät*:

- *Nach dem Einschalten starten* und *Im Vordergrund halten* sind für einen Rahmen, der einfach da sein soll. Ab
  Android 10 braucht er dafür eine Erlaubnis. Fehlt sie, steht dort *Start aus dem Hintergrund erlauben*.
- Wer ganz sichergehen will, macht den Rahmen zum Startbildschirm oder sperrt das Tablet für alles andere. Beides
  beschreibt das [Handbuch](../handbuch.md#im-vordergrund-bleiben).

Unter *Einstellungen → Ein und Aus* legst du fest, wann der Rahmen abends dunkel wird und morgens wieder angeht.
Soll der Bildschirm nachts ganz aus sein, tippe dort auch auf *Pünktlich wecken erlauben*, falls es erscheint.

In Android selbst schaltest du die Displaysperre mit PIN oder Muster aus. Sonst steht morgens die Sperre auf dem
Bildschirm und nicht das Foto.

## 5. Nach Geschmack

- *Diashow*: wie lange ein Foto bleibt, wie Videos laufen und wie oft Überblick, Wetter und Nachrichten dazwischen
  erscheinen
- *Darstellung*: Kalender neben dem Foto oder das Foto auf dem ganzen Bildschirm
- *Einblendungen*: Uhr, Wetter, Geburtstage und Bildtexte

Alles davon lässt sich später auch vom Handy aus ändern.

## Wenn es nicht klappt

| Der Rahmen meldet | Woran es liegt |
| --- | --- |
| Die Nextcloud lehnt Benutzername oder App-Passwort ab. | Das App-Passwort gehört zu einem anderen Konto, oder es fehlt ein Zeichen. Im Zweifel ein neues anlegen. |
| In der Nextcloud gibt es kein Konto mit dem Namen … | Du hast dich im Browser mit der E-Mail-Adresse angemeldet, und die steht nun im Code. Melde dich mit dem Benutzernamen an und lege ein neues App-Passwort an. |
| Dieser Code gilt nicht mehr. | Der Code aus dem Kontomenü gilt zwei Minuten und nur einmal. Lass dir einen neuen anzeigen. |
| Der Ordner … ist in der Nextcloud nicht vorhanden. | Der Pfad gilt so, wie das Konto des Rahmens ihn sieht. Melde dich im Browser mit diesem Konto an und sieh nach. |
| Die Nextcloud ist nicht erreichbar. | Adresse vertippt, oder das Tablet ist nicht im WLAN. |
| Das Zertifikat der Nextcloud wird nicht anerkannt. | Datum und Uhrzeit des Tablets stimmen nicht, oder die Nextcloud hat ein eigenes Zertifikat. Das musst du zuerst in Android installieren. |

[Weiter: Handys einladen](handy.md)
