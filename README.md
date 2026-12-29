<p align="right"><a href="README.de.md">Deutsch</a></p>

# Stico Photo Frame

**The photo frame for Nextcloud**

Stico is short for **St**ay-**i**n-**co**ntact, even when the family lives far apart. Two Android apps turn a tablet
into a photo frame that the whole family fills. **Stico Photo Frame** runs on the tablet and shows pictures from your
own Nextcloud, along with the clock, a calendar, the weather and birthdays. With **Stico Frame Control** on their
phones, family and friends send photos, short videos and notes to it, from home or on the road. Only your own Nextcloud
stands in between: no foreign photo service, no subscription, no advertising, no Google services.

<p align="center">
  <img src="docs/screenshots/en/title.png" width="900" alt="Tablet with a photo, clock, weather and month calendar, next to it a phone with the matching app">
  <br><sub>Stico Photo Frame on the left, Stico Frame Control on the right. All pictures, names and headlines on this page are invented.</sub>
</p>

## 20 testers wanted

Stico is on its way to the Google Play Store. Before that, Google asks for a closed test in which at least twelve people
take part for 14 days without a break. To have some in reserve, we are looking for **20 testers**.

1. **Sign up:** Send a mail to [playstore@schnebeck.de](mailto:playstore@schnebeck.de) with the address you use in the
   Play Store. The test can only be opened for that address.
2. **Install:** You receive access and install the test version of Stico from the Play Store.
3. **Stay with it:** A second mail tells you when the 14 days begin. Please stay in the test for the whole time, keep
   Stico installed and use it now and then.

Both apps are tested, the photo frame for the tablet and the app for the phone. They need Android 7.0 or later. A
tablet, a phone and your own Nextcloud make the best setup. Without a Nextcloud, the built-in demo shows what the frame
can do.

Your address goes into the list of testers at Google Play and is used for this test only. It is deleted afterwards.
Please do not post it in a comment on GitHub, where everybody can read it.

## The projects

