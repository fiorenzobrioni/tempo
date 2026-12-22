# ADR 0003: The widgets (Phase 4)

- Status: accepted
- Date: 2026-10-08

## Context

VISION.md promises the family's pair on the home screen, «Agenda» and «In words»: a clock that
costs nothing, the day's events as many as fit and never a scrolling list, a card that is fresh
without polling, in the same dress as Chiaro's and Passo's cards. PLANNING.md §7 sets the forms,
the taps and the refresh. Passo's widget module (its ADR 0005, from Chiaro) is the family's
working answer to most of it: the card, the inks, the arithmetic of what fits measured in the
launcher's face, the settings screen with the live card, the generated previews. What it does not
have, and Tempo needs, is a clock and a refresh driven by a calendar instead of a step sensor.

## Decisions

1. **Passo's card, carried over.** The 24 dp corner, the insets, the four grounds and Chiaro's six
   colours, the opacity and the ink rule (`WidgetInk`, `widgetPalette`), the measuring in the
   launcher's own face (`textEm`, `measureWidgetLines`, a 6% margin), the settings screen with the
   real card composed into `RemoteViews` at the family's reference grants, the generated previews
   published once per version, `WidgetRefresh`'s revision so a live session reloads, and the
   guarded load that never leaves Glance's spinner on screen.

