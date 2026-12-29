<p align="right"><a href="../setup/nextcloud.md">English</a></p>

# 1. Nextcloud vorbereiten

[Übersicht](README.md) | **Nextcloud** | [Rahmen](rahmen.md) | [Handys](handy.md)

Die Abschnitte 1 bis 4 braucht jeder Rahmen. 5 und 6 kommen dazu, wenn Handys mitmachen sollen.

## 1. Ein eigenes Konto für den Rahmen

Gib dem Rahmen ein eigenes Konto, zum Beispiel `fotorahmen`. Dann sieht er nur, was du mit ihm teilst. Kommt das Tablet
einmal weg, sperrst du dieses eine Konto und sonst nichts.

Als Administrator legst du es unter *Konten → Neues Konto* an. Vergib dabei auch ein Speicherlimit, etwa 10 GB. Mehr
können die eingeladenen Handys dann nicht belegen.

Bei einer gemieteten Nextcloud ohne Verwaltung nimmst du dein eigenes Konto und überspringst den nächsten Abschnitt.

## 2. Die Fotoordner teilen

Melde dich mit deinem normalen Konto an. Teile in *Dateien* jeden Ordner, der laufen soll, mit dem Konto des Rahmens.
Das Recht zum Ansehen genügt, denn der Rahmen liest diese Ordner nur.

- Unterordner sind mit freigegeben. Ob sie mitlaufen, stellst du am Rahmen für jeden Ordner ein.
- Der Rahmen zeigt JPEG, PNG, WebP und Videos.
- Merke dir die Namen der Ordner so, wie das Konto des Rahmens sie sieht. Meist liegen sie dort ganz oben, also
  `/Familie` und nicht `/Fotos/Familie`.

## 3. Ein App-Passwort anlegen

Melde dich jetzt **als Rahmen** an, also mit dem Konto aus Abschnitt 1. Öffne *Einstellungen → Sicherheit* und gehe ganz
nach unten zu *Geräte & Sitzungen*. Trage einen Namen ein und klicke auf *Neues App-Passwort erstellen*.

<p align="center">
  <img src="../screenshots/de/setup_password.png" width="760" alt="Nextcloud, Einstellungen, Sicherheit: Feld App-Name und Knopf Neues App-Passwort erstellen">
</p>

Klicke danach auf *QR-Code für mobile Apps anzeigen*. Diesen Code liest der Rahmen gleich mit seiner Kamera, du musst
also nichts abtippen.

<p align="center">
  <img src="../screenshots/de/setup_code.png" width="560" alt="Nextcloud, Neues App-Passwort: Benutzername, Passwort und darunter der QR-Code">
</p>

Die Nextcloud zeigt Passwort und Code nur dieses eine Mal. Lass die Seite offen, bis der Rahmen verbunden ist.

In neueren Versionen gibt es auch im Kontomenü oben rechts, gleich neben dem Namen, einen QR-Code. Er geht genauso, gilt
aber nur zwei Minuten.

## 4. Geburtstage

Die Geburtstage stammen aus den Kontakten der Nextcloud. Hat der Rahmen ein eigenes Konto, teile dein Adressbuch in der
App *Kontakte* mit ihm. Um den Rest kümmert sich die Nextcloud: Sie macht daraus einen Geburtstagskalender, und der
Rahmen findet ihn selbst.

Nur für den Rahmen bist du damit fertig: [weiter zum Rahmen](rahmen.md).

## 5. Für Handys: Links erlauben

Jede eingeladene Person bekommt einen eigenen Freigabelink. Den legt der Rahmen selbst an, wenn die Nextcloud es
zulässt. Als Administrator prüfst du das unter *Einstellungen → Verwaltung → Teilen*. Eingeschaltet sein müssen

- *Benutzern erlauben, Inhalte über Links und E-Mails zu teilen* und
- darunter *Öffentliches Hochladen erlauben*.

<p align="center">
  <img src="../screenshots/de/setup_sharing.png" width="760" alt="Nextcloud, Verwaltung, Teilen: Links und öffentliches Hochladen sind erlaubt">
</p>

Außerdem muss die Nextcloud aus dem Internet erreichbar sein und ein gültiges Zertifikat haben, etwa von Let's Encrypt.
Zur Probe öffnest du ihre Adresse auf einem Handy ohne WLAN. Erscheint die Anmeldung ohne Warnung, passt alles.

## 6. Für Handys: Client Push

Mit der Nextcloud-App [Client Push](https://github.com/nextcloud/notify_push) ist ein Foto nach ein bis zwei Sekunden
auf dem Rahmen. Ohne sie dauert es bis zum nächsten Abgleich, normalerweise höchstens 30 Minuten, und vom Handy aus
lässt sich nichts sofort einblenden. Du kannst sie auch später noch nachrüsten.

**Nextcloud All-in-One** bringt Client Push schon mit.

**Sonst** brauchst du Zugriff auf den Server und eine Nextcloud, die Redis benutzt:

1. Die App *Client Push* aus dem App-Store der Nextcloud installieren.
2. Auf dem Server `occ notify_push:setup` aufrufen und den Hinweisen folgen. Der Dienst muss dauerhaft laufen, und der
   Webserver muss `/push/` an ihn weiterleiten. Fertige Abschnitte für nginx, Apache und Caddy stehen in der
   [Anleitung von Client Push](https://github.com/nextcloud/notify_push#readme).
3. Mit `occ notify_push:self-test` prüfen, ob alles zusammenspielt.

Ob es klappt, sagt dir später auch der Rahmen: Stimmt etwas nicht, steht der Grund unter *Einstellungen → Teilnehmer*.

[Weiter: Rahmen einrichten](rahmen.md)
