# ADR 0006: From a text to an event (Phase 11)

- Status: accepted
- Date: 2026-12-03

## Context

On 3 Dec 2026 the owner asked whether Tempo could read the SMS that arrive and, when one is an
appointment (a medical visit, anything with a date), offer to put it in the calendar.

Reading the messages by itself was weighed and left out, for four reasons:

- **Privacy.** `RECEIVE_SMS` or `READ_SMS` would let a clock read every message: one-time codes,
  the bank's, the reader's conversations. Tempo's promise is one permission, `READ_CALENDAR`.
- **Google Play.** Play's SMS and Call Log permissions policy grants them to the default SMS app
  and a short list of exceptions; a calendar app is not among them. Phase 7 keeps Play open.
- **Battery.** A receiver would run Tempo's code on every message, in the background, against §9.
- **Reach.** Many appointments come through WhatsApp or email, not SMS. A notification listener
  would reach them, but it is a service that reads every notification: worse on all three counts.

What the owner wants is the moment after reading an appointment: "this goes in the calendar". That
moment the reader can give Tempo by hand, from any app, with no permission at all.

## Decisions

1. **Two doors, one sheet.** Tempo takes a text only when the reader hands it one:
   - **«Create event» / «Crea evento» in the text selection menu** (`ACTION_PROCESS_TEXT`), beside
     Copy and Paste in every app that offers the system's selection;
   - **Share → Tempo** (`ACTION_SEND`, `text/plain`), with the subject an email app adds.
   Both open the same sheet, over the app the text came from, not Tempo's own pages. Intent
   filters, not permissions: the merged manifest's permissions do not change.

2. **Read on the phone, by Tempo's own code.** A parser in `:core:domain`, pure Kotlin, reads the
   date, the time, the end or the length, the place and a title, in Italian and in English
   whatever the phone's language, and keeps where each was found in the text. A template's
   labels, an emoji or a word with a colon before a value (🗓️, ⏰, 📍, "Data:", "Indirizzo:"),
   confirm and rank what follows them, never make it up (PLANNING.md §11, step 11.1, rule 13).
   Android's
   `TextClassifier` was weighed: its quality depends on the maker and the language, and it cannot be
   pinned by tests. ML Kit is a new dependency that downloads its models: no.

3. **A proposal, never an insertion.** Tempo cannot write the calendar (`WRITE_CALENDAR` is
   forbidden), and would not if it could. The sheet proposes; the reader corrects what Tempo could
   get wrong (the title, the date, the times, all day, the place) or cancels; «Open in calendar»
   hands the event, filled in, to the calendar app's own editor (`ACTION_INSERT` with
   `Events.TITLE`, `EVENT_LOCATION`, `DESCRIPTION`, `EXTRA_EVENT_ALL_DAY`), where it is saved.
   The calendar app keeps the last word, and everything Tempo does not edit (the calendar, the
   reminders, repetition, guests).

4. **Never a guessed date.** No date found: the sheet says so and offers to choose one. A date
   with no time: all day, with "add a time" offered. A time with no date: today or tomorrow, asked.
   Vague words ("pomeriggio", "evening"): shown as found, not turned into an hour. A weekday that
   disagrees with its date, a date already past, a time the clocks skip: said in a line. Several
   dates: the likeliest first, the others offered. Several appointments: one at a time.

5. **The day as it already is.** Tempo reads the calendar, so the sheet says, in the family's
   sentence before any number, what the chosen day already holds: free, or what the new event
   overlaps, or the free time it falls in. Through the same engine and the reader's choices
   (hidden calendars, declined invitations) as Today. Without the permission the sheet works and
   says it cannot show the day.

6. **The message goes with the event, said plainly.** «Attach the message» is on by default
   (owner): the whole text goes into the event's description, so a booking number or a clinic's
   phone is not lost. The sheet's switch says it, and the guide says that the description travels
   wherever the calendar's account syncs. The choice is remembered, the settings file's one new
   key, stored only when turned off.

7. **The way back is checked, not trusted.** When the reader comes back from the calendar app,
   the sheet reads the dates around the event again and finds the event that was not there before
   (`WayBack`: the one whose id was not there, over every calendar, hidden ones included; step
   11.5 built it so and not on `NewEvents`, whose key of an id and a start takes an event that
   moved meanwhile for a new one). Found: «Done», drawn from what was
   saved. Not found: the proposal again, with nothing said: the reader may have left on purpose.

8. **Nothing kept, nothing running.** The text lives in the sheet's memory (its saved state across
   a rotation) and nowhere else: no file, no DataStore, no log, never in an exception's message.
   The sheet's thumbnail in the recents is not drawn (`setRecentsScreenshotEnabled(false)`).
   Nothing of Tempo runs until the reader picks «Create event» or Share, and the sheet observes the
   calendar only while it is visible.

## Consequences

- No permission, no dependency, no background work. The data safety form of Phase 7 stays "no data
  collected, no data shared": a text read on the phone and not sent is not collection.
- A new feature module, `:feature:fromtext`, and an activity in `:app`, `FromTextActivity`, with the
  two intent filters. `CalendarIntents` gains the filled-in insert.
- When no app on the phone takes `ACTION_INSERT`, the menu entry still appears (it cannot follow
  apps being installed without a receiver) and the sheet says so, with no button that would do
  nothing.
- The parser is where the work and the risk are: its rules are written in PLANNING.md §4.8, every
  one with a test, and a corpus of messages in both languages pins its behaviour.
- Calendar apps differ in how they take an all-day insert and in which task their editor opens:
  checked on the owner's phone before the merge (step 11.7).

## Left out

- Reading SMS, notifications or the clipboard by itself, at any time.
- Writing the event from Tempo.
- A third door, a sentence typed or pasted in Tempo ("cena con Marco venerdì alle 20"): wanted,
  with the same parser and sheet, after this phase (owner, 3 Dec 2026; PLANNING.md §11, Phase
  12). Phase 11 keeps it possible: its sheet reads whatever text it is given, as often as given.
  Decided on 4 Dec 2026 in ADR 0007.
- Recurring appointments read from words ("ogni lunedì"): the calendar app's editor sets them.