2. **The clock is the system's `TextClock`**, in six small layouts (bold, medium, regular, and a
   frozen `TextView` of each for the samples) placed with `AndroidRemoteViews`. Its patterns are
   the locale's (`getBestDateTimePattern`), both of them where the card follows the phone's
   12/24-hour switch, so the system picks; the size, ink and lines are set through `RemoteViews`.
   The launcher draws it and the system moves it every minute: no repaint by Tempo, ever. Its
   width is measured on the pattern the phone uses now; switching the phone's format sends
   `ACTION_TIME_CHANGED`, which redraws the cards. Each clock line carries its own height (a
   container Glance sizes alone took its column's whole height beside a weighted spacer). (The
   rest of this decision, on the date, is replaced by decision 18.) The date is a `TextClock` too, so it turns at midnight exactly; it is therefore in the locale's own
   case ("mercoledì 7 ottobre", as Android's lock screen writes it), where Today capitalises it.

3. **What fits is pure Kotlin** (`:core:domain`, `widget/`): `CardAgenda` (what «Agenda» lists:
   the rest of today, a date's all-day events on one line, then the days ahead in the room today
   leaves), `fitLines` (whole lines only, a heading never last, "N more today" or "N more in the
   days ahead"), `AgendaFit` (four forms and their budgets), `WordsDay` (the focus and its note)
   and `WordsFit` (its forms and the order the hierarchy spends height). The widget measures,
   the domain decides, and the tests pin the decisions at the reference grants; `WidgetFitTest`
   draws every form 5% wider than measured, in both languages and three text sizes, and finds
   nothing cut but an event's title on its one line.

4. **A card says times, never minutes from now.** It is redrawn at the agenda's boundaries, not
   each minute, so "in 40 minutes" would be wrong a minute later: «In words» says "Until 11:00",
   "15:00", "Free until then; one more after it.", and Today keeps its minutes.

5. **Pushed, never polled** (PLANNING.md §9): the Calendar Provider's own `PROVIDER_CHANGED`
   broadcast, received in the manifest (9 Oct 2026); a one-shot WorkManager job with a content-URI
   trigger on the provider (quiet for 3 s, at most 20 s after a change) as the safety net, one
   waiting at a time, armed again as each run starts; whatever asked stays until the cards are
   drawn, so the process is not frozen with a card half drawn; one `AlarmManager.set(RTC)` at the
   next boundary (`NextBoundary`), inexact and non-wakeup, replaced by each render; the exempt
   broadcasts (time set, zone, language, package replaced) from the manifest; Tempo's settings
   changing, and the reader leaving the app. The last card removed disarms the job and the alarm.
   No service, no periodic work, no wakelock of Tempo's own.

6. **Touches.** The card opens Tempo; an event opens its occurrence in the calendar app by default
   (as on Today), or Tempo; the clock and the date open Tempo, the calendar app at today, or the
   phone's clock app (owner, 8 Oct 2026). The clock app is the one that answers
   `AlarmClock.ACTION_SHOW_ALARMS` (the reader's default first, else the phone's own), opened by
   its launcher entry: a clock app may guard its alarm actions with `SET_ALARM`, a permission
   Tempo would gain only for this. Seen through `<queries>`. A door that is gone falls back to
   Tempo; a choice that cannot work on the phone is not offered. Two occurrences of one event are
   two doors (`Intent.setIdentifier`): they share a URI, and a pending intent matched on it alone
   would carry one's times for both.

7. **The first run's widget page and Settings' widgets group** offer the pair through Android's
   pin request where the launcher takes one, and the way by hand where it does not. The feature
   modules reach `:widget` through `HomeScreenWidgets` (`:core:data`), bound by Hilt.

8. **«In words» on Passo's row's sizes** (owner, 8 Oct 2026, after the first cards on the phone):
   the line on top at 16 sp, the focus's time up to 34 sp, so the two cards read as one set side
   by side; `WordsFit` keeps the numbers, the tests their consequences. «Agenda»'s one-row date
   follows, at 16 sp under its clock in every form, and its row's clock at Passo's 34 sp. A line of
   Glance text is budgeted with its rounded pixel (+1 dp), and the fit test fails on a squeezed
   line, not only on a cut one.

9. **«In words» around a dial** (owner, 8 Oct 2026, after the 4×1 on the phone: the time in words
   at 34 sp left the title an ellipsis). The card's picture is a clock face where Passo's has its
   ring: the system's `AnalogClock` hands (a `RemoteViews` view like `TextClock`, drawn by the
   launcher, moved by the system) over a face Tempo paints into a bitmap at each redraw, with the
   focus as an arc and the rest of the next twelve hours quieter (`DialArcs`, `WidgetDial.kt`).
   The arcs change only at the agenda's boundaries, where the card is redrawn anyway, so the hour
   hand walks through an event by itself: live progress at no cost. The window is eleven and a
   half hours, so an arc never meets the hand from behind. The hands' drawables are drawn at
   200 dp (lint's ceiling for a vector), above any dial, because an `AnalogClock` scales its drawables down and never up; the
   painter and the drawables share `DialGeometry`, and the samples paint the hands in. The
   words drop to Chiaro's sentence (20 sp) and Passo's facts (16 sp); no number is large. Three
   forms (`WordsFit`): CELL, ROW, TALL. Considered and left: a progress ring (it would need a
   repaint per minute), a day strip with a "now" marker (the same), the event's time kept large
   beside a smaller title (the owner's complaint).
10. **One type scale for the family's cards** (amendment of 13 Oct 2026, from the family's widget
    review). Chiaro's widgets grew a scale of six steps, each a role (caption 11, label 13, body
    16, title 22, display 30, hero 34), and the family's cards print in it, so a row or a note is
    one size on every card: `WidgetType`, held by `WidgetTypeTest`. Here every line of
    «Agenda»'s list moved to the label step (the title from 14, the heading and the footer from
    12, the note from 14), «In words»'s note from 14 to 13, and a card's message and hint from 14
    and 12 to 16 and 13. The clocks and «In words»'s title keep their ladders: they are sized to
    the grant, and a ladder's first choice is a step wherever one exists.
11. **The launcher's corner** (amendment of 13 Oct 2026, from the family's widget review). The card
    takes the radius the launcher gives its widgets (`system_app_widget_background_radius`, in
    `WidgetCard`, the settings preview and `widget_preview_card`) instead of a fixed 24 dp: the
    same on stock Android 16, and the launcher's own wherever a phone sets another.
