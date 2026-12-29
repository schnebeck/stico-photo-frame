<p align="right"><a href="../einrichtung/rahmen.md">Deutsch</a></p>

# 2. Set up the frame

[Overview](README.md) | [Nextcloud](nextcloud.md) | **Frame** | [Phones](phone.md)

## 1. Install the app

On the tablet, download the package `stico-photo-frame-….apk` from the [download
page](https://github.com/schnebeck/stico-photo-frame/releases/latest) and open it. The first time, Android asks whether
apps from this source may be installed.

## 2. Connect it to the Nextcloud

When it starts for the first time, the frame waits for a QR code.

<p align="center">
  <img src="../screenshots/en/setup_first.png" width="760" alt="First start: the camera on the left, Enter by hand and Watch the demo on the right">
</p>

**With the code of the Nextcloud:** Hold the QR code that the Nextcloud shows [with the app
password](nextcloud.md#3-create-an-app-password) in front of the camera. The frame signs in and lists the folders of the
account. Tap all those whose photos you want to see, then *Connect*.

<p align="center">
  <img src="../screenshots/en/setup_folders.png" width="760" alt="Which photos should the frame show? The folders Family and Holidays are ticked">
</p>

Under *Include subfolders*, a switch appears for every folder you have tapped. It is useful if your photos are sorted by
year or by occasion: everything below the folder is shown as well, and new subfolders join by themselves. If there is
not enough room on the device, the frame takes the latest photos. If you want one particular subfolder only, enter it
under *Other folders*, for example `/Photos/Family`.

**By hand:** Tap *Enter by hand* and type in what you have created in the Nextcloud. On a tablet without a camera, the
form is there from the start. Separate several folders with commas. If you leave the field empty, you can tap them
afterwards.

<p align="center">
  <img src="../screenshots/en/setup_form.png" width="760" alt="Form with address, user name, app password and photo folders">
</p>

**With a code of your own:** This is handy if several frames are to show the same folders. On your computer, write the
access data to a file `frame.json`:

```json
{
  "url": "https://cloud.example.com",
  "user": "photoframe",
  "appPassword": "xxxxx-xxxxx-xxxxx-xxxxx-xxxxx",
  "folders": ["/Family", "/Holidays"],
  "weather": "Berlin"
}
```

Turn it into a picture with the program `qrencode` and hold it in front of the camera of the tablet:

```sh
qrencode -r frame.json -o frame.png -s 8 -l L
```

Do not use an online service for this, because the code contains the app password. Delete both files afterwards. Three
more entries are possible: `withSubfolders` for those of the folders that are shown with everything below them,
`birthdayIcsUrl` for another calendar as an ICS file, and `quotesPath` for a text file with your own quotes, one per
line.

**From another frame:** If you already have one running, *Settings → Nextcloud → Transfer to another device* shows a
code with all its settings.

The slideshow starts as soon as the first photos have arrived.

If the frame needs a new app password one day, tap *Settings → Nextcloud → Set up again* and scan its code. The folders
of the frame are ticked already, and all settings stay.

## 3. Enter your place

Weather, holidays and regional news depend on the place. Tap the photo, then *More … → Settings → Sources*, and look for
your town.

## 4. For running all day

Under *Settings → Device*:

- *Start after switching on* and *Keep in front* are for a frame that is simply there. From Android 10, it needs a
  permission for that. If it is missing, you see *Allow the start from the background*.
- To be completely sure, make the frame the home screen or lock the tablet for everything else. The
  [manual](../handbuch.md#im-vordergrund-bleiben) (in German) describes both.

Under *Settings → On and off*, choose when the frame goes dark in the evening and comes back in the morning.
If the screen is to be off completely at night, also tap *Allow a punctual morning* there, should it appear.

In Android itself, switch off the screen lock with PIN or pattern. Otherwise, the lock greets you in the morning instead
of a photo.

## 5. To your taste

- *Slideshow*: how long a photo stays, how videos play, and how often overview, weather and news appear in between
- *Appearance*: calendar beside the photo, or the photo on the whole display
- *Overlays*: clock, weather, birthdays and captions

All of this can be changed from the phone later on.

## If something goes wrong

| The frame says | What is behind it |
| --- | --- |
| The Nextcloud refuses the user name or the app password. | The app password belongs to another account, or a character is missing. If in doubt, create another one. |
| There is no account called … in the Nextcloud. | You logged in to the browser with the e-mail address, and the code contains it. Log in with the user name and create a new app password. |
| This code is no longer valid. | The code in the account menu works for two minutes and only once. Show a new one. |
| The folder … does not exist in the Nextcloud. | The path has to be the one the account of the frame sees. Log in with that account in the browser and have a look. |
| The Nextcloud cannot be reached. | There is a typing error in the address, or the tablet is not connected to the Wi-Fi. |
| The certificate of the Nextcloud is not trusted. | Date and time of the tablet are wrong, or the Nextcloud has a certificate of its own. In that case, install it in Android first. |

[Next: Invite phones](phone.md)
