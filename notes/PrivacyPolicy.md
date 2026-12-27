<!--
SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
SPDX-License-Identifier: Apache-2.0
-->

# Privacy Policy — Notes

_Effective 28 December 2026_

Notes (package `org.prauga.notes`) is a note-taking app published by Saalim Quadri for PVOT-OSS.
This policy explains what the app does with your data.

**In short: the app doesn't collect, send, share or sell any personal data. It has no accounts, no
ads, no analytics and no tracking, and it has no permission to use the internet.**

## What the app keeps on your device

- **Your notes**: each note's title, text, tags, colour and collection, when it was created and last
  changed, whether it is pinned or archived, and an internal identifier and revision number.
- **Your collections**: their names and colours.
- **Settings**: whether the list shows notes as a grid or a list, how it is sorted, and whether the
  app lock is on and how soon it locks.

All of this stays in the app's private storage. A deleted note goes to Recently deleted, where it
stays for 30 days, until you restore it or delete it for good. Deleting a collection removes it and
its notes straight away. Everything is deleted when you clear the app's storage or uninstall it.

## Backups

If you turn on Android's device backup, Android may include your notes and the app's setting in your
device backup or in a transfer to a new device (for example, Google's backup on most devices), under
the terms of that backup service. The app itself never sends them anywhere. You can turn backup off
in your device's settings.

You can also back up your notes with a backup app that uses the open Pvot Cloud contract, such as
Pvot Cloud. The app first asks you to allow that backup app, showing its name and certificate; after
that, the backup app can copy the app's data into its own encrypted backup and put it back when you
restore. Where that backup is stored is chosen in the backup app. You can stop it at any time in the
backup app.

## Sharing

- When you share text or a link from another app to Notes, the app saves it as a new note on your
  device.
- When you share a note, the app passes its title and text to the app you pick in Android's share
  sheet. What happens to it there is up to that app.

- When you export your notes, the app writes each one as a Markdown file into the folder you pick
  in Android's folder picker. When you import, it reads only the files you pick.

- If you use the Veya assistant and turn Notes on in its Apps screen, Veya can ask Notes for the
  notes that match what you say, on your device, to answer you, and can add notes for you. It is off
  until you turn it on. While the app lock is on, Notes shares no notes with it. Archived and deleted
  notes are never shared.

Nothing is shared unless you choose to share it.

## Links

When you tap a link in a note, Android opens it in another app, such as your browser. Notes itself
doesn't load anything from the internet.

## The home screen shortcut

The app adds a "New note" shortcut to your launcher and tells Android when you use it, so the
launcher can rank its shortcuts. This stays on your device.

## Permissions

The app asks you for no permissions. It lists two that Android grants without asking:

- `USE_BIOMETRIC`, for the app lock: when it is on, Android checks your fingerprint, face or screen
  lock and only tells the app whether it was you. The app never sees or stores them.
- `org.prauga.notes.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, added by the AndroidX library to keep
  the app's internal broadcasts private; it gives the app no access to your data.

The app does not have the `INTERNET` permission.

## Children

The app is not directed at children and collects no data from anyone, children included.

## Changes

If the app starts handling data differently, this policy will be updated before that version is
released, with a new effective date at the top.

## Contact

Questions about this policy: danascape@gmail.com, or open an issue at
https://github.com/PVOT-OSS/Notes/issues.