12. **The rest of the day under the date, not the next alarm** (amendment of 30 Oct 2026,
    PLANNING.md §11 step 8.2; the owner's choices). The leading column of the 4×2 was empty under
    the date for about 40% of the card. The step planned the phone's next alarm there, kept true
    by the system's `NEXT_ALARM_CLOCK_CHANGED`, received in the manifest, and on the condition that
    a phone showed it reaching Tempo in the background. AOSP sends it with
    `FLAG_RECEIVER_INCLUDE_BACKGROUND` and does not hold it for a cached app's manifest receiver,
    so it was built and tried on the owner's phone: the card followed a change once in about 5 s,
    and once not within 30 s. A card must not show an alarm it cannot keep true, so the owner took
    it off the cards; Today keeps it, read every minute while the page is open, and shows only an
    alarm a clock app set (`ClockApp.nextAlarm`: a calendar app may keep its reminders as alarm
    clocks). In its place, the step's other way: the rest of today in a few words, "4 left today"
    over "until 19:30" (`CardSummary`), at the label step in the secondary ink, each line where it
    fits whole in the column the clock and the date set, never wider; none once today's timed
    events are over (the list says it). These are counts and clock times the card is redrawn at
    anyway, so no trigger is added. A line under the date fills the column: a vertical
    `LinearLayout` whose lines all fill it takes its widest line's width, and one line that only
    wrapped its words set the column to its own and cut a 12-hour clock.
13. **«Agenda»'s time column is set by the rows it shows** (amendment of 30 Oct 2026, step 8.2).
    The event under way says "→ 11:00" on an inline row where "Until 11:00" would be the widest
    time of the list and widen the column for every title, and keeps "Until 11:00" where the
    column is as wide anyway and on a stacked row. An all-day label much wider than the timed
    rows' times (Italian's "Tutto il giorno", over an em wider) stands over its titles across the
    list instead, and the column is left to the timed rows (`AgendaFit.timeColumn`, `TimeColumn`).
    And the column is measured over the lines the card shows: the card is laid out once with
    every line of the week, then again with the lines that fitted, and shows no more than those (a
    line past them was not measured). A time never drawn ("Day 3 of 4" under tomorrow) had widened
    it. On the README's four-by-two at 10:20 the titles are whole in English ("Lunch with Gi…"
    and "Swimming les…" before) and Italian lists five events where it listed three.

14. **«In words» uses its room** (amendment of 30 Oct 2026, step 8.3). A tall card's dial was
    held at 104 dp, and a four-by-three kept a band of about a third of its height empty under
    it. The dial now grows to 45% of the card's inner height and width (`WordsFit.tallDialCeiling`),
    never held under 104 dp: on the share alone the two-row cards' dials would shrink (the
    four-by-two's from 78.5 to 72 dp) where the card's room, not the ceiling, holds them. And
    the next one or two events after the focus stand under the words as rows, as «Agenda» sets
    an inline row ("13:00  Lunch with Giulia": the time in its column in the quiet ink, the
    title in the strong one, both at the label step; each its own door and one sentence to
    TalkBack), in the band the dial leaves at its comfort (72 dp), all of them or none, each
    title keeping 72 dp beside its time. Where they do not fit, the line of times stays, and
    the note's count where neither does. The note over the rows keeps its count only where
    they leave events out ("Then 3 more today." over two of them). Two rows high the band is
    already spent at the dial's comfort, so the two-row cards are unchanged; a row before the
    comfort would have cut the four-by-two's dial to 56 dp.
15. **A second clock, as a second `TextClock`** (amendment of 30 Oct 2026, step 8.5). A city
    the reader chose in Tempo's settings, on the cards that turn it on (a per-widget switch, off
    by default, offered once a city is chosen): one more `TextClock`, its pattern the city as a
    quoted literal before the card's time ("'New York' HH:mm"), its zone set with
    `setTimeZone`. The system moves it as it moves the first, so it costs nothing and adds no
    boundary. It says no day: whether the city's date is the phone's changes at two midnights,
    and a word written into the pattern would be wrong between them; Today says "· tomorrow".
    At the label step in the quiet ink, in the face of the card's date. «Agenda»: under the date
    in the side column; on top, at the far edge of the date's line where both fit whole, or in
    the date's place under a clock without one. «In words»: under the date beside the dial.
    Never on a row or a cell, never where it does not fit whole, never by shortening the date.

**Amended 15 Nov 2026** (owner, for the whole family): the dial card is «At a glance» / «A colpo
d'occhio», the name the family gives the card with a picture (the weather app's glyph card, the
step counter's ring); it was «In words» / «In parole», and above the names are the ones of the
time. It is declared first and opens at 4×1 (`minHeight` 40 dp, its static preview redrawn as
the one-row form), where «Agenda» keeps 4×2: the two share their minimum and their lack of a
maximum, no longer their default. The launcher's list sorts an app's cards by name, so in
Italian «A colpo d'occhio» comes before «Agenda»; in English «Agenda» still sorts before «At a
glance», which the owner accepted rather than rename «Agenda». A new card wears the app's colour,
the family's terracotta (nearest to the icon's coral), and so does a card never configured; the
colours are seven, with the family's ochre. The code keeps `WordsWidget`, `WidgetKind.WORDS` and
`widget_words_*`: a placed card is bound to its receiver's class name.

