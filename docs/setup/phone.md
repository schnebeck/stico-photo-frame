<p align="right"><a href="../einrichtung/handy.md">Deutsch</a></p>

# 3. Invite phones

[Overview](README.md) | [Nextcloud](nextcloud.md) | [Frame](frame.md) | **Phones**

Nobody needs an account in the Nextcloud for this. The frame creates the access.

## 1. Install the app

On the phone, download the package `stico-frame-control-….apk` from the [download
page](https://github.com/schnebeck/stico-frame-control/releases/latest) and open it. Phone and frame should have the
same version.

## 2. Invite on the frame

Open *Settings → Participants → Invite a participant*, enter a name and choose the role:

- **Participants** send photos, videos and notes. This is right for most people.
- **Managers** also look after all photos, the folders and the settings, and can invite further participants. Choose
  this for yourself if the frame stands at your parents' home.

The frame shows the name above the notes of this person. *Invite* brings up the code:

<p align="center">
  <img src="../screenshots/en/setup_invite.png" width="760" alt="QR code with the invitation for Anna">
</p>

It is meant for this one person and is shown only once.

## 3. Scan it with the phone

Open Stico Frame Control and point the camera at the code. After a few seconds, the name of the frame appears at the top
of the page.

<p align="center">
  <img src="../screenshots/en/setup_pairing.png" width="260" alt="Stico Frame Control: Connect to a photo frame">
</p>

**If somebody is not standing beside the frame,** send the invitation as a message: A manager taps *Frame → Invite a
participant* on their phone and then *Send*. The message is pasted into Stico Frame Control below the camera picture.
Whoever has it has the access, so send it to this one person only.

## 4. The first photo

Tap *Choose photos or videos*, pick a photo, add a few words and tap *Send*. With Client Push, it is on the frame almost
at once.

It also works from the gallery: Share a photo and choose *To the photo frame*.

## If something goes wrong

| What you see | What is behind it |
| --- | --- |
| The frame says: The Nextcloud refuses the link. | Links or uploads through links are switched off, see [Allow links](nextcloud.md#5-for-phones-allow-links). |
| The phone says: This invitation is not valid. | The access has been removed on the frame. Create another invitation. |
| The phone says: The Nextcloud of the frame cannot be reached. | It can only be reached in the home network, or the phone has no internet connection. |
| Photos arrive, but only after a while. | Client Push is missing or does not work. The frame shows the reason under *Settings → Participants*, see also [Client Push](nextcloud.md#6-for-phones-client-push). |

If a phone gets lost, tap *Exclude* on the frame under *Settings → Participants*. The manuals for the
[tablet](../handbuch.md) and the [phone](https://github.com/schnebeck/stico-frame-control/blob/main/docs/handbuch.md)
(both in German) have all the details.
