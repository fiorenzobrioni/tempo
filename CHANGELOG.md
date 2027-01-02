# Changelog

All notable changes to Tempo are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versions follow
[Semantic Versioning](https://semver.org/).

`release.yml` reads the section whose heading matches the tag being pushed (`## [1.0.0]` for
`v1.0.0`) and uses it as the body of the GitHub Release, so a version's entry is written
**before** its tag, and kept to what somebody arriving at that page wants to read.

## [Unreleased]

## [1.3.0] - 2027-01-02

**Write an event in one touch, a month and a guide easier to read, and events read more as they are
meant.** Installs over 1.2.0 and keeps your settings; no new permission; signed with the same key
(fingerprint in the [README](https://github.com/fiorenzobrioni/tempo#install)).

### Changed

- **The + opens the field where you write the event in your words**, on Today and on the month: it
  was a long touch before. Your calendar app's form is one touch further, «Use your calendar's
  form», or a long touch on the +.
- **A day's name on Today opens the month on that day**, with the whole of it and a new event on it,
  without leaving Tempo. An arrow, ↗, now marks what opens your calendar app: the date at the top of
  Today, and the day's name under the month.
- **On the dial an event has the colour it has in the list.** Only the one under way is in the accent;
  what comes next was too, and looked like another calendar's.
- **The month stands on two grounds, as Today does**: the grid on one, the chosen day on the other;
  on a tablet the two sides are told apart at last.
- **The guide opens on its chapters**, each a touch from what it says, instead of ten screens in a row, and
  says it in little more than half the words.
- **In the settings** what opens another app wears the ↗ too. The privacy promise is one row that opens on
  the rest, and About is three rows instead of six.
- **Today's sentence breaks where it pauses**: "Design review until 11:00," on one line and "then 3
  more today." on the next.
- **The widgets' date begins with a capital**, as on Today: «Lunedì 21 dicembre», where the
  widgets wrote «lunedì». Tempo writes it now instead of Android, so past midnight it turns with
  the widget's next redraw: within ten minutes on a phone in use, as the phone wakes otherwise.
- **A text too long for the event's field is cut, not refused.** A text longer than the field
  holds (50,000 characters), pasted from the keyboard or the system's menu, now keeps its
  beginning, as «Paste» already did; before, nothing happened and nothing said why.

### Fixed

- **The right calendars after a restore.** On a new phone a calendar you had not hidden could be
  hidden in place of the one you had. Two calendars with the same name in one account can now be
  shown and hidden apart.
- **An event over several days counts in its middle days.** In the middle of a conference, Today
  and «At a glance» said there was nothing on the calendar; they now say it is under way. The
  widgets' all-day switch no longer hides it.
- **A day with an event past midnight** no longer says it ends before it does.
- **«Agenda» on one row with very large text** says "Free" on an empty day, where it said "0 more
  today".
- **«New event» from the launcher** no longer opens again by itself when Tempo is reopened from the
  recents.
- **The widgets' text after a change of theme** could stay dark on a dark card until the next
  redraw.
- **Events from a text: hours read more as they are meant.** "Turno dalle 6 alle 14" is a morning's
  shift and not twenty hours; "stasera cinema alle 9" is 21:00 and "domani mattina sveglia alle 6"
  6:00; "mezzogiorno e un quarto", "31.12 ore 20", "la riunione del 28", "questa sera" and lengths
  such as "un'ora e un quarto" or "1h30" are read whole. Titles keep both their quotes.
- **The app's language** in the settings no longer closes Tempo on a phone that has no such page.
- **TalkBack** goes from heading to heading in the settings, the widgets' settings and the guide.
- **The widgets' finishes without bands.** Glass had a greyish stripe a third of the way down, and
  every finish showed faint steps in its shading. The light now runs in one smooth curve and is
  painted at the card's own pixels.
- **The widgets in battery saver.** Android held back their redraw until the saver was off, and a
  finished event could stay on a widget for hours. It now leaves within the hour, and within ten
  minutes with the saver off. No new permission, and the phone is never woken for it.
- **Android's cloud copy is made only when it can be encrypted.** Without a screen lock there is
  nothing to encrypt it with, and now no copy goes to the cloud: the settings already said it was encrypted.

## [1.2.0] - 2026-12-09

**The month at a glance, an event from a message or in your own words, and a calmer Today**,
with a new icon and a finish for the widgets. Installs over 1.1.0 and keeps your settings;
signed with the same key (fingerprint in the
[README](https://github.com/fiorenzobrioni/tempo#install)).

### Added

- **The month.** The button beside the settings on Today opens a whole month at a glance: under
  each date a dot for every event with a time, in its calendar's colour, and a bar across the
  days of an event that takes whole days, so a week away reads as a week. Touch a date and that
  day is listed under the month, each event a touch from your calendar app; the button at the
  bottom, or a long touch on a date, starts a new event on that day. The months turn under your
  finger; a touch on the month's name goes to any month of any year, and «Today» brings you back.
  On a tablet the month stands beside the day. Tempo still only reads: no new permission.

- **From a message to an event.** Select a text in any app and pick «Create event» from the menu
  over the selection, or share it to Tempo: a sheet over that app proposes the event read in it,
  its title, date, time and place, each underlined in the message where it was found, with one
  sentence on what that day already holds. Italian and English are both read, whatever language
  the phone speaks; a date Tempo is not sure of is asked, never guessed, and a message that names
  several appointments proposes them one at a time. Correct what you like, then «Open in
  calendar» hands the event to your calendar app, which saves it; back on the sheet, Tempo says
  it is there, as you saved it. «Attach the message» puts the text in the event's notes. Tempo
  reads only the text you hand it, keeps no copy of it and sends it nowhere: no new permission.

- **An event in your words.** Or open the sheet empty and write the event as you would say it,
  «Cena con Marco venerdì alle 20» or "Dinner with Marco Friday at 8pm": Tempo reads it as you
  type, what it understood is underlined in your words, and the event takes shape under them, the
  date and the time first, with one sentence on what that day already holds, then the title and
  the place. With no day written it asks when, with today and tomorrow a touch away. Correct a
  time on its button and the correction holds while you go on writing, until you write that part
  again. «Paste» appears when you have copied a text, and Tempo looks at what you copied only when
  you touch it; the keyboard's microphone writes in the field as anywhere else. Open it from
  «Write event» on a long press on Tempo's icon, or with a long touch on the + of Today and of the
  month (from the month, on the day you chose); back from your calendar app, «Done», and «Write
  another». Nothing you write is kept: no new permission. The guide has a chapter on both, «From a
  message, or in your words».

- **The time opens your clock app.** On Today, a touch on the time, its figures or its clock
  face, opens the phone's Clock app, as a touch on the date opens your calendar. A switch in the
  settings, «Touch the time», turns it off.

- **The time stays with you down the page.** On a phone, scroll down the day and a bar keeps the
  date, the time and the month's and the settings' buttons at the top, on the clock's ground; the
  date and the time still open your calendar and your clock. It fades away as you come back up.

- **On a tablet, the month under the clock.** On a large screen (a tablet, or a foldable open
  wide) Today shows the current month under the time: its dots and bars as on the month's page,
  today marked, so the days that are taken are there at a glance beside the day itself. A touch
  on a date opens the month on that day; a touch on the month's name opens it on today.

- **A finish for the widgets.** In a widget's settings, under its background, choose how the
  card is finished: flat as before, or one of three lights drawn from its own colour. *Glow* is a
  light in the upper-left corner that falls away into a deeper ground; *Glass* takes the light
  from above, with a thread of light along the top edge; *Aurora*, the liveliest, washes two hues
  in from opposite corners. They work on every background, light and dark included; the words
  and the calendars' colours on the card stay as easy to read as on a flat one. A new card is
  flat.

- **«At a glance», the event alone.** Turn off «The day’s note» in the widget's settings and a
  widget two rows high or more says only what comes next and when, and its clock face takes the room.

### Changed

- **The button beside the settings opens the month** instead of your calendar app. A touch on
  the date still opens your calendar app on today, and the date now shows it, with the small
  arrow the days' names have; a day's name opens it on that day. The button is always there: its
  switch in the settings is gone, and if you had turned it off, it is back.

- **«In words» is now «At a glance»**, and it comes first in the widget list (in Italian; in
  English «Agenda» still sorts first). A new one is placed one row high, four cells wide; widgets already on your home screen
  stay as they are, with their settings.

- **The first run shows the two widgets** as your own day will stand on them, before you add one.

- **The widgets wear terracotta**, the app's own colour, until you choose another; a widget you
  never set up turns terracotta too. There is a seventh colour to choose, **ochre**, and on most
  phones the colours stand in one row.

- **The first run's words.** Its buttons read «Get started», «Continue» and «Later», and its
  battery promise says when a widget redraws: when your calendar changes or an event starts or ends.

- **Today has two grounds.** The time, the date and the day's sentence stand on a ground of
  their own, up to the top of the screen, with the clock face a clear disc on it; the agenda
  stays on the page. The event under way is in the accent, with a thicker bar for how far it has
  come, so "now" is the first thing you see in the list. The new-event button is amber. A day's
  name is larger, and the lines between the days are gone. On a tablet the clock's ground is its
  whole side of the page.

- **Today, quieter.** The time is lighter and its clock face finer, and the face is there only
  while today has something left to show. The sentence comes first, with what is true now in
  bold; the alarm is under it. The event under way is the only filled card on the page, so "now"
  is said once; the days ahead and the all-day events lost their grounds. On the 12-hour clock
  "AM" and "PM" are set small. The new-event button is its icon alone.

- **The clock face, honest early in the day.** An event that goes on past the face's twelve
  hours fades out at that end, instead of seeming to end there. On Today the face stays while
  today has an event left, its ring empty in the small hours until the afternoon comes onto it.

- **A new icon**: the day's page with a clock in front of it, on coral. The «New event» shortcut
  follows it, in the same shape as your launcher's icons.

- **«At a glance» keeps one dial.** At every size the clock face keeps one size all day, with
  events or without. On a widget two cells wide and three rows high it is larger, with the date
  on its own line over the event.

- **The clock face shows today only.** Today's clock face and the «At a glance» widget's carry what
  is left of today. A later day's events are in the list and in the words, no longer on the
  face, where tomorrow morning's read as tonight's hours and were cut short.

- **«At a glance»'s date is the widget's label.** On the widget two rows high the date at the
  top is now in medium weight and in the strong colour of the event's title (full white on a
  colour), the label of the card, as «Agenda» writes a date with no clock over it; one row high it
  stays a quieter fact beside the event.

### Fixed

- **A widget keeps up with its settings.** A choice made just before leaving a widget's
  settings, a colour, the opacity, what the card shows, now always reaches the card, which is
  drawn once more as the settings close. It could stay as it was until something else redrew it.

- **«AM» and «PM» whole beside the clock face.** On the 12-hour clock, on a narrower phone, the
  day marker lost its last letter beside the clock face on Today.

- **The settings' switches say whether they are on.** A screen reader read each switch in the
  settings by its name and as a switch, and never said on or off.

## [1.1.0] - 2026-11-02

**A second clock, your events' own time zones, two weeks ahead, and Today on a tablet**, with
widgets that make more of their room. Installs over 1.0.1 and keeps your settings; signed with
the same key (fingerprint in the [README](https://github.com/fiorenzobrioni/tempo#install)).

### Added

- **Invitations you have not answered** say so on Today ("Not answered"), as "Maybe" already did.
- **The alarm opens your clock app.** A touch on the next alarm, under the time on Today,
  opens the Clock app, where alarms are set. Tempo still only reads it.
- **The dial in your calendars' colours.** The events on Today's clock face wear their
  calendar's colour, as in the list under it; the next one stays in the accent.
- **The rest of the day on «Agenda».** Under the date on the wide widget, how many events are
  left today and until when: "4 left today, until 7:30 PM".
- **A second clock.** Choose a city in Settings, under Clock, and its time stands under the
  alarm on Today: "New York 4:20 AM", with "tomorrow" or "yesterday" when its date is not yours.
  Each widget can show it too, by its date, from the widget's own settings.
- **An event's own time zone.** An event written where the clock reads another time says when
  it starts there too: "9:00 AM in Lisbon".
- **Two weeks ahead.** Days ahead, in Settings, now reaches two weeks; the days with nothing
  planned are still said once, so a quiet fortnight costs a card or two.
- **A tip for the first day.** Under the clock, how to read the dial, with the way to the guide;
  "Got it" puts it away for good.
- **Your new event, found for you.** Back from your calendar app with a new event, Today scrolls
  to it and its row glows for a moment.
- **Today on a tablet.** On a large screen (a tablet, or a foldable open wide) Today stands in two
  panes: the time, a larger dial and the day's sentence on one side, the agenda beside them, each
  scrolling on its own. Phones are unchanged.
- **Reset a widget.** "Reset this widget", at the bottom of a widget's settings, puts the card
  back as it was when you placed it.

### Changed

- **One "Free" row on Today.** Only your next free hour or more is a row, so more of the day
  and tomorrow's first events fit on the first screen; the sentence still says how long you
  are free.
- **Rounder chips.** Today's all-day events are fully round, and the first run's widget cards
  match the day cards on Today.
- **Widgets: one size for a list.** On «Agenda» an event's title, its time, the headings and
  the "more today" line are one size, and the note on «In words» matches it.
- **Widgets wear your launcher's corner**, so they match the widgets beside them.
- **A widget's settings in a clearer order**: under the card, its background first, then the
  time and the date, what the card shows, and what a touch opens.
- **More of the day on «Agenda».** The event under way says "→ 11:00" where "Until 11:00"
  would squeeze every title beside it, and in Italian the all-day line spans the list: on the
  default size the rest of the day fits with its titles whole, five events where Italian
  showed three.
- **«In words» uses its room.** On a widget three rows high the clock face grows with the
  widget, and under what comes next the next one or two events are listed with their times
  ("1:00 PM  Lunch with Giulia"), not only their times.
- **Widget messages in the middle.** "Tempo cannot read your calendar" and the other messages
  stand centred in the widget, not at its top over an empty card.
- **The widget's size in view.** In a widget's settings the size picked is scrolled into
  view; the default one was past the screen's edge, as if none were picked.
- **Times line up.** Today's columns of times use figures of one width, so the times stand
  under each other and "40 min left" no longer shifts as it counts down; the day's sentence
  breaks into even lines, and a time never parts from its AM or PM.
- **A quieter first run.** Three pages, each moved on by its own button, with no picture and no
  progress bar; once you allow the calendar, its page moves on by itself.
- **The icon's clock hands end round**, where their square ends read as a cut.

### Fixed

- **The dial on the nights the clocks change.** An event early the next morning could sit
  under the hand and look like now, and an event across the change drew an arc an hour too
  long or too short. The dial now counts the hours the clock on the wall shows.
- **Only the calendars on this phone.** An account also lists calendars it does not sync here
  (a colleague's, a country's holidays you ticked off): Settings no longer offers switches for
  them, and they no longer count as calendars shown.
- **Live after you allow the calendar.** Allowing it from Today or Settings now keeps the
  page live at once: a change made meanwhile shows without leaving the app first.
- **A new event from "Free" now** starts at the next half hour, and ends with the free time if
  that comes first. It used to start at the very minute, seconds and all.
- **An end on another day says its day**: "Night train until tomorrow at 6:30", "Ends
  Saturday", on Today and on the widgets, where a bare time read as today's.
- **The launcher's "New event"** follows the app's language when you change it.
- **The next alarm is yours.** Some calendar apps keep their reminders as alarms, and Today
  showed one as "Alarm tomorrow at 10:00" with no alarm set. Only an alarm set in a clock app
  is shown now.
- **«In words» shows the next event on its dial** as soon as it comes within the dial's twelve
  hours, rather than at midnight; and on one cell its dial stays when the calendar cannot be
  read, as «Agenda»'s clock does.
- **Animations off means off.** With animations removed in Android's accessibility settings,
  the bar of the event under way on Today no longer slides.

## [1.0.1] - 2026-10-10

A small fix to Today's words. Installs over 1.0.0 and keeps your
settings; signed with the same key (fingerprint in the
[README](https://github.com/fiorenzobrioni/tempo#install)).

### Changed

- **A run of empty days says it is a run.** Its card read "Tomorrow – Wednesday 14 October",
  as if tomorrow were Wednesday; it now says "From tomorrow to Wednesday 14 October", and
  "4 days with nothing planned." under it.

## [1.0.0] - 2026-10-10

**The first release.** Tempo shows the time, the date and your day in one calm view, in the app
and on two home-screen widgets that never scroll. It reads the calendars your phone already has
and hands every change to your calendar app. No account, no ads, no tracking, and no permission
to use the internet at all.

Android 14 (API 34) or newer. Check the download with the `.sha256` file beside the APK, and the
signing certificate against the fingerprint in the
[README](https://github.com/fiorenzobrioni/tempo#install).

### What is in it

- **Today**: the time large beside a clock face with the next twelve hours' events on its ring,
  the date, your next alarm, and one sentence on the day.
- **The agenda**: all-day events, the day's events on a timeline with a line for now and the
  free hours between them, then the rest of the week, a card a day.
- **Your calendar app does the writing**: touch an event to open it there; the date, the
  calendar button and a day's name open that day; the new-event button and a free hour open a
  new event with its start already set.
- **Two widgets**, «Agenda» and «In words», laid out for every size from one cell up, each with
  its own settings. Their clock is drawn by Android itself, right to the minute.
- **New event** from a long press on Tempo's icon.
- **Your calendars, your choice**: every account's calendars with their colours, each shown or
  hidden; declined invitations kept out.
- **The guide**, light and dark themes, two palettes, three typefaces.
- **For every reader**: TalkBack reads each event as one sentence, text up to twice its size,
  foldables.
- **English and Italian**, through the system per-app language picker.

### Private and light

- No `INTERNET` permission: Tempo cannot send anything. One permission, to read your calendar,
  which Tempo never writes.
- The phone's own calendar is the only source: no account, no sync of its own, no Google
  services.
- No service, no polling, nothing on a timer with the screen off: a widget changes when your
  calendar does, or when an event starts or ends.

The full development record is in
[docs/CHANGELOG-1.0.0.md](https://github.com/fiorenzobrioni/tempo/blob/main/docs/CHANGELOG-1.0.0.md).
