# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in
this repository.

## What this repository is

**Tempo** ("time") is a private, battery-friendly Android clock and agenda (Kotlin / Jetpack
Compose Material 3, Glance widget). It shows the time, the date and the day's events in one calm
view, in the app and on a home-screen widget that never scrolls, and the month at a glance on a
page opened from it (Phase 9, `docs/adr/0005-the-month.md`). It **reads** the phone's own
Calendar Provider (every account the phone syncs) with `READ_CALENDAR` alone, and hands every
change (view, create, edit) to the reader's calendar app through Android's intents. No account,
no ads, no internet permission at all. It belongs to a small family of single-purpose apps by
callbackdev, with **Chiaro** (weather), **Passo** (step counter), **Saldo** (finance) and
**Tetto** (budget): same developer identity, same build and release setup, and the same visual
language. Its build and
structure are Passo's, carried over.

Source of truth:

- `VISION.md`: the product. Principles, v1.0 scope, non-goals, the corrections made to the
  owner's concept, key decisions, success criteria, **the open questions**, glossary.
- `PLANNING.md`: the architecture, the calendar engine (§4), the data model (§5), the derived
  views (§6), the widget (§7), battery rules (§9), permissions (§10), and the phased plan with
  checkable steps (§11). **Keep it updated as work progresses**: tick the boxes, and record
  every decision and deviation with its reason in §15 (and as an ADR in `docs/adr/` when it
  is architectural). Since 2 Nov 2026 it is split, as Chiaro's:
  - **Write only in `PLANNING.md`**: a new `###` section at the end of §15's log, dated, with
    who asked. A box ticked or opened goes in §11 (a phase's step) or in §15's Open list.
    §1-§10 and §12-§14 are the living specification: they change in place, with the code.
  - **`docs/planning/NN-<period>.md` is the archive**, the closed periods of the log from
    Phase 0 on, with the phases they closed, **frozen**: never edit it. A decision that changes
    an archived one is written in `PLANNING.md`, naming the archived file and the section or
    entry it changes.
  - **To find a section** cited by name or date in the code ("PLANNING.md §11 Phase 3",
    "§15, 9 Oct 2026"), grep `PLANNING.md` first, then `docs/planning/README.md`, the index of
    every archived heading and dated entry with its file and line, and read from that line.
    Never load an archive file whole.
  - **Archive** when the log passes ~80 KB or at a release, whichever first, as `PLANNING.md`
    "How it is made" says, then run `python3 tools/planning_index.py` (`--check` tells if the
    index is behind).

Work one phase at a time, starting from the phase's section in PLANNING.md §11. The owner
answered VISION.md's questions on 7 Oct 2026 (VISION, "The owner's answers"; PLANNING §15); a
new question is written in PLANNING §15's Open list and asked before it is built.

## Build and commands

Stack: Kotlin 2.4 (compiled by AGP 9's built-in Kotlin), Compose Material 3, Hilt, DataStore,
Glance, WorkManager (Glance's, pinned); Gradle 9.8 / AGP 9.5, version catalog in
`gradle/libs.versions.toml`, convention plugins in `build-logic/`. **No Room**: Tempo stores no
event. Package/applicationId: `com.callbackdev.tempo`. minSdk 34, compileSdk 37.2, targetSdk 37 (Passo's). Java 21.

- Build debug APK: `./gradlew :app:assembleDebug` (output: `app/build/outputs/apk/debug/app-debug.apk`)
- All unit tests: `./gradlew test`
- The Robolectric tests run on Android 17's image (`sdk=37` in each module's
  `robolectric.properties`, since 11 Dec 2026). A test names another image only where the image
  is its subject: `AppLaunchTest` (a start on Android 14, 15 and 17), `DateTimeTextTest` (the
  British short date, which changes with Android 16), and Today's first screen in
  `TodayScreenTest`, held on Android 15's until the owner decides (`PLANNING.md` §15, Open).
- One module: `./gradlew :core:domain:test`; one class: `--tests "com.callbackdev.tempo.core.domain.clock.ClockTest"`
- Lint (every module, via `checkDependencies`): `./gradlew :app:lintDebug`
- Format: `./gradlew spotlessApply` (CI runs `spotlessCheck`; rules in `.editorconfig`)
- Forbidden-permission check on the merged manifests: `./gradlew :app:checkForbiddenPermissions`
- Installable minified build: `./gradlew :app:assembleRelease -PsignReleaseWithDebugKey`
- Launcher icon: `python3 tools/draw_launcher_icon.py`
- On a machine with no system JDK, prepend `JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"`.
- **Maven Central answers HTTP 429** (Too Many Requests; it happens in the Claude Code cloud
  sandbox): add `--init-script gradle/google-maven-mirror.init.gradle.kts` to any command. It
  puts Google's mirror of Maven Central first, and points Robolectric's own `android-all`
  download at it, for that run only; nothing in the build changes. CI's workflows apply it to
  every run of theirs by themselves (the script copied into Gradle's `init.d`). In the sandbox the SDK is at
  `/opt/android-sdk` (`local.properties`, not committed).

**Convention plugins** (`build-logic/convention`): `tempo.android.application`,
`tempo.android.library`, `tempo.android.compose`, `tempo.android.feature`, `tempo.android.hilt`,
`tempo.jvm.library`. SDK levels and the Java version live in `TempoSdk` / `Tempo.kt`; a module's
own build file only says what is specific to it. The forbidden-permission list is
`ForbiddenPermissionPatterns` in `ForbiddenPermissions.kt`. A Room convention returns (from
Passo's `AndroidRoomConventionPlugin`) only with the first table, and with the owner's approval.

**Version**: `tempo.versionName` in `gradle.properties` is the only place it is written;
`versionCode` is derived (major * 10000 + minor * 100 + patch). `release.yml` refuses a tag
that does not match it.

## Modules (PLANNING.md §2)

| Module | Kind | Holds |
|---|---|---|
| `:core:model` | pure Kotlin/JVM | data classes shared by everything: `EventInstance`, `CalendarInfo`, the provider's codes as enums, `Agenda` (`AgendaDay`, `AllDayEntry`, `TimedEntry`, `FreeGap`), `CalendarPermission`, the settings enums (`ClockFormat`, `DateStyle`, appearance); the event a text proposes (`EventDraft`, every value a `Found` with its `TextSpan` in the text, its title a `DraftTitle`, `DraftNote`, `TextReading`, `NumericDateOrder`) and the event handed to the calendar app's new-event page (`FilledEvent`: its times as the provider stores them, its `toString` without the reader's words): held in memory, never stored |
| `:core:domain` | pure Kotlin/JVM | the calendar engine: `AgendaBuilder`, `AgendaFilter`, `allDayDates()` (UTC), `FreeTime`, `NextBoundary`, `AgendaWindow`, `calendarPermission()`, `EventZone` (an event's own zone, where its clock is not the phone's); the reader's calendars (`CalendarChoices`, `CalendarGroups`) and their colour as a mark (`markColor`, 3:1; `markAlpha`, how quiet it may be drawn); the clock helpers (`uses24Hour`, `untilNextMinute`, `nextHalfHour`, `SecondZone`); Today's views (`DaySentence`, `DaySummary`, `Timeline`, `AgendaSections`, `AlarmDay`, `NewEvents`: the event the reader just made; `TodayMonth`: the current month's marks for Today on a large screen, and the one read that holds them and the agenda); the month's (`MonthGrid`: whole weeks, `MonthPages`, `MonthMarks`: a date's dots and bars, never titles; its dates are `AgendaBuilder.days`, the agenda's own); a text read into the events it proposes (package `text`, PLANNING.md §4.8: `TextEvent.read`, pure, every input given, Italian and English together: the date and the time, the title, the place, and a draft for each appointment the text names, five at most; under it and `internal`, `TextTokens`, `TextDates`, `Days`, `Clocks`, `TextWords`, `TextLabels`, `TextRest`, `Places`, `Titles`, `TextLexicon`; no regular expression, never a guessed date, a title and a place never made up, and the text in no log line and no exception's message; beside it `DraftDay`, what a draft's date already holds, for the sentence said before the hand-off: free, the free time it falls in, what it overlaps, never a string; and `DraftEdit`, the draft as the reader corrects it on the sheet: each value with where it stands in the text or the reader's own, what is still underlined, the two instants it comes to, its notes, the `FilledEvent` handed over; `CorrectedDraft`, the reader's corrections kept apart from each reading of a text that changes (`DraftCorrection`, each a value with what its part said when it was made: the last word on each part is the reader's, written or corrected; `reread`, which appointment of the last reading each new one continues, by place, or by date and start where the count changes); `WrittenText`, whether a text written in the field is a message; and `WayBack`, how the sheet knows the event it handed over was saved: the dates read as the reader leaves for the calendar app and again as they return, and the event whose id was not there, in whatever calendar; `TextEvent.order`, which figure of a date of figures is the day, from the locale's pattern); the widgets' arithmetic (`CardAgenda`, `fitLines`, `AgendaFit` with its `TimeColumn`, `CardSummary`, `WordsDay`, `WordsFit`, `DialArcs`, `DialGeometry`) |
| `:core:data` | Android library | DataStore: `SettingsRepository` (`UserSettings`, only what differs from a default stored); `HomeScreenWidgets`, the widgets as the feature modules reach them (bound by `:widget`) |
| `:core:calendar` | Android library | the Calendar Provider's Android half: `CalendarSource` (Instances, Calendars → `CalendarRead`), `CalendarChanges` (observer, debounced), `CalendarIntents` (view, insert, the insert filled in with a `FilledEvent`: a whole day goes as its dates' midnights in the phone's zone, PLANNING.md §4.7; open a day, `canOpen`), `CalendarDoors` (which of those doors the phone has), `ClockApp` (the phone's clock app, opened by its front door: Today's time and alarm line, a card's time), `CalendarAccess` (the permission); `READ_CALENDAR` and the `<queries>` in its manifest. Tested against `FakeCalendarProvider` under Robolectric |
| `:core:designsystem` | Android library | M3 theme (Chiaro's dresses through Passo), typography, shapes, motion, page gutter and two panes (`PageWidth.kt`), the widget card colours, `TempoIcons`; Passo's settings rows (`SettingsRows.kt`) and `StatusCard`, `CalendarPermissionCard`, `DateTimeText` (times and dates from the locale's patterns), `AgendaText` (the agenda's words, for Today and the widgets), a day's rows as every page that lists a day draws them (`AgendaRows.kt`: `AgendaEventRow`, `AgendaAllDayRow`, `DayHeading`, a name that is a door with its sign, `NameDoor`: › further into Tempo, ↗ out to the calendar app, shared by Today and the month), a month's weeks of dates with their marks as every page that shows a month draws them (`MonthCells.kt`: `MonthWeekdays`, `MonthWeeks`; the month's page turns them under the finger; Today on a large screen draws the current one under its clock, with no day chosen), `ZoneCities` (time zones by their city, from ICU), `CalendarDot`, `CalendarBar`, `DayDial` (the «At a glance» dial drawn in Compose, for Today's hero), `RevealItem` (a row brought into view, glowing once), `NewEventFab` (Today's and the month's new-event button: Material's FAB drawn again, a touch Tempo's field, a long touch the calendar app's new event) |
| `:core:testing` | Android library, test-only | `assertAccessible()` (labels, 48dp touch targets) and `walkPage()`, shared by the UI tests as `testImplementation`; `FakeCalendarProvider`, the provider the view models' tests read through (`:core:calendar` keeps its own) |
| `:feature:*` | Android library | `today` (the clock, the sentence, the agenda, `TodayViewModel`'s ticker and observer; in two panes only, the current month under the clock, its marks read with the agenda: a way in to the month's page, on the date touched), `month` (the month at a glance: the shared grid turned under the finger, the chosen day under it, the way to a far month; read-only and live while visible, as Today), `fromtext` (the sheet that proposes the event read in a text, Phase 11, or written in its own field, Phase 12: `FromTextViewModel` reads the text, a written one after a pause in the typing (`write`, `type`, `clear`), and the draft's date, live while the sheet is up, and keeps the reader's corrections in memory; the sheet is drawn from its state, the text with what was read underlined (in the field, in place: `EventField`, its `FieldMarks` an output transformation; «Paste» only where the clipboard's description says it holds a text, `Clips`); it gives the `FilledEvent` to its caller, once the dates around it are read (`leaving`, which reads at once a text still waiting for its pause and hands over only what the sheet showed), and back from the calendar app it looks for the event saved, for a minute, and says «Done» from the calendar's own row, with the way to its page; the text is in no file and no log), `settings` (formats and the second clock's city, agenda, calendars, appearance, about), `onboarding` (welcome, the permission, the widgets), `guide` (the guide, in Chiaro's shape, from the top of Settings: its chapters closed, each a touch from what it says; from Today's first tip, Today's open) |
| `:widget` | Android library | the two Glance cards («At a glance», the code's `words/`, and «Agenda»), their `TextClock` lines, «At a glance»'s dial (`WidgetDial`: a painted face under the system's `AnalogClock` hands), their looks (`WidgetLookStore`, its own file, not backed up), their settings screen, the doors their touches open (`WidgetIntents`), the refresh (`WidgetRefreshArming`: content-URI work, boundary alarm, receivers; `WidgetUpdater`) |
| `:app` | application | `Application`, `MainActivity` (the reader's appearance, the shortcut's new event), `FromTextActivity` (the two doors a text comes in by, Phase 11: «Create event» in another app's selection menu, `ACTION_PROCESS_TEXT`, and Share, `ACTION_SEND`, both `text/plain`; a translucent window over that app, out of the recents and with no picture there; `Door` reads the intent: a text handed over, or, by Tempo's own explicit action `WRITE_EVENT` (`Door.writing`, with the month's `EXTRA_DAY`), the sheet's field; the sheet is `:feature:fromtext`'s, and it starts the calendar app's editor and the saved event's page), the shell (`TempoRoot`: onboarding, then Navigation 3: Today, and the month, Settings and the guide opened over it; no bar of destinations; the new-event button opens the field's sheet over the page, its long touch the calendar app's new event; a day ahead's name opens the month on that day), `LauncherShortcuts` («New event», and «Write event», the field, each with its icon, published again by an icon's edition), `ReaderTheme` (the reader's appearance, for both activities), DI entry points; wires everything |

Rules: `:core:model` and `:core:domain` stay pure Kotlin/JVM; if a class there needs a `Context`
or a `Resources`, it is in the wrong module. Feature modules depend on `core:*`, never on each
other. All business logic lives in `:core:domain`, with unit tests. A module joins the build in
the phase that brings its first code.

## Invariants (non-negotiable)

- **Never add a forbidden permission** (PLANNING.md §10): `INTERNET`, any `ACCESS_*LOCATION`,
  `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`,
  `WRITE_CALENDAR`, `READ_CONTACTS`, `WRITE_CONTACTS`, `HIGH_SAMPLING_RATE_SENSORS`,
  `BODY_SENSORS*`. The build fails on the merged manifest; a library that adds one is removed or
  patched with `tools:node="remove"`.
- **Read-only.** Tempo never writes the Calendar Provider. Viewing, creating and editing go to the
  reader's calendar app through intents (`CalendarIntents`, PLANNING.md §4.7), and a button whose
  intent nothing can take is not drawn.
- **The Calendar Provider is the only source of events.** No account, no sync, no ICS or CalDAV
  of Tempo's own, no Google APIs. No event is copied into Tempo's storage.
- **All-day events are read in UTC** (PLANNING.md §4.2). Never place one with the phone's zone.
- **Don't change the calendar engine without its tests** for every edge case in PLANNING.md §4.6.
- **Battery first** (PLANNING.md §9): no service of any kind, no polling, no timers while the
  screen is off, no wakelocks of the app's own, no exact or wake-up alarms, no periodic workers.
  The minute ticker and the calendar observer live in a visible page's lifecycle. The widget's
  clock is the system's `TextClock`, never an app repaint per minute; the widget's list and its
  date change on the calendar's content-URI trigger, the next boundary's non-wakeup inexact alarms
  (two for one moment: a ten-minute window, and one that battery saver lets through), and the
  exempt time broadcasts. Nothing else.
- **The widget never scrolls**: a Glance `Column`, never `LazyColumn`; what does not fit is
  counted. Glance drops the eleventh child of a container silently: count them.
- **Calendar colours are data, not roles**: they mark an event, they never colour its text or
  its ground (PLANNING.md §6).
- **Backup is an allowlist** (`app/src/main/res/xml/data_extraction_rules.xml`): the settings
  file, nothing else. Android sends the copy, so the no-`INTERNET` rule stands; say "Tempo sends
  nothing", never "nothing leaves the phone".
- **Every user-facing string is a resource, in English and Italian** (`values/`,
  `values-it/`), with plurals where counts appear. The app language follows the system
  per-app language picker (`locales_config.xml`). Dates and times are formatted with the
  locale's own patterns (`DateFormat.getBestDateTimePattern`), never a hard-coded order.
- **No new third-party dependency without approval**, and its license must be
  GPL-3.0-compatible (Apache-2.0, MIT, BSD).

## Code style

Kotlin official style (ktlint `intellij_idea` via Spotless), no `!!`, `Flow` over `LiveData`,
immutable UI state, MVVM with unidirectional data flow. Code and documentation in English.
Comments explain *why*, not what.

## Design

Tempo keeps the same visual language as Chiaro and Passo, for the app screens and for the widget,
so the family reads as one (`docs/adr/0002-design-language.md`). `:core:designsystem` holds it as
roles (color, type, shape), never as hexes inside a composable: Chiaro's two generated dresses
(`theme/Scheme.kt`, copied through Passo, never hand-edited), Google Sans / Inter / system type,
Chiaro's shapes and springs, and every animation collapses to a fade under reduced motion. Its
principles hold here too: one sentence before any number, every number with the line that says
what it means, no dead tab and no switch for a feature that has not shipped, a section with
nothing to say is not drawn. The month says a date with marks, never titles (a dot an event with
a time, a bar a span of days): a title in a cell is a calendar app's month. Today has two grounds, one for each of its subjects (Phase 10, PLANNING.md §15, 26 Nov 2026):
the clock's (`surfaceContainer` under the hero, the whole leading pane on a large screen, the dial's
face a disc of the page on it; in the page's one column, once the hero has scrolled away, a compact
bar in that ground keeps the date, the time and the two buttons at the top) and the calendar's, the
page itself. The month has the same two (24 Dec 2026): its grid, or its whole leading pane, on the
first (`leadGround`, `LeadGround.kt`), the chosen day on the page. The accent (`primaryContainer`
under the event under way, `primary`) means now and nothing else (on the dial too: only the event
under way is in it, the next one wears its calendar's colour), and the new-event button is the
scheme's second colour. Icons are `TempoIcons` (Passo's drawings), drawn in code. The
launcher icon (the day's page with an amber clock in front of it, on the app's coral: the family's
series of 9 Nov 2026) is written by `tools/draw_launcher_icon.py`: change the script and re-run it,
never its three XML layers. The
first run shows no icon (the family's onboarding frame, PLANNING.md §15, 18 Oct 2026). The Compose UI tests write screenshots to each module's `build/screenshots`:
look at them after changing a screen.

**Accessibility and foldables** (Passo's ADR 0012, from the start): a screen's tests call
`assertAccessible()` on what they draw, and walk the page at twice the text size and on an open
foldable (`walkPage()`); text inks are pinned at 4.5:1 by `ContrastTest`. A page leaves
`pageGutter()` on each side (in a list's content padding, never by narrowing the list), so an
open foldable shows a centred column and a phone upright is untouched. One exception, Today on a
large screen (`docs/adr/0004-today-on-a-large-screen.md`, step 8.7): from 840 dp wide and 480 dp
high (`twoPanes()`, `TwoPanes`) it stands in two panes, the hero beside the agenda, each scrolling
on its own, and the current month under the hero, last in its pane (step 10.5); its tests walk both panes (a tablet on its side and upright, an open foldable over
and under 840 dp, a phone on its side). The month does the same (ADR 0005): the grid in the leading
pane, the chosen day beside it. Every other page keeps the centred column. A bar drawn over a
scrolling list (Today's compact bar) is tagged `COVER_TAG`, so `assertAccessible()` measures the
rows under it as a screen reader is offered them, and the list is told what covers it (`UnderCover`,
a `BringIntoViewSpec`): a row a keyboard's focus lands on stops under the bar (`TodayKeyboardTest`).

**Widgets** (PLANNING.md §7, `docs/adr/0003-widgets.md`): the family's pair, «At a glance» (`WordsWidget`: the name changed on 15 Nov 2026, the code's
stayed) and «Agenda», on the family's card (Passo's ADR 0005, from Chiaro): its corner, insets,
grounds, the family's seven colours (`WidgetPalette.kt`; the app's terracotta by default), opacity and ink rule. The forms' arithmetic
is pure (`AgendaFit`, `WordsFit`) and pinned by tests at the family's reference grants; a gallery test draws
every form to `widget/build/screenshots`: look at them after changing the card. `WidgetFitTest`
draws every form 5% wider than measured and fails on anything cut but an event's title. A card
says clock times, never minutes from now (it is redrawn at boundaries, not each minute).

**README screenshots** (`docs/screenshots/`, shown in the root `README.md`): drawn by
`ReadmeScreenshots` test classes from realistic sample days, in English, and only on request:
`./gradlew test -PupdateScreenshots` (plus the mirror init script in the sandbox). The family's
standing rules: **regenerate them** whenever a change alters what an existing one shows, and look
at them before committing; **add one** when a phase brings something worth showing, with its
caption in the README's table; keep the set small.

## The family in the code

The sister apps (Chiaro, Passo, Saldo, Tetto) are named **only** in the root `README.md` («The family»)
and in the project's documents (VISION, PLANNING, the ADRs, this file): never in a string the
app shows, its guide and onboarding included, and never in the code, comments and tests included
(owner, 10 Oct 2026). A comment says why a value is what it is, not which sister has it too;
where a value's provenance matters (the generated schemes), it is written in its ADR.

## Signing and CI

- **Debug signing**: `keystore/debug.keystore` is intentionally committed (alias `tempo-debug`,
  passwords `android`) so debug APKs from CI and any machine share one signature. Do not
  regenerate it. Debug builds carry `applicationIdSuffix ".debug"`. Debug builds and the
  debug-signed release carry a crash page (`app/src/crashpage`): an uncaught exception shows its
  stack trace, to copy or share, so a test device can report a crash without adb (the minified
  one's trace is retraced with that run's `mapping.txt`). Never in a release signed with the
  release key.
- **Release signing**: the real keystore lives OUTSIDE the repo; the `release` signingConfig is
  created only when the four `TEMPO_KEYSTORE*` / `TEMPO_KEY_*` properties are all set (from
  `~/.gradle/gradle.properties` locally, from `ORG_GRADLE_PROJECT_*` env vars in CI). Without
  them the release build is unsigned; `-PsignReleaseWithDebugKey` signs it with the debug key
  for testing only. The release key exists since 10 Oct 2026 (`CN=callbackdev`, created by the
  owner, kept outside the repo with an offline backup; PLANNING.md §11 Phase 0); it has signed
  every release since 1.0.0. Its SHA-256 fingerprint (`A9:43:D8:BA:…:58:58:FE`) is published in
  `keystore/README.md` and the root README, and `release.yml` refuses an APK signed by any
  other key. Never regenerate it: a future Google Play listing reuses it (§11 Phase 7), and a
  new key would mean no reader could update without uninstalling.
- **Release key in CI**: the four repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
  `KEY_ALIAS`, `KEY_PASSWORD` (the same names as the sister apps'); `release.yml` decodes the
  keystore into the runner's temp folder and fails by name if one is missing. Never commit
  the real key.
- **CI** (`.github/workflows/android-ci.yml`, every pull request and every push to `main`; by
  hand, from the Actions page, on a branch with no pull request): formatting, forbidden
  permissions, unit tests and lint run *before* the APKs; a red suite must never produce an
  installable artifact. **Release** (`release.yml`, on `v*` tags): the same gates, then the
  signed APK, its SHA-256 and the R8 mapping on a GitHub Release, with the body taken from
  the tag's `CHANGELOG.md` section (write it before tagging).

## Writing `README.md` (root file only)

**No em dashes (`—`) or en dashes (`–`) in the root `README.md`.** Rewrite the sentence rather
than swapping in a hyphen: use a colon when the clause explains, a full stop when the thoughts
are separate, parentheses for an aside. Same house style as Chiaro and Passo, deliberately
scoped to that one file: every other file keeps normal punctuation.
