<div align="center">

# 🕓 Tempo

**The time, and what comes next. Read from your calendar, sent nowhere.**

A private, battery-friendly Android clock and agenda: the time, the date and the day's events in
one calm view, in the app and on a home-screen widget that never scrolls.
Free, no account, no ads, no tracking, and no permission to use the internet at all.

![Platform](https://img.shields.io/badge/platform-Android-D3432F?labelColor=FCFAF6)
![Release](https://img.shields.io/github/v/release/fiorenzobrioni/tempo?label=release&labelColor=FCFAF6&color=D3432F)
![CI](https://img.shields.io/github/actions/workflow/status/fiorenzobrioni/tempo/android-ci.yml?branch=main&label=CI&labelColor=FCFAF6&color=D3432F)
![License](https://img.shields.io/badge/license-GPL--3.0-007DB6?labelColor=FCFAF6)
![minSdk](https://img.shields.io/badge/minSdk-34-70569C?labelColor=FCFAF6)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-F1A000?labelColor=FCFAF6)
![Compose](https://img.shields.io/badge/UI-Compose%20Material%203-007DB6?labelColor=FCFAF6)
![Internet](https://img.shields.io/badge/INTERNET%20permission-none-D3432F?labelColor=FCFAF6)

[**⬇️ Download the latest release**](https://github.com/fiorenzobrioni/tempo/releases/latest)

</div>

## What Tempo is

"What time is it, and what is next?" is answered on most home screens by two widgets from two
apps that do not match: a clock that knows nothing about the day, and a calendar's agenda that
scrolls inside a page that already scrolls. Tempo joins the two. It reads the calendars the
phone already has (every account it syncs: Google, Exchange, CalDAV, a calendar kept on the
phone), shows the time and what is coming, and hands every change to the calendar app you
already use.

Tempo only reads. It cannot write your calendar, so it can never damage it.

A date written in a message can become an event too: select the text in any app, pick
«Create event», and Tempo proposes the event it read there for your calendar app to save. Or
write the event in your own words, «Dinner with Marco Friday at 8pm», and Tempo reads it as you
type. Tempo reads a text only when you hand it one or write it in its field. It has no access to
your messages, your email or your notifications, it keeps no copy of the text, and it sends it
nowhere.

## Screenshots

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/today.png" width="250" alt="Today at 10:20 AM: the date on top with the month and settings buttons, the time large beside a clock face with the day's events on its ring in their calendars' colours, the sentence Design review until 11:00 AM, then 3 more today, tomorrow's alarm, the all-day events, the morning folded, the meeting under way on its card with 40 minutes left, two free hours, the rest of the day's events, and tomorrow with its first event"><br><sub><b>Today</b>: the time, the day on a dial, and one sentence</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/today-evening-dark.png" width="250" alt="Today at 9:10 PM in the dark theme: nothing left today, tomorrow starts at 9:00 AM with a call, the time alone with no clock face, then tomorrow in full and Friday"><br><sub><b>The evening</b>: tomorrow moves up</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/settings-calendars.png" width="250" alt="Settings: the agenda's choices with the next alarm's switch, and five calendars from two accounts, each with its colour and a switch, one hidden"><br><sub><b>Your calendars</b>, each shown or hidden</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/widgets.png" width="250" alt="The widgets on a home screen, in terracotta: a one-row At a glance with its dial, Design review until 11:00 AM, and the date at the far edge; At a glance in ochre, a clock face at 2:20 PM with the dentist drawn on its ring, Dentist from 3:00 PM to 3:45 PM, free until then; a small Agenda in ochre; Agenda at four by two with the time, the date and 4 left today until 7:30 PM beside the rest of the day and 2 more today"><br><sub><b>The widgets</b>: never a list to scroll</sub></td>
    <td align="center"><img src="docs/screenshots/widget-settings.png" width="250" alt="One widget's settings: the card itself at the top, the sizes it can take, the time and the date with their formats"><br><sub><b>Each widget</b>, set on its own</sub></td>
    <td align="center"><img src="docs/screenshots/onboarding.png" width="250" alt="The first run: the name Tempo and its sentence, the time and what comes next, then three promises in words (your calendars in one view, read-only and private, battery is a feature), and the Get started button at the bottom"><br><sub><b>First run</b>: one permission, to read</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/guide.png" width="250" alt="The guide: what Tempo does, then its eight chapters, each a touch from what it says: where your events come from, Today, the month, your calendar app does the writing, from a message or in your words, on the home screen, battery, your data"><br><sub><b>The guide</b>, in the app</sub></td>
    <td align="center"><img src="docs/screenshots/month.png" width="250" alt="The month: November 2026 in whole weeks, today the 12th on the accent, under the dates a dot for each event with a time in its calendar's colour and a bar across the days of a conference, a birthday and a weekend away; under the month Thursday 12 November with its five events, the meeting under way with 40 minutes left, and the New event button"><br><sub><b>The month</b>: which days are taken, at a glance</sub></td>
    <td align="center"><img src="docs/screenshots/from-text.png" width="250" alt="A sheet over a message from a clinic: Create event, the title Cardiology visit, Sat, Dec 12, 10:30 AM until 11:30 AM, the place San Luca Medical Centre, the sentence You're free from 9:30 AM to 12:00 PM, the switch Attach the message, then the message with its title, date, time and place underlined, and the buttons Cancel and Open in calendar"><br><sub><b>From a message</b>: the event read in it, for your calendar app to save</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="3"><img src="docs/screenshots/write-event.png" width="250" alt="A sheet over the home screen: Write an event, the field with Dinner with Marco Friday at 8pm, the title, the day and the time underlined in it, then Fri, Dec 4, 8:00 PM until 9:00 PM, the sentence You're free from 7:30 PM, the title Dinner with Marco, All day off, an empty Place, and the buttons Cancel and Open in calendar"><br><sub><b>In your words</b>: the event read as you type it</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="3"><img src="docs/screenshots/today-tablet.png" width="760" alt="Today on a tablet held sideways, in two panes: on the left the date with the month and settings buttons, the time at 10:20 AM beside a large clock face with the day's events on its ring, the sentence Design review until 11:00 AM, then 3 more today, tomorrow's alarm, the all-day events, and under them October 2026 as a small month with dots and bars under its dates and today's 7 on a blue disc; on the right the morning folded, the meeting under way on its card with 40 minutes left, two free hours, the rest of the day's events, tomorrow in full and Friday, and the New event button"><br><sub><b>On a tablet</b>: the time and the month beside the day</sub></td>
  </tr>
</table>

Drawn by the app's own screens from a realistic sample week, in English (the app also speaks
Italian). The phone's status bar is not in the pictures; the widgets are drawn by Glance as a
launcher draws them, on a stand-in wallpaper. The command that redraws them is in [Build](#build).

## Features

For 1.3 ([VISION.md](./VISION.md) has the full scope):

- 🕓 **Today**: the time large beside a clock face with what is left of today's events on its ring, the date, and one sentence on the day ("Dentist in 40 minutes, then 2 more today").
- 📋 **The agenda**: all-day events, the day's events on a timeline with "now" on it and your next free hour (a touch starts an event there), then the rest of the week day by day (or two weeks, if you like), empty days said once.
- 📱 **On a tablet**, or a foldable open wide: the clock and a larger dial on one side, with the current month under them (a touch on a date opens the month on that day), and the agenda beside them, each side scrolling on its own.
- 🗓️ **The month at a glance**: a touch from Today, a whole month with a dot for each event and a bar across the days of a trip or a holiday. A day's name on Today opens it on that day. Touch a date to see that day under the month; the button writes a new event with that day at hand, and a long touch opens your calendar app's form on it. A touch on the month's name goes to any month of any year.
- ⏰ **Your next alarm**, beside the clock: when you have to get up tomorrow. A touch on it, or on the time itself, opens your clock app.
- 🌍 **Another time zone**: a second clock for a city you choose, under the alarm and on the widgets you want it on ("New York 4:20 AM"); an event written in another time zone says when it starts there too ("9:00 AM in Lisbon").
- ✏️ **Your calendar app does the writing**: touch an event to open it there; the date at the top of Today opens it on the day; its new-event page is a touch on a free row, or a long touch on the new-event button, its start already set.
- 🏠 **Two widgets that never scroll**: «At a glance», a clock face with the next event drawn on its ring (the hour hand walks through it by itself) and the day in a few words; «Agenda», the clock and the date (each optional, in your format) over as many events as the card's size allows, and how many more.
- 🪶 **A clock that costs nothing**: the widget's time is drawn by Android itself, right to the minute, with no work by the app.
- 🎛️ **Each widget its own**: the time and the date shown or not and in their own format, the background, its opacity and its finish (flat, Glow, Glass or Aurora), all-day events, the days ahead, and what a touch opens (the time: Tempo, your calendar or your clock app; an event: your calendar app or Tempo).
- ➕ **New event** from the launcher icon's long press, straight to your calendar app.
- 💬 **From a message to an event**: select a text in any app and pick «Create event», or share it to Tempo. A sheet over that app proposes the event read there (its title, date, time and place, each underlined in the message where it was found) with one sentence on what that day already holds. Correct it, and your calendar app saves it. Italian and English are both read, on the phone; a date Tempo is not sure of is asked, never guessed.
- ✍️ **An event in your words**: the new-event button, or «Write event» on the launcher icon's long press, opens the same sheet empty. Write «Dinner with Marco Friday at 8pm» and the event takes shape as you type.
- 🗂️ **Your calendars, your choice**: every account's calendars with their colours, each shown or hidden; declined invitations kept out.
- 🎨 **Appearance**: light or dark, two palettes, three typefaces, the same as Chiaro's and Passo's.
- 📖 **The guide**: what Today, the month and the widgets answer, who does what, how a message becomes an event, and what a screen cannot say out loud.
- 🇮🇹 🇬🇧 **Italian and English**, through the system per-app language picker.

## Principles

| | |
|---|---|
| 🔒 **Private by design** | no `INTERNET` permission: Tempo cannot send anything. The build fails if a network, location, exact-alarm, calendar-writing or contacts permission appears. A text is read only when you hand it over, and kept nowhere |
| 📖 **Read-only** | one calendar permission, to read. Creating and editing stay in your calendar app |
| 📅 **One source** | the phone's own calendar storage. No account, no sync of its own, no Google services |
| 🔋 **Battery is a feature** | no service, no polling, nothing on a timer with the screen off; the widget changes only when your calendar does, or an event starts or ends |
| 🗓️ **The right day** | all-day events on their own day in every time zone; recurring events as your calendar app shows them |
| 🧾 **The screen does not lie** | a missing permission says so, a hidden calendar stays hidden, and what does not fit on the widget is counted, never cut |

## Install

Android 14 (API 34) or newer.

1. Download `tempo-vX.Y.Z.apk` from the [latest release](https://github.com/fiorenzobrioni/tempo/releases/latest).
2. Open it on the phone and allow installs from that source when Android asks.
3. On the first run, allow Tempo to read your calendar (or not yet: the clock works without it).

**Verify the download.** Put the APK and its `.sha256` file in one folder and run
`sha256sum -c tempo-vX.Y.Z.apk.sha256`. To check that the APK is genuine, compare its signing
certificate (`apksigner verify --print-certs`, or AppVerifier on the phone) with this SHA-256
fingerprint:

```
A9:43:D8:BA:63:0F:C9:2A:7C:A0:89:A0:7B:71:97:15:0E:C9:9F:51:0A:2A:6D:3E:6E:21:0B:E5:65:58:58:FE
```

**Updates.** Tempo has no network access, so it cannot check for updates. Use GitHub's
"Watch, Custom, Releases" notifications, or [Obtainium](https://github.com/ImranR98/Obtainium).
Every release installs over the previous one and keeps your settings. The notes of each version
are in [CHANGELOG.md](./CHANGELOG.md).

## Roadmap

The phased plan, with every decision and its reason, is in [PLANNING.md](./PLANNING.md) (the closed periods in [docs/planning](./docs/planning/README.md)):

- **Phase 0**, foundations: the build, the design system, CI. *Done.*
- **Phase 1**, the calendar engine: reading the phone's calendars right, every edge case tested. *Done.*
- **Phase 2**, settings; **Phase 3**, Today and the first run. *Done.*
- **Phase 4**, the two widgets. *Done*, checked on the phone.
- **Phase 5**, the guide and the accessibility pass. *Done.*
- **Phase 6**, the 1.0 release on GitHub. *Done.*
- **Phase 7**, Google Play: optional, later.
- **Phase 8**, the 1.1: a second clock, events in their own time zones, two weeks ahead, Today on a tablet, and widgets that make more of their room. *Done*, each step checked on the phone.
- **Phases 9 to 12**, the 1.2: the month at a glance, Today on two grounds, an event from a message, and an event written in your own words. *Done*, each phase checked on the phone.
- **The 1.3**, with no phase of its own: the event's field one touch away, the month and the guide reviewed, and the corrections of a full review. *Done.*

## Build

Requires JDK 21 (the one bundled with Android Studio works) and the Android SDK.

```bash
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew test                      # unit tests, every module
./gradlew :app:lintDebug            # lint, every module
./gradlew spotlessApply             # format the code
./gradlew :app:checkForbiddenPermissions
```

For an installable minified build to test with:
`./gradlew :app:assembleRelease -PsignReleaseWithDebugKey`. It is signed with the debug key
committed in `keystore/`, on purpose, so builds from CI and any machine share one signature.
Debug builds carry `applicationIdSuffix ".debug"` and install side by side with the release.

README screenshots: `./gradlew test -PupdateScreenshots`.

CI runs formatting, the permission check, the tests and lint **before** building the APKs,
so a red suite never produces an installable artifact. A `vX.Y.Z` tag runs the same gates,
then publishes the signed APK, its checksum and the R8 mapping, with the matching
[CHANGELOG.md](./CHANGELOG.md) section as the release notes.

## Tech stack

- **Kotlin** 2.4, **Jetpack Compose** with Material 3, Gradle 9.8 and AGP 9.5, minSdk **34**
  (Android 14), target SDK **37**, compile SDK **37.2**
- The system **Calendar Provider**, read through the `ContentResolver`; no calendar library
- **DataStore** (settings), **Hilt**, **Coroutines** and **Flow**; no database: the events stay in your calendar
- **Glance** for the widgets, with Android's own `TextClock` for their clock
- **Navigation 3**, as in Passo
- Unit tests on the JVM for every edge case of the calendar engine; Compose UI tests with
  Robolectric, accessibility checks included

```text
Compose UI → ViewModel → :core:calendar (Calendar Provider, intents) → the calendar app
                      ↘ :core:domain (pure Kotlin: the agenda, the sentence, the widget's fit)
                      ↘ :core:data (DataStore settings)
```

## Project structure

```text
tempo/
├── app/                    # Application, MainActivity, navigation, DI
├── core/
│   ├── model/              # pure Kotlin data classes
│   ├── domain/             # pure Kotlin: the agenda, the day's sentence, the widget's fit, a text read
│   ├── data/               # DataStore settings, repositories
│   ├── calendar/           # the Calendar Provider, the change observer, the intents
│   ├── designsystem/       # theme, components, icons
│   └── testing/            # shared UI test helpers (accessibility, page walks)
├── feature/                # today, month, fromtext, settings, onboarding, guide
├── widget/                 # the two Glance widgets and their settings
├── build-logic/            # convention plugins, the forbidden-permission check
├── tools/                  # the launcher icon script
└── keystore/               # the shared debug key (deliberately committed)
```

`:core:model` and `:core:domain` are pure Kotlin: a class in them that needs a `Context` is in
the wrong module.

## Project documentation

| File | Contents |
|---|---|
| [VISION.md](./VISION.md) | the product: principles, scope, non-goals, key decisions, open questions |
| [PLANNING.md](./PLANNING.md) | architecture, calendar engine, data, widget, the phased plan and its decisions |
| [docs/planning](./docs/planning/README.md) | the closed periods of that plan's log, frozen, with an index of every section |
| [docs/adr/](./docs/adr/) | the architecture decision records |
| [CHANGELOG.md](./CHANGELOG.md) | what shipped, per version; a section is written before its tag |
| [CLAUDE.md](./CLAUDE.md) | the operating rules for AI-assisted development in this repo |

## The family

Tempo is one of five focused apps with the same look and the same rules:
[Chiaro](https://github.com/fiorenzobrioni/chiaro) (weather),
[Passo](https://github.com/fiorenzobrioni/passo) (step counter),
[Saldo](https://github.com/fiorenzobrioni/saldo) (personal finance) and
[Tetto](https://github.com/fiorenzobrioni/tetto) (budget).

## License

[GPL-3.0](./LICENSE) © 2026 Fiorenzo Brioni

[Google Sans](https://fonts.google.com/specimen/Google+Sans) and
[Inter](https://github.com/rsms/inter) under the SIL Open Font License 1.1. Full attributions
in [licenses/](./licenses/).