16. **A finish over the ground** (amendment of 1 Dec 2026, owner, for the whole family: "less
    flat, livelier, keeping a premium, clean design", the finishes tried on the phone first on the
    step counter's cards). A card's ground can be finished, per widget, on any background:
    **flat** (the default, and every card placed before), **Glow** (a light in the upper-left
    corner, fuller in colour, over a ground that deepens toward the lower right: the launcher
    icon's light, made a source), **Glass** (light from above, a one-dp thread along the top
    edge; along the foot, dark, on a light card) or **Aurora** (two hues washed in from opposite
    corners). Each has a shape of its own, so the four are told apart at a glance, on the card
    and in the settings' tiles.

    - **Computed, never a table.** `widgetGround` (`:core:designsystem`, `WidgetFinish.kt`) moves
      the card's colour in OKLCH and brings it back into sRGB by chroma, so one rule serves the
      seven colours, both dresses' surfaces and the wallpaper's colours. Every colour painted
      keeps every ink the card writes with (the title, the quiet lines, the attention ink) at
      4.6:1 or more, and moves the card by 0.06 or more in OKLab, three times what an eye tells
      apart side by side (`WidgetFinishTest`). That is the reach of its palette, a colour that
      may stand in one corner only: what the whole card shows is measured on the painted
      bitmap, where every finish stands 0.03 from the flat card on average, pixel by pixel, and
      as far from each of the others, and Glow and Aurora 0.06 apart on a colour
      (`GroundPainterTest`; review of 1 Dec 2026). The inks are those of the ground at full
      solidity, whatever the card's opacity: a finish is one picture, which the opacity only
      thins (computed for the inks of a see-through card, which bind nothing, it changed colours
      as the opacity crossed 50%, and no longer matched its tile). An ink the flat card itself
      carries under the bar is owed what the flat card gives it. White on the seven colours has
      1 to 6 points of lightness to give, so a finish is seen by other means: the dark side,
      which costs a light ink nothing, and colour. Aurora's turns stay off yellow-olive, and on
      the colours from red to green, where a turn either way could reach it, one corner turns
      (away from olive, a green's as far as a sea blue; a terracotta's toward amber, where a red
      has room before it) and the other is the card's own colour as a light, fuller and as
      light as the inks allow, so a green card stays green. An aurora deepens nothing: depth is
      Glow's shape, and with a deeper second corner the aurora on terracotta, the default, and
      on green and ochre was Glow with a tint (0.05 from it, card for card; 0.10 now). A white
      or dark card's tints take the dress's own hue, never grey, the foot of a white pane of
      glass included.
    - **The calendars' marks keep 3:1 on the whole gradient**: on a finished card their colour is
      stepped against the colour of the ground that asks the most of it (the lightest under
      light inks, the darkest under dark ones; `WidgetPalette.onGround`), not against the base;
      and where that leaves a mark short at the other end (a black calendar reads 3:1 against
      the lit corner of a dark card from the dark side, and would be lost on the rest of it),
      from that end first (`markFar`; `GroundPainterTest`).
    - **Painted** (`GroundPainter`): a `RemoteViews` takes no gradient built at run time. The
      ground is painted at the card's own pixels, each rounded up or down by chance (a grain),
      where the update's grounds fit in 3 MB together, else at a half or a third of them
      (amendment of 22 Dec 2026, below); the glass's
      thread, one pixel sharp, at full size in a strip as tall as the launcher's corner, which
      it follows. A card carries the strip's two ends and a sliver of its run, stretched
      between them, three bitmaps in a row: the whole strip weighed more than the ground under
      it (about 275 KB against 110 KB on a four-by-two card, at 2.6 density and a 28 dp corner),
      and a sixth of it draws the same thread to within a level of alpha. Where a card reads
      right to left a row would set each end in the other's corner: there it carries the whole
      strip, which reads the same from both sides (`cardReadsRightToLeft`). A flat card is
      painted exactly as before, and so is a card at no opacity, which has no ground to finish.
      The dial's face is its own bitmap,
      on a transparent ground: nothing in it is painted in the card's colour, so nothing changes.
    - **No bands** (amendment of 22 Dec 2026, owner: "I see bands"). Two causes. Glass was four
      stops joined by straight runs, the second paler in chroma than its neighbours: a greyish
      stripe a third of the way down and a corner in the slope. It is now one curve, straight in
      OKLab and eased at its ends (`smoothRun`), a touch fuller in colour and its foot at −0.12;
      the washes of Glow and Aurora fall off on a smoothstep (`falloff`). And the ground was
      painted at a quarter of the card's pixels with the platform's ordered dither, whose pattern,
      enlarged, came out as rows. It is now computed in floats and rounded once, with grain. The
      full size weighs about 1.8 MB on a four-by-two card at 2.6 density, where it was 110 KB: the
      cost accepted for it, only for a finished card and only when a card is redrawn. Android
      refuses, by crashing the app, an update whose bitmaps weigh more than a screen and a half, and
      Glance sends every size of a card in one, so `groundScale` shares 3 MB among them.
    - The settings offer it as a group of its own after the background: four tiles side by side,
      each the card's own ground so finished, the name under it (four in a row from a 360 dp
      phone at the default text size, a tile keeping 64 dp times the text size; two over two
      beyond; `WidgetConfigScreen`). The ink rule (`widgetInk`) does not
      change: a finish never decides an ink.

