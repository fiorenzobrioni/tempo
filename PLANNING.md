# Tempo — Technical Planning

> Companion to [VISION.md](VISION.md). This document defines the architecture, the design of the calendar engine, the widget, and the delivery phases.
> It is written to be read by humans and by Claude Code.
>
> Keep the phase checklists up to date: tick the boxes as work is merged, and record every decision and deviation with its reason in §15's log. How the log is written and archived is in How it is made, below.

---

## How it is made (2 Nov 2026)

- **This file** is the living plan: the architecture and the rules the code keeps (§1 to §10, §12 to §14: living, changed in place with the code, never archived), the phases still open (§11), what is open (§15, Open), and the log of the current period (§15, after Open). New decisions are written **at the end of the log**, one `###` section per intervention, with who asked and the date (and the step, where there is one), as always.
- **`docs/planning/NN-<period>.md`** are the closed periods of the log, from Phase 0 on, with the phases they closed, **frozen**: they are not edited. A decision that changes an old one is written here, naming the one it changes (the file, and the title or the entry's date).
- **`docs/planning/README.md`** is the index of every `##` and `###` heading of the archive, and of every dated entry of the log kept as a list until archive 01, with its line: a reference by name or by date in the code ("PLANNING.md §11 Phase 3", "§15, 9 Oct 2026") that is not in this file is found there. It is written by `python3 tools/planning_index.py`, never by hand, and changes only when archiving.
- **Archive** when the log passes ~80 KB (`sed -n '/^### Log since/,$p' PLANNING.md | wc -c`), or at a release, whichever first. A size and not a count of lines: this file writes a paragraph to a line. The log becomes the next archive file (the same header as the previous ones), and the phases of §11 that closed go with it (a closed phase's open box carried to Open); here an empty log stays with its start date, «Open» is reread, and the index script is run again.

## State

- **Released**: 1.1.0 (2 Nov 2026, `v1.1.0`). **Ready to tag**: 1.2.0 (9 Dec 2026, on `release/v1.2.0`: `CHANGELOG.md`'s `[1.2.0]` section, `tempo.versionName=1.2.0`, the README; §15, «1.2.0, ready to tag»). The push, the merge and the tag `v1.2.0` on `main` are the owner's; this line says 1.2.0 released once the tag is out. What comes in after it goes in `CHANGELOG.md`'s `[Unreleased]` section.
- **Closed**: Phases 0 to 6 (the 1.0.0, 10 Oct 2026) and the 1.0.1 after them: their steps, their acceptance and their log are in `docs/planning/01-phases-0-8.md`. Phase 8, the 1.1.0 (30 Oct to 2 Nov 2026): its plan, its steps and the log from 2 Nov 2026 are in `docs/planning/02-phase-8.md`, the entries of its steps 8.0 to 8.7 in archive 01.
- **Closed since 1.1.0, going out in 1.2.0**: Phase 9, the month and the time's door (23 Nov 2026, PR #35), and Phase 10, Today's two grounds (26 Nov 2026, PR #36): their plans, their steps and the log from 4 to 26 Nov 2026 are in `docs/planning/03-phases-9-10.md`. Phase 11, from a text to an event (3 to 4 Dec 2026, PR #39; ADR 0006): its plan, its steps and the log from 26 Nov to 4 Dec 2026 (the widgets' finishes and a card's settings among it) are in `docs/planning/04-phase-11.md`. Phase 12, an event written in Tempo (4 Dec 2026, PR #40, and the review after its merge, PR #41; ADR 0007): its plan and its steps stay in §11, and its log in §15, until archive 05, made at this release. What the four phases bring is in `CHANGELOG.md`'s `[1.2.0]`.
- **In progress**: no phase. Open, in §15: 8.4 («Join», on hold), 1.1's battery check on the phone, and two boxes carried from before (the question on the two-row «In words», Phase 5's Baseline Profile).
- **Later, and optional**: Phase 7, Google Play (§11).

---

## 1. Tech stack

The family's stack, as Passo set it up (Passo ADR 0001), minus what Tempo has no use for.

| Concern | Choice |
|---|---|
| Language | Kotlin 2.4, compiled by AGP 9's built-in Kotlin, with the Compose compiler Gradle plugin |
| Build | Gradle 9.8 with Kotlin DSL, AGP 9.4; version catalog (`gradle/libs.versions.toml`); convention plugins in `build-logic/` |
| JDK | Java 21, `jvmTarget` 21, without a Gradle toolchain |
| SDK levels | `minSdk 34`, `targetSdk 37`, `compileSdk 37` (Passo's) |
| UI | Jetpack Compose, Material 3 in Chiaro's design language (its generated schemes, dynamic color on request), edge-to-edge |
| Widget | Jetpack Glance (`glance-appwidget` + `glance-material3`) 1.2.x, `SizeMode.Exact`, the system `TextClock` through `AndroidRemoteViews` |
| Architecture | MVVM with unidirectional data flow; coroutines and `Flow` |
| Dependency injection | Hilt |
| Calendar | The system Calendar Provider (`CalendarContract`) through the `ContentResolver`: no library |
| Persistence | DataStore (Preferences) for the settings and the widgets' looks. **No Room**: Tempo stores no event (§5) |
| Background | WorkManager (already brought by Glance, pinned as in Passo) for the calendar's content-URI trigger; `AlarmManager` inexact non-wakeup alarms for the boundaries (§7) |
| Navigation | Navigation 3, as Passo's shell |
| Time | `java.time`; Android's `DateFormat.getBestDateTimePattern` for the locale's own patterns |
| Testing | JUnit 4, Truth, Turbine, coroutines-test; Robolectric (the provider through a fake `ContentProvider`, receivers, Compose UI tests); Glance's unit test utilities |
| Quality | Android Lint (`checkDependencies`), ktlint through Spotless; Baseline Profiles later |
| CI | GitHub Actions: formatting, the forbidden-permission check on the merged manifest, unit tests and lint before the APKs. A release workflow on version tags builds the signed APK and publishes it to GitHub Releases |
| License | GPL-3.0. Every new dependency must have a GPL-3.0-compatible license (Apache-2.0, MIT, BSD) and the owner's approval |

Always pick the **latest stable** versions at setup time and record them in the version catalog. Avoid alpha versions unless a phase needs them and says why.

---

## 2. Project structure

```
tempo/
├── app/                    # Application, MainActivity, navigation, DI entry points; FromTextActivity, the two doors a text comes in by
├── build-logic/            # Convention plugins (android-application, library, compose, feature, hilt, jvm)
├── core/
│   ├── model/              # Pure Kotlin data classes (no Android deps)
│   ├── domain/             # Pure Kotlin: the agenda, the day's sentence, the widget's fit, the next boundary, a text read
│   ├── data/               # DataStore: settings, widget looks; repositories exposing Flow
│   ├── calendar/           # The Calendar Provider's Android half: queries, change observer, intents
│   ├── designsystem/       # M3 theme, typography, shared components, icons
│   └── testing/            # test-only: the accessibility checks and the page walk the UI tests share
├── feature/
│   ├── today/              # the clock, the sentence, the agenda, the new-event button
│   ├── month/              # the month at a glance, the chosen day under it (Phase 9)
│   ├── fromtext/           # the sheet that proposes the event read in a text (Phase 11)
│   ├── settings/           # settings, the calendars, about, credits
│   ├── onboarding/         # welcome, the calendar permission, the widget
│   └── guide/              # the guide, in Chiaro's shape (Phase 5)
├── widget/                 # the Glance card(s), the config screen, the refresh (job, alarm, receivers)
├── tools/                  # the launcher icon script
├── docs/                   # ADRs, screenshots
├── VISION.md
├── PLANNING.md
└── CLAUDE.md
```

Rules:

- `core:model` and `core:domain` are pure Kotlin/JVM modules. All business logic lives there and is unit-tested without Android.
- Feature modules depend on `core:*`, never on each other.
- `app` wires everything together.
- A module joins the build in the phase that brings its first code, not before (`feature:guide` in Phase 5).

---

## 3. Architecture overview

```mermaid
flowchart LR
    subgraph PHONE["Android"]
        CP[("Calendar Provider<br/>(every synced account)")]
        CALAPP["The reader's calendar app"]
        AM["AlarmManager<br/>(inexact, non-wakeup)"]
        JS["JobScheduler via WorkManager<br/>(content-URI trigger)"]
        BCAST["Time set, time zone, locale,<br/>boot broadcasts (exempt)"]
        NEXTALARM["Next alarm clock"]
    end

    subgraph CAL[":core:calendar"]
        SRC["CalendarSource<br/>(Instances, Calendars)"]
        OBS["CalendarChanges<br/>(ContentObserver → Flow)"]
        INT["CalendarIntents<br/>(view, insert, open day)"]
    end

    subgraph DOMAIN[":core:domain (pure Kotlin)"]
        AG["AgendaBuilder → Agenda<br/>(days, all-day, timed, now)"]
        SENT["DaySentence"]
        FIT["AgendaFit<br/>(what fits a card)"]
        NEXT["NextBoundary"]
    end

    subgraph DATA[":core:data"]
        DS[("DataStore: settings,<br/>widget looks")]
        REPO["SettingsRepository<br/>WidgetLookRepository"]
    end

    UI["Compose screens (:feature:*)"]
    WIDGET["Glance card (:widget)"]

    CP --> SRC
    CP -.->|"change notification"| OBS
    CP -.->|"content-URI trigger"| JS
    SRC --> AG
    REPO --> AG
    AG --> SENT
    AG --> UI
    AG --> WIDGET
    FIT --> WIDGET
    AG --> NEXT
    NEXT -->|"arm the next one"| AM
    AM -->|"when the phone is next awake"| WIDGET
    JS --> WIDGET
    BCAST --> WIDGET
    OBS -->|"while a screen collects"| UI
    NEXTALARM --> UI
    UI --> INT
    WIDGET --> INT
    INT --> CALAPP
    CALAPP --> CP
    REPO <--> DS
```

**One way in, one way out.** Events come in from the Calendar Provider only, read by `CalendarSource`. Changes go out through the calendar app only, opened by `CalendarIntents`. Tempo writes nothing but its own settings.

**The read path is computed, not stored.** A screen or a card asks for the instances of a time window and the calendars' metadata, and `:core:domain` turns them into an `Agenda`: days, each with its all-day row and its timed events, where "now" falls, what is under way, the sentence. Nothing is cached in a table; the provider answers a day's query in milliseconds.

**Live while visible.** Today collects `CalendarChanges` (a `ContentObserver` on the provider, registered only while collected) and a minute ticker, both tied to the page's lifecycle. With the page gone, nothing of Tempo runs.

**The widget is pushed, never polled** (§7): the calendar's content-URI trigger, the next boundary's inexact alarm, and the exempt time broadcasts each ask the card to recompose. Its clock is the system's `TextClock` and needs none of it.

---

## 4. The calendar engine (core design)

The riskiest part of the app: wrong days, missing occurrences and stale cards are what make readers drop agenda widgets. Build it first, with its tests, before any screen.

### 4.1 Reading the provider

- **Instances**, not Events: `CalendarContract.Instances.CONTENT_URI` with the window `[start, end)` in epoch millis appended (`Instances.CONTENT_URI.buildUpon()`, `ContentUris.appendId(begin)`, `appendId(end)`). The provider expands recurrences and applies exceptions; Tempo never parses an `RRULE`.
- **Projection** (only what is shown or decided on): `EVENT_ID`, `BEGIN`, `END`, `START_DAY`, `END_DAY`, `START_MINUTE`, `END_MINUTE`, `ALL_DAY`, `TITLE`, `EVENT_LOCATION`, `CALENDAR_ID`, `DISPLAY_COLOR` (the event's colour, or its calendar's), `STATUS`, `SELF_ATTENDEE_STATUS`, `EVENT_TIMEZONE`, `AVAILABILITY`, `IS_ORGANIZER` (so an invitation the reader has not answered is told from a meeting they set up, review of 30 Oct 2026).
- **Calendars**: `Calendars.CONTENT_URI` for `_ID`, `CALENDAR_DISPLAY_NAME`, `ACCOUNT_NAME`, `ACCOUNT_TYPE`, `CALENDAR_COLOR`, `VISIBLE`, `SYNC_EVENTS`, `IS_PRIMARY`. `VISIBLE = 0` (hidden in the calendar app) is hidden by default in Tempo too, and the reader's own choice in Tempo wins over it. `SYNC_EVENTS = 0` (a calendar the account lists but this phone does not sync: a colleague's, a country's holidays ticked off) is not on the phone: no switch in Settings, not counted, its events never shown, as the calendar apps list only the synced ones (`CalendarChoices.onPhone`, review of 30 Oct 2026).
- **The window**: from the start of today to the end of the horizon's last day, in the zone of the phone, widened by a day on each side so that all-day events (stored in UTC, §4.2) are never cut off by the window itself; the domain trims. Where Today shows the current month beside the clock (two panes, step 10.4) the window is that one and the month's dates' as one (`TodayMonth.window`): one query for the two, and on a phone the agenda's alone.
- **Selection in the domain, not in SQL**: hidden calendars, declined invitations and cancelled events are filtered by `AgendaBuilder`, in pure Kotlin, where they are tested. The query stays the same for every reader.
- **Threading**: queries run on `Dispatchers.IO`; a `SecurityException` (the permission revoked while the app runs) becomes a state, never a crash.

### 4.2 All-day events and time zones

- An all-day event is stored from **00:00 UTC** of its first day to 00:00 UTC of the day after its last (`END` exclusive). Its days are therefore read in **UTC** (`START_DAY`/`END_DAY` are Julian days computed by the provider; or `BEGIN`/`END` converted with `ZoneOffset.UTC`), never in the phone's zone. In the phone's zone, a one-day event at UTC−5 starts at 19:00 the day before.
- A timed event is placed by its `BEGIN`/`END` in the phone's **current** zone. `EVENT_TIMEZONE` is never used to place it; since step 8.5 it is said, as one note on Today's row, where it names a place and its offset at the event's start is not the phone's: "09:00 in Lisbon" ("09:00 ora di Lisbona"), the city as the locale's CLDR data writes it (`EventZone.differs`, `AgendaText.ownZone`). Never for an all-day event, for `UTC`, `GMT`, a bare offset or an `Etc/` zone, nor for a zone on the phone's clock at that moment (Paris beside Rome; London beside Lisbon, all year). The cards have no room for it.
- A time-zone change (travel) re-reads everything: the days move, the provider's own instances table is rebuilt by the provider itself.

### 4.3 Days, overlaps, multi-day events

- A timed event that crosses midnight belongs to every day it touches; on the second day it reads "until 01:30", on the first "from 23:00".
- A multi-day all-day event is in each day's all-day row with "day 2 of 5".
- Overlapping events are listed by start, then by end, then by title; the timeline never draws them side by side (one column, the phone's width).
- The event under way: `BEGIN <= now < END`. Past: `END <= now`. Next: the first with `BEGIN > now`.

### 4.4 What is not shown

- `STATUS = STATUS_CANCELED`: never.
- `SELF_ATTENDEE_STATUS = ATTENDEE_STATUS_DECLINED`: hidden unless the reader shows declined invitations.
- Calendars the reader hid in Tempo, or hidden in the calendar app and not shown in Tempo.
- Events with no title are shown as "(No title)", the calendar app's own convention.

### 4.5 Watching for changes

- **In the app**: `CalendarChanges` is a `callbackFlow` around a `ContentObserver` registered on `CalendarContract.CONTENT_URI` with descendants, unregistered when the collector stops. Changes are debounced (a sync writes many rows at once). Android refuses the observer without `READ_CALENDAR`, so the pages watch through `CalendarChanges.flow(restarts)`, started again at every reread: a permission granted from the page's card or the system's settings makes the page live at once (review of 30 Oct 2026).
- **For the widget**, two ways, the first fast and the second a safety net (9 Oct 2026, §15):
  - the provider's own `PROVIDER_CHANGED` broadcast on `content://com.android.calendar`, received in the manifest (`CalendarChangedReceiver`). It is not on Android 8's exemption list, but the AOSP provider sends it with `FLAG_RECEIVER_INCLUDE_BACKGROUND`, about a second after an app's edit and half a minute after a sync's, so a manifest receiver has it. The waiting trigger is replaced first, so the change is drawn once;
  - a WorkManager `OneTimeWorkRequest` with `Constraints.addContentUriTrigger(CalendarContract.CONTENT_URI, true)` (quiet for 3 s, at most 20 s late), tagged, one waiting at a time; each run arms the next *before* it repaints, so a change during the run is seen (content-URI triggers are one-shot by design). It costs nothing while nothing changes, and catches a maker's provider that does not send the broadcast.
  - Either stays until the cards are drawn (`TempoWidgets.repaintAll`, `WidgetRefresh.awaitDrawn`): Glance composes in a WorkManager worker started inside Tempo's process with no job bound, and a process left cached can be frozen with the card half drawn.

### 4.6 Edge cases (all need unit tests)

- An all-day event, one day and several days, in a phone zone west of UTC, east of UTC, and at UTC.
- A timed event crossing midnight; one crossing two midnights.
- A recurring event with an exception (one occurrence moved) and a deletion (one occurrence cancelled).
- The night daylight saving starts (the 02:00–03:00 hour does not exist) and ends (01:00–02:00 happens twice); an event in the repeated hour.
- The phone's zone changing between two reads (travel).
- A zero-length event (`BEGIN = END`): a moment, shown at its time.
- An event that started yesterday and ends tomorrow (timed): on today it is in the all-day row, "day 2 of 3"; its first date keeps it as "from 21:00", its last as "until 02:00" (decided in Phase 1, §15).
- Declined, tentative, cancelled; an event with no title; a calendar with no colour.
- Today empty, the horizon empty, every calendar hidden, no calendar at all.
- Midnight while the page is open: the day rolls over without a restart.
- The permission revoked while the app is open; granted from the system's settings while the app is in the background.

### 4.7 Handing over to the calendar app

`CalendarIntents` builds every intent, and says whether something can take it (`resolveActivity`, with `<queries>` in the manifest for Android 11+ package visibility):

| What | Intent |
|---|---|
| Open an event (one occurrence) | `ACTION_VIEW`, `ContentUris.withAppendedId(Events.CONTENT_URI, eventId)`, extras `EXTRA_EVENT_BEGIN_TIME` / `EXTRA_EVENT_END_TIME` = the instance's |
| New event | `ACTION_INSERT`, `Events.CONTENT_URI`, `EXTRA_EVENT_BEGIN_TIME` = the next half hour (or the free gap's start; from the month, the chosen date at the time of day the next half hour has now, `newEventOn`), `EXTRA_EVENT_END_TIME` = one hour later |
| New event, filled in (Phase 11: an event read in a text) | `ACTION_INSERT`, `Events.CONTENT_URI`, with `Events.TITLE`, `Events.EVENT_LOCATION` and `Events.DESCRIPTION` (each left out when it has nothing to say), `EXTRA_EVENT_BEGIN_TIME` / `EXTRA_EVENT_END_TIME`, and for a whole day `EXTRA_EVENT_ALL_DAY` with the two times as below (`CalendarIntents.insert(FilledEvent)`). The notes travel whole up to 20,000 characters (`NOTES_LENGTH`) and are cut there with «…»: an intent too large for its transaction opens nothing at all (§15, 4 Dec 2026) |
| Open the calendar at a day | `ACTION_VIEW`, `CalendarContract.CONTENT_URI/time/<millis>` |
| Edit an event | `ACTION_EDIT` on the event URI: only if Phase 1 measures it working on the owner's calendar apps (VISION, From the concept); otherwise `ACTION_VIEW` |

From the widget the same intents travel as `PendingIntent`s (immutable). A "No app can open this" state replaces a button that would do nothing.

**A whole day handed over** (step 11.3; §15, 3 Dec 2026, «Step 11.3 built»). A `FilledEvent` holds an all-day event as the provider stores one (§4.2: midnight UTC of its first date to midnight UTC of the day after its last), and the door gives the editor something else: **the midnights of those dates in the phone's zone**, the first date's and the day after the last's. That is what the platform's editor reads, by its source (AOSP's `packages/apps/Calendar` and its maintained fork): the two times of a new all-day event are read by the phone's clock, the date each falls on is the date shown, and an end at midnight is shown as the day before; on saving, the editor writes the UTC midnights itself. Midnight UTC handed over as stored would be the day before west of Greenwich, and east of it an event of two days (an end at 01:00 is not a midnight). Pinned by tests west of UTC, east of it and at UTC, and on the night the clocks change (a date of twenty-three hours: its midnights, not a day of millis). The owner's calendar apps are closed source: step 11.7 checks them, and the choice is one line of `CalendarIntents.insert`.

**The way back is checked, not trusted** (step 11.5; ADR 0006, decision 7; §15, 3 Dec 2026, «Step 11.5 built»). An editor opened by `ACTION_INSERT` promises no result: the calendar's contract names none for it, and whatever an app answers is not a word on whether the event was saved. So the sheet looks for itself, with the read it already has: before the editor opens, the dates around the draft are read in every calendar and the ids of their events kept, in memory (`FromTextViewModel.leaving`, awaited before `startActivity`; `WayBack`, §6); when the reader is back on the sheet (`ON_RESUME`), and at each change of the calendar for one minute after (`REVEAL_WINDOW`: a calendar app may write the provider a moment after its page closes), the same dates are read again, and an event whose id was not there is the one they saved. The sheet then says «Done» with the provider's own row (the title, the date and the times as saved, not as proposed) and offers its page (`CalendarIntents.view`). None found: the proposal again, nothing said. Nothing is written, nothing is asked of the calendar app, and no timer waits: the reads are the observer's, in the sheet's lifecycle (§9). Without the calendar's permission there is nothing to read, and the sheet never says «Done». Three things since the review of 4 Dec 2026 (§15): the phone turned with the sheet up is not a return (`FromTextActivity.onStop` tells the view model, `turning()`), so it does not end the minute's look, though it starts it where the phone was turned while the reader was away; a calendar app that does not open after all (`startActivity` fails: removed since the sheet looked, or refusing the event) is said on the sheet with the words for no calendar app, until the reader's next return (`notOpened()`), never a button that does nothing; and a draft's date far from today is read with its own month and today's, not the months between (`WayBack`, §6).

### 4.8 Reading a text

Phase 11 (ADR 0006): the reader hands Tempo a text, and Tempo proposes the event it reads in it. `TextEvent.read(text, subject, today, zone, order)` (`:core:domain`, package `text`) is pure: today, the zone and how a date of figures alone is read (`NumericDateOrder`, the caller's, from the reader's language) are given; no `Locale` and no clock is asked inside, and the text is held nowhere: in no field, in no log line, in no exception's message. It reads Italian and English together whatever the phone's language, case and accents ignored. It gives a `TextReading`: no draft for a blank text, otherwise one `EventDraft`, or one for each appointment the text names with a date and a time of its own, up to five (rule 16). Each value is a `Found` with the `TextSpan` it was read at, character offsets into the text as received, so the sheet can underline what was read; the title is a `DraftTitle`, whose span is null when it was put together and not read in one place (rule 14). `subject` is an email's: the title when the text names no appointment. **Never a guessed date**: what the text does not say is null, and a `DraftNote` says what the reader is told or asked.

**How it is made.** No regular expression. `TextTokens` cuts the text once into words (lower case, accents dropped), figures, symbols, line breaks, labels and «asides» (what nothing is read in), each with its place in the text; `TextDates` goes over them once, left to right, trying at each token the forms that can start there, the longest first, and stepping over what it read (`Days` reads the dates, `Clocks` the times; `TextWords` is their vocabulary, `TextLabels` rule 13's table); three passes over what was found then settle the labels, the deadlines and which time is written beside which date. `TextRest` knows what they left unread, and says a run of tokens as it is written; `Places` finds the places in it, and `Titles` the titles in what the places left, both by `TextLexicon`'s words, small and general as the labels' table; `TextEvent` chooses among all of it, and builds one draft or several. All of it but `TextEvent` is `internal` to the module.

**What it reads.**

- Dates: `12/12`, `12/12/2026`, `12-12-26`, `12.12.2026`, `2026-12-12`; "12 dicembre", "12 dic", "12 dicembre 2026", "1° gennaio", "primo gennaio", "primo gennaio 2027", "giovedì 12 dicembre", "gio 12/12", "12/12 (sabato)", "mercoledì prossimo, 9 dicembre"; "il 12", "giorno 12", "l'8", "the 12th"; "December 12", "Dec 12th", "12th December", "12th of December", "Thursday, December 12"; "oggi", "domani", "dopodomani", "stasera", "stamattina", "today", "tomorrow", "tonight", "this evening"; a weekday alone ("giovedì", "lunedì prossimo", "on Monday", "next Monday"); "tra/fra 3 giorni", "tra una settimana", "tra un mese", "tra 2 sett", "in 3 days", "in two weeks". A span of days ("15-16 dicembre", "dal 15 al 18 dicembre") is read as its first day.
- Times: `10:30`, `10.30`, `10,30`, `ore 9`, `h 10`, "alle 9", "alle ore 9", "alle otto", "verso le 11", "verso l'una", "alle 9 e mezza", "alle 9 e un quarto", "alle 10 meno un quarto", "alle 3 del pomeriggio", "alle 9 di sera", "a mezzogiorno", "mezzogiorno e mezzo", "mezzanotte"; `3pm`, `3:30 pm`, `10 a.m.`, "at 3", "3 o'clock", "half past 3", "a quarter to 4", "at 9 in the evening", "noon", "midnight"; ranges "dalle 15 alle 16", "ore 15-16", "10:30-11:30", "dalle 9.30 alle 11", "tra le 9 e le 13", "alle 15 fino alle 16", "from 3 to 4pm", "3-4pm", "between 9 and 11"; a length: "durata 30 minuti", "per un'ora", "durata un'ora e mezza", "for 45 minutes", "lasting 1 hour".
- Titles: "Visita cardiologica", "Esame del sangue", "Cena con Marco", "Prima visita", "Dental check-up", "Team meeting", "Dentista", "Dott. Verdi" (of "appuntamento con il Dott. Verdi"), «Appuntamento · Centro Medico Aurora», an email's subject, "Ci vediamo da Marco" (of "Ci vediamo giovedì alle 8 da Marco, porta il vino"). Rule 14.
- Places: "📍 Ospedale San Luca", "Sede: Poliambulatorio San Luca, Via Roma 3", "presso Studio Rossi, via Roma 3", "c/o …", "in via Manzoni 8", "via Roma 3, 20121 Milano (MI)", "at Elm Road Surgery", "at 22 Mill Lane, Leeds", "in room 4B", "in aula 3". Rule 15.

**The rules** (1 to 13 are the plan's numbers, §11, step 11.1; 14 to 16 are step 11.2's; each has its tests in `TextDatesTest`, `TextEventTest`, `TextTitlesTest`, `TextPlacesTest` or `TextSeveralTest`, and the corpus of invented messages, `TextCorpus`, reads them together).

1. **No year**: the first time that day and month come from thirty days before today on. So a date just gone stays where it was and is `Past` (a receipt, a reminder of something gone: "il 2/12" read on 3 Dec), never moved a year ahead, and any other is the next one ("2 gennaio" read on 31 Dec is next year's). A year given is kept (two figures are 20xx), and a date before today with it is `Past`. A date no calendar has (31/11; 29/02 in a year without it) is not a date.
2. **Figures**: the day first, unless `order` is `MONTH_DAY`; when both readings are dates, the other one is the first alternative, at the same span. A figure over 12 decides; so does a weekday written beside them that is the day of one reading (the other is dropped). A reading already past is not offered beside one to come. Four figures first are a year (`2026-12-12`). Two figures with a dash are never a date ("9-12" is hours, where hours are expected); two with a dot are a date after "il", "del", "giorno", "on" or a date label, and a time otherwise. After a weekday they are its hour when their minutes are an hour's ("giovedì 10.30" is Thursday at 10:30, rule 10), and the date only when that date is the weekday said and within ninety days ("sabato 12.12" read before Saturday 12 Dec), or with "il" between ("sabato il 10.05").
3. **A weekday alone**: the first one after today; when today is that weekday, today is an alternative; "next Monday" has the Monday after as an alternative (to some it is next week's). "ogni lunedì", "every Monday", "lunedì scorso" are no date. A short one ("gio", "Thu") is read only beside a date, or beside its hour in figures with its minutes ("Thu 10.30", "gio. 10:30"); "mar" is Tuesday beside a Tuesday and March otherwise. A weekday with a date that disagrees: the date first, `WeekdayMismatch`, the nearest date with that weekday (not before today when the one after is as near) an alternative. After a comma, a weekday that is not the date's starts something else ("il 12/12, lunedì chiuso"); in brackets it is the date's whatever it says. Opening hours ("dal lunedì al venerdì dalle 9 alle 13", "lun-ven 9-18") are neither a date nor a time. A figure after a weekday is its day unless it counts something ("sabato 20 persone", "Thu 3pm"); "ore" or "h" with a figure after it brings in the hour and counts no hours ("giovedì 10 ore 9-13" is the 10th, from 9 to 13).
4. **Several dates**, the likeliest first: a deadline's gives way to every other (a date a few words after "entro", "disdetta", "disdire", "annullare", "scadenza", "scade", "cancel", "deadline", or right after "by", "before", in the same sentence); then one after a date label (rule 13); then one with its time written beside it; then the earliest from today on; the past ones last, the nearest first. The alternatives are the chosen date's other readings, then up to three of the other dates in that order. **The time** is the one written beside the chosen date (after it with only an hour's words between, "12/12 alle 10:30"; or before it, "alle 10:30 del 12/12", "at 10:30 on 12 December") where that date has no label of its own: a sentence that says both is not beaten by a labelled time elsewhere ("La aspettiamo il 12/12 alle 10:30." and, under it, "Orario: 9-13"). Or the one after a time label; or the one beside a labelled date ("📅 12/12/2026 ⏰ 10:30"); or the first that is beside no other date and after no deadline's words.
5. **An hour from 1 to 6** is the afternoon's, alone, with its minutes said or with them in figures ("alle 3" is 15:00, "alle 3 e mezza" 15:30, "alle 4.30" 16:30, "at 3:30" 15:30; owner, §15, 3 Dec 2026, «An hour from 1 to 6 is the afternoon's, with its minutes too»); 7 to 12 is as written, but for an evening's appointment: when the draft's title is one named by cena, aperitivo or dinner (rule 14 a) in the hour's own sentence, its hour from 7 to 11 is the evening's, with or without its minutes ("cena alle 8" is 20:00, "aperitivo alle 7.30" 19:30, "dinner at 7" 19:00; a range moves whole, "cena dalle 8 alle 10" is 20:00 to 22:00; owner, §15, 3 Dec 2026, «An evening's word moves an hour from 7 to 11 to the evening»). 12 stays noon, and no other title moves an hour, nor does a dinner said in another sentence ("Grazie per la cena di ieri! Ci vediamo lunedì alle 8 in ufficio." is 8:00). An evening's word that names a moment and no appointment (rule 14 a) moves the hour of its own sentence still, whatever the title: "Dopo cena ci vediamo alle 9" is 21:00. What the text itself settles stays where it is: a zero before the hour ("03:00", "04:30", "08:00"), "am", "del mattino", "di mattina", "di notte", an end that settles its range ("dalle 8 alle 09:30"). "di/del pomeriggio", "di sera", "pm" add 12 to a morning hour; "di mattina", "am" keep it; 12 "di notte", "at night" is midnight. The part of the day said right before an hour is its own: "stasera alle 8" is 20:00, "domani mattina alle 6" is 6:00. A range's end is the first such hour after its start ("dalle 9 alle 5" ends at 17:00; "3-4pm" starts at 15:00); an end before its start is a time past midnight ("dalle 22 alle 2"). The part of the day said after a range's end speaks for its start too, where the start does not settle itself and stays before the end ("dalle 8 alle 10 di sera" is 20:00 to 22:00, "dalle 10 alle 2 del pomeriggio" 10:00 to 14:00, "dalle 11 alle 1 di notte" 23:00 to 1:00). Minutes taken off ("alle 8 meno un quarto", "a quarter to 1") are taken off the hour this rule gives: 19:45 for a dinner, 12:45, never an hour of the morning that nobody said.
6. **A range** sets `end`; **a length** sets `length`, a `Found<Duration>`; neither leaves both null (the door adds an hour). A range's end is not taken on trust: after a dash or a word, what follows must be an hour by itself, not a figure that counts something ("ore 20:00 - 4 persone", "alle 10:30 - 15 minuti prima"), a phone number's first group, or a word that is a number only where an hour is expected ("alle 10:30 - sei pregato…"); "between 3 and 5 days", "from 3 to 5 days" are no time. A length needs its word ("durata", "dura", "per", "for", "lasting", "length", "duration"): "20 minuti di anticipo", "15 minuti prima", "arrive 10 minutes early", "48h before" are never a length, nor a time.
7. **Vague words** ("mattina", "mattinata", "pomeriggio", "sera", "serata", "in giornata", "morning", "afternoon", "evening") are never an hour: with no time read, `VagueTime` with the span of the date's own word ("stasera"), or of the one right after the date ("domani pomeriggio"), or of the text's first. A day with the part of it ("il 12 di mattina", "the 12th in the morning") is that day, whole, and the part told. "buona serata", "good evening" are not one.
8. **A date and no time**: a whole day, `NoTime`. A time and no date: `TimeWithoutDate`. Neither: `NoDate`.
9. **A time the clocks skip** on that date in `zone` (the night daylight saving starts): `SkippedByClocks`, for the start or the end. The hour that happens twice in autumn is a time like any other.
10. **Not dates, not times**: a number after "n.", "nr", "n°", "numero", "prot", "pratica", "codice", "code", "ref", "rif", "id", "pin", "otp", "#"; a phone number (seven digits or more, in one group or several split by spaces, dots, dashes, slashes or brackets: "800.123.123", "02-1234567", "+39 333 123 4567"), except a group of it that reads as a date or a time by itself ("il 12/12/2026 3331234567" keeps its date, "3331234567 10:30" its time); an amount ("12,50 €", "€ 12", "$12.50", "ore 12 euro"); four digits alone ("1030"); an hour over 23 ("48h", "72 ore"), and round the clock ("H24", "h 24", "24h", "24/7", "7/7": "ore 24" and "alle 24" stay midnight, and "il 24/7" a date); a figure that counts something ("il 12% dei casi", "the 12 apostles", "at 3 times the price", "alle 4 persone", "⏰ 15 minuti prima", "grazie alle 3 colleghe"), two of them too ("10/15 minuti", "3/4 persone", "verso le 5/6"); the part a long message came in, alone in its brackets at a line's start ("(1/2)"); a price after its word, written with no sign of its money ("Ticket 20.00", "costo: 15.50"); a street's name ("via XX Settembre 20", "piazza 4 Novembre": a day and its month in words, never a weekday's date or one in figures, and "corso" with no capital on it or on the month and no "in", "a", "presso" before it is a course, "inizio corso 15 gennaio"); a word with an accent that only looks like a month ("giù"); anything after a «not a date» label (rule 13). A code and a phone number are remembered as what they are: they end a title and a place, and are never in one (rules 14 and 15). A run of figures joined by `/ - . , :` with no space is read whole or not at all, never a piece of it ("800.123.123" holds no "23.12"); but for a date and its time joined by one dash or comma, each whole ("12/12/2026-10:30"). Figures that are as easily something else need a word that says they are hours ("alle", "ore", "orario", a time label, a date right before): "10,30", "3-4", and "10.42" where "10.30" is one by itself (minutes that are a multiple of five). A day alone ("il 12") needs what follows it to let it be one: the end of a sentence, an hour's words, a part of the day, a few plain words ("il 12 c'è la recita", "il 14 c.m.").
11. **The text** is read up to 4,000 characters (`TextEvent.MAX_LENGTH`; `Cut` past them), and to the last space before them where there is one: never half of a word, of a run of figures or of a character of two. `TextEvent.readLength(text)` says where, for whoever shows the part that was read. Non-breaking and thin spaces are spaces; typographic apostrophes and dashes are the plain ones ("l’11"); the chat apps' markup around words (`*bold*`, `_italic_`, `~struck~`, backticks), combining marks, the emoji variation selector, skin tones and joiners are stepped over; links, email addresses and keycap digits are set aside before anything is looked for (a link's "/2027/04/19/" is not a date), whole and alone: in brackets or quotes, after a colon, with the sentence's comma or full stop against them ("<info@example.com>,", "(https://example.com/a)", "email:mario@example.com;"). The text itself is never rewritten: every token keeps its offsets, so every span points into the text as received.
12. **The time it takes** grows with the text's length: one pass, no backtracking, no regular expression (where a stretch with no space ends, and its next "@" and "/", are looked for once, not at each of its characters). A test reads 4,000 characters of mixed words and figures, and the worst shapes it could think of, in well under 100 ms on the JVM: a guard, not a benchmark. Another reads 4,000 texts of random pieces in both orders: none makes the reading fail, and every span is inside its text.
13. **Labels** (`TextLabels`: small and general, no sender's template in it). An emoji, or one to three words with a colon after them. Date: 📅 🗓 📆, "Data:", "Giorno:", "Quando:", "Data e ora:", "Date:", "When:", "Date and time:". Time: ⏰ ⌚ ⏱ ⏲ and the clock faces 🕐 to 🕧 (never read as the hour they draw), "Ora:", "Ore:", "Orario:", "Alle ore:", "Time:". Place (read by rule 15): 📍, and 📌 🏥 🏢 🏠 where what follows them reads as a place (rule 15: they stand before the name of a visit and before a note too), "Luogo:", "Dove:", "Sede:", "Indirizzo:", "Presso:", "Location:", "Where:", "Address:", "Venue:". Not a date: 📞 ☎ 📱 📲 🆔 💶 💳, "Tel", "Telefono", "Cell", "Cellulare", "Fax", "Numero verde", "Phone", "Mobile", "Codice", "Code", "Importo", "Amount" (with a colon; at their line's start with a full stop, "Tel."; or there with nothing, when a figure comes right after, and then for that run of figures alone: "Tel 02 1234567 il 12/12 alle 10" keeps its date, "Phone interview on Thursday" and "Code review domani" are words, as they are inside a sentence, where "al numero verde 800 123 123" keeps its date). A label speaks for what follows it on its line, up to the next label; alone on its line, for the next line. A date or a time after its label wins over one found without (rule 4), and a figure alone after its label is read as the label says ("Giorno: 12", "⏰ 10"). A «not a date» label silences what follows it, to the next label, the line's end or its sentence's end, whichever is first (a message of one line keeps the date that comes after the phone number). A label never makes a value: what follows must still read as a date or a time by itself, or the label is nothing ("🎉 ci vediamo sabato 🥳 alle 21! 🍷" reads as if the emoji were not there). An unknown emoji is a space.
14. **The title** (`Titles`, by `TextLexicon`'s words; a `DraftTitle`). Sixty characters at most, cut at a word; its first letter a capital; words written all in capitals come out as a sentence ("VISITA CARDIOLOGICA" is "Visita cardiologica"; a short word that is no plain one stays, "TAC", "GP"), and a name written so as a name ("POLIAMBULATORIO SAN LUCA" is "Poliambulatorio San Luca", "DOTT.SSA ROSSI" "Dott.ssa Rossi", "OSPEDALE DI CIRCOLO" "Ospedale di Circolo"; "ASL" stays). The surest first. **(a) An appointment named.** A word of the lexicon: visita, controllo, esame, ecografia, prelievo, analisi, vaccinazione, terapia, colloquio, riunione, incontro, lezione, udienza (and their plurals), cena, pranzo, aperitivo, tagliando, revisione, consegna, ritiro; visit, check-up, exam, scan, test, meeting, interview, class, hearing, dinner, lunch, delivery, pickup, service. With it, what is said of it. In Italian that comes after, up to three words: plain ones ("visita cardiologica", "revisione caldaia"), a linker and what it brings in ("esame del sangue", "cena con Marco Rossi", "visita con il Dott. Neri"), where or how it is, said with "a" ("cena a casa mia", "visita a domicilio", "pranzo a Roma", and whose or of what after it: "aperitivo a casa di Luca", "cena a base di pesce"), and an ordinal before ("prima visita"). In English it comes before, one or two words after "your", "the" or the like, at a sentence's start or after a date ("dental check-up", "team meeting", "parent-teacher meeting"; never the words of a sentence that goes on, "we have lunch"), with "with" or "of" after ("meeting with Sarah", "interview with Acme Ltd"). It ends where the sentence goes on: at a date, at a verb, at the words that bring in a place, at "dopo" and "prima" ("cena dopo il cinema" is "Cena"). A person by their trade (dentista, medico, oculista, pediatra, parrucchiere, barbiere, estetista, veterinario, commercialista, notaio, avvocato; dentist, doctor, GP, hairdresser, vet, accountant, lawyer) is the title when the word is the person ("dal dentista", "the dentist", "dentista domani") and not what something is ("certificato medico"). "appuntamento con/dal X", "appointment with X" give X, the date and the time allowed between, when X is a person: a name in capitals with its title ("Dott. Verdi", "Dott.ssa Maria Rossi"), a trade ("Dentista"), or one word after its article ("dalla nonna", "con la maestra"). Any other word is the sentence going on ("appuntamento da confermare", "da remoto", "con urgenza"), and in a text written all in capitals a capital names no one without its title or its article. "dental appointment" is a title as any other. A word of the lexicon that is a verb where it stands is no appointment: an article of its own language and a thing after it, and no date ("visita il sito", "consegna il pacco", "visit our showroom"; "pick up" in two words; never the Italian "a", which brings in where: "cena a casa mia venerdì alle 8" is a dinner, at 20:00). Nor is one that was ("la cena di ieri", "la riunione scorsa", "yesterday's dinner", "last week's meeting"). Nor one that names a moment: after "dopo", "prima di", "after", "before", with its article or not ("dopo cena", "prima della visita", "before the meeting"), the word says when something else is, and the sentence makes the title without it ("Dopo cena ci vediamo alle 9 da me" is "Ci vediamo da me"). Nor one that a figure counts of something else, the figure standing after a word of the sentence ("Corso yoga 10 lezioni", "pacchetto da 10 lezioni"); where the figure starts the sentence or follows its article, the word is the appointment still ("2 visite questa settimana", "le 3 lezioni di prova"). Of several, the one nearest the chosen date in its own sentence, the one before it first; with none there, the text's first. **(b) A weak word with who sent it.** prenotazione, appuntamento, booking, reservation, appointment say there is an appointment and not which: «Appuntamento · X», «Appointment · X» when the word read was English. X is the place said after "presso", "at" or a place label when it starts as a name (up to its first comma), or else the first name of a place of care or business written in the text, its signature as a rule: a run of two words or more in capitals that holds Ospedale, Clinica, Poliambulatorio, Ambulatorio, Centro, Studio, Laboratorio, ASL, ASST, ATS, AUSL, Farmacia, Officina, Salone, Casa di Cura, Hospital, Clinic, Surgery, Practice, Centre, Center, Garage. The name is cut to what the word leaves of the sixty characters, inside a word if it must: never the word and its dot alone. What the message does not say (which visit) is not made up. **(c) The email's `subject`**, without what a reply or a forward put before it ("Re:", "Fwd:", "I:") and, as any title, without its links, its addresses, the number of something ("n. 482913", "#88213") and figures too many to be said; with nothing left, as if there were none. **(d) The sentence that says when**: the one that holds the draft's date, or its time where the text says no date, without its greeting ("Gentile Sig.ra Rossi,", "Gentile Dott.ssa Maria Bianchi,", "Hi team,"; with no sign after it, a capital that starts what the event is called is no name: "Salve Saggio di danza"), its formula ("Le ricordiamo che", "Si comunica", "This is a reminder"), its date, its time and its place with the words that brought them in ("è fissato per", "is on", "booked for", "nel tardo" before a part of the day). It ends at a full stop, a new line, a label, an emoji, a code, a phone number, a link, and at a "presso" that brought in no place ("presso di noi"); past its date, at the next comma or bracket, at a dash right after what says when ("…ore 20:00 - 4 persone"), at a capital right after the date, and after the words that stand between its date and its own time or place, which are the event's ("Giovedì calcetto alle 20" is "Calcetto", "Venerdì pizza da Gino alle 20:30" "Pizza da Gino"); the words between two dates, in a text that said something before the first, are about the second and are left out. It ends also before a price or a count set beside it ("Corso yoga 80 euro, inizio lunedì alle 18" and "Corso yoga 10 lezioni da lunedì alle 18" are "Corso yoga"); one that a preposition or an article brings in is said of the thing and stays ("tavolo per 4 persone", "i 18 anni di Luca"), and a count alone is no title ("sabato 12/12 ore 20:00 - 4 persone" has none). The sentence that says when, not the text's first: what a message says where it says when is the event ("Ciao Marco, come stai? Ci vediamo giovedì alle 18 al bar." is "Ci vediamo al bar", "Tutto bene, grazie. Ti aspetto domani alle 15 in ufficio." "Ti aspetto in ufficio"). Where that sentence has no words of its own, and in a text that says no when, the title is made of the first sentence of the text that leaves something to say ("Saggio di danza. Sabato alle 17 in palestra." is "Saggio di danza"). Words of its own are something said before the date, or after it two words at least that no preposition brings in ("Sabato alle 17 tutti in palestra"); what only says where, with whom or how is not ("in palestra", "con i genitori", "at the gym", "puntuali"). **Null** only for a text with no words of its own ("12/12 alle 10"): the sheet's to say. The span is where the title's words stand when they are one run of the text (X's, for «Appuntamento · X»), and null for a title put together from the parts of a sentence or taken from the subject. A code, a phone number, an email address and a link are never in a title, nor is the bracket or the quote one was written in.
15. **The place** (`Places`; a `Found<String>`, always the text's own words at their span, under eighty characters, cut at the last comma that leaves it so). After a place label (rule 13): the rest of its line whatever it says ("📍 Ospedale San Luca", "Indirizzo: Corte dei Miracoli"), or the next line when the label is alone on its own. 📌 🏥 🏢 🏠 label a place only where their line does not start with an appointment's word, a trade, a weak word, a note's or a greeting's ("🏥 Visita cardiologica", "📌 IMPORTANTE") and holds no date and no time ("🏠 Sono a casa, ci vediamo domani alle 8"); "🏥 Ospedale San Luca" is a place still. After "presso" or "c/o" (never "presso di noi", "presso di voi": who is no place by themselves). A street (via, viale, piazza, piazzale, corso, largo, vicolo, strada, lungomare, località and the rest of rule 10's) with its name and its number ("via Roma 3", "via Roma, 3", "via Roma n. 3", "3/A", "via XX Settembre 20", "piazza 4 Novembre"): anywhere with its number, or after "in", "a", "di" with a name in capitals ("in via di guarigione" is neither); in a chat written without capitals, "via roma 3". Its number is no amount and counts nothing ("Corso yoga 80 euro", "Corso yoga 10 lezioni", "via Satispay 15 euro" are no streets), and a small "via" or "corso" with nothing that brings in a place before it is the other word written the same: "via" after a plain word of the sentence ("ti mando via mail 3 documenti"), "corso" with what it teaches written small ("corso yoga 3", as rule 10 reads "inizio corso 15 gennaio"). With its name's capital and its number it is a street there too, where an address could end: at the text's end, a sign, a date or an hour, a capital, or a word the sentence goes on with ("ci vediamo via Roma 3 domani alle 10", "ci vediamo corso 4 Novembre 3 domani"); a thing after the number is what was sent ("via PEC 3 documenti"). After "at", a name in capitals ("at Elm Road Surgery", "at the Royal Oak", "at The Ivy", "at 22 Mill Lane, Leeds", "at Luigi's"): never an hour, the words of a date, "at Christmas", "at home". A room after "in" ("in room 4B", "in aula 3", "nella sala riunioni", "in sala d'attesa"). After a street or a name, past a comma, what is still the place: the town in capitals with its postal code and its province ("…, 20121 Milano (MI)"), the street after a name ("…Medical Centre, 12 High Street, Leeds"). A place ends at a full stop that ends a sentence (not the one of "Dott.", "P.zza", "S. Luca"), a new line, a date, a time, a phone number, a link or an address with the bracket it was written in, the next label, an emoji; after "presso" also where the sentence goes on about something else: at "con", "per", "che", "with", "for" and the like, and at a comma that is followed by anything but its street, its town or its floor ("presso il ristorante Da Mario, 30 euro a testa"). A comma does not end it otherwise. Of several, the labelled one, or else the first. None found: none, never the name of a sender and never a town alone. What follows a place on other lines ("Accettazione: Palazzina B") is not read into it.
16. **More than one appointment** (`TextEvent`). The dates that are no deadline's, each with a time written beside it and a title of rule 14 (a) of its own in its sentence: one draft each, in the text's order, up to five (`TextEvent.MAX_DRAFTS`). Which title is a date's is the text's first date to say: where a title stands before it in its sentence, every date has the nearest title between the date before and itself ("prima visita il 15/1 alle 9, controllo il 22/1 alle 9"); where none does, the first title between itself and the next date ("il 15/1 alle 9 la prima visita, il 22/1 alle 9 il controllo"). A title between two dates is one's, never either's. The same date and start said twice are one. Each draft has what is written from its own words to the next one's (the first has what comes before it too): its length, its place, the dates with no title of their own as its alternatives (never a day that is another draft's, nor the date of an appointment said twice or of one the five left out), and its own notes (`Past`, `WeekdayMismatch`, `SkippedByClocks`; `Cut` on each). A text that names one place names it for all of them; one that names two gives none to an appointment with none in its own part. With fewer than two such dates the text is one draft, as ever (rule 4), the other dates its alternatives.

---

## 5. Data model

Tempo has no database. The Calendar Provider is the only truth for events; Tempo keeps the reader's choices.

### `:core:model` (pure)

- `CalendarInfo(id, name, accountName, accountType, color, visibleInProvider, isPrimary, syncsEvents)`
- `EventInstance(eventId, calendarId, title, location, begin: Instant, end: Instant, allDay, color, status, selfStatus, availability, timeZone, isOrganizer)`, with `awaitsAnswer` (invited, and not by themselves): as stored; an all-day event's dates are derived in the domain (`allDayDates()`, UTC), never stored beside it
- `EventStatus`, `AttendeeStatus`, `Availability`, `CalendarPermission`
- `Agenda(now, today, days, underWay, next)`, `AgendaDay(date, allDay: List<AllDayEntry>, timed: List<TimedEntry>, free: List<FreeGap>)`, `AllDayEntry(event, dayNumber, dayCount)`, `TimedEntry(event, startsOnDate, endsOnDate, state)`, `FreeGap(start, end)`. The day's sentence is computed from an `AgendaDay` by `DaySentence` (Phase 3), not stored in it
- `EventDraft(date, start, end, length, dateAlternatives, notes, title, place)`, the event a text proposes (Phase 11, §4.8): every value a `Found<T>(value, span)` with the `TextSpan(start, end)` it was read at in the text, but the title, a `DraftTitle(value, span)` whose span is null when it was put together and not read in one place (null itself for a text with no words of its own); `notes` a set of `DraftNote` (`NoDate`, `NoTime`, `TimeWithoutDate`, `VagueTime(span)`, `WeekdayMismatch(said)`, `Past`, `SkippedByClocks`, `Cut`); `TextReading(drafts)`, one draft for each appointment the text names, five at most; `NumericDateOrder` (`DAY_MONTH`, `MONTH_DAY`). Held in memory while the sheet is open, never stored: the text is the reader's
- `FilledEvent(title, place, description, begin, end, allDay)`, the event as proposed and corrected, handed to the calendar app's new-event page (step 11.3, §4.7): its times as the provider stores an event's (an all-day one's are midnights UTC, as `EventInstance`'s), its title null where the reader left it empty, its description the text when the reader attaches it. Held in memory for the hand-off, never stored; its `toString` says its times alone, so no log line and no exception's message carries the reader's words
- `UserSettings`, `WidgetLook` (below)

### DataStore (Preferences), file `settings`

| Key | Default | Meaning |
|---|---|---|
| `theme`, `palette`, `font`, `dynamic_color` | system, VIVID, GOOGLE_SANS, false | The family's appearance |
| `clock_format` | SYSTEM | `ClockFormat` |
| `date_style` | LONG | `DateStyle` |
| `horizon_days` | 7 (a week; owner, §15) | Days shown: 1, 2, 7 or 14 (two weeks, step 8.6) |
| `calendar_choices` | empty | The calendars the reader turned on or off in Tempo (a string set, one `CalendarChoice` per line, URL-encoded fields), each kept as `id` **and** `account_type/account_name/display name`, so a restore that renews the ids can still match them (`CalendarChoices`, §15) |
| `show_declined` | false | Declined invitations |
| `show_all_day` | true | All-day events |
| `show_next_alarm` | true | The next alarm line |
| `time_opens_clock` | true | Whether a touch on Today's time, its figures or its face, opens the phone's clock app (Phase 9; §15, 23 Nov 2026) |
| `second_zone` | none | The second clock's city, as a time-zone id ("America/New_York"; ICU's canonical name, "Asia/Calcutta", which `java.time` knows too). An id this phone's time-zone data does not know reads as none (step 8.5) |
| `onboarding_completed` | false | |
| `today_tip_seen` | false | Today's first tip ("How to read the dial") dismissed or followed to the guide (step 8.6) |
| `asked_calendar_permission` | false | Whether the permission was ever asked: what tells "askable" from "denied for good" (§15) |
| `attach_message` | true | Whether the text an event was read in goes into the event's notes when it is handed to the calendar app; changed only by the switch on the sheet that proposes the event (step 11.4) |

### DataStore, file `widgets` (not backed up)

One `WidgetLook` per `appWidgetId`: show clock, clock format, show date, date style, header action, event action, card ground (light, dark, system, one of seven colours; terracotta by default), opacity, show all-day, show the days ahead, show the second clock (off by default, step 8.5), show «At a glance»'s note (on by default; off, the event alone: §15, 5 Nov 2026). Removed in `onDeleted`.

### Backup

`data_extraction_rules.xml`: `files/datastore/settings.preferences_pb` only (Passo's ADR 0007 rule: an allowlist, decided). The widgets' file stays out: widget ids are renewed by a restore.

---

## 6. Derived views (`core:domain`)

- **`AgendaBuilder`**: instances + calendars + settings + now + zone → `Agenda`. Applies §4.2–§4.4. Pure, the most tested class of the app.
- **`DaySentence`**: the day in one sentence, from the agenda alone: the count of what is left, the next event and when, the free time before it, the end of the day ("Nothing left today; tomorrow starts at 9"). Returns a structure (kind + values), never a string: the words are resources, in both languages, with plurals (`:feature:today` and `:widget` format it).
- **`FreeTime`**: the gaps between a date's busy timed events (overlaps merged; free-availability and declined events do not take the time; all-day ones neither), and on today the time from now to the next busy one. Never the evening after the last event or the morning before the first, which are not "free time" any more than the night is (§15). Every gap feeds the sentence; the first gap of an hour or more still ahead today is also a row of the timeline (owner, §15, 7 and 30 Oct 2026).
- **`NextBoundary`**: the next moment the agenda changes by itself: the nearest `BEGIN` or `END` after now, or the next midnight, whichever is first; with an «At a glance» card placed, also the moment one of today's events comes onto the dial's face (`DialArcs.comesOnTheFace`, review of 30 Oct 2026; today's only since §15, 5 Nov 2026). The widget arms its alarm on it.
- **`EventZone`** and **`SecondZone`** (step 8.5): whether an event's own zone reads another clock than the phone's at its start, and which zone the second clock shows (none where it would repeat the phone's own) and on which day there. The cities' names are the presentation's (`ZoneCities`, `:core:designsystem`, from ICU).
- **`MonthGrid`, `MonthPages`, `MonthMarks`** (Phase 9, ADR 0005): a month as whole weeks from the reader's first day; the months as pages and the dates to read for one (itself and the two beside it); and what each date says of itself in its cell, as marks and never titles: a dot for an event with a time (three at most, then a plus), a bar for an event of whole dates, on one lane across all its dates (two lanes, given out over the whole run of dates read). The dates themselves are `AgendaBuilder.days(from, to)`: the agenda's own, for any span.
- **`TodayMonth`** (step 10.4): the current month for Today on a large screen: the dates to read for one month (`MonthGrid.span`, every date its grid can hold whatever the week's first day), the one span that holds them and the agenda's (`AgendaWindow.covering`), and the month's marks from that read, built as the month's page builds them.
- **`TextEvent`** (Phase 11, steps 11.1 and 11.2; §4.8): a text → the events it proposes, `TextEvent.read(text, subject, today, zone, order)` → `TextReading`. For each its date, its time, its end or its length, its title and its place, each with where it was read, the other dates it could mean, and as notes what could not be read: never a guessed date, and a title and a place that are the text's own words (or, for a title, «Appuntamento · X» and the email's subject). One draft, or one for each appointment named with a date and a time of its own, five at most. Italian and English together, whatever the phone's language. Under it, `internal` to the module: `TextTokens` (the text cut once, every token with its place), `TextDates` (every date and time of a text), `Days` and `Clocks` (the forms), `TextWords` (the vocabulary), `TextLabels` (the emoji and the words with a colon a template puts before a value), `TextRest` (what the dates left unread, said as it is written), `Places` and `Titles` (`TextPlaces.kt`, `TextTitles.kt`), `TextLexicon` (their words: appointments, trades, places of care, greetings and formulas).
- **`DraftDay`** (step 11.3; package `text`): what a draft's date already holds, for the one sentence said before the event is handed over (ADR 0006, decision 5). `DraftDay.of(begin, end, allDay, day, now, zone)`, the date an `AgendaDay` of `AgendaBuilder.days` with the reader's choices, so hidden calendars and declined invitations count as on Today. A structure, never a string: `Free` (no event with a time on the date); `Overlaps(first, others)` (the events that take the draft's time, the first to start named and the rest counted); `Fits(previous, next)` (the draft's time is free: from the end of the last event before it to the start of the first after it, either null where nothing stands; on today an event already over is not where the free time starts); for a draft of the whole day, `Holds(count, first)` (the date's events with a time). Beside any of them, `allDay`: the date's all-day row as Today lists it. Null for a date before today: the draft's `Past` says it. What takes time is `FreeTime`'s rule (`EventInstance.takesTime`: not an event that leaves the reader free, not a declined invitation; a moment takes none), so a date whose events take no time is `Fits(null, null)` and not `Free`: it is not empty. A draft with no end is weighed as an hour (`UNSAID_LENGTH`, the hour the door adds), and one that runs past midnight against its own date alone.
- **`DraftEdit`** (step 11.4; package `text`): the draft as the reader corrects it on the sheet, from `DraftEdit.of(draft)`. Every value is a `Chosen(value, span)`: the span where it was read in the text, null once the value is the reader's own, so what is underlined is always what the proposal still says (`marks()`: the date, the start, the end or the length, the place, the title, never two over the same characters, and no time under a whole day). The corrections return a new draft: `withTitle`, `withPlace`, `withDate` (an alternative is swapped with the date shown; a date of the reader's own keeps the read one offered, `OFFERED` at most), `choose(index)`, `withStart` (an end read as a clock time moves with it, the length kept), `withEnd`, `withWholeDay`, `without(part)` («Not this»: the date gives way to its next alternative or to none, the start takes the end and the length with it). `times(zone)` is the draft's two instants, for `DraftDay.of` and the door: a whole day as its date's midnights UTC (§4.2), an end before its start on the next day, a length added to the start, an end equal to its start or unsaid null (weighed as an hour, handed over as one). `notes(today, zone)` is what the reader is told of the draft as it stands, in the order said (`Past`, `WeekdayMismatch`, then `SkippedByClocks`, `VagueTime` or `NoTime`, `Cut`; with no date `NoDate` or `TimeWithoutDate`): a note goes when its reason goes. `skipped(zone)` gives the time no clock shows that night and the one shown in its place. `filled(description, zone)` is the `FilledEvent`, null without a date. Pure, never a string.
- **`CorrectedDraft` and `DraftCorrection`** (step 12.1; package `text`, `DraftCorrection.kt`): the reader's corrections kept apart from the reading, so a text that changes under their fingers can be read again without losing them (ADR 0007, decision 3). `CorrectedDraft(read, corrections)`: `read` the draft as the parser gave it, `corrections` every gesture in its order, `draft` the one read with each applied. Its gestures are `DraftEdit`'s (`withTitle`, `withPlace`, `withDate`, `choose(index)`, `withStart`, `withEnd`, `withWholeDay`, `without(part)`), each recorded as a `DraftCorrection`: `Title`, `Place`, `Date`, `Start`, `End`, `WholeDay`, `Drop`. A correction is a value, never a movement: the end `withStart` carries along is an `End(…, moved = true)` of its own, which leaves the length as it was, and a `Start` applied again sets the start alone; an `End` remembers the start it was set or carried for (`from`): over another start, one the reader set keeps its length (`from` to `time`) and moves with it, one carried is not applied (§15, 4 Dec 2026, «The review before the merge»); `choose(index)` is the `Date` it chose. `again(read)` weighs the corrections against a new reading: the date, the times, the whole day and a part refused keep what the reading said of their part when they were made (`over`; for an end, the end and the length read) and hold while the new reading says the same value, however written; otherwise they are dropped, for good, and the words win. The title and the place always hold. For a text that never changes every correction holds, and `draft` is exactly what the gestures gave one by one (`DraftCorrectionTest` pins it over every gesture and several texts). Nothing is folded: the list grows with the reader's gestures.
- **`WrittenText`** (step 12.1; package `text`): `isMessage(text, pasted)`, whether a text written in the sheet's own field is a message rather than a sentence typed: it came by «Paste», runs over more than one line, or is longer than `SENTENCE_LENGTH` (100). Only a message may go into the event's notes (ADR 0007, decision 6).
- **`WayBack`** (step 11.5; package `text`; ADR 0006, decision 7): how the sheet knows the event it handed over was saved, without trusting the calendar app to say so. `dates(today, date)`, the dates read as the reader leaves and again as they return: from the earlier of today and the draft's date, less a day, to the later of them plus 31 days (`windows(…)`, the same as `AgendaWindow`s), wide enough for an event the reader moved in the editor; where the two are more than 62 days apart (`DAYS_APART`: a deadline years ahead, a date long gone), two stretches, each date with its own 31 days and nothing of what lies between, so years of every calendar are never read to find one event (§15, 4 Dec 2026). `known(instances)`, the ids of the events there on the way out; `saved(instances, known)`, on the way back, the event whose **id** was not among them: the first to start, never a cancelled one, and found whatever calendar it is in and whatever the reader hides on Today. By id and not by `NewEvents`' key of id and start: an event that was already there and moved while the reader was away (a sync, a drag in the calendar app) has a new start and the same id, and is not the one they saved. Beside it, `TextEvent.order(pattern)`: which figure of a date of figures alone is the day, from the locale's own pattern for a day and a month (`:app` asks Android for it; the first of `d` and `M` outside quotes decides).
- **`AgendaSections`**: the agenda's days as Today lays them out: today, tomorrow in full, the days after it compact, and every run of empty days folded into one row (§15, 9 Oct 2026).
- **`AgendaFit`** (pure arithmetic, as Passo's `GlanceLayout`): given a card's granted size in dp, the header's choice and the text sizes measured in the system face, how many event rows fit, which form the card takes, and what the "N more" line says. Pinned by tests at the family's reference grants (one row ≈ 85 dp tall, two ≈ 189; widths 2 cells ≈ 159 dp, 3 ≈ 250, 4 ≈ 340).
- **Calendar colours are data, not roles.** They are chosen in the calendar app with no thought for Tempo's grounds, so they mark an event (a dot, a bar at the start of its row, a quiet arc on Today's dial) and never colour its text or its ground. A mark keeps a 3:1 contrast with its ground by stepping its lightness when it must (`markColor`), and a mark drawn quieter fades only as far as that ratio allows (`markAlpha`): pure functions with their tests.

---

## 7. Widget (Glance)

Two cards in v1, the family's pair (owner, §15): «At a glance» / «A colpo d'occhio» (`WordsWidget`, the dial: the family's card with a picture, Chiaro's glyph card and Passo's ring card; «In words» / «In parole» until 15 Nov 2026, owner, §15) and «Agenda» (`AgendaWidget`, the concept's). «At a glance» is declared first and opens at 4×1, «Agenda» at 4×2; both from one cell, with no maximum; the same settings screen, the same refresh. The family's card (Passo's ADR 0005, from Chiaro): its corner, insets, grounds, the family's seven colours (the app's terracotta by default, owner, 15 Nov 2026), opacity, and Chiaro's ink rule.

### Configuration

- `SizeMode.Exact`: every form is read off the size the launcher really granted. Glance does the work the concept gave to `onAppWidgetOptionsChanged`, and recomposes on every resize.
- Default placement «At a glance» 4×1 (`targetCellHeight` 1, `minHeight` 40 dp; owner, 15 Nov 2026), «Agenda» 4×2 (`targetCellWidth` 4, `targetCellHeight` 2), minimum one cell, `resizeMode="horizontal|vertical"`, **no maximum** (Passo's ADR 0005: Launcher3 turns a dp maximum into the smallest cell count across its grids). Each form has a layout for any grant (`AgendaFit`, `WordsFit`, `:core:domain`; ADR 0003).
- `updatePeriodMillis = 0`. `configure` is the per-widget settings screen, `reconfigurable|configuration_optional`.
- `widgetCategory="home_screen"` in v1; `keyguard` is a later idea.

| Form | When | Content |
|---|---|---|
| CLOCK | one cell, or a row too narrow for a list beside the clock (two cells) | The time, as large as the cell holds; the date under it where it still reads (else none) |
| LINE | one row, three cells and up | The time and, under it at 16 sp (Passo's facts, «At a glance»'s line on top), the date (shortened before it is shrunk) on the leading side; the next events beside them, and "N more" |
| AGENDA | two rows and up | The header (clock and date at 16 sp, each optional; the second clock at the far edge of the date's line where both fit whole, or in the date's place under a clock without one), then the events that fit, then "N more today" |
| SIDE | two rows and up, four cells, where a header on top would leave fewer than five rows (the default 4×2) | The clock and the date (over two even lines if need be: "Wednesday, / October 7") in a column on the leading side, the second clock under the date where it is on and fits ("New York 04:20"), the rest of the day in a few words under them ("4 left today", "until 19:30"); the events beside them |

With the clock and the date both hidden, the card is its list alone, on any grant. A date's all-day events share one row ("All day · Design Week, Anna's birthday"), so two holidays never push out what happens next. A row sets its time as a range where the title keeps 120 dp, its start alone where it keeps 72, else over the title. The time column is set by the rows the card shows, the event under way as "→ 11:00" where "Until 11:00" would widen it for every title, and an all-day label more than an em wider than the timed rows' times (Italian's "Tutto il giorno") stands over its titles across the list instead (`AgendaFit.timeColumn`, ADR 0003 decision 13).

**The rest of the day in a few words** (8.2, ADR 0003 decision 12): under the date in «Agenda»'s side column, at the label step in the secondary ink, how many timed events are left today, the one under way among them, and when the last one ends ("4 left today" / "until 19:30", "Ancora 4 oggi" / "fino alle 19:30"; `CardSummary`), each line where it fits whole; nothing once today's timed events are over. Counts and clock times the card is redrawn at anyway, so they never go stale. It stands where the next alarm was planned: the alarm's change did not reach a card in the background reliably on the owner's phone, so the alarm stays on Today alone (§15, 30 Oct 2026, Phase 8.2).

| «At a glance» form | When | Content |
|---|---|---|
| CELL | one cell wide | The dial, the family's circle (the cell's shorter side less 8 dp each side, as Passo's ring; §15, 4 Nov 2026); under it the focus's time ("11:00") where the cell is taller than wide. Without the dial, that time bold in its place, the title under it |
| ROW | one row | Passo's row: the dial, Passo's ring (44 to 56 dp, keeping the words beside it 84 dp; §15, 4 Nov 2026), drawn where the words keep 72 dp; the title (20 sp, Chiaro's sentence) over when ("Until 11:00", "15:00 – 15:45", "Tomorrow · 9:00 – 9:30", 16 sp, Passo's facts); the date at the far edge over two lines ("Wednesday / 7 October") where the words keep 120 dp. A narrow row sets the words at 16 and 14 sp, a long title over two lines |
| TALL | two rows and up | Passo's tall card: the dial in the top trailing corner, the family's circle for the card's size, whatever the day says (the height left over a budgeted band of words, up to 45% of the card's inner height and width, never held under 104 dp; Passo's ring at the same size: §15, 4 Nov 2026, "at every size") with the date beside it, or on its own line over the title where the dial leaves it no column (two cells wide, three rows high); with «The day's note» off in the card's settings, the event alone (its title on one line, its time) under a dial the size of Passo's ring without its sentence, the date where it fits without shrinking it (§15, 5 Nov 2026), and the second clock under the date where the band beside the dial holds it (without the dial, on top under the date); the title (22 sp, down to 18 to stay on one line), when, the day's note hanging from the bottom leading corner. Under them, where two more lines fit once the dial has its comfort (72 dp), the next one or two events as rows ("13:00  Lunch with Giulia", 13 sp, the time quiet and the title strong; 8.3), the note keeping its count only where they leave some out; else, on a card four cells wide with a line to spare, the rest of the day as a line of times ("Then 13:00 · 15:00 · 18:30") in place of the note's count |

**The dial** (owner, 8 Oct 2026; `DialArcs`, `WidgetDial.kt`, ADR 0003): a clock face where Passo's card has its ring. The hands are the system's `AnalogClock`, drawn by the launcher and moved by the system like the `TextClock`; the face under them is a bitmap Tempo paints at each redraw: the ring's track, what is left of today as arcs (today only, owner, §15, 5 Nov 2026: a later day's events are in the words and the list, never on the face), the focus among them in the accent from its start to its end, the rest quieter, four quarter dots. The arcs change only where an event starts or ends, or comes onto the face, the boundaries the card is redrawn at (the last one since the review of 30 Oct 2026, where an «At a glance» card is placed, for today's events), so the hour hand walks into an arc, through it and out of it with no work by Tempo. A face shows twelve hours: the window opens now (or at the start of the event under way, six hours back at most) and closes eleven and a half hours later, so no arc ever meets the hand from behind; what lies beyond it is left off, never wrapped, and an event of today that reaches past it (only early in the day) is cut there, its arc fading out at the cut end, as at a start cut six hours back (`DialArc.cutAtEnd`, `cutAtStart`, `DialFade`; owner, §15, 11 Nov 2026). An event of today that runs past midnight is drawn whole. The samples paint the hands into the face at their moment.

The focus is the event under way, else the next one today, else (with the days ahead) the first one after today under its day's name, else "Free" (`WordsDay`). The note says times and counts, never minutes from now (§15): "Then 2 more today.", "Free until then; one more after it.", "Nothing left today.", or a free day's all-day events.

### Rendering

- **No scrolling container**: a Glance `Column`, never `LazyColumn` (a `ListView` underneath). Glance drops the eleventh child of a container silently: events go in groups of at most five, the header and the footer counted.
- **The second clock** (step 8.5) is one more `TextClock`, its pattern the city as a quoted literal before the card's time pattern ("'New York' HH:mm"), its zone set with `setTimeZone`: the system moves it as the first, at no cost, across both midnights. It says no day ("· tomorrow" is Today's): a `TextClock` cannot tell the phone's date from the city's, and a word written in would be wrong between the two midnights. At the label step (13 sp), in the secondary ink, in the face of the card's date; its touch is the header's. Measured by `AgendaFit` and `WordsFit` (`secondEm`), drawn where it fits whole, else not at all; never on a row or a cell.
- **The clock and the date are a `TextClock`** in a small XML layout, placed in the card with Glance's `AndroidRemoteViews`; `format12Hour`/`format24Hour` set per widget (`RemoteViews.setCharSequence`), and with both set to the same pattern when the reader forced one. It is drawn by the launcher, updated by the system every minute, and costs the app nothing. Its text size and ink are set like the card's other text.
- Inks resolved against the ground the card really has (`widgetInk`, Chiaro's rule, as in Passo), never left to the launcher's day/night resolution.
- **A finish over the ground** (owner, 1 Dec 2026; ADR 0003, decision 16): flat by default, or Glow, Glass or Aurora, per widget and on any background, computed from the card's colour so that every ink keeps 4.6:1 and a calendar's mark 3:1 on the whole gradient (`widgetGround`, `WidgetFinishTest`), painted as a bitmap at a quarter of the card's pixels (`GroundPainter`), the glass's thread at full size along the launcher's corner, carried as its two ends and a stretched sliver of its run. A finish is one picture at every opacity, computed for the inks of the ground at full solidity; a card at no opacity has none.
- An event row: the calendar's mark, the time ("10:00–11:00", or "All day"), the title on one line, ellipsised; the event under way in the strong ink with "ends 11:00"; past events are not on the card at all (the card is the rest of the day).
- Previews: a static `previewLayout`, and generated previews on Android 15+ (`providePreview`) from a sample day, once per version.

### Taps

- Header (the clock and the date): Tempo's Today (the default), the calendar app at today, or the phone's clock app (owner, §15), per widget.
- Event: the event's occurrence in the calendar app (the default, as on Today), or Tempo's Today, per widget.
- "N more today", the rest of the card: Tempo's Today.
- No permission: Tempo, where Today (or the first run) asks for it.
- A door that is not on the phone (no calendar app, no clock app) falls back to Tempo, and the settings screen does not offer it.

### Update strategy (battery-aware)

- **Calendar changed**: the provider's broadcast, else the content-URI-triggered work (§4.5), updates every card and stays until they are drawn; the work arms the next one as it starts.
- **A boundary**: after every render the card arms one `AlarmManager.set(RTC, NextBoundary)` (inexact, **non-wakeup**): if the phone is asleep it is delivered when the phone next wakes, which is when someone can see the card. No `SCHEDULE_EXACT_ALARM`, no `RTC_WAKEUP`.
- **Clock, zone, language**: `TIME_SET`, `TIMEZONE_CHANGED`, `LOCALE_CHANGED`, exempt from the implicit-broadcast limits, received in the manifest.
- **Boot and update**: the system sends the card its update after a boot and after an app update; the alarm and the work are armed again from it.
- **Settings changed** in the app or the card's own screen: an immediate update. From the card's own screen it is the process's work and not the screen's (`SettingsWork`), and the card is repainted once more as the screen closes (ADR 0003, decision 17).
- Nothing else. No periodic work, no polling, no foreground service.

---

## 8. Notifications and system surfaces

- **No notification channel in v1**, and so no `POST_NOTIFICATIONS` (VISION, System surfaces).
- **Launcher shortcuts** (dynamic, `LauncherShortcuts`, named `NewEventShortcut` until step 12.2: a static one names its package, and the debug build's is another): "New event" (rank 0), the `ACTION_INSERT` of §4.7 (owner, §15); and since step 12.2 "Write event" / «Scrivi evento» (rank 1, long label "Write an event in words"), the sheet's own field (`FromTextActivity` with Tempo's action `com.callbackdev.tempo.action.WRITE_EVENT`, an explicit intent: no filter names it, `Door.writing`), with its own icon since step 12.3 (`ic_shortcut_write_event`: the calendar page with a pencil where the plus is, `TempoIcons.Write`, in the shape of `ic_shortcut_new_event`). Published again when either's words are not the app's any more (the reader changed the app's language, review of 30 Oct 2026) or their icons are of an older edition (`LOOK`, kept in each shortcut's extras: the launcher gives an app its shortcuts back without their icons), and left alone otherwise.
- **The field's third door** (steps 12.2 and 12.3; ADR 0007): the same `FromTextActivity`, by the explicit intent above, from the launcher's «Write event» (in a task of its own, as Share's: no affinity, out of the recents) and from a long touch on Today's and the month's new-event button (`NewEventFab`, `:core:designsystem`: Material's button drawn again with `combinedClickable`, the long touch offered to a screen reader as «Write an event» / «Scrivi un evento»). From a page it opens in Tempo's own task, over the page, which it pauses and does not stop: the page's `onNewEventOpened()` is called as it opens, so the event saved from it glows when the sheet goes. The month adds its chosen day (`EXTRA_DAY`, an ISO date; one that is no date opens the field with none), which the sheet's «When?» offers.
- **The two doors a text comes in by** (Phase 11, step 11.5; ADR 0006): `FromTextActivity`, in `:app`, with two intent filters, each `text/plain` with the default category: `ACTION_PROCESS_TEXT`, which puts «Create event» / «Crea evento» in the text selection menu of every app that shows the system's, and `ACTION_SEND`, which puts Tempo in the share sheet for a text (never for a picture or a file). Exported, as a door must be; out of the recents, with no task affinity (never the task of Tempo's own pages) and no picture of itself there (`setRecentsScreenshotEnabled(false)`); its window translucent (`Theme.Tempo.Sheet`), so the sheet stands over the app the text came from. It reads `EXTRA_PROCESS_TEXT`, or `EXTRA_TEXT` with `EXTRA_SUBJECT` (`Door.Handed`; `Door.Written` is the field's, above, since step 12.2); with no text it finishes at once; it gives nothing back to the selection (`RESULT_CANCELED`: Tempo never changes the text selected). The selection menu starts it for a result, so it opens in the caller's task; the share sheet starts it as a new document, a task of its own that the recents do not list. Back, from either, returns to the app the text came from. Nothing of Tempo runs until the reader picks one of the two.
- **Pin request**: onboarding and Settings offer "Add the widget to the home screen" through `AppWidgetManager.requestPinAppWidget`, where the launcher supports it. The first run's widget page shows each card as the reader's day will stand on it, at its default size on the default look (`HomeWidgetPreview`, passed in by `:app`; read by `WidgetModelLoader.loadUnplaced`, which arms nothing; owner, 15 Nov 2026).

---

## 9. Battery rules (non-negotiable)

1. No service, foreground or background. Tempo runs only when a screen of it is visible, when a card is being drawn, or when the calendar changed.
2. No wakelocks of the app's own (WorkManager holds its own while its work runs, as in Chiaro and Passo).
3. No exact alarms, no wake-up alarms, no `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, no periodic workers.
4. Nothing runs on a timer while the screen is off. The minute ticker lives in the page's lifecycle (`repeatOnLifecycle(STARTED)`), the observer in the collector's.
5. The widget's clock is the system's `TextClock`: never a repaint per minute by the app.
6. A phase that touches the refresh ends with a check: `adb shell dumpsys alarm | grep tempo` (one non-wakeup alarm at most), `adb shell dumpsys jobscheduler | grep tempo` (one content-triggered job), `dumpsys batterystats --charged com.callbackdev.tempo`, Doze (`dumpsys deviceidle force-idle`).

---

## 10. Permissions and manifest

| Permission / element | Type | Why |
|---|---|---|
| `READ_CALENDAR` | Runtime | Read the Calendar Provider (Phase 1, declared by `:core:calendar`) |
| `<queries>` for `ACTION_VIEW`/`ACTION_INSERT` on calendar URIs | Manifest | Lets Android 11+ show Tempo the calendar app, to know whether a button can work. Not a permission |
| `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE` | Normal | Brought by WorkManager, which Glance runs its sessions on and the calendar trigger uses, as in Chiaro and Passo. Without `INTERNET` nothing can leave the phone. Tempo's own code uses none of them. Reviewed in Phase 4 against the merged manifest: the same set as Phase 0's, nothing added by the widgets (the boundary alarm is `AlarmManager.set(RTC)`, which needs no permission); kept as WorkManager declares them, as in the sisters |
| `<queries>` for `AlarmClock.ACTION_SHOW_ALARMS` | Manifest | Lets Tempo find the phone's clock app (`ClockApp`, declared by `:core:calendar` since 8.1): Today's alarm line and a card whose time opens it (Phase 4). Not a permission; Tempo opens the app's front door and never sets an alarm |
| `<intent-filter>` for `ACTION_PROCESS_TEXT` and for `ACTION_SEND`, `text/plain`, on `FromTextActivity` | Manifest | The two doors a text comes in by (§8, Phase 11): the activity's two intent filters, not permissions. Tempo is given the one text the reader hands it, and reads no other: no SMS permission, no notification access, no accessibility service. The merged manifest's `<uses-permission>` list is `main`'s (§15, «Step 11.5 built»). Phase 12's third door, the field, adds no filter and no permission: an explicit intent of Tempo's own (§8); the list compared with `main`'s again at step 12.3 (§15, «Step 12.3 built»). The keyboard's microphone is the keyboard's: Tempo asks for no `RECORD_AUDIO` |
| `android:allowBackup="true"` + `dataExtractionRules` | Manifest | The settings file only (§5) |

**Forbidden:** `INTERNET`, `ACCESS_*_LOCATION`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `WRITE_CALENDAR`, `READ_CONTACTS`, `WRITE_CONTACTS`, `HIGH_SAMPLING_RATE_SENSORS`, `BODY_SENSORS*`.

`checkForbiddenPermissions` (build-logic, `ForbiddenPermissionPatterns`) checks every variant's merged manifest, is wired to `check`, and runs in CI and in the release workflow. A library that adds one is removed or patched with `tools:node="remove"`.

---

## 11. Delivery phases

Each phase ends with a merged PR, green CI and its acceptance criteria met. Phases 1 and 4 need **testing on a physical device** with real accounts: an emulator's calendar has no sync and no second calendar app.

**Phases 0 to 6, and after 1.0: closed.** The foundations, the calendar engine, Settings, Today and the first run, the widgets, the guide and the accessibility pass, the 1.0.0 and the 1.0.1 (7 to 10 Oct 2026): their steps and acceptance are in `docs/planning/01-phases-0-8.md`, §11, where the index (`docs/planning/README.md`) finds each phase by its title. Phase 5's one open box, the Baseline Profile, is in §15's Open list.

**Phase 8, the 1.1: closed.** The review of 30 Oct 2026 and the 1.1.0 (30 Oct to 2 Nov 2026): its plan and its steps 8.0 to 8.8 are in `docs/planning/02-phase-8.md`, §11. Its step 8.4 («Join», on hold) and 8.8's battery check are boxes in §15's Open.

**Phases 9 and 10: closed.** The month and the time's door (23 Nov 2026) and Today's two grounds, the graphic review (26 Nov 2026): their plans, their steps 9.1 to 9.6 and 10.1 to 10.6 and their acceptance are in `docs/planning/03-phases-9-10.md`, §11, with the log of their decisions (§15 there). TalkBack on Phase 10's new places, the one check of 10.6 not run, is a box in §15's Open.

**Phase 11: closed.** From a text to an event (3 to 4 Dec 2026, PR #39): its plan, its steps 11.0 to 11.7 and their acceptance are in `docs/planning/04-phase-11.md`, §11, with the log of its decisions (§15 there); ADR 0006 holds what it decided. Its preamble and its rules are where Phase 12's sessions read how a step was worked and what the sheet is.

**Phase 12: closed.** An event written in Tempo (4 Dec 2026, PR #40; ADR 0007): every step below is done. Its plan and its steps stay here until archive 05 takes them with the log of its decisions (State, above).

### Phase 12 — An event written in Tempo (owner, 3 Dec 2026; planned on 4 Dec 2026)

The third door of Phase 11's brainstorm (owner, 3 Dec 2026: "poter inserire un testo a mano o
copiato in precedenza mi sembra una bella aggiunta… un fast insert direttamente da una casella di
testo"). Phase 11's sheet opened empty, with a field at its top and the keyboard up: the reader
writes "cena con Marco venerdì alle 20", or pastes what they copied, and the proposal forms under
the words as they are typed, read by Phase 11's parser, with what the day already holds, the
corrections, the hand-off to the calendar app and «Done» as Phase 11 built them. It opens from a
second launcher shortcut, «Write an event», and from a long touch on the new-event button of Today
and of the month. The decisions and their reasons are in ADR 0007 and in §15, «An event written in
Tempo: the owner's answers» (4 Dec 2026), which also lists what the plan decided beyond the
owner's four answers, for the owner to overturn.

**How a step is worked.** One step is one session's work, on the phase's branch,
`claude/typed-event` (created from `main` by step 12.0, used by every step after it). A session
starts by reading: this preamble and its own step; ADR 0007, then ADR 0006; §15's entry of 4 Dec
2026; the entry «Step 12.N built» of every step before it (what the previous one left, the API as
it stands). The sheet, the parser and their tests as Phase 11 built them are in archive 04
(`docs/planning/04-phase-11.md`): its §15 entries «Step 11.4 built» and «Step 11.5 built» are read
before 12.1 and 12.2, found by their line in `docs/planning/README.md`, never by loading the file
whole. Domain tests are written first, for anything that decides a value of the draft or a
sentence. A step ends with `spotlessApply`, then `test`, `:app:lintDebug` and
`:app:checkForbiddenPermissions` green (each its own Gradle run where the memory notes say so), its
screenshots looked at, its box ticked here with one line ("Built on <date>: … in §15, «Step 12.N
built»"), that §15 entry written (what was built, what was measured, what changed from this plan
and why, what the next step finds), the living sections it touched (§2, §4.8, §5, §8, §10,
CLAUDE.md's module table) changed in place, and one local commit, "Step 12.N: <the step's title>".
No push unless the owner asks.

**The phase's rules** (Phase 11's, which every step keeps, with what a field adds; a step that
cannot keep one is stopped and asked):

- No permission and no dependency: the merged manifest's `<uses-permission>` list is the same as
  `main`'s (compared in 12.3's entry). No new intent filter either: the field's door is an
  explicit intent to the activity Phase 11 exported.
- The text is the reader's: held in memory and in the sheet's saved state, never in DataStore,
  never in a file, never in a log line (debug included), never in an exception's message.
- Never a guessed date (ADR 0006, decision 4). A date the reader touches is not a guess: the
  month's chosen day is offered, never taken.
- Nothing runs until the reader opens a door. The text is read after a pause in the typing
  (`TYPING_PAUSE`, 250 ms: a `delay` inside the reading's own coroutine, cancelled by the next
  keystroke and by the sheet's going; no alarm, no work, no timer that outlives the sheet), and
  the calendar is read only when the draft's date changes, as Phase 11 reads it (§9).
- The clipboard is read on the reader's touch of «Paste» and at no other moment. Whether it holds
  a text is asked of its description (`ClipboardManager.getPrimaryClipDescription()`: its kinds,
  never its content; Android shows no notice for it), only while the field is empty and the sheet
  has the window's focus (Android gives the clipboard to no other app). A clip marked sensitive
  (`ClipDescription.EXTRA_IS_SENSITIVE`: a password a password manager copied) is not offered.
- The last word is the reader's, part by part (owner, 4 Dec 2026, answer 4 as refined by the
  plan's review the same day). A correction of the date, the times or the whole day holds while
  the words of its part still say what they said when it was made; when the reader writes that
  part anew, the words win and the correction goes. The title and the place the reader wrote stay
  theirs whatever the words say. Nothing is ignored in silence: a value corrected is not
  underlined, and words that take over are underlined again.
- The sheet hands over only what it has shown: a reading still waiting for its pause when «Open
  in calendar» is touched is made at once, and if it changes what the event would be, the sheet
  shows the new proposal and opens nothing.
- Every string in English and Italian; dates and times through the locale's patterns
  (`DateTimeText`), never a fixed order. The new-event colour is the scheme's second one, as
  `NewEventButton`'s: the accent stays "now".
- No service: a Quick Settings tile was weighed and is out (a `TileService` is a service;
  CLAUDE.md, «Battery first»). No widget touch either: a card's touches are its doors to the day.

- [x] **12.0 The plan in detail, and the owner's answers** (4 Dec 2026). The four questions
  asked and answered (all four proposals, §15, «An event written in Tempo: the owner's
  answers»); archive 04 made, after PR #39's merge; ADR 0007; VISION (System surfaces, the idea
  moved from the post-1.0 list); this plan, which divides the outline's step 12.1 in two (the
  reading as the reader types, then the field) and so numbers the steps after it one higher.
  Reviewed the same day at the owner's request, and corrected in five points (§15, «Phase 12's
  plan reviewed: five corrections»): the hand-off of a reading still pending, a text given again
  unchanged, the last word part by part, the field's layout under the keyboard, and a check on
  the phone after 12.2.

- [x] **12.1 Reading as the reader types** (`:core:domain`, `:feature:fromtext`'s view model; no
  screen). The sheet draws as before; the view model learns a text that changes.
  Built on 4 Dec 2026: `CorrectedDraft` and `DraftCorrection`, `WrittenText`, the view model's
  field and their tests; what changed from this plan (a class in place of `corrected(…)`, real
  time in the view model's tests) and what 12.2 finds in §15, «Step 12.1 built».
  - **The corrections, kept as what they are** (`:core:domain`, `text/DraftCorrection.kt`). Today
    a correction changes the draft in place (`DraftEdit.withDate`, …), so a new reading of the text
    could only start from nothing. A `DraftCorrection`, sealed: `Title(text)`, `Place(text)`,
    `Date(date, over)`, `Start(time, over)`, `End(time, over)`, `WholeDay(on, over)`,
    `Drop(part, over)`. `over` is what the reading said of that part when the correction was made,
    as read and before any correction (the date read, the start read, the end read, the start read
    for the whole day; null where the text said none of it): the words the correction answered.
    A correction is a value, never a movement: where the sheet's `withStart` carries the end along
    (a start moved on a draft with both), the end it carried is recorded too, as its own
    `End(time, over = the end read)`; so a start applied again never moves an end written after
    it. «Or: Fri 13 Dec» (`choose(index)`) is recorded as `Date(that date, over)`: an index means
    nothing to another reading. What a reading draws in the field is what the draft still says
    (`marks()`): a value the reader set by hand stands nowhere in the text (`Chosen.span` null)
    and so is not underlined, which tells the reader at a glance which words still count.
  - **The rule for a text that changes**: `DraftEdit.corrected(read: DraftEdit, by:
    List<DraftCorrection>): Corrected(draft, kept)`, pure. Each correction, in its order, is
    weighed against the new reading (`read`, as the parser gives it): `Title` and `Place` are
    always applied (the reader's own words for them, whatever the text says now); the others are
    applied while the new reading says of their part what `over` says (the same value, however
    it is written: "alle 20" made "alle ore 20" changes nothing), and otherwise dropped, for good:
    the reader wrote that part anew, and their last word is the words (owner, 4 Dec 2026). Applied
    means set as a value (a start set does not carry the end: `withStart`'s carrying is the
    sheet's gesture, recorded as above, not a rule of the replay). `kept` is the list less what
    was dropped, which the view model keeps for the next reading. A correction of a draft that the
    new text no longer has (two appointments typed, then the second erased) goes with it.
    `Drop(part)` is weighed as the others, but only Phase 11's message offers it (its menu); the
    field has no menu: the reader changes the words. For a text handed over, which never changes,
    every `over` holds and every correction is applied, as today.
  - **The text, measured** (`:core:domain`, `text/WrittenText.kt`): `WrittenText.isMessage(text,
    pasted): Boolean`, true when the text came by «Paste», holds a line break, or is longer than
    `SENTENCE_LENGTH` (100 characters): what is more than a sentence typed, which is when «Attach
    the message» is drawn (owner, 4 Dec 2026, question 3). Under it, a short sentence typed is the
    event's title and times already, and nothing is attached.
  - **The view model** (`FromTextViewModel`): its `Reading` keeps the drafts as read and, beside
    them, each draft's corrections (`List<List<DraftCorrection>>`); the draft on screen is the one
    read with its corrections applied. Every `set…` records a correction in place of changing the
    draft. For a handed text the result is the same as today's, and Phase 11's tests pass
    unchanged but for `leaving`'s new argument (below): that is this refactor's proof. New:
    - `write(day: LocalDate?, order: NumericDateOrder)`, called once by the activity for the
      field's door (as `start` is for the other two): an empty text, the `written` door in the
      state, and `day`, the date the month had chosen (null from the shortcut and from Today).
    - `type(text: String, pasted: Boolean = false)`: the field's text, at each change. **The text
      it already has is no change**: the same text given again (the field's flow emits its text
      anew when the sheet is drawn again, after a rotation, after the process came back) does
      nothing at all, so the reader away in the calendar app is still looked for when they come
      back, and «Done» comes as it should. A text that differs is read after `TYPING_PAUSE` (the
      next call cancels a pending one), off the main thread, as `load` reads; the corrections are
      weighed against it (above); the drafts found saved (`Done`) and the reader away
      (`awaiting`) belong to the old text and go. `pasted` stays true once a paste came, until the
      field is emptied.
    - `leaving()` becomes `suspend fun leaving(shown: FilledEvent): FilledEvent?`. **A reading
      still waiting for its pause is made at once** (the pause cancelled, the reading awaited):
      "alle 20" typed and «Open in calendar» touched 100 ms later must not hand over the "alle 2"
      the sheet was still showing. Then: if the event as it now stands is `shown`, the one the
      sheet drew under the reader's finger, the dates around it are read as now and it is
      returned, and the caller opens it; if the reading changed it (its date, its times, its
      title or its place), null: nothing opens, and the sheet draws the new proposal, which the
      reader confirms with a second touch. The sheet never hands over what it has not shown.
      `FromTextRoute` opens what `leaving` returns, not what it was given.
    - `clear()`: «Write another» (12.2): the text, the corrections and what was saved, gone; the
      door and its `day` stay.
    - The saved state keeps the field's door, its `day`, the text (as now: `KEY_TEXT`, under
      `SAVED_LENGTH`) and `pasted`; the corrections are not kept there, as Phase 11's are not (a
      process put away and brought back reads the text again from nothing: said in the entry).
  - **The state** (`FromTextUiState`): every state gains `written: Written?`, null for a text
    handed over, else `Written(day: LocalDate?, attachable: Boolean)` (`attachable` is
    `WrittenText.isMessage`). An empty field is `NoDate` with an empty text: the sheet draws the
    field and nothing under it. `Proposal.filled` attaches the text only where `attach` is on and,
    for the field, `attachable` too.
  - **Tests first** (`DraftCorrectionTest`, `WrittenTextTest`), each case named for what the reader
    did:
    - the text unchanged: every correction applied, in its order (a start, then an end; an end,
      then a start), as Phase 11's sheet gives today;
    - "alle 20", the start corrected to 20:30, then " da Luca" typed: 20:30 kept (its part says
      20:00 still), the place read;
    - "alle 20", corrected to 20:30, then "alle 20" rewritten "alle 21": 21:00, underlined, the
      correction dropped; and "alle 20" rewritten "alle ore 20": 20:30 kept;
    - "alle 20", corrected to 20:30, then " fino alle 22" typed: 20:30 to 22:00 (the start set
      as a value moves no end);
    - "dalle 20 alle 22", the start moved to 20:30 (the end carried to 22:30, recorded as its
      own), then "alle 22" rewritten "alle 23": 20:30 to 23:00;
    - no time in the text, a time added by the chip (`over` null), then words typed with no time:
      kept; then "alle 21" typed: the words win;
    - the whole day set over a timed text, then the time rewritten: timed again, at the new time;
    - a date picked among the alternatives, then the text's date rewritten: the new date, its own
      alternatives;
    - the title and the place corrected, then the words that made them rewritten: the reader's
      title and place kept;
    - a correction for the second draft when the text loses it;
    - `WrittenText`: the measure at 100 and 101 characters, with a line break, with a paste.

    `FromTextViewModelTest`, in virtual time (`runTest`, `advanceTimeBy`): nothing read before the
    pause, one read after a burst of keystrokes; "cena con Marco venerdì alle 20" typed a word at
    a time gives the dinner, Friday, 20:00; the cases above through `type` and the `set…`
    functions; an empty field, then "domani" (a date, all day); the field emptied: `NoDate`,
    empty, `pasted` false; the calendar read once for a date that stays the same through many
    keystrokes (a counting fake source); `clear()`; the door, the day, the text and `pasted` back
    from the saved state. **The two hazards the review found**: "alle 2" read, "alle 20" typed and
    `leaving` called before the pause: null, nothing handed over, the state showing 20:00, and a
    second `leaving` returning the 20:00 event; `leaving` with the event shown and no reading
    pending: that event. And the event handed over, the same text given again by `type` (the
    rotation's emit) while the reader is away, the event added to the fake source, `reread`:
    `Done`. Every Phase 11 test of the view model green, changed only where it calls `leaving`.

- [x] **12.2 The field in the sheet** (`:feature:fromtext`, `:core:designsystem`; in `:app`, the
  door and the shortcut the check on the phone needs, last bullet).
  Built on 4 Dec 2026: the field with its underlines, «Paste», the written proposal's order, «Write
  another», the activity's door and «Write event»; what changed from this plan (no fallback needed
  for the marks, no `imePadding`, the place's field in place of «Add a place») and what 12.3 finds
  in §15, «Step 12.2 built». The owner's check on the phone is next, before 12.3.
  - **The field**: Material 3's `OutlinedTextField` on a `TextFieldState` (the state-based field of
    the Compose in the catalog, foundation 1.12), at the sheet's top under the header «Write an
    event», two lines high to start and growing to five, then scrolling inside itself (a sentence
    takes one or two; the room under it is the proposal's, below);
    `bodyLarge`; sentences capitalised; the keyboard's action «Done» closes the keyboard, so the
    proposal shows whole (never opens the calendar app: a key pressed by mistake hands nothing
    over). Focused as the sheet comes up, the keyboard with it (`FocusRequester` and the
    `SoftwareKeyboardController` once the sheet has settled). The field's text is the field's
    own (`rememberTextFieldState`, kept across a rotation), sent to `type` as it changes
    (`snapshotFlow`); what the view model reads is never written back into the field, so the
    cursor and the keyboard's composition are never disturbed.
  - **The underlines in the field**: what was read, underlined as Phase 11's message is (the scheme's
    second colour, `FontWeight.Medium`, `TextDecoration.Underline`), drawn by an
    `OutputTransformation` (`TextFieldBuffer.addStyle`, which styles and changes no character).
    The spans belong to the text that was read: a mark is drawn only where the field's text, up to
    the mark's end, is still that text, so typing at the end keeps the earlier marks and an edit
    before a mark hides it until the next reading. The word the keyboard is still composing (the
    state's composition range) is not underlined by Tempo: the keyboard draws its own line there,
    and two lines on one word read as a fault. No menu on a mark: a touch in the field puts the
    cursor there, as in every field. **Built first in the step, and pinned by a test before the
    rest**: the transformation reads the marks from snapshot state, and the field must draw them
    again when a reading changes them under a text that did not change (the pause ends after the
    last keystroke). If foundation 1.12 does not run the transformation again on that read, the
    marks go into the transformation's own state keyed by the text, and the entry says which.
  - **Under the empty field**: the example as its placeholder, «Cena con Marco venerdì alle 20» /
    "Dinner with Marco Friday at 8pm"; one quiet line, «Tempo reads the day, the time and the
    place. Nothing is kept.» / «Tempo legge il giorno, l'ora e il luogo. Non conserva nulla.»;
    and «Paste» / «Incolla» (an `AssistChip` with a new `TempoIcons.Paste`, the clipboard drawn in
    the icons' stroke), drawn only when the clipboard's description says it holds text (rules
    above), followed while the sheet is up (`addPrimaryClipChangedListener`, added on resume and
    removed on pause). Its touch reads the clip (`coerceToText`), puts it in the field with the
    cursor at its end, and calls `type(text, pasted = true)`; the keyboard stays.
  - **Under words with no date yet** (`NoDate` with a text, `written`): the title read, quiet, and
    «When? Write it, or choose:» / «Quando? Scrivilo, o scegli:» with Phase 11's buttons as
    `FilledTonalButton`s: «Today», «Tomorrow», the month's day where it is neither («Thu 10 Dec»,
    `DateTimeText`'s short date; its screen reader label the full date) and «Choose a date» (the
    picker opening on the month's day, or on today). Each is a `Date` correction: the words stay
    as the reader wrote them. With a time read and no date, the sentence says it: «At 20:00: which
    day? Write it, or choose:» / «Alle 20:00: che giorno? Scrivilo, o scegli:». Never Phase 11's
    «I couldn't find a date in this text.» under a field being written: it is not finished.
  - **Under a date, in the order a reader with the keyboard up needs it.** With the keyboard up, a
    phone leaves the sheet about 350 to 400 dp; Phase 11's order (the title field first, then the
    chips, all day, the place, and the day's sentence last) would put the day's sentence, the
    reason to write here rather than in the calendar app, under the keyboard, and set a second
    text field right under the one being typed in. For a written text the proposal is ordered:
    1. the date and the times as chips, with «Or: …» (Phase 11's `DateAndTimes` row, without its
       switch);
    2. the day's sentence and the notes (Phase 11's `Day`);
    3. then, under them, what is changed less often: the title field (filled with the title read,
       labelled «Title»), «All day», the place, «Attach the message» where `written.attachable`.

    Header, field, chips, sentence and foot fit the room the keyboard leaves on a phone; the rest
    is a scroll away, and the keyboard's «Done» shows it whole. No «From the message» block: the
    field is the message, underlined in place. A text handed over keeps Phase 11's order: the
    reader there reads the message, and has no keyboard up. The foot, «Cancel» and «Open in
    calendar», stays above the keyboard (`imePadding` on the sheet's content).
  - **How it forms**: the proposal grows under the field (`animateContentSize` with the theme's
    springs, its parts fading in with `TempoMotion.effects`; a plain fade under reduced motion),
    never a jump; the sheet stays expanded (`skipPartiallyExpanded`, as now) and is never taller
    than the window less the keyboard.
  - **«Done» for the field**: Phase 11's, with «Write another» / «Scrivine un altro» (a
    `TextButton` beside «Done»; `clear()`, the field focused again, the keyboard up): several
    events written one after another without leaving the sheet.
  - **What a screen reader hears**: the field labelled «The event, in your words» / «L'evento, a
    parole tue» (the words of the guide's chapter, 12.4); the day's sentence keeps its polite live
    region, so a blind reader hears "That day is free." once the date is understood, after their
    own typing echo; no other live region while typing (the chips would chatter at each pause).
  - **Tests** (`FromTextScreenTest`, from states, the field's added to Phase 11's): the empty field
    with and without «Paste»; the field with marks, and a mark hidden for a text edited before it;
    the marks drawn again when the state's marks change and the text does not; the composing word
    not underlined; `NoDate` written, with the month's day and without it, with a time and
    without; the proposal written, short (no switch) and long (the switch), in its order; «Done»
    with «Write another»; `assertAccessible()`, `walkPage()` at twice the text size, on an open
    foldable and on a phone on its side; the screenshots in both themes, looked at. **The room
    under the keyboard**: the sheet drawn in a window 411 dp wide and 400 dp high (a phone's
    height less its keyboard; Robolectric draws no keyboard, so the window stands for it), "Cena
    con Marco venerdì alle 20" in the field and a day with an event that evening: the field, the
    chips, the day's sentence and «Open in calendar» on screen with nothing scrolled; the same at
    360 dp wide. A Robolectric test of «Paste» with a `ClipboardManager` holding a text, an empty
    one, and a sensitive one. `ContrastTest` gains nothing if the underline's pairing is Phase
    11's (it is the same ink on the same ground).
  - **The field on the phone, before the doors** (owner, 4 Dec 2026, the plan's review). How a
    `ModalBottomSheet` lives with the keyboard (the sheet's height as the keyboard rises, the foot
    above it, no jump as the proposal grows) is what no test here can see, and the riskiest part
    of the phase. So the field must be reachable on the phone at 12.2's end, and the owner's phone
    is on no adb: 12.2 brings forward from 12.3 the activity's door (the `WRITE_EVENT` action,
    the `Door`, `write`) and the second launcher shortcut, the shortcut wearing «New event»'s
    icon until 12.3 draws its own; with their tests (`FromTextActivityTest`: the action gives the
    view model `write`, and the sheet opens empty; `HandedTextTest` becomes the `Door`'s; the two
    shortcuts published in both languages, «New event» first, and published once). Then the branch is pushed and the phase's pull
    request opened as a draft, marked not to merge (Android CI builds the APK for a pull request).
    The owner's checks: the keyboard up at once; the field, the chips, the day's sentence and the
    foot in view while typing; the proposal forming without a jump; the underlines following the
    words and none on the word being composed; «Paste»; a correction by a chip, then that part
    rewritten. What they find is corrected before 12.3, in an entry of its own.

- [x] **12.3 The doors** (`:app`, `:feature:today`, `:feature:month`, `:core:designsystem`). The
  activity's door and the second shortcut are built by 12.2 (for the check on the phone); this
  step gives the month its day, the shortcut its icon, and the two pages their long touch.
  Built on 4 Dec 2026: `EXTRA_DAY`, `ic_shortcut_write_event` (published again by its edition),
  the long touch (`NewEventFab`, every screenshot of Today and the month the same to the pixel),
  the glow after the sheet pinned on both pages; what changed from this plan and what 12.4 finds
  in §15, «Step 12.3 built».
  - **The activity** (`FromTextActivity`, as 12.2 leaves it): a third way in, an explicit intent
    with the action `com.callbackdev.tempo.action.WRITE_EVENT` and, from the month, `EXTRA_DAY`
    (an ISO date; 12.3 adds it). `HandedText.of` became the activity's `Door` (`:app`, `shell/`):
    `Handed(text, subject)` or `Written(day)`; an intent that is neither finishes as now.
    `Written` calls `write(day, order)`; the rest (the theme, the recents, the hand-off, «See in
    calendar») is Phase 11's.
  - **The shortcut** (`NewEventShortcut`, renamed `LauncherShortcuts` by 12.2): two dynamic
    shortcuts, «New event» first (rank 0) as now, then «Write event» / «Scrivi evento», long label
    «Write an event in words» / «Scrivi un evento a parole» (rank 1), its intent the activity's
    action. Published again when either's words are not the app's (as now). 12.3 draws its icon,
    `ic_shortcut_write_event`, an adaptive icon in the shape of `ic_shortcut_new_event`'s (the
    launcher's ground, a white glyph, the themed layer the glyph): the calendar page with a pencil
    where the plus is, drawn in `TempoIcons`' stroke as `TempoIcons.Write` and copied into the
    vector as the plus was; looked at in the launcher's masks on the phone (12.5).
  - **The long touch** (Today's and the month's `NewEventButton`): the button keeps its look and its
    touch (the calendar app's new event), and gains a long touch that opens the field: a surface
    drawn as the `FloatingActionButton` it is (its shape, size, colours, elevation and ripple)
    with `combinedClickable(onClick, onLongClick, onLongClickLabel = «Write an event»)`, so the
    phone's haptic answers the long press and a screen reader says "double-tap and hold to write
    an event". `TodayActions.writeEvent: () -> Unit`, `MonthActions.writeEvent: (LocalDate) ->
    Unit` (the chosen day), wired in `TempoRoot` to the activity's intent. Drawn only where the
    button is (a calendar app takes a new event). **The button must not change by a pixel**: before
    the edit, Today's and the month's screenshots that show it are copied aside (the memory notes'
    way: `cleanTestDebugUnitTest`, `--no-build-cache`), and after it they are compared with PIL,
    pressed state aside; any difference is a fault of the new surface, not a new look.
  - **Over Today, the event made is revealed**: the sheet opened from Today stands in Tempo's own
    task, over the page (its window is translucent: Today is paused, not stopped). The page's
    `onNewEventOpened()` is called as the field opens, so when the sheet goes and Today resumes,
    the event saved is found and glows as after the calendar app's own new event (the reveal's
    window starts at that resume, `TodayViewModel.reread`). The same on the month. A test pins
    it: the page's keys taken at the long touch, the event added while away, the glow at the
    resume.
  - **Tests**: `FromTextActivityTest` gains the month's day (the view model told `write` with it,
    an intent with a bad day read as none; 12.2 pinned the door itself and the two shortcuts); `TodayScreenTest` and `MonthScreenTest`: the long touch calls
    `writeEvent` (with the chosen day on the month), the touch still `newEvent`, the long-click
    label there, `assertAccessible()`. `:app:assembleDebug` installable.
  - **Documents**: §8 gains the third door and the second shortcut; §10 says again that no
    permission came (the merged manifest's `<uses-permission>` lines compared with `main`'s and the
    result written in the entry); `docs/device-checks/write-event.md`, in the shape of
    `from-text.md`: 12.5's checks, each with what is expected.

- [x] **12.4 The guide, the README and the changelog.** Built on 4 Dec 2026; what it says and
  what 12.5 finds in §15, «Step 12.4 built».
  - **The guide**: the chapter «From a message» becomes «From a message, or in your words» / «Da
    un messaggio, o a parole tue» (its first half as it is), its second half the field: the
    shortcut and the long touch; what it reads as you write; that a chip's correction holds until
    you write that part anew, and that the title and the place you set stay yours; «Paste», and that Tempo looks at the clipboard only when you touch it; the
    keyboard's microphone, which writes in the field as in any other (the dictation is the
    keyboard's, not Tempo's); that nothing is kept. Its test and screenshots, in both languages.
  - **The README** (no dashes, the house rule): `docs/screenshots/write-event.png` by
    `ReadmeScreenshots` in `:feature:fromtext` (the field with "Dinner with Marco Friday at 8pm"
    underlined and its proposal, on a day with an event that evening, in English), a row in the
    table with its caption, and the privacy paragraph's sentence on what Tempo reads gaining the
    typed text.
  - **The changelog**: `[Unreleased]`, Added, in the shape of the entries there.

- [x] **12.5 On the phone, before the merge** (owner; the APK of the branch from Android CI).
  Run by the owner on 4 Dec 2026 on the APK of `f32b227`, nothing to correct (§15, «Phase 12
  checked on the phone»); the pull request (#40) out of draft for the owner's merge.
  `docs/device-checks/write-event.md`, in short: (1) the second shortcut from the launcher's long
  press, in the phone's mask and with the themed icons, its own icon now; the sheet over the home
  screen, the keyboard up at once, the foot above it (as checked after 12.2, again on the final
  APK). (2) The long touch on Today's and the month's button, the haptic, the touch still the
  calendar app's; from the month on another day, "alle 20" offers that day. (3) Writing in
  Italian and in English, the phone in both: the proposal forming without a jump, the underlines
  following the words; a chip's correction kept while other words are typed, and given up when
  its part is written anew. (3b) "alle 20" typed and «Open in calendar» touched at once: the
  calendar app opens at 20:00, or the sheet shows 20:00 and waits for a second touch; never 14:00.
  The phone turned while in the calendar app's editor, the event saved: «Done» on the way back.
  (4) «Paste» with a text copied, gone with nothing copied, absent for a password copied from a
  password manager; Android's own notice at the paste and at no other moment. (5) The keyboard's
  microphone into the field. (6) A long text pasted: «Attach the message», and the text in the
  event's notes. (7) Saved: «Done», «Write another»; from Today, the event glowing when the sheet
  closes. (8) TalkBack on the field and the long touch (with the Open box, if a way to run it is
  found). Then the pull request, the phase's title, the owner's merge.

### Phase 7 — Google Play (optional, later)

- [ ] As Passo's Phase 9: the same key, the store listing, the data safety form ("no data collected, no data shared").

**For the sisters** (not Tempo's work; written here so their sessions find it): Passo takes Tempo's filled `StatusCard` button (§15, 7 Oct 2026), its first-run and Settings "Add to the home screen" (`requestPinAppWidget`), the picker's generated previews and a Widgets group in Settings; Passo's `FilterChip`s (8 dp) against its own "chips are fully round" rule is its call; Chiaro takes the generated previews. The family decides together whether to adopt Chiaro's segmented groups, and makes the Material 3 Expressive pass when `material3` 1.5 is stable.

---

## 12. Testing strategy

- **Pure Kotlin first.** `AgendaBuilder`, `DaySentence`, `FreeTime`, `NextBoundary`, `AgendaFit` and the colour mark are tested on the JVM with fixed instants and zones, every §4.6 case named in a test.
- **The provider under Robolectric.** A fake provider registered for `com.android.calendar` returns cursors built from fixtures, so `CalendarSource` is tested with the real `ContentResolver` path.
- **Screens from states.** Compose UI tests draw a screen from a state, never from a database, with `assertAccessible()` and `walkPage()` (`:core:testing`), at twice the text size and on an open foldable; their screenshots land in each module's `build/screenshots` and are looked at.
- **The widget's forms.** Glance's test utilities for content; a gallery test that draws every form at the reference grants.
- **On a device**, for what only a device can say: real accounts and sync, the calendar apps' handling of the intents, the launcher's grants, the alarm's delivery.

---

## 13. Working with Claude Code

`CLAUDE.md` holds the operating rules (commands, modules, invariants, design, signing). The workflow, as in the family:

- Work one phase at a time, from its section in §11.
- Write the domain test first for anything that decides a day, a boundary or a fit.
- Tick the boxes as work lands; record every decision and deviation, with its reason, in §15, as a `###` section at the end of its log (and as an ADR in `docs/adr/` when it is architectural). The closed periods of the log are archived, frozen, in `docs/planning/` (How it is made, at the top).
- Run `spotlessApply`, `test`, `:app:lintDebug` and `:app:checkForbiddenPermissions` before pushing.

---

## 14. Risks and mitigations

| Risk | Mitigation |
|---|---|
| All-day events on the wrong day | Read in UTC (§4.2); tests in zones west, east and at UTC |
| A calendar app that ignores an intent | `resolveActivity` before drawing a button; VIEW over EDIT (§4.7); measured in Phase 1 |
| A card that is stale after a change | The content-URI trigger re-enqueued after each run; on return to the app, the observer; measured in Phase 4 |
| A finished event lingering on the card | The non-wakeup alarm at the boundary; the card says times, so a minute's delay never misleads |
| Launchers that grant odd sizes | `SizeMode.Exact` and a form for every grant, no maximum (Passo's ADR 0005) |
| Glance's eleventh-child limit | Events in groups of five, a test that counts children |
| Work-profile calendars invisible | Said in the guide: install Tempo in the work profile too |
| Calendar colours unreadable on a card | Marks only, never text; lightness stepped to 3:1 (§6) |
| OEM calendar providers with gaps (no `DISPLAY_COLOR`, odd `VISIBLE`) | Defensive reading with defaults; tested with columns missing |
| WorkManager's permissions in the merged manifest | Reviewed in Phase 4; the forbidden list guards what matters |

---

## 15. Decisions log and open questions

### Open

What is still to decide or to do, in one place, besides the steps of the phases in §11 (which keep their boxes there): a box opens here, with the reference to the log entry it comes from, and closes here, with the one that closes it. A new question is written here and asked before it is built.

- [ ] **«In words» two rows high: may the words rise beside the dial?** (30 Oct 2026, step 8.3.) The tall card budgets its height as if the dial took the card's whole width, so on the three- and four-by-two the leading side under the date, beside the dial, stays empty (about 65 dp of 161 on the four-by-two at 10:20), and the next events do not fit under the words. The words hang from the bottom; they could rise beside the dial wherever each line beside it is narrower than the room the dial leaves (on the four-by-two at 10:20 about 215 dp: the title and its time beside the dial, the note and the next two events under it, the dial kept at its 73.75 dp, the family's circle since 4 Nov 2026). Options: (a) as now, the rows on three rows and up; (b) the words rise beside the dial, the two-row cards listing the next events where their lines fit beside it. The two-by-two gains nothing either way: beside its 52.75 dp dial (the tall circle since 4 Nov 2026; it was 63) the room is 66 dp, the date's. Asked of the owner; not built.
- [ ] **Baseline Profile, if start-up measures slow** (Phase 5's one open box, carried from archive 01, §11, Phase 5; §1's "Baseline Profiles later"). The log records no measure of start-up; the work opens when one finds it slow.
- [ ] **«Join», on hold** (step 8.4; owner, 30 Oct 2026: "not a priority; I want to weigh it again in the future"). A video call's link on Today's event under way or about to start, opened by a button; nothing of it is built. Its plan, to start from: `docs/planning/02-phase-8.md`, §11, Phase 8, step 8.4.
- [x] **The new icon on the phone** (§15, 9 Nov 2026, «The new icon: the day's page and the clock»): the launcher icon in the phone's own mask, the themed icon, the «New event» shortcut. Done by the owner on 9 Nov 2026 (§15, «The new icon checked on the phone»).
- [x] **The «New event» shortcut as an adaptive icon, on the phone** (§15, 9 Nov 2026, «The «New event» shortcut, an adaptive icon»): long press on the icon, in the phone's own mask and with the themed icons on. Done by the owner on 9 Nov 2026 (§15, «The adaptive shortcut checked on the phone, and Tetto in the family»).
- [x] **Today's review on the phone** (§15, 10 Nov 2026, «Today reviewed: one clock, one "now", one ground»; and 11 Nov 2026, «The dial: a cut arc fades, and the face stays while today has events»): the page in both dresses and both themes, early morning (the face with its ring empty, a long event fading at 12:25), morning and evening (the dial there and gone), the «In words» card early in the day, the day markers on the 12-hour clock, the button's icon over the last rows, TalkBack on the all-day events and the button. Done by the owner (confirmed on 9 Dec 2026; §15, «1.2.0, ready to tag»).
- [x] **Phase 9 on the phone, before the merge** (§11, step 9.6; §15, 23 Nov 2026, «The month, and the time's door»). (1) A touch on Today's time opens the Clock app, on its figures and on the face, morning and evening; off with the switch. (2) The month from Today's button, and back with the gesture, previewed under the finger. (3) The months under a real finger: the grid's height following it between a five-week and a six-week month, the day under it sliding. (4) The marks against the calendar app's own month, with the owner's real calendars: a holiday of several days as one bar, two at once on two lanes, a day of more than three events with its plus. (5) A new event from the button and from a long touch on a date: does the calendar app open on **that date**, at the time proposed (Google Calendar and Samsung Calendar both; §4.7's intent was measured for today's dates only, `docs/device-checks/calendar-intents.md`)? Back in Tempo, the event made is chosen and glows. (6) The way to a far month, and "Today" back. (7) TalkBack on a date ("Thursday 26 November, 3 events"), on the month's name, on the time row. (8) The Tab S8+: the month beside the day. (9) §9.6's `dumpsys alarm` and `dumpsys jobscheduler` unchanged with the month open and closed. Done by the owner on 23 Nov 2026 (§15, «Phase 9 checked on the phone»): "everything works, the new event on a date other than today too". The owner's word is on the whole; (9), which needs adb, rides with 1.1's battery check below.
- [x] **The month button's switch: keep it, or let it go?** (§15, 23 Nov 2026.) `show_calendar_button` was a switch for a button that doubled the touch on the date (owner, 9 Oct 2026). The button is now the month's only door: turned off, the month cannot be reached, and a reader who had it off before the update does not find the month until they turn it on. Options: (a) as built: the switch stays, renamed «Month button», its note saying what it opens; (b) the switch goes, the button always there, the stored choice ignored. Asked of the owner; (a) was built. Answered on 23 Nov 2026: (b), the switch goes (§15, «The month's button has no switch, and nothing is logged to a file»).
- [ ] **1.1's battery check on the phone** (step 8.8's open box; §15, 2 Nov 2026, "1.1.0 released", in archive 02). §9.6's check with «In words» placed: still one non-wakeup alarm of Tempo's at most, about two boundaries an event a day plus the moments events come onto the dial; written in `docs/device-checks/widget-refresh.md`.
- [x] **Phase 10 on the phone and the tablet, before the merge** (§11, step 10.6; §15, 26 Nov 2026, «Today has two grounds: the graphic review»). On the CI's APK of the branch, in both themes and, once, in the Paper dress. (1) Today's two grounds: the hero's against the page (a tone, 1.1:1: is it seen as a ground on the phone's screen, in daylight?), the dial's face on it, the status bar's icons readable over the hero's ground, and, the page scrolled, the strip of that ground left behind the status bar (no test draws a status bar: §15, «Step 10.2 built»). (2) The event under way in the accent, in the light and in the dark: is the dark one too loud? Its bar with a blue calendar and with a red one. (3) The amber button, over the last rows. (4) The days' names at their new size with the owner's real calendar in Italian: no word alone on a line, the chevron in its place. (5) How many events the first screen shows, against 1.1's. (6) The compact bar (§15, «Step 10.3 built»): it comes as the hero's foot goes up under it and goes as the foot comes back, without a jump, and with the status bar's strip over it reads as one ground with no seam (no test draws a status bar); its round foot over the rows passing under it; its time moves with the minute; its two doors open the calendar and the clock, and a touch on it never opens the row under it; on the 12-hour clock ("10:20 am" whole), and at the phone's largest text size, where the date takes two lines. (7) The rows' movement: "earlier" opened and closed, an event made in the calendar app and one deleted with Today open, an event ending. (8) The month away from today: the title whole, the "Today" icon understood at a glance. (9) The launch: no flash between the splash and the page. (10) The Tab S8+ on its side (upright it is 800 dp wide, under the 840 of two panes: one column, and no month on Today): the month under the clock, whole with nothing scrolled in a month of five weeks and scrolling by a row in one of six; a touch on a date opens the month on that date, one on a date of the month beside turns to that month, one on the name opens it on today, and back returns to Today; an event made in the calendar app comes onto the grid as it comes onto the agenda, and after midnight the grid's today moves (§15, «Step 10.4 built»: Today reads the month with the agenda, in two panes only; «Step 10.5 built»). Turned upright and back, the month is there again with its marks. (11) TalkBack on the compact bar, the "Today" icon, the month in the hero's pane. Done by the owner on 26 Nov 2026 (§15, «Phase 10 checked on the phone and the tablet», in archive 03): "everything is fine", on checks 1 to 10; (11) is the box below.
- [x] **The widgets' finishes on the phone** (§15, 1 Dec 2026, «A finish for the widgets' ground»): each finish on «At a glance» four-by-one and «Agenda» four-by-two, on a colour, on Light and Dark and at 60%; the calendars' marks readable at the light corner of Glow and of Glass; the glass's thread following the launcher's corner; the settings' four tiles. After the review of 1 Dec 2026 (§15, «The finishes reviewed: the aurora two lights, and the small things»): the aurora on terracotta, the default, and on green and ochre, told from Glow at a glance; the glass's thread with no seam where its three pieces meet; a card under 50% opacity, the same finish, thinner; the four tiles in one row. Done by the owner on 1 Dec 2026 (§15, «The finishes checked on the phone»).
- [x] **TalkBack on Phase 10's new places** (step 10.6's check 11; §15, 26 Nov 2026, «Phase 10 checked on the phone and the tablet», in archive 03). The compact bar (read before the list, its date and time as the doors they are), the "Today" icon on the month's page, the month in the hero's pane on a tablet on its side ("Wednesday 7 October, today, 8 events"; no date read as chosen). The owner has no way to run TalkBack now. The tests pin the labels, the roles, the touch targets and what a screen reader is offered of a row under the bar (§15, «The review before Phase 10's merge: seven findings», finding 1); what a device adds is the order and how it reads aloud. With them, Phase 11's sheet (step 11.7's check 7: the order, the underlined parts, the switches), which the owner's word on 4 Dec 2026 did not name one by one (archive 04, §15, «Phase 11 checked on the phone»). Phase 12's field and the new-event button's long touch were 12.5's check 8, run by the owner with the rest of the list on 4 Dec 2026 (§15, «Phase 12 checked on the phone»): that part is done; the places above remain. Done by the owner, the places above and Phase 11's sheet with them (confirmed on 9 Dec 2026; §15, «1.2.0, ready to tag»).
- [x] **The month opened the morning after** (§15, 26 Nov 2026, «The review's fixes checked on the phone»; the fix is finding 4 of «The review before Phase 10's merge: seven findings», in archive 03). Open the month from Today's button, go back, leave Tempo in the recents overnight, and the next day open the month again from the button: it opens on the new day's month, that day chosen, and the way-back icon is not shown. No test draws it (`MonthRoute` waits for a state of the clock's day; only the predicate is pinned). Done by the owner (confirmed on 9 Dec 2026; §15, «1.2.0, ready to tag»).
- [x] **A correction follows the appointment, not its place** (§15, 4 Dec 2026, «The review before the merge»). The corrections of a text that names several appointments are kept by each one's place among them (`FromTextViewModel.readField`), so an appointment written before the one corrected moves the correction onto another. Rare in a field written by hand; to weigh with the next work on the sheet: corrections keyed to an appointment's date and time as read, or dropped when the count or the order changes. Done on 4 Dec 2026, both together: by place while the count stays, by date and start when it changes, dropped where none matches (§15, «A correction follows its appointment»).
- [x] **A card's settings reaching the card, on the phone** (§15, 1 Dec 2026, «A card's settings: the process's work, and settled as they close»): a choice, then «Done» at once; a choice, then back; the opacity dragged, then the home gesture; several choices in a row. Each time the card on the home screen is the one the settings showed last, within a few seconds, with no screen off and on. Done by the owner on 1 Dec 2026 (§15, «A card's settings checked on the phone»).
- [x] **Archive 03, at Phase 10's close** (§15, 26 Nov 2026, «Step 10.4 built»). With that entry the log passed the ~80 KB of «How it is made» (82 KB). Not archived in the middle of a phase, whose steps in §11 point to this log's entries by name: the log since 2 Nov 2026 goes to `docs/planning/03-….md`, with Phases 9 and 10, when 10.6 closes, or at the next release if that comes first; then `python3 tools/planning_index.py`. Said to the owner, who may want it sooner. Done on 26 Nov 2026, at the phase's close and before its merge (`docs/planning/03-phases-9-10.md`; its §15, «The review before Phase 10's merge: seven findings», finding 7).
- [x] **The third door: a sentence typed in Tempo** (§15, 3 Dec 2026, «From a text to an event: the owner's answers»; owner: "mi piace ma lasciamo per dopo in una fase successiva"). A field in Tempo where the reader writes "cena con Marco venerdì alle 20", or pastes a text, and gets Phase 11's sheet, read by Phase 11's parser. Moved the same day to §11 as Phase 12, «An event written in Tempo», after Phase 11 (§15, 3 Dec 2026, «Labels in a template, and the third door a phase»): its steps outlined there, written in detail by its step 12.0 at Phase 11's close.
- [x] **An hour from 1 to 6 with its minutes in figures: the afternoon's?** (§15, 3 Dec 2026, «Step 11.1 built»; §4.8, rule 5.) The plan's rule 5 moves to the afternoon a bare hour only ("alle 3" is 15:00, and as built "alle 3 e mezza" 15:30, the minutes said); with its minutes in figures the hour is read as a clock shows it, so "ci vediamo alle 4.30" and "at 3:30" are 04:30 and 03:30, in the night, beside "alle 4" at 16:00. Options: (a) as built, the plan's letter; (b) an hour from 1 to 6 with no leading zero, no "am" and no "del mattino" is the afternoon's with or without minutes ("alle 4.30" 16:30, "3:30" 15:30; "04:30", "4:30 am" and "alle 4.30 del mattino" stay in the morning). Proposed: (b). Messages from a template write the leading zero ("ore 08:30"), people write "alle 4.30" and mean the afternoon, an appointment between one and six at night is rare, and the sheet shows the time to correct either way. Beside it, to weigh and not built: 7 to 12 stay as written, so "cena alle 8" and "dinner at 7" are in the morning; step 11.2's lexicon could say an evening's word ("cena", "dinner", "aperitivo") moves such an hour. Asked of the owner; (a) was built. Answered on 3 Dec 2026: (b), "la tua proposta alla domanda per me va bene"; built the same day (§15, «An hour from 1 to 6 is the afternoon's, with its minutes too»). The hours from 7 to 12 beside an evening's word are step 11.2's to weigh, with its lexicon.
- [x] **An evening's word and the hours from 7 to 11: the evening's?** (§15, 3 Dec 2026, «An hour from 1 to 6 is the afternoon's, with its minutes too», "Left to step 11.2"; «Step 11.2 built»; §4.8, rule 5.) An hour from 7 to 12 is read as written, so "cena alle 8" and "dinner at 7" are 08:00 and 07:00. Step 11.2 brought the lexicon: the draft now knows it is a dinner. Options: (a) as built: as written, the sheet shows 08:00 and the reader corrects it; (b) when the draft's title is an evening's word (cena, aperitivo, dinner), its hour from 7 to 11 is the evening's, with or without its minutes as rule 5 ("cena alle 8" 20:00, "aperitivo alle 7.30" 19:30, "dinner at 7" 19:00), unless the text itself settles it: a zero before the hour ("08:00"), "am", "di mattina", "del mattino"; 12 stays noon, and "pranzo" and "lunch" move nothing (12 and 1 are right already). Proposed: (b). Nobody dines at eight in the morning, the three words leave no doubt about the part of the day, and the sheet shows the time to correct either way; the cost is a time that must remember whether the text settled it, a small change in `Clocks` and `TextEvent`, with its tests. Asked of the owner; (a) was built. Answered on 3 Dec 2026: (b), "Sì, la tua proposta va bene, costruiscila"; built the same day (§15, «An evening's word moves an hour from 7 to 11 to the evening»).
- [x] **Archive 04, at Phase 11's close** (§15, 3 Dec 2026, «Step 11.6 built»). With that entry the log passed the ~80 KB of «How it is made». Not archived in the middle of a phase, whose steps in §11 point to this log's entries by name: at the phase's close, after step 11.7 and the merge, the log since 26 Nov 2026 and Phase 11 go to `docs/planning/04-…`, and `python3 tools/planning_index.py` is run. Done on 4 Dec 2026, after PR #39's merge, by step 12.0 (`docs/planning/04-phase-11.md`; §15, «An event written in Tempo: the owner's answers»).
- [x] **«At a glance»'s date as the card's label, on the phone** (§15, 7 Dec 2026, «The date of «At a glance» stands as the card's label»): the two-by-two beside the family's cards, its date Medium in the strong ink (full white on a colour), read as their labels are; a long date («mercoledì 30 dicembre») that takes the shorter style or two lines, whole; the second clock under it; the four-by-one's date as it was, Regular in the quiet ink. Done by the owner (confirmed on 9 Dec 2026; §15, «1.2.0, ready to tag»).

Reread on 4 Dec 2026, at archive 04: seven boxes open, the question on the two-row «In words» (asked of the owner on 30 Oct 2026), Phase 5's Baseline Profile (carried from archive 01), 8.4's «Join» (on hold) and 1.1's battery check (both carried from archive 02), Today's review of 10 Nov 2026 on the phone, TalkBack on Phase 10's new places (with Phase 11's sheet, added at this reread) and the month opened the morning after (all three carried from archive 03); the boxes closed since keep their line, and the entries they name from 26 Nov 2026 to 4 Dec 2026 are in archive 04 (`docs/planning/04-phase-11.md`). The phases' open steps are in §11: Phase 12, and Phase 7 (optional). No proposal undecided.

---

### Log since 4 Dec 2026, after archive 04

### An event written in Tempo: the owner's answers (owner, 4 Dec 2026; step 12.0)

The owner, the morning after PR #39's merge: "Aggiorna l'ambiente locale del repo e parti con
l'implementazione della fase 12: il punto 12.0. Fai implementazioni premium e di qualità sia per
UI/UX che per codice." The local `main` was 13 commits behind and was brought to `origin/main`;
the branch `claude/from-text`, merged and gone from `origin`, was deleted; `claude/typed-event`,
Phase 12's branch, was made from `main`.

**Archive 04.** The log had reached 97 KB, past «How it is made»'s ~80 KB since step 11.6, and its
box in Open waited for the phase's close and merge. The log from 26 Nov to 4 Dec 2026 and Phase 11
moved to `docs/planning/04-phase-11.md` without changing a line; §11 says where Phase 11 is; the
index was written again; Open was reread. One box changed at the reread: «TalkBack on Phase 10's
new places» gains Phase 11's sheet, step 11.7's check 7, which the owner's word of 4 Dec 2026 did
not name one by one, and Phase 12's field.

**The questions, and the answers.** Step 12.0's three questions were asked with their proposals,
and a fourth that reading the code raised: Phase 11's `FromTextViewModel.read` starts the drafts
again from nothing, which for a message read once loses nothing, and in a field would lose a
correction at the next keystroke. The owner took the four proposals:

1. *Where the field opens*: a second launcher shortcut, «Write event» / «Scrivi evento», beside
   «New event», the sheet over the home screen; and the long touch of the new-event button on
   Today and on the month, its touch staying the calendar app's new event. From the month, a text
   with a time and no date offers the chosen day too, beside today and tomorrow.
2. *The pasted text*: a «Paste» chip, drawn only when the clipboard holds text, which Android
   says from the clip's description without its content and without a notice; the content read
   only on the chip's touch (Android's own notice then says Tempo pasted, as it should); a clip
   marked sensitive, a copied password, never offered.
3. *The attached message*: «Attach the message» drawn only for a text that is more than a
   sentence typed (a line break, or over 100 characters) or came by «Paste»; for "cena con Marco
   venerdì alle 20" the switch is not there and nothing is attached.
4. *A correction while the reader types on*: it stays. What a chip or a picker set holds over the
   words until the reader changes it again; the rest goes on being read as they type, and the
   value corrected is no longer underlined.

**What the plan decided beyond the answers** (each in §11's steps; any of them the owner's to
overturn):

- The outline's step 12.1 is divided in two: 12.1 the reading as the reader types (no screen) and
  12.2 the field; the steps after it are numbered one higher (12.3 the doors, 12.4 the guide, the
  README and the changelog, 12.5 the phone). The reading is where the risk is, and its tests
  should stand before a screen is drawn on it.
- A correction is kept as what it is (`DraftCorrection`, a list per draft) and applied again,
  through `DraftEdit`'s own functions, to each reading of the text: the same rules hold for a
  correction made once and for one replayed, and a text handed over gives exactly what it gives
  today (Phase 11's tests unchanged are 12.1's proof).
- The pause before a reading is 250 ms, the outline's figure: the parser reads each text of
  rule 12's guard in under 1.5 ms (archive 04, «The titles the review had left, corrected»), so
  the pause is for the eye, not the phone (an hour read as "alle 2" while "alle 20" is being
  typed would flicker).
- The underlines are drawn in the field itself, by an `OutputTransformation`: foundation 1.12.1,
  the catalog's, has `TextFieldBuffer.addStyle` (looked up in its jar). A mark is drawn only where
  the field's text up to it is the text it was read in, so a stale span never underlines the
  wrong words. No «Change / Not this» menu in the field: a touch there places the cursor, and the
  reader changes the words.
- The empty field shows an example as its placeholder and one quiet line, «Tempo reads the day,
  the time and the place. Nothing is kept.»: the promise, where the reader is about to type.
- Words with no date yet: «When? Write it, or choose:» with «Today», «Tomorrow», the month's day
  and «Choose a date»; never «I couldn't find a date in this text.», which under a field being
  written would scold an unfinished sentence.
- «Done» gains «Write another», for several events written one after another.
- The keyboard's «Done» closes the keyboard and never hands the event over: one key pressed by
  mistake must not open the calendar app.
- While the reader types, only the day's sentence keeps its polite live region: the chips would
  speak at every pause.
- The long touch is a surface drawn as the floating button it replaces, with `combinedClickable`:
  Material 3's `FloatingActionButton` has no long touch.
- The shortcut's short label is «Write event» / «Scrivi evento» (a launcher may show only the
  short one, which should stay near ten characters), the long one «Write an event in words» /
  «Scrivi un evento a parole»; its icon the calendar page with a pencil where «New event»'s plus is.
- From Today, the sheet stands over the page in Tempo's own task, and the event saved glows on
  Today when the sheet goes, as after the calendar app's own new event. It needs nothing new:
  under a translucent window Today is paused, not stopped, and `TodayViewModel.reread` starts the
  reveal's window at its next resume; 12.3 pins it with a test.
- The guide tells of the keyboard's microphone: dictation into the field is the keyboard's, with
  no permission of Tempo's, and it is the fastest way to write an event.
- Weighed and left out: a Quick Settings tile (a `TileService` is a service, against «Battery
  first»); a widget's touch (a card's touches are its doors to the day); the clipboard read as the
  sheet opens, or pasted by itself; keeping the corrections in the saved state, which Phase 11
  does not do either (a process put away and brought back reads the text again from nothing).

**The documents.** ADR 0007 (the decisions), ADR 0006's «Left out» pointing to it, VISION (System
surfaces gains the field; the idea leaves the post-1.0 list), §11's Phase 12 written in Phase 11's
detail, State.

**What was measured.** Nothing built and no Gradle run: a step of documents. The index is
current (`python tools/planning_index.py --check`).

**What 12.1 finds.** The sheet as Phase 11 left it (archive 04, «Step 11.4 built» and «Step 11.5
built»). `FromTextViewModel`: `start(text, subject, order)` once, `read(…)` in place of the text,
each `set…` changing the draft on screen through `correct { … }`; `Reading(text, drafts, which,
saved)`; `Awaiting` for the way back; the state built by the pure `fromTextState(…)`.
`DraftEdit`: `Chosen(value, span)`, the span null for the reader's own value; `withTitle`,
`withPlace`, `withDate`, `choose(index)`, `withStart`, `withEnd`, `withWholeDay`,
`without(part)`, `marks()`, `times(zone)`, `notes(today, zone)`, `filled(description, zone)`.
`FromTextUiState`: `Proposal`, `NoDate`, `Done`. Nothing of them changed in this step.

### Phase 12's plan reviewed: five corrections (owner, 4 Dec 2026; step 12.0)

The owner, after the entry above: "Fai una review del piano da 12.1 a 12.5 e dimmi se condividi
le implementazioni. Parere onesto e sincero con motivazioni." The review shared the plan's shape
(the reading before the screen, corrections kept as a list, Phase 11's tests as the refactor's
proof, the clipboard's rules, the measure for «Attach») and found two faults the plan would have
built, a hole in the rule of answer 4, a layout the keyboard would have spoiled, and a risk left
to the last step. The owner: "Correggi il piano con tutti i punti da 1 a 5. Anche il 3, cambia
pure la mia decisione se lo ritieni opportuno per migliorare il piano." Corrected in §11, Phase 12
(its rules, 12.1, 12.2, 12.3, 12.4's guide, 12.5's checks), in ADR 0007 (decisions 3 and 4) and
in VISION; the entry above stands as what was answered first.

1. **A reading still pending was handed over stale.** The text is read 250 ms after the last
   keystroke; "alle 20" typed and «Open in calendar» touched at once would have handed over the
   "alle 2" the sheet still showed, 14:00. Now `leaving(shown)` makes a pending reading at once;
   if the event it gives is the one shown, that is handed over; if not, nothing opens and the
   sheet shows the new proposal, which a second touch hands over. Handing over at once what the
   words now say was weighed: quicker, but it would open the calendar app on an event the reader
   never saw on the sheet, and the sheet's promise is that what it shows is what goes.
2. **The same text given again lost the way back.** `type` dropped the event being waited for at
   every call, and the field's flow emits its text anew whenever the sheet is drawn again: the
   phone turned while the reader is in the calendar app's editor would have lost «Done». Now the
   text the view model already has is no change, and a test turns the sheet with the reader away.
3. **The last word, part by part** (the owner's answer 4, refined at their word). As planned, a
   correction held over the words absolutely: the time corrected by a chip to 20:30, then "alle
   20" rewritten "alle 21", and nothing changed, the new words not even underlined, which reads as
   a fault; and a start replayed through `withStart` carried along an end written after it ("alle
   20", corrected to 20:30, then "fino alle 22" typed, gave 22:30). Now a correction of the date,
   the times or the whole day remembers what the words of its part said when it was made (`over`)
   and holds while they still say it, however written; when the reader writes another value
   there, the words win and the correction is dropped. The title and the place the reader wrote
   stay theirs whatever the words: the title read changes with nearly every word typed, so a rule
   on it would drop the reader's title at the next keystroke. Corrections are values, never
   movements: the end a moved start carries is recorded as its own correction. A text handed
   over never changes, so for Phase 11's door nothing changes.
4. **The proposal under the keyboard.** With the keyboard up a phone leaves the sheet about 350
   to 400 dp; Phase 11's order put the title field first and the day's sentence last, under the
   keyboard, with a second text field right under the one being typed in. For a written text
   the order is now the chips, the day's sentence and the notes, then the title field, «All
   day», the place and «Attach»; the field starts two lines high, not three. A test draws the
   sheet in a 400 dp high window (Robolectric draws no keyboard) and asks for the field, the
   chips, the sentence and «Open in calendar» with nothing scrolled. A handed text keeps Phase
   11's order.
5. **The phone sees the field before the doors are built.** How the sheet lives with the keyboard
   is what no test here sees, and the plan left it to 12.5. The owner's phone is on no adb, so
   12.2 brings forward the activity's door and the second shortcut (with «New event»'s icon until
   12.3 draws its own), pushes the branch and opens the phase's pull request as a draft, not to
   merge, for the CI's APK; the owner checks the field, and what they find is corrected before
   12.3.

**The review's smaller points, taken in too.** The field's label is «L'evento, a parole tue», the
guide's words (the plan had «con parole tue»). The word the keyboard is still composing is not
underlined by Tempo (the keyboard underlines it already). The marks must be drawn again when a
reading changes them under an unchanged text: 12.2 builds and pins that first, with a fallback
named. The new-event button rebuilt for its long touch is compared pixel by pixel with the old
one's screenshots. «Paste» stays, as the cheapest piece, and the first to go if the sheet is
crowded. That both new doors are hidden behind a long press (the launcher's icon, the button) was
said to the owner as the cost of drawing nothing new; the guide is their way in.

**What was measured.** Nothing built and no Gradle run: a step of documents.

### Step 12.1 built (owner, 4 Dec 2026)

The owner: "Implementa 12.1". Built on `claude/typed-event`, as §11's step says, with the
review's corrections of the same day.

**What was built.**

- `:core:domain`, `text/DraftCorrection.kt`: `DraftCorrection` (`Title`, `Place`, `Date`,
  `Start`, `End`, `WholeDay`, `Drop`), each with `holds(read)` and `applyTo(draft)`, and
  `CorrectedDraft(read, corrections)`, whose `draft` is the reading with every correction
  applied, whose gestures are `DraftEdit`'s by name, and whose `again(read)` weighs the
  corrections against a new reading (§6). `DraftEdit` gains two internal functions for the replay:
  `startingAt(time)` (the start alone) and `endMovedTo(time)` (the end `withStart` carried, the
  length untouched). `text/WrittenText.kt`: `isMessage(text, pasted)`.
- `:feature:fromtext`: `FromTextViewModel` keeps a `CorrectedDraft` for each appointment; every
  `set…` is a gesture of it. New: `write(day, order)`, `type(text, pasted)`, `clear()`, and
  `leaving(shown): FilledEvent?`; the field's door (`Field`: its day, whether a paste came, the
  numeric order) and its keys in the saved state (`written`, `day`, `pasted`, beside `text` and
  `order`). `FromTextUiState` gains `written: Written?` on every state (`Written(day,
  attachable)`), and `Proposal.filled` attaches the text only where it is a message.
  `FromTextRoute` opens what `leaving` hands back.

**What changed from the plan, and why.**

- **A class, not a function.** The plan named `DraftEdit.corrected(read, by): Corrected(draft,
  kept)`. Built as `CorrectedDraft(read, corrections)`: the reading and its corrections travel
  together, the `over` of each gesture is taken from `read` where the gesture is made (the view
  model no longer needs to know what a part said), and `again` is the plan's rule.
- **Nothing folded.** Every gesture is kept, the title field's keystrokes too. Folding a
  correction into the one before it changes small things (a title typed back to the one read is
  underlined again if folded, not if kept), and the plan's proof is that a text handed over gives
  exactly what the gestures gave. The list grows with the reader's gestures; replaying it costs
  nothing to see.
- **An end with no start to end is no correction.** `withEnd` does nothing on a draft with no
  start, so nothing is recorded: a gesture that changed nothing on screen must not take effect
  later, when the text gains a start.
- **The field emptied forgets its corrections** (the plan said the paste only): an empty field is
  a new event, and a title corrected for the old one must not be the next one's.
- **Real time in the view model's tests.** The suite reads on real threads, its main dispatcher
  `Unconfined` and every test waiting for the state it expects (its own note says why); virtual
  time would not drive the reading's `withContext(Dispatchers.Default)`. The pause is an
  `internal var typingPause`, set by each test as `clock` is: 20 ms where it does not matter,
  300 ms for the burst of keystrokes, an hour where a reading must still be waiting.
- **What `leaving` compares.** The event read at once is the one shown when its title, place,
  begin, end and whole day are; its notes are not compared (where the text goes with it, the
  notes are the text, which has changed by definition), and the event handed over carries the
  text as it now is. With no reading waiting, the event shown is handed over as before.

**What was measured.** `spotlessApply`; then `test` (`:core:domain` 633 tests, `:feature:fromtext`
118, `:app` 34), `:app:lintDebug` and `:app:checkForbiddenPermissions`, each its own run, green.
`FromTextViewModelTest` was run twice more on its own, green both times (it waits on real time).
Every Phase 11 test passes, the only change to them the helper that calls `leaving`.
`DraftCorrectionTest` pins the equivalence over ten gestures and six texts, the 12th of October
read in "10/12" among them. Two of the new tests failed first and were tests' faults, said here
for the next session: "10/12" is also the 12th of October, an alternative (§4.8, rule 2), so the
date cases use days over 12; and a `show(1)` given before a text of two appointments is read is
brought back to 0, so a test waits for the reading before it turns to the second. No screen
changed: no screenshot to look at.

**What 12.2 finds.** The view model's field as above: the sheet calls `write` once (12.2's door,
with `day` null until 12.3 gives the month's), `type(text)` at each change of its field (the
same text again is harmless, so a `snapshotFlow` that emits on every collection is safe), and
`type(text, pasted = true)` from «Paste»; `clear()` for «Write another». The state's `written`
says the sheet is the field's (`written.day` for the month's day button, `written.attachable` for
«Attach the message»); an empty field is `NoDate` with an empty text and `DraftEdit()`. The
sheet draws nothing of the field yet: `FromTextContent` is Phase 11's.

### Step 12.2 built (owner, 4 Dec 2026)

The owner: "implementa 12.2". Built on `claude/typed-event`, after 12.1, as §11's step says. From
here the field exists on the phone: the launcher's long press on Tempo offers «Write event», and
the sheet opens over the home screen on its own field, empty, the keyboard up.

**What was built.**

- `:feature:fromtext`, `FromTextField.kt`: `EventField`, Material 3's `OutlinedTextField` on a
  `TextFieldState` (material3 1.4.0, foundation 1.12.1, the catalog's): labelled «The event, in
  your words» / «L'evento, a parole tue», the example as its placeholder, the promise («Tempo reads
  the day, the time and the place. Nothing is kept.») as its supporting line while it is empty;
  `bodyLarge`, sentences capitalised, two lines high growing to five; the keyboard's «Done» clears
  the focus (the keyboard goes, nothing is handed over); focused with the keyboard as it comes up
  empty. `FieldMarks`, its `OutputTransformation`: `addStyle` only, the scheme's second colour and
  `Medium`, underlined, wherever the field's text up to a mark's end is still the text it was read
  in; over the word the keyboard is composing the colour stays and the underline is left to the
  keyboard. The pure part, `FieldMarks.pieces`, is what the transformation draws.
- `FromTextPaste.kt`: `Clips.offers(description)` (some `text/*`, not `EXTRA_IS_SENSITIVE`),
  `Clips.text` (read on the touch alone), `rememberPasteOffered` (asked only while the field is
  empty and the window has the focus; the listener added on resume, removed on pause), `PasteChip`.
- `FromTextSheet.kt`: the field's text is held in `FromTextContent`, above the proposal and
  «Done», so «Write another» finds it and a rotation keeps it; its changes go to `type` through a
  `snapshotFlow`; «Paste» puts the clip in the field, cursor at its end, and calls
  `type(text, pasted = true)`. `DraftContent` draws, for a written text, the header «Write an
  event» / «Scrivi un evento», the field, then what forms under it (`Forming`: an `AnimatedContent`
  by shape, nothing, the question, the proposal, fading on `TempoMotion.effects` with the height on
  the theme's spring, and `animateContentSize` within a shape; under reduced motion a plain fade
  and the height at once). The proposal in the keyboard's order: the chips (Phase 11's row, its
  switch now `WholeDay` of its own, and no «Add a place»: the place's field is always there
  below), the day's sentence and the notes, then the title field, «All day», the place, «Attach the
  message» where the text is a message. Words with no date: `When`, the title read, quiet, «When?
  Write it, or choose:» or «At 20:00: which day? Write it, or choose:», and «Today», «Tomorrow», the
  month's day where it is neither (said in full to a screen reader) and «Choose a date» (the picker
  on the month's day, or on today). «Done» gains «Write another» / «Scrivine un altro». A handed
  text keeps Phase 11's order, its words and its tests, unchanged.
- `:core:designsystem`: `TempoIcons.Paste`, a clipboard in the icons' stroke.
- `:app`, brought forward from 12.3 for the check on the phone: `shell/Door` in place of
  `HandedText` (`Door.Handed(text, subject)`, `Door.Written(day)`, `ACTION_WRITE_EVENT`); the
  activity gives `Written` to `write(day, order)`; `NewEventShortcut` renamed `LauncherShortcuts`,
  two dynamic shortcuts, «New event» (rank 0) and «Write event» / «Scrivi evento», long «Write an
  event in words» / «Scrivi un evento a parole» (rank 1), on «New event»'s icon until 12.3;
  `publish` returns whether the launcher was told anything. No filter, no permission.
- 8 strings in each language in `:feature:fromtext`, 2 in `:app`. §8 and CLAUDE.md's table say it.

**What changed from the plan, and why.**

- **The marks are read from snapshot state, as the plan hoped**: built first, and pinned by
  `FromTextFieldTest` ("a reading that changes the marks under the same text draws them again"):
  foundation 1.12 runs the output transformation in a derived state, which reads the marks the
  composition updates (`rememberUpdatedState`). The fallback named in the plan was not needed.
- **The composing word keeps its colour.** The plan said it is not underlined by Tempo; it is not,
  but it keeps the read colour and weight, so the word shows as read while the keyboard draws its
  one line under it. A mark the composition crosses is cut in two or three pieces.
- **No `imePadding`.** Material's `ModalBottomSheet` (1.4.0) pads its content by
  `BottomSheetDefaults.windowInsets`, `safeDrawing` on the top and the bottom, which holds the
  keyboard's inset: the foot stands above the keyboard already, and an `imePadding` inside would
  find the inset consumed. Read in the jar, not seen: the phone's check (1) says.
- **The promise is the field's supporting line**, not a line of its own under it: a screen reader
  reads it with the field, and it goes with the first character.
- **No «Add a place» chip for a written text**: the place's field is always drawn, under the title,
  where the keyboard's order puts it. One row of chips fewer, which is what fits the header, the
  field, the chips, the sentence and the foot in 400 dp.
- **«Today» and «Tomorrow» are offered with no time read too**, as the plan's list has them (Phase
  11 offers them only with a time).
- **The "1 of 2" of several appointments is no live region in the field's sheet**: a second
  appointment written would be said over the reader's own typing (the plan's one live region is
  the day's sentence).
- **`Door.Written(day)` has no day yet**: `EXTRA_DAY` is 12.3's, with the month's long touch. An
  app that sent Tempo's action itself would open an empty field and read nothing: no filter names
  it, and the test says none is offered.
- **Tests in a class of their own**, `FromTextFieldTest`, beside `FromTextScreenTest`, which is
  Phase 11's and unchanged; and `FieldMarksTest` for the pure part.
- **The composing word is pinned in the pure part only.** Robolectric's compose tests commit text;
  a composition would need the platform's input connection, which these tests do not drive. The
  phone's check (4) sees it.

**What was measured.** `spotlessApply`; then `test` (1,265 tests, none failing: `:core:domain`
633, `:feature:fromtext` 154, `:app` 41), `:app:lintDebug` and `:app:checkForbiddenPermissions`,
each its own run, green. New: `FieldMarksTest`, 8 (the text as read, typing on at the end, a mark
cut short, an edit before a mark, the composing word, a composition inside a mark, a cursor alone,
nothing read); `FromTextFieldTest`, 28 (the empty field focused, its example and promise; «Paste»
offered and pasting, gone once a character is typed, never for a sensitive clip or a picture; the
marks in the field, kept by typing at the end and hidden by an edit before them, drawn again when a
reading changes them under the same text, gone from a value corrected; the text sent to `type`;
the question with no date, with a time, with the month's day and without it, in Italian; the
proposal in its order, the switch only for a message, the notes only for a message; Italian, dark;
«Done» with «Write another», the field empty and focused after it; twice the text size, an open
foldable, a phone on its side; and the real sheet in a window 411 dp and 360 dp wide by 400 dp
high, the field, the date and time chips, the day's sentence and «Open in calendar» on screen with
nothing scrolled). `:app`: `DoorTest` (was `HandedTextTest`), 12; `LauncherShortcutsTest`, 4 (the
two, in order, in both languages, published once, «Write event»'s intent); `FromTextActivityTest`,
18 (3 new: the action opens the sheet on its field, empty and focused; words typed through the real
activity read and proposed under it; no filter offers the action). Every Phase 11 test unchanged
and green. The screenshots looked at (`write*.png`, and Phase 11's `from-text*.png` as they were).
The manifest is untouched by this step: the merged permissions are compared in 12.3, as planned.

**For the phone, now** (the owner's check before 12.3; the APK of the draft pull request): (1) from
the launcher's long press, «Write event»: the sheet over the home screen, the keyboard up at once,
the foot above it; (2) "Cena con Marco venerdì alle 20" typed: the field, the chips, the day's
sentence and «Open in calendar» in view while typing; the proposal forming without a jump; (3) the
underlines following the words, and none drawn twice on the word being composed; (4) «Paste» with a
text copied, absent with nothing copied and for a password from a password manager; Android's
notice at the paste only; (5) a chip's correction (the time to 20:30), more words typed (kept), then
"alle 20" rewritten "alle 21" (the words win, underlined again); (6) «Open in calendar» at once
after a keystroke: never the time before it; (7) saved: «Done», «Write another», the field empty
and the keyboard up again. What the owner finds is corrected before 12.3, in an entry of its own.

**What 12.3 finds.** `Door.Written(day)` and `FromTextActivity` give `write(day, order)`: 12.3 reads
`EXTRA_DAY` there (an ISO date; a bad one read as none). `LauncherShortcuts` publishes both; 12.3
draws `ic_shortcut_write_event` and sets it on rank 1 (the labels' comparison does not see an icon:
12.3 must make the icon's change publish again, by an id or a version in the comparison). The
sheet's `written.day` already draws the month's day button and opens the picker on it. Nothing of
Today's or the month's button is touched yet.

### Step 12.2 on the phone: nothing to correct (owner, 4 Dec 2026)

The owner installed the APK of the draft pull request (#40) and ran the seven checks of «Step 12.2
built», «For the phone, now»: "ho fatto i test e mi sembra tutto ok". The keyboard, the sheet's
height as it rises, the underlines on the word being composed and «Paste» behave on the phone as
the tests assumed; nothing is corrected before 12.3, which starts from 12.2's code as it is. The
same checks are run again on the final APK (12.5, item 1).

### Step 12.3 built (owner, 4 Dec 2026)

On «Procedi con l'implementazione del punto 12.3», after the owner's check of 12.2 on the phone.

**What was built.** The field's door as the plan has it, with what 12.2 had not done yet:

- **The month's day** (`:app`, `Door`): `EXTRA_DAY`, an ISO date, read into `Door.Written(day)`;
  a string that is no date, or an extra of another kind, opens the field with none.
  `Door.writing(context, day)` builds the explicit intent, for the shortcut and for the pages.
- **The shortcut's icon** (`:core:designsystem`, `:app`): `TempoIcons.Write`, the calendar page
  with a pencil where the plus is (its point at the lower left, centred on the plus's centre,
  drawn in the icons' stroke), copied into `ic_shortcut_write_event_foreground.xml` and its
  adaptive icon in `ic_shortcut_new_event`'s shape (the launcher's ground, the white glyph, the
  glyph as the themed layer). Looked at in a drawing of its own at 48 px before it was written.
- **Published again for an icon** (`LauncherShortcuts`): the launcher gives an app its shortcuts
  back without their icons, so the comparison 12.2 left (the labels alone) could never see one.
  Each shortcut now carries an edition, `LOOK` (2), in its extras; a published one of another
  edition, or of none (12.2's), is published again. Raised by hand with the next drawing.
- **The long touch** (`:core:designsystem`, `:feature:today`, `:feature:month`): `NewEventFab`,
  shared by the two pages in place of each one's `FloatingActionButton`. Material 3 1.4's button
  was read in its bytecode and drawn again part for part (a `Box` with
  `minimumInteractiveComponentSize`, `graphicsLayer` with the 6 dp shadow and the shape,
  `background`, `clip`, a ripple, a 56 dp box inside; 8 dp under a pointer's hover, as Material's
  elevation has it), with `combinedClickable` where it has `clickable`: the haptic is the
  default's, the long touch is offered as «Write an event» / «Scrivi un evento»
  (`agenda_write_event`). `TodayActions.writeEvent: () -> Unit`, `MonthActions.writeEvent:
  (LocalDate) -> Unit` (the chosen day); the routes call the page's `onNewEventOpened()` and then
  `onWriteEvent`, which `TempoRoot` gives `Door.writing`.
- **The glow after the sheet**: from a page the sheet opens in Tempo's task, over the page (a
  start from an activity, without `NEW_TASK`, keeps the caller's task whatever the affinity), so
  the page is paused, not stopped, and its resume when the sheet goes starts the reveal's window.

**What changed from the plan.**

- The surface is not Material's `Surface` with a click of its own (it has no long one) nor a
  `combinedClickable` around Material's button (two clickables, the ripple outside the shape),
  but Material's own modifier chain written out; the tonal elevation is left out, as it tints
  only a ground of the scheme's `surface`, and Material's internal `childSemantics` with it.
- The test that pins the glow drives the real route and view model (`TodayWriteEventTest`,
  `MonthWriteEventTest`): it needed a provider, and the sheet's tests had one of their own, so
  `FakeCalendarProvider` moved from `:feature:fromtext`'s tests into `:core:testing` (with
  `:core:model` beside it), and the three modules read through the same one. `:core:calendar`
  keeps its own, which misses columns and revokes the permission. `:feature:today` and
  `:feature:month` gain `datastore-preferences` as a test dependency, as the sheet's tests have.
- The icon's edition in the extras, above: the plan said "by an id or a version"; a version it
  is.

**What was measured.** Before the buttons were touched, Today's and the month's tests were run
clean (`cleanTestDebugUnitTest`, `--no-build-cache`) and their 59 and 17 screenshots copied aside;
after `NewEventFab`, the same run, and every one of the 76 compared with PIL: identical to the
pixel (`ImageChops.difference(...).getbbox()` none), the button in every one that draws it.
Then `spotlessApply`; `test` (1,235 tests counted from this run's results, by module: `:core:domain`
633, `:feature:fromtext` 154, `:feature:today` 120, `:widget` 105, `:app` 47, `:core:calendar` 42,
`:feature:month` 33, `:core:designsystem` 31, `:feature:settings` 31, `:core:data` 14,
`:feature:onboarding` 14, `:feature:guide` 10, `:core:model` 1; none failing. 12.2's entry says
1,265, a count over the result folders that was not split by module; the two are not compared
here), `:app:lintDebug`, `:app:checkForbiddenPermissions` and `:app:assembleDebug`, green. New:
`TodayScreenTest` and `MonthScreenTest`, one each (the long touch calls `writeEvent`, on the month
with the chosen day, then with another day chosen; a touch is still `newEvent`; the long touch's
label «Write an event»; the role a button; `assertAccessible()`); `TodayWriteEventTest` and
`MonthWriteEventTest`, one each (the real route and view model over `FakeCalendarProvider`: the
long touch, the page paused, the event saved meanwhile, no reveal while paused, the reveal of that
event at the resume, on the month with its date). Today's was seen to fail with the route's
`onNewEventOpened()` taken out, and to pass with it back. `:app`: `DoorTest` 14 (2 new: the
month's day through `Door.writing`, a day that is no date or of another kind),
`LauncherShortcutsTest` 6 (2 new: each its own icon, read from the published shortcut; 12.2's
shortcuts, the same words on the old icon, published again once and then left alone),
`FromTextActivityTest` 20 (2 new: the month's day given to `write`, a bad day read as none).
**The manifest**: the merged debug manifest's `<uses-permission>` are `READ_CALENDAR`,
`ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK` and the
build's `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`: `main`'s six, nothing added; no intent filter
added either (§10).

**What 12.4 finds.** The chapter of the guide is still «From a message» alone; its second half
can name the shortcut «Write event» and the long touch on the plus (`agenda_write_event`'s words
are what TalkBack says), and that from the month the field opens on the chosen day. The README's
picture is `ReadmeScreenshots` in `:feature:fromtext`, which today draws Phase 11's sheet; the
written sheet's states and samples are in `FromTextSample` (`DINNER_WRITTEN`, `drinks`,
`written(...)`). `docs/device-checks/write-event.md` is 12.5's list; the changelog's
`[Unreleased]` has nothing of Phase 12 yet.

### Step 12.3 on the phone (owner, 4 Dec 2026)

The owner installed the APK of the draft pull request (#40) after 12.3's push and ran the four
checks its description listed (the shortcut's own icon in the launcher, the long touch on Today's
and the month's button with the short touch unchanged, the month's day in the proposal, the glow
on Today after saving from the sheet): "Ho fatto tutte le prove". Nothing to correct; 12.4
starts from 12.3's code as it is. The whole list runs again on the final APK (12.5).

### Step 12.4 built (owner, 4 Dec 2026)

On «Procedi con il punto 12.4», after the owner's check of 12.3 on the phone.

**What was built.**

- **The guide** (`:feature:guide`): the chapter «From a message» is «From a message, or in your
  words» / «Da un messaggio, o a parole tue». Its first half is Phase 11's, unchanged; its second
  half is a paragraph with the example ("Dinner with Marco Friday at 8pm" / «Cena con Marco venerdì
  alle 20») and three features: «Where to write it» (the shortcut «Write event», the long touch on
  the + of Today and of the month, the month's day at hand), «As you write» (the underlines, the
  proposal's order, «When?» with today and tomorrow, a chip's correction holding until that part is
  written again, the title and the place set by the reader staying theirs), «Paste, or speak»
  («Paste» only with a text copied, the clipboard looked at only on the touch and Android saying
  so; the keyboard's microphone, the keyboard's dictation, no microphone asked by Tempo). The
  chapter's last feature, «The message stays yours», now names the words written in the field
  among what Tempo reads, and stays last, for both halves. The guide's words "event" in English
  and «impegno» in Italian, as the rest of the guide.
- **The README** (no dashes): `docs/screenshots/write-event.png`, drawn by `ReadmeScreenshots` in
  `:feature:fromtext` (`writeEvent`: "Dinner with Marco Friday at 8pm" underlined, the proposal on
  Friday 4 December with drinks before it, in English, US formats); a row of its own in the table,
  «In your words: the event read as you type it»; the privacy paragraph names the field among what
  Tempo reads.
- **The changelog**: `[Unreleased]`, Added, «An event in your words», first.

**What changed from the plan.** The README's picture is drawn in a window 600 dp high, not the
phone's 852: the sheet and a band of a stand-in home screen above it (a wallpaper in the scheme's
own colours, no launcher's look). At the phone's height half the picture was the scrim over
nothing, the empty space the owner does not want in a README; on the phone the keyboard stands
where the picture ends. The same run drew `from-text.png` and the guide's `guide.png` again: the
same files (`git status` shows no change but the new picture).

**What was measured.** `spotlessApply`; `test` (1,238 tests counted by module, none failing:
`:feature:guide` 12, two new: the field's half in English, each of its lines found and the
chapter `assertAccessible()`, and in Italian; `:feature:fromtext` 155, the new README picture
skipped without `-PupdateScreenshots`), `:app:lintDebug`, `:app:checkForbiddenPermissions`,
green. The guide's screenshots looked at (`guide-written*.png`, `guide-message*.png`, both
languages), and the README's new picture. No code of the app changed but the guide's page.

**What 12.5 finds.** `docs/device-checks/write-event.md`, its eight checks, on the APK of the
branch as it stands after this step (the pull request #40, a draft). Then the pull request's
title and body as the phase's, out of draft, and the owner's merge.

### Phase 12 checked on the phone (owner, 4 Dec 2026; step 12.5)

The owner installed the APK Android CI built for the pull request (#40) at `f32b227`, the branch
as step 12.4 left it, and ran the eight checks of `docs/device-checks/write-event.md`: "Ho fatto
tutte le prove del 12.5, procedi". Nothing reported to correct: the second shortcut with its own
icon, the sheet over the home screen with the keyboard up; the long touch on Today's and the
month's button, the month's day in the proposal; writing in Italian and in English with a chip's
correction kept and then given up (3b, the touch on «Open in calendar» right after a keystroke,
among them); «Paste» and Android's notice; the keyboard's microphone; a long text pasted and
attached; «Done», «Write another» and the glow on Today; TalkBack on the field and the long touch.
The owner's word names the list as a whole, not each check's result, as for Phase 11 (archive
04, «Phase 11 checked on the phone»); what was seen check by check is not written here because it
was not told.

Then, as the plan's last line says: the pull request (#40, «Phase 12: An event written in
Tempo») out of draft, its description the phase's, for the owner's merge. Phase 12's log stays in
`PLANNING.md` until the next archive (at a release, or past ~80 KB: it is about 40 KB now).

### The review before the merge (owner, 4 Dec 2026)

On «Prima che faccio merge fai una review di controllo delle implementazioni fatte in questa PR»:
two readers over the pull request's code (the domain, and the sheet with its doors), each finding
then checked in the code. Six were real; the owner chose the fixes («correggi 2, 3, 4 e 5» and the
first as recommended, the ADR changed where it must); the sixth is in Open.

- **An end set, over a start the words moved** (`DraftCorrection.End`; ADR 0007, decision 3,
  amended). An end the reader set held while the words of the end and the length stayed, whatever
  the words then said of the start: "alle 20" ended at 22:00 with the chip, then written "alle
  23", gave 23:00 to 22:00 of the next day, an event of 23 hours. The three ways out: drop the end
  (the words win, but the reader's word on the length is lost and the calendar app's default
  length comes back), keep the clock time (the fault), or keep the length. Recommended and built:
  the length, which is what the sheet's own gesture does with a start moved on its chip
  (`DraftEdit.withStart`, "what every calendar app does"), so 23:00 to 01:00. `End` remembers
  `from`, the start it was set or carried for: on that start it is applied as before; over another
  one, an end the reader set is the new start plus its length (`lasting`, shared with `withStart`),
  and an end the sheet carried is not applied, as it belonged to the start the reader moved, a
  correction gone with the words. `DraftCorrectionTest`, four cases: an end over a start written
  anew, later and earlier; an end over a start the reader had added; the carried end gone with its
  start; an end then a start moved, over a start written anew. For a text that does not change
  nothing differs (the test over every gesture passes unchanged).
- **A whole page pasted** (`FromTextField.kt`, `FromTextSheet.kt`). The field had no limit, and
  `rememberTextFieldState` saves its text with its history of changes (each paste a whole text
  again: seen in `TextFieldState.Saver`'s bytecode, foundation 1.12.1). The sheet saves its state
  as it goes behind the calendar app, and Android carries it in a transaction of a bounded size:
  a page of a few hundred thousand characters would have closed Tempo with an error at that
  moment. The field now holds at most `FIELD_LENGTH`, the view model's `SAVED_LENGTH` (50,000):
  `InputTransformation.maxLength`, which leaves a keyboard's paste beyond it unmade, and «Paste»
  puts in the clip's beginning. It is saved as its text and cursor alone (`FieldSaver`), no
  history. Two tests in `FromTextFieldTest`.
- **The month's day from another app** (`Door`). `FromTextActivity` is exported (its two doors
  for a text), so any app can write `WRITE_EVENT` with any `EXTRA_DAY`. The review said
  Material's date picker throws for a year outside 1900 to 2100; its bytecode (material3 1.4.0,
  `BaseDatePickerStateImpl`) says otherwise: it opens on today with nothing selected. What does
  fail is the end of time: `+999999999-12-31` has no next day, and a whole day ends there. A day
  outside the month's pages (`MonthPages.FIRST` to `LAST`, which no page of Tempo's leaves) now
  opens the field with none. `DoorTest`.
- **Notes the sheet never offered** (`FromTextViewModel.leaving`). The reading made at once on the
  way out hands its event over when it is the same event, notes aside; but a last keystroke that
  makes the text a message (a new line, the hundred and first character) brings notes the sheet
  had not offered, «Attach the message» being on in the settings. The same event is now the same
  with notes or without (their words may still be the text as it now is). `FromTextViewModelTest`.
- **A file copied** (`Clips`). «Paste» was offered for any `text/*`, `text/uri-list` among them:
  a file copied in a file manager put its `content://` address in the field, or, for a text file,
  the whole file, read by `coerceToText` on the main thread. Offered now for plain and styled text
  alone (`MIMETYPE_TEXT_PLAIN`, `MIMETYPE_TEXT_HTML`), and the words read are the item's text, or
  a styled text's words, never what an address points to. A text file copied that a file manager
  describes as `text/plain` is still offered, and the chip then pastes nothing: rare, and better
  than a file read whole. Two tests in `FromTextFieldTest`.

Judged not to be faults, in the code: an underline kept over a figure still being typed ("alle 2"
becoming "alle 20": the keyboard's composing word carries no underline of Tempo's, and the next
reading draws it again); a reading made on the way out overwriting a newer one (no keystroke
reaches the field while the calendar app opens); the window's name, «Create event», on the field
opened by «Write event» (the selection menu's, and right there too).

Left open, in §15's Open: a correction belongs to the appointment's place among those a text
names, not to the appointment, so a text of several in which one is written before the one
corrected moves the correction onto another. In a field written by hand, rare.

### A correction follows its appointment (owner, 4 Dec 2026)

On «Fai una review delle implementazioni fatte nella ultima PR che è già mergiata in main» and,
on its two findings, «Si sistemali»: a review of PR #40 after its merge, the code read whole and
the suite, spotless, the forbidden permissions and lint run on `main`, all green. Two findings,
both fixed on `claude/review-fixes`.

- **A correction moved onto another appointment** (§15's Open, from «The review before the
  merge»; `reread` in `DraftCorrection.kt`, used by `FromTextViewModel.readField`). The field's
  readings matched the drafts to the last reading's by their place: of two appointments written,
  the first deleted, the one left took the first's corrections (a title and a place hold whatever
  the words say, so they showed) and lost its own, the ones the reader was looking at. Built as
  the Open box proposed, its two ways together: while the text names as many appointments as
  before, each continues the one in its place (the reader is writing within them: a date or a
  time written anew is theirs again, as before); where it names more or fewer, an appointment
  continues the one read with the same date and start, and one that matches none starts with no
  correction, dropped rather than moved. The one on screen follows its appointment. Pure, in
  `:core:domain`: four cases in `DraftCorrectionTest` (the first deleted; one written before the
  one corrected; one matching none; as many as before, a date written anew), and one in
  `FromTextViewModelTest`, which failed on the code before.
- **The styled clip's branch** (`Clips.text`). It read `item.text`, else, for a styled text,
  `coerceToText`. Android 37's `ClipData.Item` refuses an item with styles and no plain text, so
  the second branch was never taken; and `coerceToText` ignores the styled text anyway and reads
  what the item's address points to, which the comment promised never to do. Now the item's text
  alone; `a styled text copied is pasted as its words` passes unchanged.

Then, on «Sì, aggiorna State e pushalo sulla PR #41»: State still said PR #40 waited for the
owner's merge and Phase 12 was in progress. Phase 12 is now under «Closed since 1.1.0, not yet
released», nothing is in progress, and §11 says Phase 12 is closed. Not archived: the log is 46
KB, under «How it is made»'s ~80 KB, and no release has come since 1.1.0; archive 05 comes with
the next one.

On the pull request's first CI run, «Una delle due CI in corso è fallita»: `the words are read
once the typing pauses, and a burst of keystrokes once` (`FromTextViewModelTest`) failed with the
last state missing from its list, `[""]`, though the test had just waited for that state. The
list is filled by a collector resumed on the reading's thread, the test's wait on its own, and
the test read the list before the other thread had added to it: a race in the test, which
PR #40's runs had won. It now waits for the list too before weighing it.

### The date of «At a glance» stands as the card's label (owner, 7 Dec 2026)

On a screenshot of the owner's home screen, the family's four cards side by side («A colpo
d'occhio» two by two among them): «la data si potrebbe scrivere con lo stesso stile di font usato
nella scritta Spesa in Tetto, se sei d'accordo? Sarebbe più omogeneo con gli altri. Inoltre se si
potrebbe scrivere l'iniziale del giorno in maiuscolo sarebbe ancora più omogenea e penso starebbe
meglio graficamente (so che il default per la data breve in italiano è minuscola ma ti chiedo il
parere di questa cosa, dimmi la tua)».

- **On a tall card the date is Medium in the strong ink** (`WordsParts.dateFace`; `WordsFit`'s
  rank table, rank 4). There it stands at the top of the card, where each card of the family writes
  its label in the strong ink (Tetto's «Spesa» in Medium, Chiaro's place since the same day), and Tempo's was the
  one in the quiet ink, Regular: on the home screen it read as a caption, not as the card's label.
  «Agenda» already sets a date with no clock over it so. On a row (the four-by-one, the cell) the
  date keeps Regular in the quiet ink: there it is a fact at the far edge, beside the title, and not
  a label at the top.
- **The second clock under it follows the date's face** (ADR 0003, decision 15: «in the face of the
  card's date»): Medium on a tall card, in the quiet ink, as on «Agenda».
- **The fit measures the date in the face it is drawn in** (`dateEms`, `dateTwoLineEms`,
  `secondEm`): a Medium date is a few percent wider, and where the longest style no longer fits
  the card takes the shorter one, or two lines, as for any date; nothing is cut.
- **The day's initial stays as the locale writes it, «lun 7 dic»: the owner's question, answered
  no.** The date is the system's `TextClock` (ADR 0003, decision 2), so that it turns at midnight
  exactly with no wake of Tempo's: a `TextClock` writes its pattern and cannot change a letter's
  case, and no pattern of the locale's gives a capital. A capital would need a date written by
  Tempo, redrawn at midnight by a non-wakeup inexact alarm (§9), which on a phone asleep comes
  late: past midnight the card would say yesterday, which is worse than a small letter. The
  locale's case is also what Android's own lock screen writes, and Today, where Tempo writes the
  date itself, already capitalises it.

Verified: `:core:domain`'s and `:widget`'s tests, spotless, and the widget gallery looked at
(the tall forms, the long dates, the second clock); the README's widget pictures regenerated and
looked at.

### 1.2.0, ready to tag (owner, 9 Dec 2026)

**Where it comes from.** The owner approved version 1.2.0 and asked for its release commits on a
local branch, `release/v1.2.0` from `main` (`f4e2be8`, after PR #42), with no push, no tag and no
pull request: the push, the pull request's CI, the merge and the tag are the owner's. The same day
the owner confirmed four checks on the phone done, the four boxes of Open below.

**Done.**

1. **1.2.0, a minor version**, by Semantic Versioning, which `CHANGELOG.md` says Tempo follows:
   features added since 1.1.0 (Phases 9 to 12: the month, Today's two grounds and its compact
   bar, the month under the clock on a tablet, an event from a message and in the reader's words,
   the widgets' finishes); nothing taken away but the month button's switch, which the notes say
   («Changed», first entry). `tempo.versionName=1.2.0`; versionCode 10200, derived.
2. **`CHANGELOG.md`**: Unreleased becomes `## [1.2.0] - 2026-12-09`, the day it was readied (to
   change if the tag comes another day), with two lines at its head as 1.1.0's (what it brings;
   it installs over 1.1.0 with the same key), and an empty Unreleased above it. Reread as the
   body of the release page, for somebody arriving there, and changed only where it read wrong:
   - «Added» begins with the month, then the message and then the reader's words: the words'
     entry came first and leaned on the sheet the message's entry introduces, and it said the
     guide's chapter "is now" «From a message, or in your words», a rename inside the release
     itself. The message's entry no longer names a chapter; the words' says the guide's one
     chapter covers both.
   - «In words» is now «At a glance» without "the name of the clock-face widget in all the apps of
     the family", which the release page's reader cannot follow (as 1.1.0 dropped "the same sizes
     the family's other cards use").
   - A blank line between two entries of «Changed», as between the others; "widget's" with the
     straight apostrophe of the rest (the setting's name, «The day’s note», as the app writes it).
   Nothing else: the owner's entries keep their words. No known fault is in the notes.
3. **`README.md`**: Features "For 1.2", and a line for the event written in Tempo's field (the
   introduction and the pictures had it already, from step 12.4); the Roadmap gains Phases 9 to
   12, the 1.2. No dash.
4. **Open: four boxes closed** on the owner's word of today, which names them as done and not
   each check's result (as for Phases 11 and 12): Today's review on the phone (10 and 11 Nov
   2026); TalkBack on Phase 10's new places, with Phase 11's sheet (Phase 12's field was done on 4
   Dec 2026); the month opened the morning after; «At a glance»'s date as the card's label, on
   the phone (7 Dec 2026). Still open: 1.1's battery check on the phone (with Phase 9's check 9,
   which needs adb), the question on the two-row «In words», the Baseline Profile, «Join».
5. **Archive 05**, at the release as «How it is made» says: this entry is the last of the period.
   The log since 4 Dec 2026, this entry with it, and Phase 12 from §11 go to
   `docs/planning/05-phase-12.md`; Open is reread; the index is written again.

**Not done, and why.** No Gradle run and no review of the code: no code changed since `main`,
whose CI ran on every merge; the pull request's CI runs the release's gates again (formatting,
permissions, tests, lint, the APKs). The README's pictures are not redrawn here: the last change
to what they show (7 Dec 2026, «At a glance»'s date) redrew the widgets' own.

**The owner's.** The push and the pull request, its CI green, the merge; the release workflow's
rehearsal on `main` if wanted (Actions, Release, "Run workflow"); the tag `v1.2.0` on `main`.
Then, as at 1.1.0 (`cf12456`), the entry «1.2.0 released» at the head of the new log and State's
"Released" line.