| App | Device | Project |
| --- | --- | --- |
| Stico Photo Frame | the tablet in the living room | [`stico-photo-frame`](https://github.com/schnebeck/stico-photo-frame) (this one) |
| Stico Frame Control | the phones of family and friends | [`stico-frame-control`](https://github.com/schnebeck/stico-frame-control) |
| shared library | | [`stico-core`](https://github.com/schnebeck/stico-core) |

The frame also runs on its own. The phone app needs an invitation from a frame.

## Who it is for

- **Families with parents or grandparents** who want to see photos without needing an account or a smartphone.
  The running frame is designed for people over 80: large type, large labelled buttons and a single rule – tap
  what you mean.
- **People who already run a Nextcloud** and want to keep their photos there.
- **People who want to keep using an older tablet.** The frame is designed for devices from Android 7 and 1 GB of
  memory.
- **People who look after a device for somebody else.** It is set up with a QR code, and much of the rest is done
  from the phone.

The frame is not meant for public displays, because the headlines and the picture of the day are free for private
use only. Both can be switched off.

## What the frame shows

<table>
  <tr>
    <td align="center" width="50%"><img src="docs/screenshots/en/slideshow.gif" width="410" alt="Animation: two portrait photos, a video and a photo fade into each other"><br><sub><b>Slideshow</b><br>Photo, clock, weather, month and next event. Portrait photos come in pairs, videos play without sound.</sub></td>
    <td align="center" width="50%"><img src="docs/screenshots/en/touch.gif" width="410" alt="Animation: a tap on the photo brings up the buttons, the next photo moves to the middle"><br><sub><b>One tap is enough</b><br>The photo stays in view; the neighbouring photos and labelled buttons appear around it.</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/en/overview.png" width="410" alt="Overview"><br><sub><b>Overview</b><br>Time, date, weather and the next birthdays and holidays</sub></td>
    <td align="center"><img src="docs/screenshots/en/weather.png" width="410" alt="Weather page"><br><sub><b>Weather</b><br>Today, the next days and measurements</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/en/notes.png" width="410" alt="Notes from the phone"><br><sub><b>Notes from the phone</b><br>They stay until somebody taps. The sender sees when that was.</sub></td>
    <td align="center"><img src="docs/screenshots/en/news.png" width="410" alt="News page"><br><sub><b>News</b><br>Headlines from the federal state, Germany and the world, in German only</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/en/day.png" width="410" alt="Calendar leaf"><br><sub><b>Calendar leaf</b><br>A tap on a day shows birthdays and holidays. The notes of that day stick beside it as a pile.</sub></td>
    <td align="center"><img src="docs/screenshots/en/dayline.png" width="410" alt="Day line below the photo"><br><sub><b>Day line</b><br>The narrow layout leaves more room for the photo.</sub></td>
  </tr>
</table>

**Photos**

- Pictures from any folders of the Nextcloud (JPEG, PNG, WebP), with all their subfolders if you like. The frame only
  reads these folders and changes nothing in them.
- **Videos play, but without sound**, so that nobody suddenly starts talking in the living room. After 15 seconds, the
  next picture follows. If you want to see and hear more, tap the crossed-out loudspeaker: This one video then plays in
  full and with sound. The next tap makes it silent again.
- Reduced copies are kept on the device. The slideshow continues without the internet.
- Crossfade, through black or push, with a slow zoom. Captions come from the XMP data.
- Favourite photos appear more often, single photos can be left out. The Nextcloud keeps a copy of both choices, so a new
  tablet has them again at once.
- Landscape and portrait. Clock and calendar have a fixed place, and the photo gets the rest of the display.

**Calendar and daily contents**

- Birthdays from the contacts of the Nextcloud, public holidays for the chosen place
- Weather from Open-Meteo, without an account and without a key
- Quote of the day on a daily picture, with a collection of your own if you like; the supplied quotes are in
  German or English
- Overview, weather, news and quote appear between the photos from time to time. Interval and duration are
  adjustable, and each page can be limited to a tap.

**Running all day**

- On and off by schedule or by the light in the room, at night with a dim clock or completely dark
- Starts when the device is switched on, returns to the foreground, and can be locked completely
- A demo of all functions in four minutes, even without an account and without the internet

## What the phone can do

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/en/phone_send.png" width="230" alt="Sending a photo"><br><sub><b>Send photos</b><br>Choose them or share them from the gallery, with a caption, and show them at once if you like</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/en/phone_home.png" width="230" alt="Start page of Stico Frame Control"><br><sub><b>Remote control</b><br>Show pages, write notes, see the time at which a note was read</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/en/phone_photos.png" width="230" alt="All photos of the frame"><br><sub><b>Manage</b><br>Photos, folders and settings of the frame, for managers only</sub></td>
  </tr>
</table>

- People are invited with a QR code on the frame. Nobody needs an account in the Nextcloud or a VPN for that.
- Two roles: **participants** send photos, videos and notes and show them on the frame. **Managers** also look after
  photos, folders and settings, and invite further participants.
- Each person has a separate access that leads to their own folder only. If a phone is lost, it is excluded on the
  frame.
- Photos are reduced before they are sent. Location and camera data stay on the phone. The same goes for videos, of
  which at most the first minute is sent.
- Without a network, photos wait and leave by themselves later. One phone can serve several frames.

## Requirements

| | Stico Photo Frame | with Stico Frame Control |
| --- | --- | --- |
| Device | tablet with Android 7.0 or later, from 1 GB of memory | phone with Android 7.0 or later |
| Nextcloud | your own or a rented Nextcloud, reachable over `https`, with an app password for the frame | reachable from the internet, with a valid certificate; share links and uploads through links are allowed |
| Client Push | not needed | recommended: With the Nextcloud app [Client Push](https://github.com/nextcloud/notify_push), the frame reacts within one or two seconds. Without it, photos and notes arrive with the next sync, by default every 30 minutes, and nothing can be shown at once. |

The apps were tested with Nextcloud 35 and with Android 7, 14 and 16 on emulators. Both apps should have the same
version. They speak German on devices set to German, and English on all others.

### Outside Germany

Stico was made in Germany, and in a few places it still shows. This is what you can expect elsewhere:

| | |
| --- | --- |
| Language | There are only German and English texts. On a device set to any other language, the apps speak English, with the day in front of the month. The quote of the day also comes in Spanish, Japanese and Ukrainian. |
| Public holidays | They come from OpenHolidays, which covers more than 30 countries, most of them in Europe. For others, such as the United Kingdom, the United States or Canada, the calendar shows no holidays. Birthdays appear everywhere. |
| News | All headlines are in German and come from German publishers, regional ones only for the German federal states. News is therefore switched off on a device that is not set to German. If you read German, turn it on under *Settings → Slideshow → News*. |
| Weather | The forecast works worldwide, but only in °C, km/h and hPa. |

The format of the clock and the first day of the week follow the settings of the device. Do you know a free source of holidays or
headlines for your country that needs no account? Then please open an
[issue](https://github.com/schnebeck/stico-photo-frame/issues).

## Download

| App | Package |
| --- | --- |
| Stico Photo Frame for the tablet | [`stico-photo-frame-….apk`](https://github.com/schnebeck/stico-photo-frame/releases/latest) |
| Stico Frame Control for the phone | [`stico-frame-control-….apk`](https://github.com/schnebeck/stico-frame-control/releases/latest) |

Open the package on the device. The first time, Android asks whether apps from this source may be installed.

## Getting started

If you only want to have a look, install Stico Photo Frame on the tablet and tap *Watch the demo*. For a frame of your
own, there is an [illustrated guide](docs/setup/README.md):

1. [**Prepare the Nextcloud:**](docs/setup/nextcloud.md) create an account for the frame, share the photo folders with
   it and create an app password
2. [**Set up the frame:**](docs/setup/frame.md) hold the QR code of the Nextcloud in front of the camera, tap the photo
   folders and choose the place for the weather
3. [**Invite phones:**](docs/setup/phone.md) show a code on the frame and scan it with Stico Frame Control

The details are described in the [manual of Stico Photo Frame](docs/handbuch.md) and the
[manual of Stico Frame Control](https://github.com/schnebeck/stico-frame-control/blob/main/docs/handbuch.md),
the reasons for the design in the [design notes](docs/bedienkonzept.md). These documents are in German.

## Privacy

- Photos, videos, notes and settings are kept only in your own Nextcloud and on the devices involved.
- There is no registration with the developers, no statistics and no advertising.
- Access data is stored encrypted on the device. The app password goes to your own Nextcloud only.
- For weather, holidays, quotes, the daily picture and news, the frame asks public services:
  [Open-Meteo](https://open-meteo.com/), [Nominatim](https://nominatim.org/),
  [OpenHolidays](https://www.openholidaysapi.org/), [zitat-service.de](https://www.zitat-service.de/),
  [Bing](https://www.bing.com/), [Lorem Picsum](https://picsum.photos/), [tagesschau.de](https://www.tagesschau.de/),
  [spiegel.de](https://www.spiegel.de/) and [Wikipedia](https://de.wikipedia.org/). Without a place there is no
  weather and there are no holidays; news and quotes can be switched off.
- Stico Frame Control talks to the Nextcloud of the frame only.

The [privacy policy](https://schnebeck.github.io/stico-core/privacy/en.html) for both apps has the
details.

## Building

You need a JDK from version 17 and the Android SDK with platform 37. This is how to build:

```sh
git clone --recurse-submodules https://github.com/schnebeck/stico-photo-frame.git
cd stico-photo-frame
./gradlew testDebugUnitTest assembleRelease
adb install -r app/build/outputs/apk/release/stico-photo-frame-*-release.apk
```

Stico Frame Control is built in the same way, with `stico-frame-control` instead of `stico-photo-frame` and the folder
`companion` instead of `app`. Packages you build carry the debug key of your own computer, the downloads
carry the key of the project. Android accepts an update only with the same key; to change between the two, uninstall the
app first.

The apps are written in Kotlin with Jetpack Compose. Bug reports and suggestions are welcome under
[Issues](https://github.com/schnebeck/stico-photo-frame/issues).

## Licence

GNU General Public License, version 3 or later, see `COPYING`. The sources of the daily contents and their licences
are listed in the [manual](docs/handbuch.md#lizenz).

This project is independent of Nextcloud GmbH. Nextcloud is a trademark of Nextcloud GmbH, Android is a trademark of
Google LLC.
