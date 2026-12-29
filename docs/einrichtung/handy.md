<p align="right"><a href="../setup/phone.md">English</a></p>

# 3. Handys einladen

[Übersicht](README.md) | [Nextcloud](nextcloud.md) | [Rahmen](rahmen.md) | **Handys**

Ein Konto in der Nextcloud braucht dafür niemand. Den Zugang legt der Rahmen an.

## 1. Die App installieren

Lade auf dem Handy das Paket `stico-frame-control-….apk` von der
[Download-Seite](https://github.com/schnebeck/stico-frame-control/releases/latest) und öffne es. Auf Handy und Rahmen
sollte dieselbe Version laufen.

## 2. Am Rahmen einladen

Öffne *Einstellungen → Teilnehmer → Teilnehmer einladen*, trage einen Namen ein und wähle die Rolle:

- **Teilnehmer** schicken Fotos, Videos und Notizen. Das passt für die meisten.
- **Verwalter** kümmern sich außerdem um alle Fotos, die Ordner und die Einstellungen und laden selbst weitere
  Teilnehmer ein. Das ist die Rolle für dich, wenn der Rahmen bei den Eltern steht.

Der Name steht später auf dem Rahmen über den Notizen. *Einladen* zeigt den Code:

<p align="center">
  <img src="../screenshots/de/setup_invite.png" width="760" alt="QR-Code mit der Einladung für Anna">
</p>

Er gilt nur für diese eine Person und erscheint nur dieses eine Mal.

## 3. Mit dem Handy scannen

Öffne Stico Frame Control und halte die Kamera auf den Code. Nach ein paar Sekunden steht der Name des Rahmens oben auf
der Seite.

<p align="center">
  <img src="../screenshots/de/setup_pairing.png" width="260" alt="Stico Frame Control: Mit einem Fotorahmen verbinden">
</p>

**Wer nicht neben dem Rahmen steht,** bekommt die Einladung als Nachricht. Dazu tippt ein Verwalter auf seinem Handy auf
*Rahmen → Teilnehmer einladen* und dann auf *Verschicken*. Die Nachricht fügt man in Stico Frame Control unter dem
Kamerabild ein. Wer sie hat, hat auch den Zugang, sie gehört also nur an diese eine Person.

## 4. Das erste Foto

Tippe auf *Fotos oder Videos aussuchen*, wähle ein Foto, schreibe ein paar Worte dazu und tippe auf *Senden*. Ist Client
Push eingerichtet, erscheint es fast sofort auf dem Rahmen.

Genauso geht es aus der Galerie: Foto teilen und *Auf den Fotorahmen* wählen.

## Wenn es nicht klappt

| Was du siehst | Woran es liegt |
| --- | --- |
| Der Rahmen meldet: Die Nextcloud lehnt den Freigabelink ab. | Freigabelinks oder das Hochladen über Links sind ausgeschaltet, siehe [Links erlauben](nextcloud.md#5-für-handys-links-erlauben). |
| Das Handy meldet: Diese Einladung gilt nicht. | Der Zugang ist am Rahmen gelöscht worden. Lade noch einmal ein. |
| Das Handy meldet: Die Nextcloud des Rahmens ist nicht erreichbar. | Sie ist nur im Heimnetz zu erreichen, oder das Handy hat gerade kein Internet. |
| Fotos kommen an, aber erst nach einer Weile. | Client Push fehlt oder arbeitet nicht. Der Grund steht am Rahmen unter *Einstellungen → Teilnehmer*, siehe auch [Client Push](nextcloud.md#6-für-handys-client-push). |

Geht ein Handy verloren, tippe am Rahmen unter *Einstellungen → Teilnehmer* auf *Ausschließen*. Alles Weitere steht in
den Handbüchern für das [Tablet](../handbuch.md) und das
[Handy](https://github.com/schnebeck/stico-frame-control/blob/main/docs/handbuch.md).
