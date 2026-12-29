<p align="right"><a href="../einrichtung/nextcloud.md">Deutsch</a></p>

# 1. Prepare the Nextcloud

[Overview](README.md) | **Nextcloud** | [Frame](frame.md) | [Phones](phone.md)

Every frame needs sections 1 to 4. Sections 5 and 6 are for frames that receive photos from phones.

## 1. An account for the frame

Give the frame an account of its own, for example `photoframe`. It then sees only what you share with it, and if the
tablet ever gets lost, you lock this one account and nothing else.

As an administrator, create it under *Accounts → New account*. Set a quota as well, 10 GB for example. The phones you
invite cannot use more space than that.

If you rent a Nextcloud and cannot create accounts, use your own account and skip the next section.

## 2. Share the photo folders

Log in with your normal account. In *Files*, share each folder you want to see with the account of the frame. Permission
to view is enough, because the frame only reads these folders.

- Subfolders are shared along with the folder. On the frame, you decide for each folder whether they are shown.
- The frame shows JPEG, PNG, WebP and videos.
- Note the names of the folders as the account of the frame sees them. They usually appear at the top level there:
  `/Family`, not `/Photos/Family`.

## 3. Create an app password

Now log in **as the frame**, with the account from section 1. Open *Settings → Security* and scroll down to *Devices &
sessions*. Enter a name and click *Create new app password*.

<p align="center">
  <img src="../screenshots/en/setup_password.png" width="760" alt="Nextcloud, Settings, Security: field App name and button Create new app password">
</p>

Then click *Show QR code for mobile apps*. The frame reads this code with its camera, so there is nothing to type.

<p align="center">
  <img src="../screenshots/en/setup_code.png" width="560" alt="Nextcloud, New app password: login, password and the QR code below">
</p>

The Nextcloud shows password and code only once. Leave the page open until the frame is connected.

Newer versions also have a QR code in the account menu at the top right, next to the name. It works just as well, but
only for two minutes.

## 4. Birthdays

Birthdays come from the contacts of the Nextcloud. If the frame has its own account, share your address book with it in
the *Contacts* app. The Nextcloud turns it into a birthday calendar, and the frame finds that by itself.

If you want no phones, you are done here: [on to the frame](frame.md).

## 5. For phones: allow links

Everybody you invite gets a share link of their own. The frame creates it, provided the Nextcloud allows that. As an
administrator, check *Settings → Administration → Sharing*. These two have to be on:

- *Allow users to share via link and emails* and
- below it, *Allow public uploads*.

<p align="center">
  <img src="../screenshots/en/setup_sharing.png" width="760" alt="Nextcloud, Administration, Sharing: links and public uploads are allowed">
</p>

The Nextcloud also has to be reachable from the internet with a valid certificate, for example from Let's Encrypt. To
check, open its address on a phone with Wi-Fi switched off. If the login page appears without a warning, all is well.

## 6. For phones: Client Push

With the Nextcloud app [Client Push](https://github.com/nextcloud/notify_push), a photo is on the frame within one or
two seconds. Without it, photos wait for the next sync, by default 30 minutes at most, and nothing can be shown at once
from a phone. You can also add it later.

**Nextcloud All-in-One** already includes Client Push.

**Otherwise** you need access to the server and a Nextcloud that uses Redis:

1. Install the app *Client Push* from the app store of the Nextcloud.
2. Run `occ notify_push:setup` on the server and follow the instructions. The service has to keep running, and the web
   server has to pass `/push/` on to it. The [documentation of Client
   Push](https://github.com/nextcloud/notify_push#readme) has ready-made sections for nginx, Apache and Caddy.
3. Run `occ notify_push:self-test` to check that everything works together.

The frame tells you as well: If something is wrong, you find the reason under *Settings → Participants*.

[Next: Set up the frame](frame.md)