17. **A card's settings are carried out by the process, and the card settles as they close**
    (amendment of 1 Dec 2026, owner, for the whole family and tried first on its first app:
    after a change to a card's settings "it does not always update the widget at once; often I
    wait many seconds, or the wake from standby"; then, with the fix on a Samsung S24 Ultra,
    "not instant, but better than before"). Read against the source of Glance 1.2.0. Every
    choice was already saved and repainted as it was made, and that much was right. Two things
    were not robust:

    - **The save and the repaint ran in the settings screen's own scope**, which ends with the
      screen: a choice followed at once by «Done» or back could be saved and never repainted,
      or not saved at all. They are now the process's work (`SettingsWork`,
      `TempoWidgets.applyLook`): the saves one at a time in the order asked, each followed by
      its repaint, off the main thread, and no save waiting for a repaint.
    - **Nothing repainted as the screen closed.** One request that did not get through left
      the card as it was until something else repainted it. The card is now repainted once
      more as the reader leaves (`onPause`: «Done», back, the home gesture), if the visit
      changed it.

    What this does not reach: a card is drawn by a Glance session, a WorkManager job that lives
    45 seconds, and a new one takes a second or a few to draw. A resize is Glance's own work,
    by the same road (`SizeMode.Exact`: every new size is a new composition).

18. **The date is Tempo's text, and its midnight is an alarm's** (amendment of 21 Dec 2026,
    owner; it replaces what decision 2 says of the date, and the "no" of 7 Dec 2026 in archive
    05). The weekday opened a card in the locale's case, "lunedì", where Today and the card's own
    lines write "Venerdì 25". A `TextClock` cannot write a capital: it prints a pattern's fields
    from the locale's data, a span on a pattern covers a whole field, and a layout the launcher
    inflates loads no font of the app's. So the date is a `TextView` Tempo fills, and it is as
    right as the redraw at midnight is on time. Read in Android 16's source
    (`AlarmManagerService`, `AppStateTrackerImpl`): an alarm set with `set` may come an hour late
    on a phone in use, and in battery saver not until the saver is off. The boundary is therefore
    armed twice: `setWindow` over ten minutes, the shortest an app may ask without the exact
    alarms' permission, and `setAndAllowWhileIdle`, which the saver lets through within the hour.
    Both are `RTC`: neither wakes the phone. The rows gain by it too. Accepted: up to ten minutes
    of yesterday's date on a phone in use at midnight, an hour in battery saver, and a moment on
    a phone that slept through it.

    Considered and left: the date a `TextClock` from 23:00 until the redraw after midnight, never
    wrong but changing case twice a night (owner: no); an exact alarm (VISION.md, "Key
    decisions"; PLANNING.md §10's forbidden permissions); the date all in capitals, which a
    `TextClock` can do and which is not Today's; RemoteCompose, which could keep a date by itself
    in the launcher, still in alpha: to weigh again when it is stable.

## Consequences

- Nothing of Tempo runs for the widgets while nothing changes; a calendar change reaches a card
  within the job's batching, a finished event leaves it when the phone is next awake after its end.
- The merged manifest gains no permission: the alarm and the job need none beyond WorkManager's
  own, already there.
- The battery check of §9.6 and the launcher's real grants are the owner's, on the phone:
  `docs/device-checks/widget-refresh.md`.
