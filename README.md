<!--
SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
SPDX-License-Identifier: Apache-2.0
-->

# Notes, Reminders and Journal

Three open source, private apps for Android on one shared core: notes, to-dos and a diary. None of
them has an account, ads or the internet permission.

| Notes | Reminders | Journal |
|---|---|---|
| <a href="https://play.google.com/store/apps/details?id=org.prauga.notes"><img src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png" alt="Get it on Google Play" height="70"></a> | <a href="https://play.google.com/store/apps/details?id=org.prauga.reminders"><img src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png" alt="Get it on Google Play" height="70"></a> | <a href="https://play.google.com/store/apps/details?id=org.prauga.journal"><img src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png" alt="Get it on Google Play" height="70"></a> |
| <img src="notes/fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="Your notes as cards" width="230"> | <img src="reminders/fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="To-dos grouped by when they are due" width="230"> | <img src="journal/fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="The journal's timeline" width="230"> |

## Features

**Notes**

- Markdown you write and read formatted, with checklists you tick in place
- Search, tags, colours and collections
- A quick note field, and sharing text from any app into a new note

**Reminders**

- Overdue, Today, Upcoming and No date, with priority and subtasks
- One or more reminders per task, at the minute you set, with snooze
- Tasks that repeat daily, on weekdays, weekly, monthly or yearly

**Journal**

- Dated entries with photos, tags and Markdown, on a timeline by day, week or month
- Several journals, and insights on how much you wrote
- A week strip that shows the days you wrote

All three keep entries in an iCalendar-shaped model (RFC 5545).

Requires Android 8.1 or newer.

## Privacy

None of the apps has the internet permission; what you write stays on your phone. Each has its own
privacy policy: [Notes](notes/PrivacyPolicy.md), [Reminders](reminders/PrivacyPolicy.md) and
[Journal](journal/PrivacyPolicy.md).

## Modules

| path | what |
|---|---|
| `core/model/` | `:core:model` — the entry model, pure Kotlin |
| `core/ical/` | `:core:ical` — iCalendar mapping and recurrence (ical4j) |
| `core/data/` | `:core:data` — Room database and repository |
| `core/ui/` | `:core:ui` — shared Compose components and the Markdown renderer |
| `build-logic/convention/` | `pvot.android.application`, `pvot.android.library`, `pvot.android.compose`, `pvot.hilt`, `pvot.jvm.library` |
| `PvotLib/` | the PvotLib design system, as a git submodule |

## Release

Each app keeps its store listing (fastlane layout, read by Play and F-Droid) in
`<app>/fastlane/metadata/android/` and its privacy policy in `<app>/PrivacyPolicy.md`. F-Droid build
recipes are in `fdroid/metadata/`. Releases are tagged per app: `notes-vX.Y.Z`, `reminders-vX.Y.Z`,
`journal-vX.Y.Z`; versions are set in the root `build.gradle.kts`.

## Build

```sh
git clone --recurse-submodules https://github.com/PVOT-OSS/PvotNotes
cd PvotNotes
./gradlew assembleDebug
```

You need JDK 21 and the Android SDK.

## Chat

You can chat with the community on [Discord](https://discord.gg/mkYWaJhV6U).

## Reporting bugs

Open an [issue](https://github.com/PVOT-OSS/PvotNotes/issues) with:

- Steps to reproduce it
- What you did, and what happened
- App version and the app
- Device / OS information

Leave out anything private.

## Contributing

Contributions welcome! Please see the [contributing guide](https://pvot-oss.github.io/contribute/guide/), and
sign off your commits (`git commit -s`). Before you open a pull request, run:

```sh
./gradlew assembleRelease testDebugUnitTest lintDebug
```

## Contact

Notes, Reminders and Journal are developed and maintained by [Saalim Quadri](https://github.com/danascape).

## License

Apache-2.0, see [LICENSE.md](LICENSE.md).

Google Play and the Google Play logo are trademarks of Google LLC.
