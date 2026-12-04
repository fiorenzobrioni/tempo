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

- **Released**: 1.1.0 (2 Nov 2026, `v1.1.0`). What came in after is in `CHANGELOG.md`'s `[Unreleased]` section.
- **Closed**: Phases 0 to 6 (the 1.0.0, 10 Oct 2026) and the 1.0.1 after them: their steps, their acceptance and their log are in `docs/planning/01-phases-0-8.md`. Phase 8, the 1.1.0 (30 Oct to 2 Nov 2026): its plan, its steps and the log from 2 Nov 2026 are in `docs/planning/02-phase-8.md`, the entries of its steps 8.0 to 8.7 in archive 01.
- **Closed since 1.1.0, not yet released**: Phase 9, the month and the time's door (23 Nov 2026, PR #35), and Phase 10, Today's two grounds (26 Nov 2026, PR #36, on `claude/today-two-grounds`: built, checked by the owner on the phone and the tablet, reviewed before the merge; the merge is the owner's). Their plans, their steps and the log from 4 to 26 Nov 2026 are in `docs/planning/03-phases-9-10.md`; what they bring is in `CHANGELOG.md`'s `[Unreleased]`.
- **In progress**: Phase 11, from a text to an event (§11; planned on 3 Dec 2026, ADR 0006; on `claude/from-text`; steps 11.0 to 11.7 done, the last the owner's checks on the phone on 4 Dec 2026; PR #39 is ready for the owner's merge, and archive 04 follows it). Planned after it: Phase 12, an event written in Tempo (§11, outlined; detailed by 12.0 at Phase 11's close). Open, in §15: 8.4 («Join», on hold), 1.1's battery check on the phone, Today's review of 10 Nov 2026 on the phone, TalkBack on Phase 10's new places, the month opened the morning after, and two boxes carried from before.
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
- **Launcher shortcut** (dynamic, `NewEventShortcut`: a static one names its package, and the debug build's is another): "New event", the `ACTION_INSERT` of §4.7 (owner, §15). Published again when its words are not the app's any more (the reader changed the app's language, review of 30 Oct 2026).
- **The two doors a text comes in by** (Phase 11, step 11.5; ADR 0006): `FromTextActivity`, in `:app`, with two intent filters, each `text/plain` with the default category: `ACTION_PROCESS_TEXT`, which puts «Create event» / «Crea evento» in the text selection menu of every app that shows the system's, and `ACTION_SEND`, which puts Tempo in the share sheet for a text (never for a picture or a file). Exported, as a door must be; out of the recents, with no task affinity (never the task of Tempo's own pages) and no picture of itself there (`setRecentsScreenshotEnabled(false)`); its window translucent (`Theme.Tempo.Sheet`), so the sheet stands over the app the text came from. It reads `EXTRA_PROCESS_TEXT`, or `EXTRA_TEXT` with `EXTRA_SUBJECT` (`HandedText`); with no text it finishes at once; it gives nothing back to the selection (`RESULT_CANCELED`: Tempo never changes the text selected). The selection menu starts it for a result, so it opens in the caller's task; the share sheet starts it as a new document, a task of its own that the recents do not list. Back, from either, returns to the app the text came from. Nothing of Tempo runs until the reader picks one of the two.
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
| `<intent-filter>` for `ACTION_PROCESS_TEXT` and for `ACTION_SEND`, `text/plain`, on `FromTextActivity` | Manifest | The two doors a text comes in by (§8, Phase 11): the activity's two intent filters, not permissions. Tempo is given the one text the reader hands it, and reads no other: no SMS permission, no notification access, no accessibility service. The merged manifest's `<uses-permission>` list is `main`'s (§15, «Step 11.5 built») |
| `android:allowBackup="true"` + `dataExtractionRules` | Manifest | The settings file only (§5) |

**Forbidden:** `INTERNET`, `ACCESS_*_LOCATION`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `WRITE_CALENDAR`, `READ_CONTACTS`, `WRITE_CONTACTS`, `HIGH_SAMPLING_RATE_SENSORS`, `BODY_SENSORS*`.

`checkForbiddenPermissions` (build-logic, `ForbiddenPermissionPatterns`) checks every variant's merged manifest, is wired to `check`, and runs in CI and in the release workflow. A library that adds one is removed or patched with `tools:node="remove"`.

---

## 11. Delivery phases

Each phase ends with a merged PR, green CI and its acceptance criteria met. Phases 1 and 4 need **testing on a physical device** with real accounts: an emulator's calendar has no sync and no second calendar app.

**Phases 0 to 6, and after 1.0: closed.** The foundations, the calendar engine, Settings, Today and the first run, the widgets, the guide and the accessibility pass, the 1.0.0 and the 1.0.1 (7 to 10 Oct 2026): their steps and acceptance are in `docs/planning/01-phases-0-8.md`, §11, where the index (`docs/planning/README.md`) finds each phase by its title. Phase 5's one open box, the Baseline Profile, is in §15's Open list.

**Phase 8, the 1.1: closed.** The review of 30 Oct 2026 and the 1.1.0 (30 Oct to 2 Nov 2026): its plan and its steps 8.0 to 8.8 are in `docs/planning/02-phase-8.md`, §11. Its step 8.4 («Join», on hold) and 8.8's battery check are boxes in §15's Open.

**Phases 9 and 10: closed.** The month and the time's door (23 Nov 2026) and Today's two grounds, the graphic review (26 Nov 2026): their plans, their steps 9.1 to 9.6 and 10.1 to 10.6 and their acceptance are in `docs/planning/03-phases-9-10.md`, §11, with the log of their decisions (§15 there). TalkBack on Phase 10's new places, the one check of 10.6 not run, is a box in §15's Open.

### Phase 11 — From a text to an event (owner, 3 Dec 2026)

The reader selects a text in any app and picks «Crea evento» / «Create event», or shares it to
Tempo; a sheet over that app proposes the event Tempo read in it, with what the day already holds;
the reader corrects or cancels; the calendar app's editor saves it; back in the sheet, Tempo finds
the event saved and says «Done». The decisions and their reasons are in ADR 0006 and in §15,
«From a text to an event: the owner's answers» (3 Dec 2026), which also says what was weighed and
left out (reading SMS by itself, above all).

**How a step is worked.** One step is one session's work, on one branch for the phase,
`claude/from-text` (created from `main` by step 11.1, used by every step after it). A session
starts by reading: this preamble and its own step; ADR 0006; §15's entry of 3 Dec 2026; the entry
«Step 11.N built» of every step before it (what the previous one left, the API as it stands).
Domain tests are written first, for anything that decides a date, a time or a sentence. A step
ends with `spotlessApply`, then `test`, `:app:lintDebug` and `:app:checkForbiddenPermissions`
green (each its own Gradle run where the memory notes say so), its screenshots looked at, its box
ticked here with one line ("Built on <date>: … in §15, «Step 11.N built»"), that §15 entry written
(what was built, what was measured, what changed from this plan and why, what the next step
finds), the living sections it touched (§2, §4, §5, §8, §10, CLAUDE.md's module table) changed in
place, and one local commit, "Step 11.N: <the step's title>". No push unless the owner asks.

**The phase's rules** (each step keeps them; a step that cannot is stopped and asked):

- No permission and no dependency: the merged manifest's `<uses-permission>` list is the same as
  `main`'s (compared in 11.5's entry). Intent filters only.
- The text is the reader's: held in memory and in the sheet's saved state, never in DataStore,
  never in a file, never in a log line (debug included), never in an exception's message (the
  debug builds' crash page shows messages).
- Never a guessed date (ADR 0006, decision 4): what the parser is not sure of is shown and asked.
- Nothing runs until the reader picks a door; the sheet observes the calendar only while visible
  (§9). No timer: nothing on the sheet disappears by itself.
- Every string in English and Italian; dates and times through the locale's patterns
  (`DateTimeText`), never a fixed order. The new-event colour is the scheme's second one, as
  `NewEventButton`'s: the accent stays "now".

- [x] **11.0 The decisions** (3 Dec 2026). ADR 0006; VISION (System surfaces, Key decisions, Out
  of scope, Possible post-1.0 ideas); this plan; §15's entry; the third door (a typed sentence) a
  box in Open.

- [x] **11.1 Reading dates and times** (`:core:model`, `:core:domain`; no Android, no screen).
  Built on 3 Dec 2026: the model, the reader and its tests; the rules as built are §4.8, what
  changed from this plan and what 11.2 finds in §15, «Step 11.1 built». Rule 5 below changed the
  same day, by the owner's answer: §15, «An hour from 1 to 6 is the afternoon's, with its minutes
  too».
  - **The model** (`:core:model`, `TextDraft.kt`; the shape is the plan's, a better one found while
    building is written in the entry): `TextSpan(start, end)`, character offsets into the text as
    received, end exclusive; `Found<T>(value, span)`; `EventDraft(date: Found<LocalDate>?, start:
    Found<LocalTime>?, end: Found<LocalTime>?, length: Duration?, dateAlternatives:
    List<Found<LocalDate>>, notes: Set<DraftNote>, title: Found<String>?, place: Found<String>?)`
    (`title` and `place` stay null until 11.2; all day = a date and no start); `DraftNote`, a
    sealed type: `NoDate`, `NoTime`, `TimeWithoutDate`, `VagueTime(span)`, `WeekdayMismatch(said:
    DayOfWeek)`, `Past`, `SkippedByClocks` (a time the clocks skip that night), `Cut` (the text
    was longer than the cap); `TextReading(drafts: List<EventDraft>)`.
  - **The reader** (`:core:domain`, package `text`): `TextDates` finds every date and time with its
    span; `TextEvent.read(text: String, subject: String?, today: LocalDate, zone: ZoneId, order:
    NumericDateOrder): TextReading`, pure, with every input explicit (no `Locale`, no clock
    inside). `NumericDateOrder` is `DayMonth` or `MonthDay`; 11.5 derives it from the phone's
    locale (`DateFormat.getBestDateTimePattern(locale, "dM")` putting the month first). In this
    step `read` gives at most one draft and ignores `subject`.
  - **What it reads**, in Italian and English always, whatever the phone's language (an Italian
    message on a phone in English is read), case and accents ignored:
    - dates: `12/12`, `12/12/2026`, `12-12-26`, `12.12.2026`, `2026-12-12`; "12 dicembre", "12 dic",
      "12 dicembre 2026", "giovedì 12 dicembre", "gio 12/12", "il 12"; "December 12", "Dec 12th",
      "12th December", "Thursday, December 12"; "oggi", "domani", "dopodomani", "stasera",
      "stamattina", "today", "tomorrow", "tonight", "this evening"; a weekday alone ("giovedì",
      "lunedì prossimo", "on Monday", "next Monday"); "tra/fra 3 giorni", "tra una settimana", "in
      3 days", "in two weeks";
    - times: `10:30`, `10.30`, `10,30`, `ore 9`, "alle 9", "alle ore 9", "alle 9 e mezza", "alle 9 e
      un quarto", "alle 10 meno un quarto", "alle 3 del pomeriggio", "alle 9 di sera", "a
      mezzogiorno", "mezzanotte"; `3pm`, `3:30 pm`, "at 3", "noon", "midnight"; ranges "dalle 15
      alle 16", "15-16", "tra le 9 e le 13", "from 3 to 4pm", "3-4pm"; a length: "durata 30
      minuti", "per un'ora", "for 45 minutes", "1 hour".
  - **Its rules** (written in a new §4.8, «Reading a text», as built: the living specification of
    the parser, beside §4.6's edge cases):
    1. No year: this year if the date is no more than 30 days behind today (then `Past`: a receipt
       or a reminder of something gone, never moved a year ahead), otherwise next year. A year
       given is kept, and a date before today with it is `Past`.
    2. Numbers: `d/m` unless `order` is `MonthDay`; when both readings are valid dates, the other
       one is the first alternative. One over 12 decides. An impossible date (31/11, 29/02 in a
       year without it) is not a date.
    3. A weekday alone: the first one after today; when today is that weekday, today is an
       alternative. A weekday with a date that disagrees: the date first, `WeekdayMismatch`, the
       nearest date with that weekday an alternative.
    4. Several dates: one after a date label (rule 13) beats every other; then one followed by a
       time beats one alone; one after a deadline's words
       ("entro", "disdetta", "disdire", "annullare", "scadenza", "by", "cancel", "before",
       "deadline") gives way to any other; otherwise the earliest from today on. Up to three others
       are alternatives.
    5. A bare hour 1 to 6 ("alle 3"; no minutes, no leading zero, no am/pm, no "del mattino") is
       the afternoon's; 7 to 12 is as written. "di/del pomeriggio", "di sera", "pm" add 12 to a
       morning hour.
    6. A range sets `end`; a length sets `length`; neither leaves both null (the door adds an hour,
       `CalendarIntents.NEW_EVENT_LENGTH`). A length needs its word ("durata", "dura", "per",
       "for", "lasting", "length"): "20 minuti di anticipo", "15 minuti prima", "arrive 10
       minutes early", "48h before" are never a length, nor a time.
    7. Vague words ("mattina", "mattinata", "pomeriggio", "sera", "in giornata", "morning",
       "afternoon", "evening") are never an hour: `VagueTime` with their span. "stasera" and
       "tonight" give today's date and `VagueTime` unless a time comes with them.
    8. A date and no time: all day, `NoTime`. A time and no date: `TimeWithoutDate` (the sheet asks
       today or tomorrow). Neither: `NoDate`.
    9. A time the clocks skip on that date in `zone` (the spring night): `SkippedByClocks`.
    10. Not dates, not times: a number after "n.", "nr", "n°", "numero", "prot", "pratica",
        "codice", "code", "#", "ref"; a phone number (seven digits or more, their groups split by
        spaces, dots, dashes or slashes: "800.123.123", "02-1234567", "+39 333 123 4567"); an
        amount ("12,50 €", "€ 12", "$12.50"); four digits alone ("1030"); an hour over 23 with
        "h" or "ore" ("48h", "72 ore"); anything after a «not a date» label to the end of its
        line (rule 13). A run of digits and separators is read whole or not at all, never a
        piece of it ("800.123.123" holds no "23.12").
    11. The text is read up to 4,000 characters (`Cut` past them). Unicode is normalized before
        reading (NFC, non-breaking and thin spaces, typographic apostrophes as in "l’11", the
        emoji variation selector U+FE0F, the chat apps' markup around words: `*bold*`,
        `_italic_`, `~struck~`, three backticks), links and email addresses are set aside before
        any date is looked for (a link's "/2027/04/19/" is not a date), and every span points
        back into the text as received.
    12. No regular expression with nested quantifiers over unbounded input: a test reads 4,000
        characters of mixed words and figures well under 100 ms on the JVM, a guard against
        backtracking, not a benchmark.
    13. **Labels.** Messages written from a template put a marker before a value: an emoji or a
        word with a colon. A table (`TextLabels`, both languages, small and general: no
        sender's template in it) gives each marker a role. Date: 📅 🗓 📆, "Data:", "Giorno:",
        "Quando:", "Date:", "When:". Time: ⏰ ⌚ ⏱ ⏲ and the clock faces 🕐 to 🕧 (never read
        as the hour they draw), "Ora:", "Orario:", "Alle ore:", "Time:". Place: 📍 📌 🏥 🏢 🏠,
        "Luogo:", "Dove:", "Sede:", "Indirizzo:", "Presso:", "Location:", "Where:", "Address:",
        "Venue:". Not a date: 📞 ☎ 📱 📲 🆔 💶 💳, "Tel", "Tel.", "Telefono", "Cell", "Numero
        verde", "Phone", "Codice", "Code", "Importo", "Amount". A label never makes a value: what
        follows it (on its line, up to the next label) must still read as its role says, or the
        label is nothing (an emoji as decoration, "🎉 ci vediamo sabato!", changes nothing). A
        value after its label wins over the same kind of value found without one (rule 4 for
        dates); the place's is 11.2's; a «not a date» label silences its line (rule 10). An
        unknown emoji is a space.
  - **Tests** (`TextDatesTest`, `TextEventTest`): every form and every rule above, in both
    languages, each span checked by its substring; today on 31 Dec reading "2 gennaio"; today on
    3 Dec reading "il 2/12" (`Past`, this year); 29/02 in 2027 and in 2028; Europe/Rome's spring
    and autumn nights; `MonthDay` and `DayMonth` on "3/4" and "13/4". And the **corpus**, a list
    of cases in the test source (text, today, expected), so a failure names its case; invented
    messages in the real shapes, no real person's or clinic's name: a public health booking ("Gentile
    assistito, si conferma la prenotazione della prestazione VISITA CARDIOLOGICA per il giorno
    12/12/2026 alle ore 10:30 presso Poliambulatorio San Luca, Via Roma 3. Per disdire entro
    48 ore…"), a dentist's reminder, a hairdresser's, a car service ("tagliando"), a restaurant's
    booking, a school meeting, a courier's window ("tra le 9 e le 13"), a friend on WhatsApp ("ci
    vediamo giovedì alle 8 da Marco"), a UK surgery ("Your appointment is on Thu 12 Dec at
    10:30"), a US dentist ("12/5 at 3pm"), a meeting email; and three with no appointment: a
    one-time code ("Il tuo codice è 482913, valido 10 minuti"), a bank's movement, an offer with
    no date. Three more for the labels (rule 13), each a template of its own and none copied from
    a real message: a booking confirmation with emoji labels on their own lines (date and time on
    one line, the place on the next starting with "via …", a «not a date» line with two toll-free
    numbers written with dots, "*20 minuti*" of early arrival in bold, a link, a booking number);
    a courier's or a workshop's with word labels ("Data: … / Orario: dalle … alle … / Indirizzo:
    …"), in English for one and Italian for the other; and a chat message with decorative emoji
    only, which reads as if they were not there. 11.2 adds the title and place columns to the
    same cases.

- [x] **11.2 Reading the title, the place, and more than one appointment** (`:core:domain`).
  Built on 3 Dec 2026: the lexicon, the places, the titles, a draft for each appointment and their
  tests; the rules as built are §4.8's 14 to 16, what changed from this plan, what it does not
  read and what 11.3 finds in §15, «Step 11.2 built». Its one question was answered the same day:
  §15, «An evening's word moves an hour from 7 to 11 to the evening».
  - **The title.** A lexicon of appointments, both languages, with what follows them (an adjective
    or "di/del/della …", up to three words): visita, controllo, esame, ecografia, prelievo,
    analisi, vaccinazione, terapia, colloquio, riunione, incontro, lezione, udienza, cena, pranzo,
    aperitivo, tagliando, revisione, consegna, ritiro; appointment, visit, check-up, exam, scan,
    test, meeting, interview, class, hearing, dinner, lunch, delivery, pickup, service. People by
    their trade (dentista, medico, oculista, pediatra, parrucchiere, barbiere, estetista,
    veterinario, commercialista, notaio, avvocato; dentist, doctor, GP, hairdresser, vet,
    accountant, lawyer) give the title themselves; "appuntamento dal/con X", "appointment with X"
    gives "X". Words in capitals ("VISITA CARDIOLOGICA") come out as a sentence ("Visita
    cardiologica"); the first letter is a capital. The formulas are skipped ("Gentile …", "Le
    ricordiamo", "Si ricorda", "Promemoria", "Reminder", "Dear …", "This is a reminder").
    Nothing in the lexicon: a **weak word** (prenotazione, appuntamento, booking, reservation,
    appointment, alone) with **the place of care or business** that sent it: "presso X", or a
    line of the text (the signature at its foot, as a rule) holding Ospedale, Clinica, Casa di
    cura, Poliambulatorio, Centro medico, Studio, Laboratorio, ASL, ASST, ATS, AUSL, Farmacia,
    Officina, Salone, Hospital, Clinic, Surgery, Practice, Centre, Center, Garage. Then the title
    is "Appuntamento · X" ("Appointment · X" when the words read were English): what the message
    does not say (which visit) is not invented. Neither: the email's `subject` when there is
    one, else the first sentence
    without the date, the time and the place, cut at a word under 60 characters. Always a title,
    found or made, so the field is never empty (an empty text has none, and 11.5 never opens).
  - **The place.** "presso …", "c/o …", "in/a via, viale, piazza, corso, largo, vicolo, strada,
    località …" with the number after it, "at … Street/St/Road/Rd/Avenue/Ave/Lane/Square", "at
    the …" when a capital follows; a street word at the start of a line with the number after it
    ("via Roma 3, Milano"); and, after a place label (11.1, rule 13), the rest of its line
    whatever it says ("📍 Ospedale San Luca", "Indirizzo: Corte dei Miracoli"), the label's
    place beating any other. It ends at a full stop, a new line, a date, a time or the next
    label, and under 80 characters; a comma does not end it ("via Roma 3, Milano"). None found:
    none (never the name of a sender or a city alone). What follows a place on other lines
    ("Accettazione: Palazzina B, piano 0") is not read into it: it travels with the text.
  - **More than one appointment.** Two or more dates, each with its own time and its own word from
    the lexicon nearby ("prima visita il 5/1 alle 9, controllo il 12/1 alle 9"): one draft each,
    in the text's order, up to five. A date with no lexicon word of its own stays an alternative
    of the draft before it (rule 4 of 11.1).
  - Phone numbers, emails, links, booking numbers are never read into a field: they stay in the
    text, which travels whole as the description (11.3, 11.4).
  - **Tests**: each lexicon word once in each language; the formulas skipped; capitals to a
    sentence; the weak word with the place of care, and with none; the fallback cut at a word;
    the subject used and given way to; every place form, the labelled one first, and where each
    ends; two and three appointments, and the date that stays an alternative; the
    corpus's title and place columns filled in for every case.

- [x] **11.3 The draft's day and its door** (`:core:model`, `:core:domain`, `:core:calendar`).
  Built on 3 Dec 2026: `DraftDay`, `FilledEvent`, the filled-in insert and their tests; which
  times an all-day insert is given, settled from the platform editor's source, is §4.7; what
  changed from this plan (the answers' shape above all) and what 11.4 finds in §15, «Step 11.3
  built».
  - **The day** (`:core:domain`, `text/DraftDay.kt`): `DraftDay.of(begin, end, allDay, day:
    AgendaDay, now)` → a sealed answer the sheet says in one sentence: `Free` (nothing that day);
    `Fits(before: event?, gap: FreeGap)` (the event falls in free time; the gap from `FreeTime`);
    `Overlaps(first: event, others: Int)`; for an all-day draft `Holds(count, first: event?)`;
    with, beside any of them, the day's own all-day events by their first title ("Holidays" across
    the date is worth saying). No answer for a date before today (`Past` speaks). The
    `AgendaDay` comes from `AgendaBuilder.days` with the reader's filter: hidden calendars and
    declined invitations count as they count on Today. Tests: each answer; an event crossing
    midnight into the date; an all-day event of another zone (§4.2: read in UTC); the overlap with
    two and with five; a draft with no end (an hour).
  - **The door** (`CalendarIntents`): `insert(draft: FilledEvent)` beside today's `insert(begin,
    end)`, where `FilledEvent(title, place?, description?, begin: Instant, end: Instant, allDay:
    Boolean)` is built by the sheet from the draft as corrected. Extras `Events.TITLE`,
    `Events.EVENT_LOCATION`, `Events.DESCRIPTION` (absent when null), `EXTRA_EVENT_BEGIN_TIME`,
    `EXTRA_EVENT_END_TIME`, `EXTRA_EVENT_ALL_DAY`. An all-day event's millis: settle from the
    AOSP calendar's editor source (read over `curl`, as the memory notes say) which millis it
    reads for an all-day insert (the date's midnight in the phone's zone, or in UTC), pin it with
    a test in a zone west of UTC, east of it and at UTC, and leave the owner's apps to 11.7.
    Robolectric tests: the extras present and absent; a description of 4,000 characters whole.
  - §4.7's table gains the row; §6 names `DraftDay`.

- [x] **11.4 The sheet** (`:feature:fromtext`, `:core:data`).
  Built on 3 Dec 2026: the module, `attachMessage`, `DraftEdit` (the draft as corrected and its
  two instants, in `:core:domain`), the view model, the sheet and their tests; what changed from
  this plan (the view model's `start`, a wrong weekday's words, where the switch stands, «Choose a
  date», two shared pieces) and what 11.5 finds in §15, «Step 11.4 built».
  - **The module**: `feature/fromtext`, `tempo.android.feature`, namespace
    `com.callbackdev.tempo.feature.fromtext`, depending on `:core:calendar` (as `:feature:month`);
    in `settings.gradle.kts`, §2 and CLAUDE.md's module table. It holds the sheet and its view
    model; the activity is 11.5's, in `:app`.
  - **The setting**: `UserSettings.attachMessage` (default true), stored only when false (§5's
    rule), changed only by the sheet's switch; backed up with the settings file (§5 updated).
  - **The view model** (`FromTextViewModel`, Hilt): takes the text, the subject, today, the zone
    and the numeric order (`start(…)`, called once by the activity; the text kept in its
    `SavedStateHandle`); reads it (`TextEvent.read`, off the main thread); reads the chosen date
    (`CalendarSource.read(AgendaWindow.of(date, date, zone))`, the reader's filter from
    `SettingsRepository`) into `DraftDay`; reads again on every correction of the date or the
    times and on `CalendarChanges` while the sheet is started. Reading is a function of the text
    that can be called again with another (Phase 12's field calls it as the reader types): the
    state holds no assumption that the text came from outside. No permission: no read, the state
    says so. State immutable: `Proposal(draft as corrected, which of n, day: DraftDay?,
    dayUnknown: Boolean, attach, canOpen)`, `NoDate(title made, text)`; 11.5 adds `Done`.
  - **The sheet** (`ModalBottomSheet`, as `MonthJump`), top to bottom: the title, editable in
    place; the date and the times as chips (the M3 date picker and time picker in dialogs; an «All
    day» switch); the place, editable, drawn only when there is one or the reader adds it; the
    day's sentence (or, with no permission, "Tempo can't read your calendar, so it can't show
    this day"); the notes, one quiet line each; «From the message», the text with what was read
    underlined (the scheme's second colour); the «Attach the message» switch with its line
    ("It goes in the event's notes, and wherever your calendar syncs"); the buttons, «Cancel» and
    «Open in calendar» (`secondaryContainer`, as the new-event button). The sheet scrolls inside
    itself; the buttons stay at its foot.
  - **A touch on an underlined part**: a small menu, «Change» (the picker for it) and «Not this»
    (the part is dropped: the next alternative takes its place, or none). Alternatives also as
    chips under the date ("Or: Fri 13 Dec").
  - **Several appointments**: "1 of 2" beside the title, and a way to the other.
  - **No date**: "I couldn't find a date in this text." with the title made from it, «Choose date
    and time» (the date picker, then the proposal as usual) and «Close».
  - **No calendar app takes a new event** (`CalendarIntents.canOpen` on the insert, false): the
    proposal stays readable, «Open in calendar» is not drawn, and the sheet says "No calendar app
    on this phone can create the event."
  - The words, in English and Italian (the step writes them all; these fix the voice): «Create
    event» / «Crea evento»; «Open in calendar» / «Apri nel calendario»; «Attach the message» /
    «Allega il messaggio»; "That day is free." / "Quel giorno sei libero."; "It overlaps
    Meeting, 10:00–11:30." / "Si sovrappone a Riunione, 10:00–11:30."; "You're free from 9:30 to
    12." / "Sei libero dalle 9:30 alle 12."; "12 December is a Friday." / "Il 12 dicembre è un
    venerdì."; "This date has passed." / "Questa data è già passata."; "I couldn't find a date in
    this text." / "Non ho trovato una data in questo testo." Plurals where a count appears ("and 2
    more" / "e altri 2").
  - **Tests**: the view model with a fake source (as Today's and the month's); `FromTextScreenTest`
    from states: every state and every note drawn, `assertAccessible()`, `walkPage()` at twice the
    text size, on an open foldable and on a phone on its side; screenshots in
    `feature/fromtext/build/screenshots`, looked at, in both themes; `ContrastTest` gains the
    underline's ink if it is a new pairing.

- [x] **11.5 The two doors and the way back** (`:app`).
  Built on 3 Dec 2026: `FromTextActivity` and its two filters, the hand-off, «Done» from the
  calendar's own row, `docs/device-checks/from-text.md`, and their tests; what was measured (the
  tasks and Back from the platform's source, the cold start, the permissions against `main`'s),
  what changed from this plan (the saved event found by its id in `WayBack`, not by `NewEvents`;
  the read on the way out awaited; the numeric order from the phone's locale) and what 11.6
  finds in §15, «Step 11.5 built».
  - **The activity**: `FromTextActivity` (`@AndroidEntryPoint`), theme `Theme.Tempo.Sheet`
    (translucent, no title, the reader's appearance applied as `MainActivity` applies it), label
    «Create event» / «Crea evento» (`from_text_label`), exported, `excludeFromRecents`,
    `taskAffinity=""`. Two filters: `android.intent.action.PROCESS_TEXT` and
    `android.intent.action.SEND`, each with `category.DEFAULT` and `mimeType="text/plain"`. It
    reads `Intent.EXTRA_PROCESS_TEXT` (a `CharSequence`) or `Intent.EXTRA_TEXT` with
    `Intent.EXTRA_SUBJECT`; an empty or missing text finishes it at once. It returns no text to
    the selection (`RESULT_CANCELED`). `setRecentsScreenshotEnabled(false)` in `onCreate`. Measure
    and write in the entry which task each door opens it in (the selection's starts it for a
    result, in the caller's task) and where Back goes: always to the app the text came from.
  - **The hand-off**: «Open in calendar» builds the `FilledEvent` (the description the text when
    the switch is on), records `NewEvents.keys` over every calendar (no filter: an event saved in
    a calendar the reader hides on Today is still found) for the dates from the earlier of today
    and the draft's date, less a day, to the later of them plus 31 days, and starts the insert.
  - **The way back**: at the next `ON_RESUME`, and on `CalendarChanges` for `REVEAL_WINDOW` after
    it (Today's window: a calendar app writes the provider a moment after its page closes), the
    same dates are read again and `NewEvents.first` names the new event. Found: `Done`, drawn from
    the provider's row (its title, date and times as saved, not as proposed): "Done: it's in your
    calendar." / "Fatto: è nel tuo calendario.", «See in calendar» (`CalendarIntents.view`) and
    «Done» / «Fine»; with another appointment left, "There's another appointment in the message"
    and «Propose it». Not found: the proposal again, as it was, nothing said. `Done` stays until
    Back or «Done».
  - **Tests** (Robolectric, `FromTextActivityTest`): each door gives the view model its text (and
    the subject); an empty text finishes; the label in both languages. `:app:assembleDebug`
    installable.
  - **Documents**: §8 gains the two doors; §10 a row ("the activity's two intent filters: not
    permissions"); the merged manifest's `<uses-permission>` lines compared with `main`'s and
    the result written in the entry. `docs/device-checks/from-text.md`, in the shape of
    `calendar-intents.md`: 11.7's checks, each with what is expected.
  - The cold start the doors cause runs `TempoApplication.onCreate` (`widgets.start()`, the
    previews' check): look at what it does on that path, and write in the entry whether anything
    there should wait (a measure on the phone joins 11.7).

- [x] **11.6 The guide, the README and the changelog.**
  Built on 3 Dec 2026: the guide's chapter «From a message» with its icon, the README's picture
  (the sheet over the message it came from), its paragraph and its feature, the changelog's
  entry; by the owner's word built here only as far as the picture needed, the gates left to the
  pull request's CI; the pull request opened. In §15, «Step 11.6 built».
  - **The guide**: a chapter after «handover»'s, «From a message» / «Da un messaggio»: the two
    doors, what Tempo reads and that it reads nothing else, that nothing is kept, that the last
    word is the calendar app's, that the attached message goes into the event and with it wherever
    the calendar syncs. Its test and screenshots, in both languages.
  - **The README** (no dashes, the house rule): a screenshot `docs/screenshots/from-text.png` by
    a `ReadmeScreenshots` class in `:feature:fromtext` (the public health booking of the corpus,
    in English, on a day with an event before it), a row in the table with its caption, and the
    privacy paragraph saying that Tempo reads a text only when the reader hands it one.
  - **The changelog**: `[Unreleased]`, Added, in the shape of the entries there.
  - The first run gains nothing: the feature is found in the selection menu and in the guide.

- [x] **11.7 On the phone, before the merge** (owner; the APK of the branch from Android CI).
  `docs/device-checks/from-text.md`, in short: (1) «Crea evento» in the selection menu of
  Messages (Samsung's and Google's), WhatsApp, Gmail, Chrome; Share → Tempo from the same apps,
  Gmail's with its subject as the title when the body has none. (2) The proposal on the corpus's
  shapes in Italian and English, the phone in Italian and in English. (3) The hand-off to Samsung
  Calendar and to Google Calendar (and any other calendar app on the phone): every field arrives;
  an all-day event lands on its date, and is one day long (§4.7, «A whole day handed over»; §15,
  «Step 11.3 built», says what to change if an app shows the day before, or two days). (4) Saved: «Done» with what was saved; left unsaved: the
  proposal again; Back from the sheet returns to the app the text came from. (5) The recents show
  no message in the sheet's thumbnail. (6) With the calendar permission off: the proposal, and the
  line about the day. (7) TalkBack on the sheet: the order, the underlined parts, the switches. (8)
  The cold start from the selection menu feels immediate. Then the pull request, the phase's
  title, the owner's merge. Done by the owner on 4 Dec 2026 (§15, «Phase 11 checked on the
  phone»): "mi sembra ok", on the whole.

### Phase 12 — An event written in Tempo (owner, 3 Dec 2026; after Phase 11)

The third door of the brainstorm, kept for after Phase 11 (owner: "mi piace ma lasciamo per dopo
in una fase successiva"; later the same day: "poter inserire un testo a mano o copiato in
precedenza mi sembra una bella aggiunta… un fast insert direttamente da una casella di testo").
Phase 11's sheet opened empty, with a field at its top: the reader writes "cena con Marco venerdì
alle 20", or pastes what they copied, and the proposal forms under the words as they are typed,
read by Phase 11's parser, with the day's sentence, the corrections, the hand-off and «Done» as
Phase 11 built them. No new permission, nothing stored, the same rules as Phase 11's.

Its steps are outlined here so the idea is not lost; **12.0 writes them in Phase 11's detail at
Phase 11's close**, on the sheet and the parser as they were built (their API, their states).
How a step is worked is Phase 11's preamble, on a branch of its own (`claude/typed-event`).

- [ ] **12.0 The plan in detail, and the owner's answers** (a session at Phase 11's close).
  The questions to ask, with their proposals:
  1. *Where the field opens.* Proposed: a second launcher shortcut, «Scrivi un evento» / «Write
     an event», beside «New event» (`NewEventShortcut`): the fastest, from the home screen, the
     sheet over it without Tempo's pages; and on Today and the month, the new-event button's long
     touch (its touch stays the calendar app's new event, as today), said by its label to
     TalkBack. A widget's touch: weighed, not proposed (a card's touches are its doors to the day).
  2. *The pasted text.* Proposed: a «Paste» chip in the empty field when the clipboard holds
     text, the clipboard read only on that touch (Android then shows its own notice that Tempo
     pasted, as it should); never read on opening.
  3. *The attached message.* Proposed: not drawn for a typed text (what the reader wrote is the
     title and the times already); drawn for a pasted one, as Phase 11's.
- [ ] **12.1 The field in the sheet** (`:feature:fromtext`): the empty sheet, the field focused
  with the keyboard up; the reading after a short pause in the typing (about 250 ms, only while
  the sheet is visible: §9); the underlines drawn inside the field as it is typed; the proposal
  under it, empty until a date is read ("Write when: «friday at 8»" as the field's hint); the
  tests of Phase 11's sheet, the field's states added.
- [ ] **12.2 The doors** (`:app`, `:feature:today`, `:feature:month`), as 12.0 decides.
- [ ] **12.3 The guide, the README and the changelog**, in 11.6's shape.
- [ ] **12.4 On the phone, before the merge** (owner).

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
- [ ] **Today's review on the phone** (§15, 10 Nov 2026, «Today reviewed: one clock, one "now", one ground»; and 11 Nov 2026, «The dial: a cut arc fades, and the face stays while today has events»): the page in both dresses and both themes, early morning (the face with its ring empty, a long event fading at 12:25), morning and evening (the dial there and gone), the «In words» card early in the day, the day markers on the 12-hour clock, the button's icon over the last rows, TalkBack on the all-day events and the button.
- [x] **Phase 9 on the phone, before the merge** (§11, step 9.6; §15, 23 Nov 2026, «The month, and the time's door»). (1) A touch on Today's time opens the Clock app, on its figures and on the face, morning and evening; off with the switch. (2) The month from Today's button, and back with the gesture, previewed under the finger. (3) The months under a real finger: the grid's height following it between a five-week and a six-week month, the day under it sliding. (4) The marks against the calendar app's own month, with the owner's real calendars: a holiday of several days as one bar, two at once on two lanes, a day of more than three events with its plus. (5) A new event from the button and from a long touch on a date: does the calendar app open on **that date**, at the time proposed (Google Calendar and Samsung Calendar both; §4.7's intent was measured for today's dates only, `docs/device-checks/calendar-intents.md`)? Back in Tempo, the event made is chosen and glows. (6) The way to a far month, and "Today" back. (7) TalkBack on a date ("Thursday 26 November, 3 events"), on the month's name, on the time row. (8) The Tab S8+: the month beside the day. (9) §9.6's `dumpsys alarm` and `dumpsys jobscheduler` unchanged with the month open and closed. Done by the owner on 23 Nov 2026 (§15, «Phase 9 checked on the phone»): "everything works, the new event on a date other than today too". The owner's word is on the whole; (9), which needs adb, rides with 1.1's battery check below.
- [x] **The month button's switch: keep it, or let it go?** (§15, 23 Nov 2026.) `show_calendar_button` was a switch for a button that doubled the touch on the date (owner, 9 Oct 2026). The button is now the month's only door: turned off, the month cannot be reached, and a reader who had it off before the update does not find the month until they turn it on. Options: (a) as built: the switch stays, renamed «Month button», its note saying what it opens; (b) the switch goes, the button always there, the stored choice ignored. Asked of the owner; (a) was built. Answered on 23 Nov 2026: (b), the switch goes (§15, «The month's button has no switch, and nothing is logged to a file»).
- [ ] **1.1's battery check on the phone** (step 8.8's open box; §15, 2 Nov 2026, "1.1.0 released", in archive 02). §9.6's check with «In words» placed: still one non-wakeup alarm of Tempo's at most, about two boundaries an event a day plus the moments events come onto the dial; written in `docs/device-checks/widget-refresh.md`.
- [x] **Phase 10 on the phone and the tablet, before the merge** (§11, step 10.6; §15, 26 Nov 2026, «Today has two grounds: the graphic review»). On the CI's APK of the branch, in both themes and, once, in the Paper dress. (1) Today's two grounds: the hero's against the page (a tone, 1.1:1: is it seen as a ground on the phone's screen, in daylight?), the dial's face on it, the status bar's icons readable over the hero's ground, and, the page scrolled, the strip of that ground left behind the status bar (no test draws a status bar: §15, «Step 10.2 built»). (2) The event under way in the accent, in the light and in the dark: is the dark one too loud? Its bar with a blue calendar and with a red one. (3) The amber button, over the last rows. (4) The days' names at their new size with the owner's real calendar in Italian: no word alone on a line, the chevron in its place. (5) How many events the first screen shows, against 1.1's. (6) The compact bar (§15, «Step 10.3 built»): it comes as the hero's foot goes up under it and goes as the foot comes back, without a jump, and with the status bar's strip over it reads as one ground with no seam (no test draws a status bar); its round foot over the rows passing under it; its time moves with the minute; its two doors open the calendar and the clock, and a touch on it never opens the row under it; on the 12-hour clock ("10:20 am" whole), and at the phone's largest text size, where the date takes two lines. (7) The rows' movement: "earlier" opened and closed, an event made in the calendar app and one deleted with Today open, an event ending. (8) The month away from today: the title whole, the "Today" icon understood at a glance. (9) The launch: no flash between the splash and the page. (10) The Tab S8+ on its side (upright it is 800 dp wide, under the 840 of two panes: one column, and no month on Today): the month under the clock, whole with nothing scrolled in a month of five weeks and scrolling by a row in one of six; a touch on a date opens the month on that date, one on a date of the month beside turns to that month, one on the name opens it on today, and back returns to Today; an event made in the calendar app comes onto the grid as it comes onto the agenda, and after midnight the grid's today moves (§15, «Step 10.4 built»: Today reads the month with the agenda, in two panes only; «Step 10.5 built»). Turned upright and back, the month is there again with its marks. (11) TalkBack on the compact bar, the "Today" icon, the month in the hero's pane. Done by the owner on 26 Nov 2026 (§15, «Phase 10 checked on the phone and the tablet», in archive 03): "everything is fine", on checks 1 to 10; (11) is the box below.
- [x] **The widgets' finishes on the phone** (§15, 1 Dec 2026, «A finish for the widgets' ground»): each finish on «At a glance» four-by-one and «Agenda» four-by-two, on a colour, on Light and Dark and at 60%; the calendars' marks readable at the light corner of Glow and of Glass; the glass's thread following the launcher's corner; the settings' four tiles. After the review of 1 Dec 2026 (§15, «The finishes reviewed: the aurora two lights, and the small things»): the aurora on terracotta, the default, and on green and ochre, told from Glow at a glance; the glass's thread with no seam where its three pieces meet; a card under 50% opacity, the same finish, thinner; the four tiles in one row. Done by the owner on 1 Dec 2026 (§15, «The finishes checked on the phone»).
- [ ] **TalkBack on Phase 10's new places** (step 10.6's check 11; §15, 26 Nov 2026, «Phase 10 checked on the phone and the tablet», in archive 03). The compact bar (read before the list, its date and time as the doors they are), the "Today" icon on the month's page, the month in the hero's pane on a tablet on its side ("Wednesday 7 October, today, 8 events"; no date read as chosen). The owner has no way to run TalkBack now. The tests pin the labels, the roles, the touch targets and what a screen reader is offered of a row under the bar (§15, «The review before Phase 10's merge: seven findings», finding 1); what a device adds is the order and how it reads aloud.
- [ ] **The month opened the morning after** (§15, 26 Nov 2026, «The review's fixes checked on the phone»; the fix is finding 4 of «The review before Phase 10's merge: seven findings», in archive 03). Open the month from Today's button, go back, leave Tempo in the recents overnight, and the next day open the month again from the button: it opens on the new day's month, that day chosen, and the way-back icon is not shown. No test draws it (`MonthRoute` waits for a state of the clock's day; only the predicate is pinned).
- [x] **A card's settings reaching the card, on the phone** (§15, 1 Dec 2026, «A card's settings: the process's work, and settled as they close»): a choice, then «Done» at once; a choice, then back; the opacity dragged, then the home gesture; several choices in a row. Each time the card on the home screen is the one the settings showed last, within a few seconds, with no screen off and on. Done by the owner on 1 Dec 2026 (§15, «A card's settings checked on the phone»).
- [x] **Archive 03, at Phase 10's close** (§15, 26 Nov 2026, «Step 10.4 built»). With that entry the log passed the ~80 KB of «How it is made» (82 KB). Not archived in the middle of a phase, whose steps in §11 point to this log's entries by name: the log since 2 Nov 2026 goes to `docs/planning/03-….md`, with Phases 9 and 10, when 10.6 closes, or at the next release if that comes first; then `python3 tools/planning_index.py`. Said to the owner, who may want it sooner. Done on 26 Nov 2026, at the phase's close and before its merge (`docs/planning/03-phases-9-10.md`; its §15, «The review before Phase 10's merge: seven findings», finding 7).
- [x] **The third door: a sentence typed in Tempo** (§15, 3 Dec 2026, «From a text to an event: the owner's answers»; owner: "mi piace ma lasciamo per dopo in una fase successiva"). A field in Tempo where the reader writes "cena con Marco venerdì alle 20", or pastes a text, and gets Phase 11's sheet, read by Phase 11's parser. Moved the same day to §11 as Phase 12, «An event written in Tempo», after Phase 11 (§15, 3 Dec 2026, «Labels in a template, and the third door a phase»): its steps outlined there, written in detail by its step 12.0 at Phase 11's close.
- [x] **An hour from 1 to 6 with its minutes in figures: the afternoon's?** (§15, 3 Dec 2026, «Step 11.1 built»; §4.8, rule 5.) The plan's rule 5 moves to the afternoon a bare hour only ("alle 3" is 15:00, and as built "alle 3 e mezza" 15:30, the minutes said); with its minutes in figures the hour is read as a clock shows it, so "ci vediamo alle 4.30" and "at 3:30" are 04:30 and 03:30, in the night, beside "alle 4" at 16:00. Options: (a) as built, the plan's letter; (b) an hour from 1 to 6 with no leading zero, no "am" and no "del mattino" is the afternoon's with or without minutes ("alle 4.30" 16:30, "3:30" 15:30; "04:30", "4:30 am" and "alle 4.30 del mattino" stay in the morning). Proposed: (b). Messages from a template write the leading zero ("ore 08:30"), people write "alle 4.30" and mean the afternoon, an appointment between one and six at night is rare, and the sheet shows the time to correct either way. Beside it, to weigh and not built: 7 to 12 stay as written, so "cena alle 8" and "dinner at 7" are in the morning; step 11.2's lexicon could say an evening's word ("cena", "dinner", "aperitivo") moves such an hour. Asked of the owner; (a) was built. Answered on 3 Dec 2026: (b), "la tua proposta alla domanda per me va bene"; built the same day (§15, «An hour from 1 to 6 is the afternoon's, with its minutes too»). The hours from 7 to 12 beside an evening's word are step 11.2's to weigh, with its lexicon.
- [x] **An evening's word and the hours from 7 to 11: the evening's?** (§15, 3 Dec 2026, «An hour from 1 to 6 is the afternoon's, with its minutes too», "Left to step 11.2"; «Step 11.2 built»; §4.8, rule 5.) An hour from 7 to 12 is read as written, so "cena alle 8" and "dinner at 7" are 08:00 and 07:00. Step 11.2 brought the lexicon: the draft now knows it is a dinner. Options: (a) as built: as written, the sheet shows 08:00 and the reader corrects it; (b) when the draft's title is an evening's word (cena, aperitivo, dinner), its hour from 7 to 11 is the evening's, with or without its minutes as rule 5 ("cena alle 8" 20:00, "aperitivo alle 7.30" 19:30, "dinner at 7" 19:00), unless the text itself settles it: a zero before the hour ("08:00"), "am", "di mattina", "del mattino"; 12 stays noon, and "pranzo" and "lunch" move nothing (12 and 1 are right already). Proposed: (b). Nobody dines at eight in the morning, the three words leave no doubt about the part of the day, and the sheet shows the time to correct either way; the cost is a time that must remember whether the text settled it, a small change in `Clocks` and `TextEvent`, with its tests. Asked of the owner; (a) was built. Answered on 3 Dec 2026: (b), "Sì, la tua proposta va bene, costruiscila"; built the same day (§15, «An evening's word moves an hour from 7 to 11 to the evening»).
- [ ] **Archive 04, at Phase 11's close** (§15, 3 Dec 2026, «Step 11.6 built»). With that entry the log passed the ~80 KB of «How it is made». Not archived in the middle of a phase, whose steps in §11 point to this log's entries by name: at the phase's close, after step 11.7 and the merge, the log since 26 Nov 2026 and Phase 11 go to `docs/planning/04-…`, and `python3 tools/planning_index.py` is run.

Reread on 26 Nov 2026, at archive 03: six boxes open (a seventh, the month opened the morning after, was opened the same day, after it), the question on the two-row «In words» (asked of the owner on 30 Oct 2026), Phase 5's Baseline Profile (carried from archive 01), 8.4's «Join» (on hold) and 1.1's battery check (both carried from archive 02), Today's review of 10 Nov 2026 on the phone and TalkBack on Phase 10's new places (both carried from archive 03); the boxes closed since archive 02 keep their line, and the entries they name are in archive 03. The phases' open steps are in §11 (Phase 7, optional). No proposal undecided.

---

### Log since 26 Nov 2026, after archive 03

### The review's fixes checked on the phone (owner, 26 Nov 2026)

The APK of commit `56299ca` (PR #36: the fixes of the review before Phase 10's merge, in archive
03, §15, «The review before Phase 10's merge: seven findings»), from the CI's run of the push.
The owner: "I tried the APK and everything is fine". The word is on the whole. Three things had
been named as worth a try, since the fixes changed an APK already checked: a declined invitation
under way with «Show declined» on, a keyboard's focus going up the agenda under the compact bar
(the tablet upright, with a keyboard), and the month opened again the morning after. Which of
them were tried was not said, and the third cannot have been on the day the fix was made: it
waits for a midnight, and its wait is the one part of the fix no test draws (the predicate is
pinned). It is a box in Open.

The pull request's own run of that commit failed in a minute and was run again: Maven Central
answered HTTP 429 while Robolectric fetched its Android 15 image, before any test ran
(`:core:calendar`, the first module to need it); the push's run, started three seconds earlier,
had fetched it and was green. The same commit, `main` unmoved since the branch left it. If it
comes back often, `gradle/google-maven-mirror.init.gradle.kts` is there for it and the workflow
does not use it yet: the owner's call.

With this entry the phase's pull request is ready for the owner's merge.

### A finish for the widgets' ground (owner, 1 Dec 2026)

The owner, for the whole family, after trying the finishes on the step counter's cards: "the
differences between the finishes show and keep a premium, clean look. Go on and build them in
the other apps of the suite". Proposed on a design canvas on 30 Nov 2026 (five finishes, three
kept), reworked after the first phone test (the first Glow and Aurora could hardly be told from
a flat card), and built here as there, on Tempo's own card.

- `WidgetFinish` and `widgetGround` in `:core:designsystem` (`WidgetFinish.kt`): the finish
  computed in OKLCH from the card's colour, every ink kept at 4.6:1, every finish moving the
  card by 0.06 or more in OKLab (`WidgetFinishTest`, on the seven colours and both dresses'
  surfaces). `GroundPainter` in `:widget` paints it (the ground at a quarter of the pixels, the
  glass's thread at full size). `WidgetLook.finish`, stored per widget (`finish_<id>`); a card
  placed before reads as flat, and a new one is flat.
- What is Tempo's own: the calendars' marks. On a finished card their colour is stepped to 3:1
  against the colour of the ground that asks the most of it, not against the base
  (`WidgetPalette.onGround`), so a mark at the lit corner keeps its contrast. The dial needs
  nothing: its face is painted on a transparent ground.
- The widget's settings gain a «Finish» group after the background, four tiles side by side
  (two over two at a large text size). English: Flat, Glow, Glass, Aurora; Italian: Piatta,
  Luce, Vetro, Aurora. `WidgetGalleryTest` draws every finish (`widget-finish-*.png`); the store
  test keeps it.

ADR 0003, decision 16; §7 «Rendering»; a box in Open for the phone.

### The finishes reviewed: the aurora two lights, and the small things (owner, 1 Dec 2026)

The owner asked for a review of the finishes on the family's first card, the step counter's ("of
the code, its correctness and any bugs, and of how the new backgrounds are drawn: whether they
can be better and more incisive, keeping a premium, clean design"), then: "apply the new Aurora,
the glass's foot and points 1 to 3, and fix in the best way every small thing you found, to keep
the app premium and cared for in every detail. The same work, the small things included where
the other apps have them, for all the other apps after my test". Tested there on the phone the
same day ("everything is fine"), and brought here, each point checked on Tempo's own card before
it was changed. The colours and the rule are the family's, so what was measured there holds
here; the figures below are from Tempo's own gallery, pixel by pixel against the flat card
(OKLab, the content left out).

- **Aurora, two lights.** From red to green its second corner was the card's own colour made
  deeper, and depth in the lower right is Glow's shape: on those cards the aurora was Glow with
  a tint (0.052 from Glow on terracotta, Tempo's default, 0.049 on green; 0.034 from the flat
  card on green, the faintest of the three where it is called the liveliest). That corner is now
  the card's own colour as a light, fuller and as light as the inks allow (Glow's source, in the
  opposite corner), and an aurora deepens nothing: 0.10 from Glow on terracotta and on green,
  0.052 and 0.043 from the flat card. A terracotta's first corner turns toward amber, where a red
  has room before olive, rather than away from it to a rose no warm card has, and its own light
  leans to red: this is what a new «At a glance» in the default colour shows. The other colours,
  the surfaces and Glow are as they were: the gallery's flat and Glow pictures are the same pixel
  for pixel.
- **The foot of a white pane of glass** takes the app's hue (it was the surface's own grey a
  tenth darker, a shadow; ADR 0003 already said «never grey» of a white card's tints).
- **The glass's thread in three pieces**: the strip painted at full width weighed more than the
  ground under it (about 275 KB against 110 KB on a four-by-two card, at 2.6 density and a 28 dp
  corner), which the quarter-size ground was there to avoid. A card now carries the strip's two
  ends and a sliver of its run, stretched between them: a sixth of the weight, the same thread to
  within a level of alpha. Where a card reads right to left (the phone's language, or the app's)
  a row is laid out from the right and would set each end in the other's corner, turned the
  wrong way: there the card carries the whole strip, which reads the same from both sides.
- **One picture at every opacity.** A finish was computed for the inks the card wrote with, and a
  see-through card bound none: at 49% a Glow's light jumped under the reader's finger, and no
  longer matched its tile. It is now computed for the inks of the ground at full solidity,
  whatever the opacity, which only thins it. At no opacity a card has no finish (it sent bitmaps
  of nothing at every repaint).
- **An ink under the bar is owed what the flat card gives it** (`Shades`): one such ink used to
  free every colour of every ink. No dress has such a card; a wallpaper's scheme may.
- **Tempo's own: a calendar's mark against both ends of the ground.** `WidgetPalette.onGround`
  stepped a calendar's colour to 3:1 against the end of a finished ground that asks the most of
  it, the lightest under light inks. A black calendar reads 3:1 against the lit corner of a dark
  card as it is, from the dark side (3.05 on a blue Glow), and was left black on the rest of the
  card, 1.2 against its deep corner; the aurora's lights would have added green and ochre to
  the cards where that happens. A mark that the direct step leaves short at the other
  end is now stepped from there first (`markFar`); every other mark is the colour it was.
  Computed, not seen on a phone; pinned by a test on nine calendar colours, black and white
  included, on every finish and ground.
- **The settings' tiles**: keyed by what they paint, not by the dress (with wallpaper colours on,
  its schemes are new objects at every composition and all four were repainted each time); four
  in a row from a 360 dp phone (a tile keeps 64 dp at the default text size, was 72, which a
  360 dp phone missed by two), two over two at a larger text.
- **Tests**: `GroundPainterTest`, on the painted bitmap (every finish 0.03 from the flat card on
  average, and from each of the others; Glow and Aurora 0.06 apart on a colour; one picture at
  every opacity; the thread's pieces against the whole strip, their weight, and a card composed
  from the right; the marks); in `WidgetFinishTest` the aurora never deepens a colour and turns
  no hue to olive, whatever the colour, the glass's foot, the ink that is owed; in
  `WidgetConfigScreenTest` every finish has its tile, a tile is picked and kept, one row at
  360 dp, two over two at twice the text. `WidgetFinishTest`'s 0.06 is now said for what it is,
  the reach of the palette, a colour that may stand in one corner only.

The README's pictures show flat cards and the top of a card's settings, above the finishes:
nothing in them changed. ADR 0003, decision 16, as it now is; §7 «Rendering»; the phone's box in
Open carries what to look at.

### The finishes checked on the phone (owner, 1 Dec 2026)

The APK of commit `40ae315` (PR #37), from the CI's run of the push. The owner, after the same
review was tried on the family's first app and replicated on each of the others: "I did all the
checks named, for all the apps. You can close all the phone test items". The checks named for
Tempo were the box's own (each finish on the two cards, the calendars' marks at the light corner
of Glow and of Glass, the thread on the launcher's corner, the four tiles), the review's four
(the aurora on terracotta, green and ochre, told from Glow; the thread with no seam where its
three pieces meet; a card under 50% opacity; the tiles in one row) and one of Tempo's own: the
mark of a black or very dark calendar on a card with Glow, which «The finishes reviewed» now
checks against both ends of the ground. The box in Open is ticked.

With this entry the pull request is ready for the owner's merge.

### The CI goes through Google's mirror, and runs once for a push (owner, 1 Dec 2026)

The owner, after two runs in the family stopped the same day on Maven Central's 429 before a
test had started (Robolectric's Android image on one app, a jar of Robolectric's on another;
here it had been 26 Nov 2026, «The review's fixes checked on the phone», which left the mirror
as "the owner's call"): "do those changes, so we close that annoying problem at the root. Do it
for all the repos". Two changes to the workflows, the same in the family's apps.

- **Every Gradle run asks Google's mirror of Maven Central first.**
  `gradle/google-maven-mirror.init.gradle.kts`, written for the cloud sandbox, is copied into
  Gradle's `init.d` by a step of `android-ci.yml` and of `release.yml`, so no command can
  forget it. Tried here before the push: one resolution, refreshed, sent 364 requests to the
  mirror and none to `repo.maven.apache.org`.
- **Only `main` runs on a push.** A branch with a pull request open ran twice for every push,
  once for each event, and the two fetched the same jars at the same moment. A branch with no
  pull request is run by hand (`workflow_dispatch`, already there). What changes for a
  branch's APK: the pull request's run builds it, on the branch merged with `main` as it
  stands.

CLAUDE.md says both.

### A card's settings: the process's work, and settled as they close (owner, 1 Dec 2026)

The owner, of the cards of the whole family: "when I change a widget, in its size or in its
settings (colour, opacity, finish), and leave with Done or with back, it does not always update
the widget at once. Often I have to wait many seconds, or the wake from standby. Is the current
redraw code right or not?". Read first in the family's first app, against the source of Glance
1.2.0, changed there and tried by the owner on a Samsung S24 Ultra, One UI 9.5 ("not instant,
but better than before"); then "replicate the fix on the other four apps", after a reread of the
first that put two things right. What is here is the reread form.

- **The save and the repaint are the process's work.** They ran in the settings screen's own
  scope, which ends with the screen: a choice followed at once by «Done» or back could be saved
  and never repainted, or not saved at all. `SettingsWork` (`TempoWidgets.applyLook`) does the
  saves one at a time, in the order asked; a repaint follows its own save, off the main thread,
  and no save waits for a repaint.
- **The card settles as the screen closes.** Nothing repainted then, so one request that did
  not get through left the card as it was until something else repainted it. It is repainted
  once more at `onPause` («Done», back, the home gesture), after every save still on its way,
  if the visit changed it.

Not reached, and said to the owner: the second or few a new Glance session takes to draw, and
a resize, which is Glance's own work. A failed repaint still says nothing here: no log for now,
the owner's word. `SettingsWorkTest`; ADR 0003, decision 17; §7 «Update strategy»; a box in Open
for the phone; `CHANGELOG.md`.

### A card's settings checked on the phone (owner, 1 Dec 2026)

The APK of commit `2fea661` (PR #37), from the pull request's run. The owner, of the whole
family: "all tried, but for Saldo", and "close the open points of the tests of all the apps,
apart from Saldo". What was named for Tempo: a choice, then «Done» at once; a choice, then back;
the opacity dragged, then the home gesture; several choices in a row, the card on the home
screen each time the one the settings showed last. On the first app the owner had said of the
same work "not instant, but better than before": what is left is the time a Glance session
takes to draw. The box in Open is ticked.

With this entry the pull request is ready for the owner's merge.

### From a text to an event: the owner's answers (owner, 3 Dec 2026)

The owner asked whether Tempo could read the SMS that arrive and, when one is an appointment,
offer to put it in the calendar. Answered in a brainstorm before any plan: reading messages by
itself is left out (Google Play grants the SMS permissions to the default SMS app and a few
exceptions, a calendar app not among them; every message, one-time codes and the bank's included,
would be Tempo's to read; a receiver would run on each one; and WhatsApp and email would stay out
anyway). The alternative proposed, and taken: the reader hands Tempo a text, and Tempo proposes
the event. The reasons and the decisions are ADR 0006; the plan is §11, Phase 11.

The owner's four answers, to the four questions of the brainstorm:

1. **Both doors**: «Crea evento» in the text selection menu and Share → Tempo.
2. **The message attached to the event's description: on** by default.
3. **The menu's words: «Crea evento»** («Create event» in English).
4. **The third door** (a sentence typed in Tempo): "mi piace ma lasciamo per dopo in una fase
   successiva". A box in Open.

And how to plan it: "the planning detailed, so that each step can be started in a new session by
saying «implement 11.x»". So each step of Phase 11 names its module, its classes, its rules, its
tests and its words; the preamble says what a session reads first and how it ends.

**What the plan decided beyond the brainstorm**, each with its reason, for the owner to overturn:

- **The menu entry is always there**; when no app takes a new event, the sheet says so. The
  brainstorm said the entry would not appear: keeping it in step with apps being installed and
  removed needs a receiver for package changes, background work for a case no phone of the owner
  has. The sheet's sentence is as honest and costs nothing.
- **«Attach the message» is remembered**, one key in the settings file, stored only when off: a
  reader who never wants it should not turn it off every time.
- **The way back looks in every calendar**, hidden ones included: the reader chooses the calendar
  in the calendar app, and «Done» must not miss an event saved in a calendar hidden on Today.
- **Nothing disappears on a timer**: «Done» stays until Back or «Done» (a timed close is
  unreadable to a slow reader and to a screen reader).
- **A bare hour 1 to 6 is the afternoon's** ("alle 3" is 15:00): how appointments are written in
  Italian; a written "03:00" or "del mattino" keeps the morning.
- **A date without a year within the last 30 days stays this year, and is said to be past**: a
  message about something gone is not moved a year ahead.
- **Android's `TextClassifier` and ML Kit are not used**: the first varies by maker and language
  and cannot be pinned by tests; the second is a dependency that downloads models.
- **No recurrence read from words** ("ogni lunedì"): the calendar app's editor sets it.

**The apps looked at** (from what is known of them, not measured): Fantastical's natural language
with its live preview (the third door's model, later); Todoist's underlined words that a touch
undoes (the sheet's underlines and «Not this»); iOS's detected dates with the day's preview (the
day's sentence, which Tempo says in words, as the family does); Gmail's events made by itself on
the server (what Tempo does not do); Android's smart selection, a «Calendar» chip on a selected
date that carries the date alone (the menu's place, with the title, the place and the day added).
What none of them does together, and Tempo does: the day said in a sentence, overlaps included;
never a guessed date; «Done» checked on the calendar itself; Italian read as well as English.

Step 11.0 is done with this entry: ADR 0006, VISION (System surfaces, Key decisions, Out of scope,
Possible post-1.0 ideas), §11's Phase 11, the State line, the box in Open. **What 11.1 finds**:
no code of Phase 11 yet, no branch; `CalendarIntents.insert(begin, end)` and
`NEW_EVENT_LENGTH` as they are; `NewEvents` (package `today`) and `FreeTime`, `AgendaBuilder.days`
ready to be used by 11.3 to 11.5 as they stand.

### Labels in a template, and the third door a phase (owner, 3 Dec 2026)

**The labels.** The owner brought a kind of message they receive for medical visits, with
invented data, as a general case and not one to fit the parser to: a booking confirmed by a
hospital, its date and time after 🗓️ and ⏰ on one line, the place after 📍 on the next ("via …
20, Milano"), a booking number, two toll-free numbers written with dots after 📞, "*20 minuti*" of
early arrival in WhatsApp's bold, "48h prima", a link, the documents to bring, the hospital's name
as the signature; no word saying which visit. Asked: had emoji been foreseen, and is it better to
foresee them.

Read with the plan as it stood: the date and the time right (a date followed by its time), the
booking number set aside (rule 10). Three gaps: the place lost (the rule wanted "in via …", and
the line starts with "via" after the emoji), the title poor (no word of the lexicon: the first
sentence, "La prenotazione n. … è confermata"), and traps a careless parser falls in ("20 minuti
di anticipo" as a length, "800.123.123" read in pieces, "48h" as an hour, a date inside a link).

The answer given, and taken: an emoji is one kind of **label**, as "Data:" or "Indirizzo:" is;
messages written from a template put one before a value. Labels confirm and rank a value, never
make one (a decorative emoji changes nothing), let a place be any words after its label, and
silence a line (📞, "Tel"). An emoji the table lacks is a space: the plain rules still read the
date and the time. Written into the plan: 11.1, rules 4, 6, 10 and 11 extended and rule 13 new,
three cases added to the corpus (templates of their own, none copied from the owner's message);
11.2, the place after its label or a street at a line's start, and the title from a weak word
with the place of care or business that sent it ("Appuntamento · Ospedale …": the message does
not say which visit, so Tempo does not invent it). What follows a place on other lines
("Accettazione: Palazzina B") is not read into it: with «Attach the message» on, it travels with
the text. ADR 0006, decision 2, names the labels.

**The third door, a phase.** The owner asked whether the typed sentence had been planned as a
phase or a step, not to lose it: "poter inserire un testo a mano o copiato in precedenza mi sembra
una bella aggiunta… un fast insert direttamente da una casella di testo". It was a box in Open; it
is now §11's Phase 12, «An event written in Tempo», after Phase 11: outlined, with the three
questions its step 12.0 asks (where the field opens, the pasted text, the attached message) and
their proposals, and written in Phase 11's detail by 12.0 at Phase 11's close, on the sheet as
built. 11.4 gained one line so Phase 11 keeps it possible (the sheet reads whatever text it is
given, as often as given). The box in Open is ticked; VISION's idea and ADR 0006 point to the
phase.

### Step 11.1 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.1". Built on `claude/from-text`, created from `main` by this step
as the plan says. No Android, no screen, no string: nothing the reader sees changes yet.

**What was built.** In `:core:model`, `TextDraft.kt`: `TextSpan`, `Found<T>`, `NumericDateOrder`,
`EventDraft`, `DraftNote`, `TextReading`. In `:core:domain`, package `text`, seven files and about
two thousand lines: `TextEvent` (the one public door, `read`), and `internal` under it
`TextTokens` (the text cut into tokens that keep their place), `TextDates` (the pass that finds
every date, time, length and vague word, then the labels, the deadlines and the pairs), `Days` and
`Clocks` (`TextDays.kt`, `TextClocks.kt`: the forms), `TextWords` (the vocabulary of both
languages) and `TextLabels` (rule 13's table, with the place's labels ready for 11.2). The parser
is written by hand, with no regular expression at all: rule 12 holds by construction, and every
token carries its offsets, so rule 11's "every span points back into the text as received" needs
no map from a normalized copy (there is no copy: the text is never rewritten, the tokens fold
what they read). The rules as built are §4.8, the living specification from now on; §5, §6 and
CLAUDE.md's module table name the new types.

**What was measured.** 111 tests of the reader: `TextDatesTest` (61: every form and every rule on
what is found, each span checked by the words it covers), `TextEventTest` (30: which date and time
are the event's, the notes, the three zones on Rome's two nights, the cap, the spans) and the
corpus (`TextCorpus`, 20 invented messages, one test each by name: the eleven the plan lists, the
three with no appointment, the four for the labels, the word labels once in each language, and
two more: a message of one line with the phone number before the date, a visit said in words).
The guard of rule 12 reads 4,000 characters of mixed pieces, and five worst shapes ("1/" two
thousand times, "alle " eight hundred, brackets), each under 100 ms on the JVM. A second guard
reads 4,000 texts of random pieces in both orders: none makes the reading fail, and every span is
inside its text. Beside the tests, about seventy-five messages in the real shapes were read while
building, which is where most of the refinements below come from. `test`, `spotlessCheck`,
`:app:lintDebug` and `:app:checkForbiddenPermissions` green; no permission, no dependency.

**What changed from the plan, and why.**

- `EventDraft.length` is a `Found<Duration>?`, not a `Duration?`: the sheet underlines what was
  read, and a length is read as a date is. `NumericDateOrder`'s constants are `DAY_MONTH` and
  `MONTH_DAY`, as every enum of the model.
- A blank text gives no draft; any other gives one, a draft with `NoDate` when nothing was read.
  The sheet has one thing to ask either way.
- Rule 1 is written once for every day of the year: the first time the day and month come from
  thirty days ago on. It is the plan's rule where the plan spoke ("this year if no more than 30
  days behind, otherwise next year") and it is right in January too, where "31 dicembre" read on
  2 Jan is two days gone and `Past`, not a date twelve months ahead.
- Rule 2: a weekday beside two figures says which reading they are, and the other is dropped
  ("sabato 5/12" asks nothing); a reading already past is not offered beside one to come. Two figures
  with a dash are never a date ("9-12" is hours); two with a dot are a date only after "il",
  "del", "giorno", "on" or a date label ("il 12.12"), a time otherwise ("alle 10.30", "9.30").
- Rule 3: "next Monday" keeps the Monday after as an alternative; "ogni lunedì" and "lunedì
  scorso" are no date; a short weekday is read only beside a date ("mar 12" is the 12th of March
  when that 12th is no Tuesday); opening hours ("dal lunedì al venerdì dalle 9 alle 13") are
  stepped over, weekdays and hours together.
- Rule 4, the order as built: a deadline's date last of all (the plan had it below the others but
  did not say where a labelled deadline stands: last); then the label; then a time beside it;
  then the earliest from today on, the past ones after every date to come. And the time's own
  choice, which the plan left unsaid: after a time label; or beside the chosen date; or the first
  that is beside no other date and after no deadline's words ("Disdire entro le ore 12 del giorno
  prima" gives no hour to the appointment).
- Rule 5: the minutes said after an hour keep it an hour as it is said ("alle 3 e mezza" is
  15:30); the minutes in figures make it a clock's reading, as written, which is the plan's letter
  and the question below. The part of the day said before an hour is its own ("stasera alle 8" is
  20:00, "domani mattina alle 6" 6:00): rule 7 said "unless a time comes with them" and no more.
  A range's end is the first such hour after its start.
- Rule 10 grew by what the messages held: a street's name ("via XX Settembre 20", "piazza 4
  Novembre"), a figure that counts something after "il" or "at" ("il 12% dei casi", "at 3 times
  the price"), "ore 12 euro"; a date or a time beside a phone number keeps its figures; figures
  as easily something else ("10,30", "3-4", "10.42") need a word that says they are hours, and
  "10.30" does not. A day alone ("il 12") is a day only when what follows lets it be one.
- Rule 11: no NFC and no normalized copy. Words are folded token by token (lower case, accents
  dropped, so "lunedì", "lunedi" and "LUNEDÌ" are one word), which does what the normalization
  was for and leaves the offsets alone.
- Rule 13: a word label is one to three words with a colon ("Data e ora:", "Date and time:");
  the «not a date» ones also at their line's start with none ("Tel 02 1234567"), and inside a
  sentence they are words. A label alone on its line speaks for the next line. A «not a date»
  label's silence ends at the next label, at the line's end, or at its sentence's end: a message
  of one line ("Tel: 02 1234567. Vi aspettiamo il 12/12") keeps its date, where "to the end of
  its line" would have lost it. A figure alone after its label is read as the label says
  ("Giorno: 12", "⏰ 10"), which is the label ranking a reading, not making a value: the figure
  is a day or an hour by itself after "il" or "alle". The table gained "Ore:", "Cellulare",
  "Fax", "Mobile".
- A span of days ("15-16 dicembre", "dal 15 al 18 dicembre") is read as its first day; the event
  of several days is not this phase's.

**The question** (Open, above): rule 5 on an hour from 1 to 6 with its minutes in figures. Built
as the plan says; proposed to move it to the afternoon. Not built before it is answered.

**What step 11.2 finds.**

- The door: `TextEvent.read(text, subject, today, zone, order): TextReading`, in
  `core/domain/.../text/TextEvent.kt`. `subject` is taken and not read (`@Suppress` on it, to
  remove); `title` and `place` are null; the reading holds at most one draft, built at the end
  of `read` from `TextDates.find(...)`: `TextFound(dates, times, lengths, vague)`, each list in
  the text's order, each piece with the tokens it covers (`from`, `to`) and, for a date,
  `labelled`, `deadline`, `time` (the time beside it), `alternatives`, `said`, `daypart`.
  More than one appointment starts there: `likeliest` ranks the dates today, and a second draft
  is a second date with a time of its own.
- The tokens: `Tokens(TextLabels.mark(TextTokens.of(text)))`, private to `TextDates`'s `Scan`
  today; 11.2 reads the same tokens for the title and the place, so they move where both can
  reach them. A token knows its kind (word, number, symbol, break, label, aside), its folded
  text, its offsets, whether a space came before it (`spaced`) and whether it began with a
  capital (`capital`, kept for the title and the place). `Tokens.span(from, to)` gives the
  `TextSpan` of a run of tokens.
- The labels: `LabelRole.PLACE` is in the table and marked on the tokens; nothing reads it yet
  (`labels()` passes over it). What a date, a time or a length covers is known by its `from` and
  `to`: the title and the place are looked for in what is left.
- The corpus: `TextCase(name, text, today, order, date, start, end, length, alternatives,
  notes)` in `TextCorpus.kt`, read by `TextCorpusTest` (one test a case, by its name). 11.2 adds
  the `title` and `place` columns to the same twenty cases; the fixtures (`find`, `read`,
  `dates`, `times`, `Found.said(text)`, today on Thursday 3 Dec 2026) are in `TextFixtures.kt`.
- The memory notes' build commands hold as they are; the reader's tests alone run in seconds
  (`:core:domain:test --tests "com.callbackdev.tempo.core.domain.text.*"`).

### An hour from 1 to 6 is the afternoon's, with its minutes too (owner, 3 Dec 2026)

The question step 11.1 left in Open, answered the same day: "la tua proposta alla domanda per me
va bene", which is (b). It changes rule 5 of §11's step 11.1 as planned ("a bare hour 1 to 6 …
no minutes") and as that step built it («Step 11.1 built», above, "Rule 5").

**What changed.** An hour from 1 to 6 is the afternoon's whether it stands alone, has its minutes
said or has them in figures: "ci vediamo alle 4.30" is 16:30, "at 3:30" 15:30, "1:15" 13:15, "ore
6,45" 18:45, "dalle 2.30 alle 4.30" 14:30 to 16:30. What the text itself settles stays where it
is: a zero before the hour ("04:30", "alle 03"), "am", "del mattino", "di notte"; and the part of
the day said before the hour is still its own ("domani mattina alle 6" is 6:00). 7 to 12 are as
written, as before. One condition less in `Clock.time` (`TextClocks.kt`); `digital` stays, for
what it always decided beside this: that a run of figures is an hour where a figure alone would
need a word to say so.

**Why.** A message written from a template writes the zero ("ore 08:30", "04:30"); a person writes
"alle 4.30" and means the afternoon; an appointment between one and six at night is rare; and the
sheet shows the time read, for the reader to correct. As planned, "alle 4" was 16:00 and "alle
4.30" 04:30, twelve hours apart for a half hour.

**What it costs.** An hour of the night written without its zero is read twelve hours late ("il
treno parte alle 5.40", "sveglia alle 6.30"): the sheet shows 17:40, and the reader corrects it.
The tests of rule 9 wrote Rome's skipped hour as "alle 2:30"; they now write it as a clock shows
it, "alle 02:30", which is how a night hour is told from an afternoon's.

**Measured.** 112 tests of the reader (one more: the minutes in figures, alone and in ranges);
`test`, `spotlessCheck`, `:app:lintDebug` and `:app:checkForbiddenPermissions` green. The corpus
did not move: none of its twenty messages wrote such an hour without its zero.

**Left to step 11.2**, not built: the hours from 7 to 12 are as written, so "cena alle 8" and
"dinner at 7" are in the morning. 11.2 brings the lexicon of appointments; whether an evening's
word there ("cena", "dinner", "aperitivo") moves such an hour is asked with it.

### Step 11.2 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.2". Built on `claude/from-text`, after 11.1 and the answer on rule
5. No Android, no screen, no string: nothing the reader sees changes yet.

**What was built.** In `:core:model`, `DraftTitle(value, span)`, and `EventDraft.title` is one. In
`:core:domain`, package `text`, four new files and about fourteen hundred lines, all `internal`:
`TextLexicon` (the words a title and a place are read by, both languages, as `TextLabels` small
and general), `TextRest` (what the dates and the times left unread, a run of tokens said as it is
written, where a sentence ends), `Places` (`TextPlaces.kt`) and `Titles` (`TextTitles.kt`).
`TextEvent` is written again around them: it cuts the text into tokens once (`Tokens.of`), finds
the dates and the times as before, then the places in what is left, then the titles in what the
places left, and builds one draft, or one for each appointment. `TextDates` now remembers the
codes and the phone numbers it steps over (`CodeFound`), which end a title and a place. Still no
regular expression. The rules as built are §4.8's 14, 15 and 16; §5, §6 and CLAUDE.md's module
table name the new types.

**What was measured.** 182 tests of the reader, 70 more than before: `TextTitlesTest` (37: every
word of the lexicon once in each language, the trades, what is said of an appointment and where it
ends, capitals, the weak word with each kind of sender and with none, the subject used and given
way to, the sentence and each of its ends, the cut), `TextPlacesTest` (18: every form, the
labelled one first, where each ends, what is no place), `TextSeveralTest` (14: two, three and five
appointments, both orders, the date that stays an alternative, the deadline, the place and the
length of each), two more in `TextDatesTest`, and the corpus, whose twenty cases now say their
title and their place, with the words each was read at. The guard of rule 12 gained seven worst
shapes of the new readers ("visita ", "presso ", "Studio ", "via di " several hundred times, a
labelled line of 4,000 characters), each under 100 ms; the guard of random pieces now checks the
title's and the place's spans too. Beside the tests, about ninety messages in the real shapes
were read while building, in two rounds, which is where most of what follows comes from. `test`,
`spotlessCheck`, `:app:lintDebug` and `:app:checkForbiddenPermissions` green; no permission, no
dependency.

**What changed from the plan, and why.**

- **The title's type.** `EventDraft.title` is a `DraftTitle(value, span: TextSpan?)`, not a
  `Found<String>`. A place is always the text's own words; a title is not: «Appuntamento · Centro
  Medico Aurora» is made, "Ci vediamo da Marco" is a sentence with its date taken out, and the
  subject is not in the text at all. The span is there when the title's words are one run of the
  text (X's, for «Appuntamento · X»), for the sheet to underline, and null otherwise.
- **Not always a title.** The plan said "always a title, found or made". A text with no words of
  its own ("12/12 alle 10", "domani alle 9") has none: `title` is null and the sheet shows its
  field empty with its hint (11.4), rather than the reader finding "12/12" as a title. Any text
  with a word of two letters has one.
- **What is said of an appointment** is wider than "an adjective or di/del/della": "con" and
  "with" bring in who it is with ("cena con Marco Rossi", "meeting with Sarah", "visita con il
  Dott. Neri"), which is what a reader wants to see in the calendar; and in English the words come
  before the appointment's ("dental check-up", "team meeting"), so they are read there, one or two,
  never the words of a sentence that goes on ("we have lunch" is "Lunch").
- **A trade's word needs to be the person**: "certificato medico", "studio medico", "visita medico
  sportiva" name no doctor. It is one after "dal", "il", "the", "my", a date, or at the start.
- **A word of the lexicon may be a verb** ("visita il sito entro il 31/12", "consegna il pacco",
  "pick up the kids"): with an article and a thing after it and no date, the sentence is the title
  and not the word alone. Found in the second round of messages.
- **The sender's name** is not "a line of the text": it is a run of words in capitals that holds a
  word of care or business, wherever it stands (in a sentence, "Studio Legale Bianchi le ricorda…",
  as often as in the signature), two words at least. "Centro" and "Studio" stand for "Centro
  medico" and "Studio": the capitals and the second word do the telling. "Ambulatorio" and
  "Autofficina" were added.
- **The formulas and the greetings** are lists as short as the labels': a greeting is its first
  word and who it is to (a name in capitals, "Sig.ra Rossi", "assistito", "team"); some thirty formulas,
  the longest tried first, with "che", "that", "of" after them. The words that say a thing is fixed
  ("è fissato per", "is booked for", "confermato") leave the title with the date they brought in.
- **The first sentence's ends** the plan did not say: past its date, the next comma or bracket
  ("…dopodomani nel pomeriggio, mi faccia sapere"); a capital right after the date ("TAC torace
  12/01 h 7:45 Ospedale…"); the words between two dates, which are about the second; an emoji; a
  code, a phone number, a link.
- **The place.** "at …" is any name in capitals, not only one that ends in Street or Road ("at Elm
  Road Surgery", "at Dishoom", "at The Ivy"), with what is no place ruled out by name ("at
  Christmas", "at home", an hour, a date's words). A room is a form of its own ("in room 4B", "in
  aula 3"): the corpus's meeting had no other place. After "presso", a place also ends where the
  sentence goes on, since a chat puts no full stop ("presso lo studio Rossi per la firma"; "presso
  Da Mario, 30 euro a testa"). A phone number and a link end a place as a date does.
- **More than one appointment.** "Its own word nearby" is: in its own sentence, and on the side the
  text's first date says (the title before the date, or after it), so that a title between two
  dates is never claimed by the wrong one. A date said twice is one draft. The place: each draft
  has the one in its own part, and a text that names a single place names it for all.
- **11.1's reader, one change**: "giovedì 10 ore 9-13" read "10 ore" as ten hours and lost the day's
  figure and the time. After a weekday and a figure, "ore" or "h" with a figure after it brings in
  the hour (§4.8, rule 3); "sabato 20 ore di lavoro" still counts hours. With its test.
- `TextRest` is the class's name and its file's: the formatter asks that of a file with one class.

**What it does not read**, seen in the messages and left as it is, for the sheet to show and the
reader to correct:

- The fallback is the text's first sentence, so an email that opens with something else and has no
  subject gets that ("Thanks for your time today. … let's meet next Wednesday" is "Thanks for your
  time"). With a subject, the subject wins.
- A date moved ("l'appuntamento del 10/12 è spostato a venerdì 11/12 alle 16"): the first date with
  a time is chosen, the new one is an alternative. No rule reads "spostato a".
- A place with no word that brings it in ("udienza 14 gennaio ore 9.30 Tribunale di Brescia aula
  2", "al Circolo Arci di via Bellini 3" gives the street alone): none, or its street only.
- A place after "presso" that starts in lower case ("presso la sede di Bergamo, viale …") is the
  place, and no «Appuntamento · X»: it is no name.
- A window of hours said as words ("nella fascia 8-12") is no time (11.1's rule 10), and stays in
  the title.

**The question** (Open, above): whether an evening's word moves an hour from 7 to 11 to the
evening ("cena alle 8"). Proposed: yes. Not built before it is answered.

**What step 11.3 finds.**

- The door is the same: `TextEvent.read(text, subject, today, zone, order): TextReading`.
  `subject` is read now (rule 14 c): the caller gives the email's (`EXTRA_SUBJECT`) or null.
  `reading.drafts` holds no draft for a blank text, one, or up to `TextEvent.MAX_DRAFTS` (five), in
  the text's order; the sheet's "1 of 2" (11.4) is their index.
- A draft: `date`, `start`, `end`, `length`, `dateAlternatives`, `notes` as 11.1 left them;
  `title: DraftTitle?` (`value`, and `span` or null), `place: Found<String>?`. `title` is null
  only for a text with no words of its own: 11.3's `FilledEvent` and 11.4's field need what to
  say then (a hint in the field; the plan's "the title made from it" for `NoDate` holds, since a
  text with no date has words).
- A draft of several has a date and a start always, and no `NoDate`, `NoTime`, `TimeWithoutDate` or
  `VagueTime` among its notes.
- Phone numbers, emails, links and codes are in no field; the text travels whole as the
  description, which is the sheet's to pass (11.3's `FilledEvent.description`).
- The tests' fixtures gained `drafts(text)`, `title(text, subject)`, `place(text)` and
  `DraftTitle.said(text)` (`TextFixtures.kt`); a corpus case says its title as "words read=value"
  (nothing before the "=" for a null span) and its place as its value.

### An evening's word moves an hour from 7 to 11 to the evening (owner, 3 Dec 2026)

The question step 11.2 left in Open, answered the same day: "Sì, la tua proposta va bene,
costruiscila", which is (b). It adds to rule 5 of §4.8, and closes what «An hour from 1 to 6 is
the afternoon's, with its minutes too» (above) left to step 11.2.

**What changed.** When a draft's title is an appointment named by an evening's word (cena,
aperitivo, dinner: `TextLexicon.evenings`), its hour from 7 to 11 is the evening's, alone or with
its minutes: "cena alle 8" is 20:00, "cena con Marco venerdì alle 8.30" 20:30, "aperitivo sabato
alle 7" 19:00, "dinner on Friday at 7" 19:00, "cena domani alle 11" 23:00. A range moves whole and
ends after it starts ("cena dalle 8 alle 10" is 20:00 to 22:00, "dalle 9 alle 2" 21:00 to 02:00).
What the text itself settles stays where it is: a zero before the hour ("08:00"), "am", "di
mattina", "del mattino", the part of the day said right before the hour ("domani mattina alle
8"), and an end that settles the range ("dalle 8 alle 09:30" is a morning). 12 stays noon; "pranzo"
and "lunch" move nothing; any other title moves nothing ("riunione domani alle 8" is 08:00). In a
text of several appointments each draft follows its own title ("aperitivo venerdì alle 7, cena
sabato alle 8, visita lunedì alle 9": 19:00, 20:00, 09:00).

**How it is made.** The hour is read before anything knows it is a dinner's, so a time found keeps
its other reading: `TimeFound.evening`, the same words as an evening's hour (`Clocks.evening`),
there only where the hour is from 7 to 11 and nothing in the text settles it. A title named by an
evening's word says so (`TitleFound.evening`), and `TextEvent` takes that reading for the draft
whose title it is. The span is the same either way: the sheet underlines "8" and shows 20:00.

**Its edge.** Only a title of rule 14 (a) moves the hour: a dinner said by the email's subject, or
by a sentence with no word of the lexicon in it ("mangiamo insieme alle 8"), is read as written.
And the title that counts is the draft's own: "riunione domani alle 9, poi cena insieme" is a
meeting at 09:00.

**Measured.** 187 tests of the reader (five more: the hours moved, the ranges, what the text
settles, what is not moved, and one of several appointments); the corpus did not move. `test`,
`spotlessCheck`, `:app:lintDebug` and `:app:checkForbiddenPermissions` green.

**What step 11.3 finds** is what «Step 11.2 built» says, unchanged: the time is in the draft's
`start` and `end` as before, already moved.

### Step 11.3 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.3". Built on `claude/from-text`, after 11.2 and the answer on an
evening's hours. No screen, no string: nothing the reader sees changes yet.

**What was built.**

- `:core:domain`, `text/DraftDay.kt`: `DraftDay.of(begin, end, allDay, day, now, zone)`, what a
  draft's date already holds, as §6 now says it: `Free`, `Fits(previous, next)`,
  `Overlaps(first, others)`, `Holds(count, first)`, each with the date's all-day row beside it,
  and null for a date before today.
- `:core:domain`, `agenda/FreeTime.kt`: `EventInstance.takesTime`, the rule `AgendaBuilder` already
  applied to a date's free time (not an event that leaves the reader free, not a declined
  invitation), named once and used by both. The engine does what it did; its tests did not move.
- `:core:model`, `FilledEvent.kt`: `FilledEvent(title, place, description, begin, end, allDay)`,
  and the module's first test.
- `:core:calendar`: `CalendarIntents.insert(event: FilledEvent, zone)` beside `insert(begin, end)`,
  which it is built on. §4.7 has the row and a paragraph on a whole day; §5 and CLAUDE.md's module
  table name the new types.

**Which times an all-day insert is given: read in the source.** The plan asked to settle it from
the platform's editor: the date's midnight in the phone's zone, or in UTC. Read: AOSP's
`packages/apps/Calendar` at `android-9.0.0_r1` (`EditEventActivity.getEventInfoFromIntent`,
`EditEventFragment.startQuery`, `EditEventView.setModel`, `setAllDayViewsVisibility` and
`fillModelFromUI`, `CalendarEventModel(Context, Intent)`) and the same classes of Etar, its
maintained fork, at `master`. What they do with a new all-day event:

- the activity sets the two times in a `Time` whose zone is UTC, and the fragment takes them back
  as the same millis (`toMillis`): that changes nothing;
- the view reads them in the model's zone, which for a new event is **the phone's**
  (`CalendarEventModel(Context)`), and shows the date each falls on by the phone's clock;
- an end at midnight is shown as the day before (AOSP when its hour and minute are zero; Etar
  always, having set both times to midnight first);
- on saving, the editor writes midnight UTC of the first date shown and of the day after the
  last: the provider's form (§4.2) is the editor's to make, not the caller's.

So the midnights of the dates in the phone's zone give the date asked, one day long, in every
zone, in both. Midnight UTC, the provider's own form, gives the day before west of Greenwich in
both, and in AOSP an event of two days east of it (in Rome the end falls at 01:00, which is no
midnight, so no day is taken back). Built: the phone's zone. The title, the place and the notes
are read by `CalendarEventModel(Context, Intent)` from `Events.TITLE`, `Events.EVENT_LOCATION` and
`Events.DESCRIPTION`, as ADR 0006 says.

**Not known**: Google Calendar and Samsung Calendar, the owner's apps, are closed source. A search
found the provider's storage rule repeated as advice for the intent ("use UTC"), and nothing
measured on either app. Step 11.7's check 3 measures them: an all-day event from the sheet lands
on its date and is one day long. If an app shows the day before or two days, the times are the
`atStartOfDay(zone)` pair in `CalendarIntents.insert`, one line to turn to `ZoneOffset.UTC`; if
the owner's two apps disagree, that is a question for the owner then, not a guess now.

**What was measured.** `DraftDayTest`, 28: each answer; the half-open edges (a draft that ends
where an event starts fits, a minute over is an overlap); the overlap with one, two and five; an
event crossing midnight into the date and one leaving it; a draft with no end and one whose end
is not after its start; what takes no time (free availability, a declined invitation shown, a
moment) and what is not there (a declined one by default, a hidden calendar); the whole-day
draft; an all-day event in New York, on its own date and not the day before; an event with a time
that covers the whole date; a date before today, today, and which date is today by the zone.
Every day in them is built by `AgendaBuilder.days`, as the sheet will build it.
`CalendarIntentsTest`, 10 more: every extra present, and absent for a null and for a blank; a
description of 4,000 characters whole; a whole day in New York, Rome, Tokyo, Kiritimati and at
UTC, each read back as the editor's source reads it and found to be the date asked; the same
reading of the UTC midnights, to pin why they are not used; three days; the 28 Mar 2027 in Rome,
twenty-three hours long; an end not after its start, timed and whole; and that the app that takes
a new event takes a filled one. `FilledEventTest`, 1: its `toString` carries none of its words.
`test`, `spotlessCheck`, `:app:lintDebug` and `:app:checkForbiddenPermissions` green; no
permission, no dependency.

**What changed from the plan, and why.**

- **`Fits(previous, next)`, not `Fits(before, gap: FreeGap)`.** `FreeTime`'s gaps stand between two
  events (and on today from now): a draft before the day's first event or after its last falls in
  none, and those are the commonest days. So the answer names the last event to end before the
  draft and the first to start after it, either null where nothing stands, with `from` and
  `until` read from them: "You're free from 9:30 to 12", "until 10", "from 11:30", or free with
  nothing to say when. On today an event already over is no `previous`: the free time has begun,
  and its start is not worth saying.
- **`Free` is a date with no event with a time at all.** A date whose events take no time is
  `Fits(null, null)`: Today lists them, and "that day is free" would be said of a day that is not
  empty.
- **`Holds(count, first)`: `first` is never null.** With no event with a time the answer is
  `Free`, for a whole-day draft as for any other. `count` is every event with a time that Today
  lists, those that take no time included: a whole day overlaps nothing, and is told what the day
  holds.
- **The all-day row is given as it is**, the `AllDayEntry`s in Today's order and not their titles:
  the sheet says the first one's, and has "day 2 of 5" if it wants it.
- **`of` takes the zone**: "a date before today" needs to know which date today is.
- **A draft with no end** is weighed as an hour, `DraftDay.UNSAID_LENGTH`, and
  `CalendarIntents.NEW_EVENT_LENGTH` is that same value now: what is said of the day is said of
  the event handed over. An end that is not after its start is read the same way, by `of` and by
  the door.
- **`FilledEvent` is in `:core:model`**: a feature builds it and `:core:calendar` takes it. Its
  title is nullable (a text with no words of its own has none, «Step 11.2 built»), and a field
  that is blank is left out as a null one is: an empty extra would fill the editor's field with
  nothing, where its own hint belongs. Its all-day times are the provider's (midnights UTC, as an
  `EventInstance`'s), so the sheet has one form for what it reads and what it hands over, and the
  editor's own form stays inside the door. `insert` takes the zone (the phone's by default) so the
  tests can say where the phone is.
- **`EXTRA_EVENT_ALL_DAY` is sent for a whole day only.** An event with a time goes as the insert
  measured on the owner's apps since Phase 3, with three extras more.
- **`FilledEvent.toString` says its times alone.** The description is the reader's message: a data
  class's own `toString` would put it in whatever log line or exception's message named the event
  (the phase's rule, and the debug builds' crash page shows messages).

**What it does not do.**

- A draft that runs past midnight ("dalle 22 alle 2") is weighed against its own date alone: the
  sheet reads one date (11.4).
- An event with a time that covers the whole date (the middle day of a conference) is in the
  all-day row and said beside, not an overlap: as Today's free time, which runs under it.
- The door does not cut a description: what came in through an intent goes out through one.

**What step 11.4 finds.**

- `DraftDay.of(begin, end, allDay, day, now, zone): DraftDay?` in
  `core/domain/.../text/DraftDay.kt`. `day` is
  `AgendaBuilder.days(instances, calendars, filter, now, zone, date, date).single()`, from the
  read of `AgendaWindow.of(date, date, zone)`, as the plan says. For a whole-day draft `begin` and
  `end` are not read: the date is `day`'s.
- The sentences it writes, from the structure: `Free`; `Fits` in its four shapes (`from` and
  `until`, `until` alone, `from` alone, neither); `Overlaps` (the first event's title and times,
  and a plural for `others`); `Holds` (a plural for `count`, the first event's time); and beside
  any of them `allDay` (the first entry's title, a plural for the rest). An event with no title
  is "(No title)", as on Today.
- `FilledEvent` (`:core:model`) and `CalendarIntents.insert(event)`; `CalendarIntents.canOpen` on
  that intent says whether «Open in calendar» is drawn. A whole day:
  `date.atStartOfDay(ZoneOffset.UTC).toInstant()` and the same of the day after, `allDay = true`.
- **Not built, and 11.4's to build in `:core:domain` with its tests**, since it decides a time:
  the draft as corrected (a date, a start, an end or a length, the zone) to the two instants
  `DraftDay.of` and `FilledEvent` take. An end before its start is the next day's; a length adds
  to the start; a start the clocks skip (`SkippedByClocks`) is whatever `atZone` makes of it, and
  the note says so; no end and no length leaves `end` null for `DraftDay` and an hour for the
  door.
- 11.5 writes `docs/device-checks/from-text.md`: its check 3 has the all-day case as above (the
  date, one day long, on both of the owner's calendar apps), with what to change if not.

### Step 11.4 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.4". Built on `claude/from-text`, after 11.3. The sheet exists and
its tests draw it; no door opens it yet (11.5), so nothing the reader sees changes.

**What was built.**

- `:core:domain`, `text/DraftEdit.kt`: the draft as the reader corrects it, the piece «Step 11.3
  built» left to this step because it decides a time. `DraftEdit.of(draft)`; every value a
  `Chosen(value, span)`, its span where it stands in the text, null once it is the reader's own;
  the corrections (`withTitle`, `withPlace`, `withDate`, `choose`, `withStart`, `withEnd`,
  `withWholeDay`, `without(part)`); `marks()`, what is still underlined; `times(zone)`, the two
  instants; `notes(today, zone)`, what is still said; `skipped(zone)`; `filled(description,
  zone)`, the `FilledEvent`. §6 has it.
- `:core:model`, `:core:data`: `UserSettings.attachMessage`, key `attach_message`, stored only
  when false. §5 has the row.
- `:feature:fromtext`, new: `FromTextViewModel`; `FromTextUiState` (`Proposal`, `NoDate`) and the
  pure `fromTextState(…)` that builds it; the sheet (`FromTextRoute`, `FromTextSheet`,
  `FromTextContent`), its words (`FromTextWords`), the text with its underlined parts
  (`MessageText`), the two pickers' dialogs; 50 strings in each language. In
  `settings.gradle.kts`, §2 and CLAUDE.md's table. `:app` depends on it already, so
  `:app:lintDebug` reads it (a string with no use, one with no translation); the activity is
  11.5's.
- `:core:designsystem`: `DateTimeText.date(…, withYear)`, for a date that is not this year's (a
  chip says "Fri, 15 Jan 2027"). `ContrastTest` pins the underline's ink, `secondary` on a
  sheet's ground (`surfaceContainerLow`): a new pairing, and it reads at 4.5:1 in every dress.

**The sheet, as drawn**, top to bottom: «Create event», small, with "1 of 2" and its two arrows
beside it when the text names more than one; the title, a field; the date, the start and "until
11:30" as chips, with «Add a time» in place of the times for a whole day, «Add a place» where
there is none, and "Or: Thu, 10 Dec" for each other date the text could mean; «All day», a
switch; the place, a field; the day's sentence, a polite live region, and the notes under it,
quiet; «Attach the message» with its line; «From the message» and the text; and at the foot,
outside the scroll, «Cancel» and «Open in calendar» in the scheme's second colour. With no date:
the sentence that says so, «Today» and «Tomorrow» when a time was read, «Choose a date», the
place if one was read, and «Close».

**What was measured.** `DraftEditTest`, 28: each correction and what it leaves underlined; the
alternatives (chosen, swapped back, the reader's own date with the read one still offered, four
at most); «Not this» on each part (the date to its next alternative or to none, the start taking
the end and the length with it); the two instants (a whole day as UTC midnights, an end before
its start on the next day, an end equal to its start as none, a length added, no end as null);
the notes in their order and each one going when its reason goes; the time the clocks skip on 28
Mar 2027, with the time shown in its place; the `FilledEvent` (blank fields as null, the
description only when given). `FromTextViewModelTest`, 19, with the real source and the real
observer over a provider of the test's own, the settings in their file and real time: the
proposal and its one read; the day weighed; a hidden calendar not counted; a corrected time
weighed with no new query; a corrected date read, and the other date's read never shown for it;
the calendar changing under the sheet; the observer there while the sheet is, gone with the view
model; no permission, then granted; the door looked for at each return; the switch remembered;
no date, with no read at all until the reader says one; an empty text; two appointments, each
with its corrections; the text given twice, and another read in its place; the numeric order;
the saved state, its restore, and a text too long for it. `FromTextScreenTest`, 50, from states:
every sentence of `DraftDay`, every note, the two no-date shapes, no permission, no calendar app,
several appointments, each chip and its picker, each underlined part and its menu, the fields,
the switches, what «Open in calendar» hands over with the message and without, Italian, the
12-hour clock, the dark theme, the real `ModalBottomSheet`; `assertAccessible()` on each;
`walkPage()` at twice the text size (two texts), on an open foldable and on a phone on its side.
Its screenshots looked at, in both themes. `test`, `spotlessCheck`, `:app:lintDebug` and
`:app:checkForbiddenPermissions` green; no permission, no dependency. One thing seen and not this
step's: in the first full run `AppLaunchTest`'s "a tablet upright, granted" failed once, a frame
applied from a worker thread (`CalledFromWrongThreadException`); it passed run again alone, from
scratch, and in the full run after.

**What changed from the plan, and why.**

- **`start(text, subject, order)`**, without today and the zone: the view model reads both from
  its clock at each read, so a sheet left open over midnight is not told yesterday's date by the
  activity that made it.
- **The state is built by a pure function**, `fromTextState(text, drafts, which, settings, read,
  canOpen, now)`, which the view model and the sheet's tests both call: the tests draw the states
  the view model makes, not states written by hand. `Proposal` carries what the sheet says and
  nothing to compute (`date`, `day`, `dayUnknown`, `notes`, `skipped`, `attach`), and `filled`,
  the event as it would be handed over now. `NoDate` carries the draft too: a time with no date
  is asked with «Today» and «Tomorrow» a touch away.
- **A corrected time is not read from the calendar again.** The plan read on every correction of
  the date or the times; the read is of a date, so a new time weighs the same read (`DraftDay.of`
  on it), with no query. A new date reads.
- **«Choose a date»**, not «Choose date and time»: it opens the date picker, and the proposal
  that follows offers «Add a time» as any whole day does. One button, one thing.
- **A wrong weekday is said the other way round**: "The date is Saturday 12 December, not a
  Thursday." / "La data è sabato 12 dicembre, non giovedì.", not "12 December is a Friday." The
  plan's sentence names neither the weekday the text wrote nor that the two disagree, and its
  Italian needs an article that changes with the number (l'8, l'11, il 1).
- **The switch stands before the text**, not after it: under a long email it would be screens
  down, and it decides what the button under it does. It is not drawn where no app can take the
  event.
- **The underlined parts are targets laid over the text**, where its layout puts each, one node
  each with its label ("Date: 12/12/2026"), tagged as packed targets: words stand as near one
  another as the text writes them. Every part is also a chip or a field above, with a finger's
  room, so no correction needs the small target.
- **A new start keeps the length** of a start and an end read as clock times: "from 10 to 11"
  moved to 15 ends at 16.
- **Corrections live in memory.** After the process is put away the text is read again from the
  saved state, as the first time; a text over 50,000 characters is not kept there (the saved
  state travels in a transaction with the task's), and the door that brought it gives it again.
- **The view model's tests have no fake source**: `CalendarSource` is a class, and Today's and
  the month's view models have no tests to follow. They run the real source and the real observer
  over a provider registered under the calendar's authority, as `:core:calendar`'s own tests do.
- **Two shared pieces changed, both found by the sheet's tests.** `SwitchRow` said "switch" and
  never whether it was on (a `clickable` row around a `Switch` with no callback has no state):
  it is `toggleable` now, so «Attach the message» and Settings' switches say on or off to a screen
  reader (read in the semantics tree, not heard yet: 11.7's TalkBack check; `CHANGELOG.md`, Fixed).
  And `assertAccessible()` cut a sheet's scrim, a control as large as the window, by each
  of the sheet's controls in turn, and found 42dp of it under a tall sheet (the month's sheet is
  short, and never showed it): a pane with a title covers what is under it as a bar over a page
  does.

**What it does not do.**

- No hand-off and no way back: the route gives the `FilledEvent` to its caller, and `Done` is
  11.5's.
- A text longer than what is read (4,000 characters) is shown up to there, with the note.
- No picture for the README: 11.6's.

**For the phone, in 11.7**: the keyboard over the sheet with the title's field in it; Material's
date picker at a large text size; TalkBack on the underlined parts and on the two switches; the
sheet on a small phone.

**What step 11.5 finds.**

- `FromTextRoute(onOpen: (FilledEvent) -> Unit, onClose: () -> Unit)` in `:feature:fromtext`: the
  activity sets it as its content, in the theme, and calls `viewModel.start(text, subject,
  order)` once (`NumericDateOrder` from the phone's language, as 11.1 says). `start` again, on a
  rotation, is ignored; after a restore the view model has read its saved text already, and
  ignores it too. `read(…)` replaces the text (Phase 12's field).
- `onOpen` is given `Proposal.filled`: 11.5 records `NewEvents.keys`, then starts
  `CalendarIntents.insert(event)`. The route calls `viewModel.reread()` at every `ON_RESUME`
  already: the way back starts there.
- `Done` is a third `FromTextUiState`, with its branch in `FromTextContent`; `show(which)` is
  «Propose it».
- The label is `from_text_label` in the module's strings, in both languages.
- Nothing runs before `start`; the flows stop five seconds after the sheet's collection ends,
  and the observer goes with them (§9).
- In the module's tests: `FromTextSample` (texts, days, states), `SheetFrame`, and a
  `FakeCalendarProvider` that answers by window and counts what it was asked.

### Step 11.5 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.5". Built on `claude/from-text`, after 11.4. The feature is whole
from here: a text selected or shared opens the sheet, the sheet hands the event to the calendar
app, and back on it Tempo says the event is saved. What is left is words about it (11.6) and the
phone (11.7).

**What was built.**

- `:app`, `FromTextActivity`: the two doors. In the manifest: exported, `excludeFromRecents`,
  `taskAffinity=""`, label `from_text_label`, theme `Theme.Tempo.Sheet`, and two filters,
  `ACTION_PROCESS_TEXT` and `ACTION_SEND`, each with the default category and `text/plain`. In
  `onCreate`: `setResult(RESULT_CANCELED)`, `setRecentsScreenshotEnabled(false)`, the text read
  from the intent, and with none `finish()` before anything is drawn. It gives the text to the
  view model once (`start`), sets `FromTextRoute` as its content in the reader's appearance, and
  opens what the sheet asks for: `CalendarIntents.insert(event)` and `CalendarIntents.view(event)`.
- `:app`, `shell/HandedText`: what an intent hands over. `EXTRA_PROCESS_TEXT` for a selection;
  `EXTRA_TEXT` and a subject that is not blank for a share; both read as a `CharSequence` (a
  styled text gives its words). Null for no text, a blank one, a share of a file, another action,
  and an extra of another kind or one that cannot be unpacked (another app wrote the intent: no
  crash). The text is kept as received, not trimmed: the sheet underlines in it. Not a data class,
  so no `toString` carries the reader's words into a log or an exception's message.
- `:app`, `Theme.Tempo.Sheet` (translucent, a transparent window, no window animation, no dim of
  the window's own: the sheet brings its scrim) and `shell/ReaderTheme`, the reader's appearance
  as a composable (`ThemeMode?.isDark()`, `ReaderTheme(settings)`): `MainActivity` applied it
  inline, and now both activities apply the same one.
- `:core:domain`, `text/WayBack`: the dates read around a hand-off, what they held, and the event
  saved (§6). `TextEvent.order(pattern)`: the numeric order from a locale's day-and-month pattern.
- `:feature:fromtext`: `FromTextUiState.Done` and `SavedEvent`; the view model's `leaving()`
  (suspending: the dates read, the ids kept, then the caller opens the editor), its look on the way
  back and `REVEAL_WINDOW`; `FromTextRoute(onOpen, onView, onClose)`; the sheet's «Done»
  (`DoneContent`); six strings and one plural in each language. `FromTextTags` is public now, as
  Today's and the first run's tags are, for the app's own test.
- `docs/device-checks/from-text.md`: 11.7's eight checks, each with what is expected.

**«Done», as drawn.** A check in the new-event button's colour (`secondaryContainer`: the accent
stays "now") and "Done: it's in your calendar." / "Fatto: è nel tuo calendario.", a heading and a
polite live region, so a screen reader says it as the reader comes back. Under it the event as the
calendar holds it, one node: its calendar's mark, its title ("(No title)" where the reader saved
none), and when: "Sat, 12 Dec · 10:30 – 11:15", "Sat, 12 Dec · All day", "From Sat, 12 Dec to Mon,
14 Dec", the year where it is not this one. With appointments left in the text: "There's another
appointment in the message." / "C'è un altro appuntamento nel messaggio." (a plural: "There are 2
more appointments in the message.") and «Propose it» / «Proponilo» («Propose the next one» /
«Proponi il prossimo» when more than one is left), which shows the first not yet saved. At the
foot «See in calendar» / «Vedi nel calendario», drawn only where an app opens the event's page,
and «Done» / «Fine»: the sheet's one filled button, except where «Propose it» is (then «Done» is a
text button: one filled button to a sheet). A draft found saved stays so while the sheet is up:
shown again with the arrows, it says «Done» again.

**What was measured.**

- Tests. `WayBackTest`, 15: the dates for a date to come, a past one and today; the window as the
  agenda's; nothing saved; the event saved, moved in the editor, of a whole day; an event that was
  there and moved (not it); one that went (not it); a series, at its first occurrence; the first
  of two; a cancelled one; an event in a hidden calendar and a declined one (found); no events
  before. `NumericOrderTest`, 4. `FromTextViewModelTest`, 31 (12 new), with the real source and
  observer: the dates read on the way out (2 Dec 2026 to 12 Jan 2027 for the booking of 12 Dec
  read on 3 Dec), «Done» from the provider's row, `canView`, a hidden calendar, an event written a
  moment after the return, nothing saved, an event moved meanwhile, the minute passed, a second
  return, two appointments each found, no permission, another text read. `FromTextScreenTest`, 63
  (13 new): «Done» in each shape above, its actions, Italian, the dark theme, twice the text
  size, the real sheet; `assertAccessible()` on each; the screenshots looked at (`from-text-done*`).
  `HandedTextTest`, 10. `FromTextActivityTest`, 14, through the real Application and its graph:
  the manifest offers Tempo for a selection and for a share of text and not for a picture;
  exported, out of the recents, no affinity, the sheet's theme; the label in both languages; each
  door gives the view model its text, the share its subject as the title; the phone's region
  decides "3/4" (3 April in the United Kingdom, 4 March in the United States); a blank selection
  and a share with no text finish at once with `RESULT_CANCELED` and no data; «Open in calendar»
  starts `ACTION_INSERT` with the title and the message, and the sheet stays under it; «Cancel»
  finishes.
- `test`, `spotlessCheck`, `:app:lintDebug`, `:app:checkForbiddenPermissions` green;
  `:app:assembleDebug` builds the APK.
- **The permissions.** The debug build's merged manifest (`:app:processDebugMainManifest`) on this
  branch and on `main` (`0da00e9`, built in a worktree apart): the same six `<uses-permission>`
  lines, `READ_CALENDAR`, WorkManager's four (`ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`,
  `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`) and androidx.core's own
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; no `<permission>` in either. What the manifest
  gained is the activity and its two filters. No dependency: the version catalog is `main`'s.
- **Which task each door opens the sheet in, and where Back goes.** No phone was on `adb`, so
  this is read in the platform's source (AOSP, `android-14.0.0_r1`) and left to 11.7's check 4 to
  see. The selection menu: `Editor.ProcessTextIntentActionsHandler.fireIntent` calls
  `TextView.startActivityForResult(intent, PROCESS_TEXT_REQUEST_CODE)` with
  `EXTRA_PROCESS_TEXT_READONLY` for a text that cannot be edited; an activity started for a result
  is in its caller's task, whatever its affinity. So the sheet stands in the other app's task, on
  the page the text was selected in, and Back (or «Cancel», or a touch outside) finishes it and
  shows that page. The share sheet: `ChooserActivity.modifyTargetIntent` adds
  `FLAG_ACTIVITY_NEW_DOCUMENT | FLAG_ACTIVITY_MULTIPLE_TASK` to a send's target, and
  `ActivityStarter` turns a new document with no result asked into a new task: the sheet is the
  root of a task of its own, which the recents do not list (`excludeFromRecents`), over the app it
  was shared from, since its window is translucent; Back finishes that task and the app shared
  from is in front again. In neither is one of Tempo's pages under the sheet (`taskAffinity=""`
  keeps it out of `MainActivity`'s task). Two things only the phone says: where a calendar app
  puts its editor (in the sheet's task, or one of its own), and so what the recents offer while
  the editor is open; and what apps with a selection menu of their own do.
- **The recents' picture.** `ActivityRecord.shouldUseAppThemeSnapshot()` is true once
  `setRecentsScreenshotEnabled(false)` was called: the task's card is drawn from the theme, not
  from the screen. From the selection menu the sheet is the top of the other app's task, so that
  app's card is blank while the sheet is up; from Share there is no card.
- **No starting window.** `ActivityRecord` shows none for a translucent or floating window
  (`windowIsTranslucent || windowIsFloating`): no splash of Tempo's flashes over the other app.
- **The cold start.** `TempoApplication.onCreate` on this path: Hilt's graph, built lazily (the
  activity asks for the settings and the view model, nothing of the widgets'); `widgets.start()`,
  which launches a collector of the settings on `Dispatchers.Default` and returns (the settings
  are read from their file once, and the activity needs them anyway to dress the sheet); one call
  to the package manager for the version; and the widget picker's previews, launched on
  `Dispatchers.Default`: below Android 15 they return at once, from 15 on they read one stored
  number and return, except at the first start of a new version, when the two cards are drawn
  for the picker. Nothing of it waits on the main thread. `NewEventShortcut.publish` is
  `MainActivity`'s and does not run. **Nothing there should wait.** The one piece of work that is
  not the sheet's, the previews' drawing, happens once per version, on a worker thread, and only
  if that version's first start is a door's; moving it would need somewhere later to run it, and
  nothing of Tempo runs later by itself (§9). Whether the process's own start is felt is the
  phone's to say: 11.7's check 8, and the open box on a Baseline Profile (§15, Open) is where a
  slow one would go.

**What changed from the plan, and why.**

- **The saved event is found by its id, in `WayBack`, not by `NewEvents`.** The plan recorded
  `NewEvents.keys` and asked `NewEvents.first`: keys of an event's id and its start, made for
  Today's list. Over 33 days and more, with the reader away for as long as an editor takes, an
  event that was already there and moved (a sync, a drag in the calendar app) is a new key, and
  the sheet would have said «Done» with someone else's meeting. By id it is not new. A recurring
  event saved is one id with many occurrences: the first in the window is shown. `NewEvents`
  also works on an `Agenda`, which is filtered by the reader's choices; `WayBack` takes the
  instances as read, so nothing has to be unfiltered. ADR 0006's decision 7 names `WayBack` now.
- **The read on the way out is awaited.** «Open in calendar» calls the view model's `leaving()`
  and opens the editor when it returns (one read of the provider, off the main thread; a second
  touch meanwhile opens nothing twice). Started and not awaited, a fast
  save could be in the "before".
- **`REVEAL_WINDOW` is the sheet's own minute**, the same length as Today's and the month's:
  features do not depend on each other, and the constant is a line.
- **Without the calendar's permission there is no «Done».** Nothing can be read on the way out
  or on the way back: the proposal stands, and the sheet says nothing it has not seen.
- **The numeric order comes from the phone's locale** (`LocaleManager.systemLocales`), not from
  the language Tempo is set to speak in the per-app picker: that one is "en" or "it" with no
  region, and "en" alone reads "3/4" as the Americans do. Asked of Android as the pattern for a
  day and a month (`DateFormat.getBestDateTimePattern(locale, "dM")`), read by `TextEvent.order`.
- **The sheet goes down before the activity finishes** (`sheet.hide()`, then `close`): «Cancel»
  and «Done» otherwise cut the sheet off the screen with the window.
- **A share with no text finishes in silence.** The filter is `text/plain`, so a picture never
  offers Tempo; a `text/plain` file shared as a stream does, and has no `EXTRA_TEXT`. Tempo does
  not open the file (it would be reading what it was not handed as text) and has no page to say
  so on: the sheet does not come up. If the phone shows this is met in practice, a line said in a
  sheet is 11.6's or a later step's to add.
- **`setResult(RESULT_CANCELED)` first thing**, not at the end: whatever way the sheet is left,
  the selection is given nothing, and a text that can be edited is never replaced.
- **One filled button on «Done»**: «Propose it» where there is one, otherwise «Done».

**What it does not do.**

- It does not look for the event once the sheet is gone: closed before the calendar app wrote,
  the event is in the calendar all the same, and nothing says so.
- It does not tell two new events apart: saved one and, in the same minute, another synced in
  from elsewhere, the first to start is shown.
- A return that is not the return (anything that brings the sheet in front before the editor
  closes) would start the minute early; Today's same rule has not met one on the owner's phone.
  Check 4 of the device checks tries it with the "Open with" chooser.

**What step 11.6 finds.**

- The feature works end to end in the debug APK: the guide's chapter and the README's picture
  describe what is there. The words on screen are in `feature/fromtext`'s strings; the guide's own
  are 11.6's.
- For the README's picture: `FromTextSample` (`state()`, `done()`), `SheetFrame`, and the
  screenshots in `feature/fromtext/build/screenshots` (`from-text.png` the proposal,
  `from-text-done.png` the end).
- The privacy paragraph's facts: Tempo is given one text by the reader's own gesture, reads it in
  memory, keeps it nowhere (the saved state aside, which the system holds for the sheet's task),
  sends nothing, and writes nothing: the calendar app saves the event. With «Attach the message»
  on, the text goes into the event's notes and with them wherever that calendar syncs.
- §8 and §10 have the two doors; the changelog's `[Unreleased]` says nothing of the feature yet
  (11.4's fix of the switches for a screen reader is under Fixed).
- `docs/device-checks/from-text.md` is written; 11.7 runs it on the CI's APK of the branch.
- The log stands at 78 KB with this entry: 11.6's will pass the ~80 KB of «How it is made». As
  at Phase 10's (§15, Open, «Archive 03»), it is not archived in the middle of a phase: 11.6 opens
  the box in Open, and the archive is made at the phase's close.

### Step 11.6 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.6. Poi pusha tutto github e crea la PR. Provo l'APK che crea la CI.
Non fare compilazioni qui in locale in questa ultima fase se non strettamente necessario." Built on
`claude/from-text`, after 11.5. Words only: the feature is as 11.5 left it.

**What was built.**

- **The guide**: a chapter after «Your calendar app does the writing», «From a message» / «Da un
  messaggio», under a new icon (`TempoIcons.Message`, a bubble with two lines, drawn as the
  others are). One paragraph and four things: «Two ways in» (the selection menu's «Create event»,
  which may be behind the three dots, and Share); «What it proposes» (the title, the date, the
  time and the place underlined where they were read, the day's sentence, both languages, a
  touch on an underlined part, a date asked and never guessed, several appointments one at a
  time); «Your calendar app has the last word» (nothing saved until saved there; back on the
  sheet Tempo says it is there when it finds it); «The message stays yours» (only the text handed
  over, no access to messages, email or notifications, no copy kept, nothing sent, and what
  «Attach the message» does: the text in the event's notes, and with them wherever that calendar
  syncs). The chapter names a door, which the guide's rule against teaching a control would keep
  out: this feature has no place on any of Tempo's pages, and the guide is where it is found
  (§11, 11.6: "the first run gains nothing").
- **The README**: `docs/screenshots/from-text.png`, by a `ReadmeScreenshots` class in
  `:feature:fromtext`, with its cell in the table; a paragraph in «What Tempo is» (a text is read
  only when the reader hands it one; no access to messages, email or notifications; no copy, sent
  nowhere); a line in the features; a clause in «Private by design»; `fromtext` in the project's
  structure. No dashes.
- **The changelog**: `[Unreleased]`, Added, first.

**The picture.** The sheet for the clinic's booking (the corpus's public health shape, in
English), on a Saturday with a breakfast before the visit and a lunch after, so the day's
sentence says from when to when the reader is free. Behind it, not the plain ground the module's
tests draw the sheet on, but a stand-in for the app the text came from: who wrote and the message
in a bubble, under the sheet's scrim, in the theme's own colours and in no app's look. The
picture then says the one thing a sheet alone does not: that it stands over the message.

**What was measured.** By the owner's word, nothing was built here that the CI builds: no full
`test`, no lint, no APK. Two Gradle runs only: `spotlessApply`, and one that draws the README's
picture (a committed file no CI makes) and runs `GuideScreenTest`, whose screenshots were looked
at: its nine tests green, after one of the two new
ones was corrected (it looked for a line under the fold without scrolling to it: the CI would have
been red on it); the chapter in both languages; the walk at twice the text size on a small phone,
35 screens where it was 29 (`maxScreens` raised from 40 to 50, so the walk still reaches the end).
The rest is the CI's on the pull request (formatting, the forbidden permissions,
every test, lint, then the APKs), and its result is the pull request's.

**What changed from the plan, and why.**

- **The privacy paragraph is in «What Tempo is»**: the README has no section on privacy, and that
  is where it says what Tempo reads and does not write.
- **The picture has a message behind the sheet**, as above; the plan asked for the sheet.
- **Archive 04 waits.** With this entry the log passes the ~80 KB of «How it is made». As at
  Phase 10's close, it is not archived in the middle of a phase whose steps point to this log's
  entries by name: a box in Open, closed at Phase 11's close (after 11.7 and the merge).

**The pull request.** Opened with this step, by the owner's word, titled as the phase: the
branch's eight commits (11.1 to 11.6), what changes for the reader, how it is built, what was
checked, and 11.7's eight checks still to do on the phone, from `docs/device-checks/from-text.md`.
Not to merge before them: the merge is the owner's.

**What step 11.7 finds.** The CI's debug APK of the branch; `docs/device-checks/from-text.md`;
and, for what the phone says, §15's «Step 11.3 built» (a whole day handed over) and «Step 11.5
built» (the tasks, Back, the return, the cold start).

### The review before 11.7, and its corrections (owner, 4 Dec 2026)

Asked: "Prima di chiudere con lo step 11.7 fai una review di controllo del codice fatto nella fase
11", and, on its findings: "Correggi tutta la tabella e anche tutti i punti lato Android come
pensi sia meglio fare. Non lasciamo punti aperti. Poi pusha così parte la CI e provo l'apk che
genera." On `claude/from-text`, after 11.6, before the phone.

**How it was reviewed.** The Android side read whole (the activity, the manifest, the door, the
view model, the sheet, `DraftEdit`, `DraftDay`, `WayBack`); the parser read in two halves, and
every suspicion run as a throwaway test on the texts that would show it, deleted after. Nothing
crashed, no span left its text, no rule of the phase was broken (no permission, no log, no
regular expression, the text in no exception's message). What was found were misreadings: common
shapes of a message read wrong and said with no note, two of them a date made up, against "never
a guessed date". All corrected here, each with its test first; §4.8's rules say them in place.

**The parser, dates and times** (§4.8, rules 2 to 13).

- A weekday and two figures with a dot are that weekday's hour ("giovedì 10.30" was 30 October of
  next year, with no time); a date only where it falls on that weekday within ninety days, or
  after "il".
- Two figures with a slash that count something are no date: "24/7" and "7/7" with no date's word
  before them, a pair before a unit ("10/15 minuti", "3/4 persone"), after an hour's word
  ("verso le 5/6"), alone in brackets at a line's start ("(1/2)"). "H24" is no hour.
- A range's end is not taken on trust: a figure that counts something ("ore 20:00 - 4 persone"),
  a phone number's first group, a word that is a number only where an hour is expected ("- sei
  pregato") end nothing; "from 3 to 5 days" is no time.
- A «not a date» word with no colon is a label only before figures, and silences those figures,
  not its line: "Codice prenotazione 4512, visita il 12/12/2026 alle 10:30" and "Phone interview
  … on Thursday at 2pm" read their date. With a colon, a full stop or an emoji, as before.
- A part of the day after a range's end speaks for its start ("dalle 8 alle 10 di sera" is 20 to
  22); "il 12 di mattina" is the 12th, with `VagueTime`; "alle 12 di notte" is midnight; a quarter
  is taken off after rule 5 ("alle 7 meno un quarto" is 6:45, "alle 1 meno un quarto" 12:45);
  "primo dicembre 2027" keeps its year.
- A time written beside the chosen date is not beaten by a labelled time elsewhere ("Orario:
  9-13", the opening hours); the time label's path asks what the date label's asks ("⏰ 15 minuti
  prima" is no hour); "tra 2 sett" is two weeks, "giù" no June, "grazie alle 3 colleghe" no hour,
  a price after its word no hour; a date and its time in one run ("12/12/2026-10:30") are read
  each; "corso" before a date is a course, not a street.
- An email address or a link followed by punctuation, or in brackets, is set aside whole. The cap
  of 4,000 ends at the last space before it (`TextEvent.readLength`, which the sheet now shows
  the text by): "12/12/2026" is never read as "12/12/20".

**The parser, titles and places** (§4.8, rules 13 to 16).

- The words between a date and its own time are the title ("Giovedì calcetto alle 20" had none):
  what lies between two dates is still the second one's.
- A greeting is skipped with its title's tail ("Gentile Sig.ra Rossi," left "Ra Rossi, la
  aspettiamo"), and one with no comma does not take the appointment's first word.
- Italian "a" makes no verb of the appointment's word: "cena a casa mia venerdì alle 8" is a
  dinner, at 20:00, and two of them are two drafts. The evening's word must be in the hour's own
  sentence, and one of yesterday's is no appointment ("Grazie per la cena di ieri! Ci vediamo
  lunedì alle 8" is 8:00).
- 🏥 🏢 🏠 📌 label a place only where what follows reads as one (no appointment's word first, no
  date, no time on the line): "🏥 Visita cardiologica" is the title again. 📍 and the words with a
  colon are as before.
- "appuntamento da/con" needs a name, a trade or an article ("da confermare" named no one); a name
  in capitals comes out of them ("Dott. Verdi", "Appuntamento · Poliambulatorio San Luca"), and a
  name too long is cut, never "Appuntamento ·" alone.
- A street's number is no amount and no count ("Corso yoga 80 euro"), a small "via" after a plain
  word is the preposition, "presso di noi" no place, "sala d'attesa" whole; no address, link or
  stray bracket in a title or a place; an email's subject is cleaned as a title is; English words
  right after a date are the title's ("Tomorrow team meeting").
- A draft's alternatives never hold another draft's date. `Places.nameWord` is a loop (a text
  built for it overflowed a 256 KB stack).

**The Android side.**

- **`WayBack` reads no years.** A draft's date more than 62 days from today (`DAYS_APART`) is
  read with its own month and today's, two reads, and not the stretch between: the old one window
  held in memory every event from today to a deadline of 2030, twice, before the editor opened.
  The platform's provider was read for it (`CalendarProvider2.acquireInstanceRangeLocked`, on the
  AOSP mirror): a query past what it has expanded makes it expand every recurring event up to
  there, and keep it. Any read of a far date costs that; the one on the way out no longer adds
  the years' rows to it.
- **A date that has passed is not read**: `DraftDay.of` answered nothing for it, and the query
  was made all the same. The sheet says it is past; without the permission it no longer says, of
  that day, that it cannot read it.
- **A calendar app that does not open is said.** `startActivity` failing (the app removed since
  the sheet looked, or refusing the event) left a button that did nothing: `notOpened()` now
  forgets the hand-off and the sheet says no app can create the event, until the reader's next
  return. And the notes are cut at 20,000 characters with «…» (`CalendarIntents.NOTES_LENGTH`):
  the message attached was the whole text, and an intent too large opens nothing.
- **The phone turned is no return.** `FromTextActivity.onStop` says `turning()` when the activity
  goes to be drawn again; the `reread` that follows does not end the minute's look, and starts it
  where the phone was turned while the reader was in the calendar app.
- **«Add a place»** touched and not yet written in survives a rotation (`rememberSaveable`); the
  activity's comment says what the view model does after the process was put away (it reads the
  text again: the corrections are a rotation's to keep, not that).

**What was left as it is, and why.** A lexicon's homographs ("first class", "This is a test"): by
design, shown and corrected. "at 3 locations" is still 15:00: the comment that said otherwise was
corrected, since telling a plain noun from an hour's needs words this vocabulary does not have.
In a text all in capitals, "APPUNTAMENTO CON ANNA ROSA" names no one (it cannot be told from "CON
URGENZA") and the title is the sentence's. The title made from a first sentence is still the
text's first, also where the date is in the second ("Grazie per la cena di ieri" over "Ci vediamo
in ufficio"): the hour is right, the title is the reader's to change. Which draft a labelled place
goes to among several.

**What was measured.** `spotlessApply`; then one run of `test`, `:app:lintDebug` and
`:app:checkForbiddenPermissions`, green: `:core:domain` 607 tests,
`:core:calendar` 42, `:feature:fromtext` 101, `:app` 34. No test that was there had its
expectation changed. The review's own texts were read once more after the corrections, in a
throwaway test, and came out as written above. Nothing here changes what the sheet looks like:
no picture was drawn again. The parser on 4,000 characters of its worst shapes stays well under
100 ms on the JVM.

**What 11.7 finds.** The same eight checks, on the APK of this commit; in check 2, the shapes
above are worth a try on the phone ("giovedì 10.30", "Giovedì calcetto alle 20", "Gentile Sig.ra
…", a line of "Codice prenotazione …" before the date); check 4 gained the rotations.

### The titles the review had left, corrected (owner, 4 Dec 2026)

Asked, of what the entry above left «as it is»: "Quello che è 'rimasto per scelta' lo condividi
onestamente?" Not all of it: tried on ordinary messages, the title made from a text's first
sentence was wrong whenever a sentence came before the appointment ("Ciao Marco, come stai? Ci
vediamo giovedì alle 18 al bar." was titled "Come stai"), which is how a chat is written; and a
count was taken for a title. Then: "Procedi con le correzioni che suggerisci (tutte quelle che
ritieni giusto sistemare)". This entry changes the one above, «What was left as it is»: its
fourth case is corrected here. Same branch, after it.

**What changed** (§4.8, rules 5, 14 and 15, in place).

- **The made title is the sentence that says when** (rule 14 (d), which was "the first
  sentence"): the sentence that holds the draft's date, or its time where there is no date,
  without the date, the time and the place. The text's first sentence only when that one leaves
  no words of its own: nothing, or only what a preposition brings in ("Saggio di danza. Sabato
  alle 17 in palestra." is still "Saggio di danza"). "Ciao Marco, come stai? Ci vediamo giovedì
  alle 18 al bar." is "Ci vediamo al bar"; "Thanks for yesterday! Let's meet on Monday at 9 at
  the office." is "Let's meet at the office". What comes before it (an appointment named, the
  weak word with who sent it, the subject) is as it was. §11's step 11.2 still says "the first
  sentence": the plan as it was written.
- **A count is no title.** A word of the lexicon that a figure counts of something else is not
  the appointment ("Corso yoga 10 lezioni" is "Corso yoga", not "Lezioni"), and a made title ends
  before a bare price or count ("Corso yoga 80 euro, inizio …" is "Corso yoga"; "… ore 20:00 - 4
  persone" has no title, and the field is the reader's). One brought in by a preposition or an
  article stays ("il tavolo per 4 persone", "Festa per i 18 anni di Luca"), and a share ("20% di
  sconto") ends nothing.
- **A street after a plain word** is a street where it has its name's capital and its number
  ("ci vediamo via Roma 3 domani" is the place "via Roma 3"): the first correction's small "via"
  had taken it for the preposition. "via Satispay 15 euro", "via PEC 3 documenti" stay none.
- **A moment is no appointment**: "dopo", "prima di", "after", "before" and an appointment's word
  say when, not what ("Dopo cena ci vediamo alle 9 da me" is "Ci vediamo da me"), and an
  evening's word there still moves the hour of its own sentence (21:00; rule 5).

**What it costs, known and left.** An announcement followed by an invitation now takes the
invitation: "Festa di compleanno di Luca! Vi aspettiamo sabato alle 16 da noi." was "Festa di
compleanno di Luca" and is "Vi aspettiamo da noi" (no word of the lexicon in it: "festa" is not
one). It cannot be told from "Thanks for yesterday! Let's meet …" without a list of verbs, and of
the two mistakes this one still titles the appointment, where the old one titled the small talk.
A moment covers only the appointment's word ("Dopo la visita cardiologica ci vediamo al bar" is
titled badly). "passa via Verdi 12 quando vuoi" is no place: a plain word after the number cannot
be told from "via PEC 3 documenti". The other cases of the entry above stand: the homographs, "at
3 locations", a name in a text all in capitals.

**What was measured.** `spotlessApply`; then one run of `test`, `:app:lintDebug` and
`:app:checkForbiddenPermissions`, green: `:core:domain` 614 tests, `:feature:fromtext` 101, `:app`
34. Three expectations changed, all of them tests the entry above had added (the two texts of
yesterday's dinner, and "Corso yoga 80 euro, inizio"); no older one did. The texts above were
read once more after the change, in a throwaway test, and came out as written here.

**What CI found, and its correction.** The push's run failed at rule 12's guard ("four thousand
characters of words and figures are read at once", under 100 ms): the count's rule asked every
figure of a run how long its run is, so "1/1/1/…", 2,000 figures joined, was read in a time that
grew with the square of its length: 55 ms on the machine the round was measured on, under the
guard, and over it on CI's. A run is now asked at its first figure only (`Tokens.startsRun`):
0.65 ms, and twice the text takes twice the time. Six texts of this round's rules joined the
guard's list (figures and commas, counts, moments, short sentences), each read in under 1.5 ms.
Measured again after it: the same gates, green.

### Phase 11 checked on the phone (owner, 4 Dec 2026)

The APK of commit `ff093fc` (PR #39), from the CI's run of the push: the branch with the
review's corrections and the two entries above. The owner, of step 11.7's checks
(`docs/device-checks/from-text.md`): "Ho fatto i test indicati e mi sembra ok". The word is on
the whole. Not said one by one: which calendar apps the hand-off was tried on, and whether
TalkBack (check 7) could be run, which on 26 Nov 2026 the owner had no way to do (Open, «TalkBack
on Phase 10's new places»); the tests pin the sheet's labels, its roles and its touch targets,
and what a device adds is the order and how it reads aloud. Step 11.7's box in §11 is ticked.

**What the entry above left, asked again.** The owner: "Le cose che restano sbagliate pensi che
si possono sistemare con semplicità o meglio per ora lasciare così?" Answered, each case looked at
in the code: left as they are. An announcement told from small talk needs a list of verbs; "Dopo
la visita cardiologica…" needs to know which word belongs to the appointment, and a rule on a
word's ending would take "Dopo la visita passa da me" with it; "passa via Verdi 12 quando vuoi"
cannot be let in without "via PEC 3" coming back as a place, and a place made up is worse than
one missing; the English cases are grammar. One is a line of the lexicon: "festa", "compleanno",
"party", "birthday" as an appointment's words would title "Festa di compleanno di Luca! Vi
aspettiamo…" by its first sentence. Not added now: the words this review found wrong were nearly
all words a list had let in ("test", "class", the small "via"), "festa" is a holiday too, and
"Buon compleanno! Ci vediamo sabato alle 20" would be titled "Compleanno". They are better chosen
from the messages the owner receives, after some weeks of use; nothing is built or planned of
it. All but one of these are titles and places, seen on the sheet and corrected there before the
hand-off; "at 3 locations", read as 15:00, is the one that proposes a time. The owner then: "Si,
spunta la casella e pusha tutto. Poi faccio merge."

With this entry the pull request is ready for the owner's merge. After it, the box in Open:
archive 04, and Phase 12's step 12.0.
